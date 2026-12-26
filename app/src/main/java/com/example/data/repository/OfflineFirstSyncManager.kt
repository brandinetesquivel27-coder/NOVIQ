package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.model.SubjectArea
import com.example.data.model.SyncStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class OfflineFirstSyncManager(
    private val context: Context? = null,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull()
) {
    private val _syncStatus = MutableStateFlow(SyncStatus.LOCAL_ONLY)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private fun prefsFor(uid: String) =
        context?.applicationContext?.getSharedPreferences("noviq_offline_sync_$uid", Context.MODE_PRIVATE)

    fun refreshInitialStatus(userId: String) {
        if (userId == "guest_local_user") {
            _syncStatus.value = SyncStatus.LOCAL_ONLY
            return
        }
        val pendingCount = readPendingOps(userId).size
        _syncStatus.value = when {
            pendingCount > 0 && !isDeviceOnline() -> SyncStatus.PENDING
            pendingCount > 0 -> SyncStatus.RETRYING
            else -> SyncStatus.SYNCED
        }
    }

    fun cacheProfileState(
        userId: String,
        displayName: String,
        gradeLevel: String,
        section: String,
        preferredSubject: SubjectArea,
        updatedAtMillis: Long = System.currentTimeMillis()
    ) {
        val prefs = prefsFor(userId) ?: return
        val existingTs = prefs.getLong(KEY_PROFILE_UPDATED_AT, 0L)
        if (updatedAtMillis < existingTs) return
        prefs.edit()
            .putString(KEY_DISPLAY_NAME, displayName)
            .putString(KEY_GRADE_LEVEL, gradeLevel)
            .putString(KEY_SECTION, section)
            .putString(KEY_SUBJECT, preferredSubject.name)
            .putLong(KEY_PROFILE_UPDATED_AT, updatedAtMillis)
            .apply()
    }

    fun enqueueSyncOperation(userId: String, reason: String) {
        if (userId == "guest_local_user") {
            _syncStatus.value = SyncStatus.LOCAL_ONLY
            return
        }
        val current = readPendingOps(userId).toMutableList()
        if (reason !in current) {
            current.add(reason)
            savePendingOps(userId, current)
        }
        _syncStatus.value = if (isDeviceOnline()) SyncStatus.RETRYING else SyncStatus.PENDING
    }

    fun pendingCount(userId: String): Int = readPendingOps(userId).size

    suspend fun syncWithCloud(
        userId: String,
        displayName: String,
        gradeLevel: String,
        section: String,
        preferredSubject: SubjectArea,
        sessionRepository: StudySessionRepository,
        progressRepository: ProgressRepository,
        memoryRepository: MemoryRepository? = null
    ): SyncStatus {
        if (userId == "guest_local_user") {
            cacheProfileState(userId, displayName, gradeLevel, section, preferredSubject)
            _syncStatus.value = SyncStatus.LOCAL_ONLY
            return SyncStatus.LOCAL_ONLY
        }

        cacheProfileState(userId, displayName, gradeLevel, section, preferredSubject)
        val firebaseUid = auth?.currentUser?.uid
        if (firebaseUid == null || firebaseUid != userId) {
            // Retain pending sync queue offline until Google auth session is active
            enqueueSyncOperation(userId, "workspace_state")
            return _syncStatus.value
        }

        if (!isDeviceOnline()) {
            enqueueSyncOperation(userId, "workspace_state")
            _syncStatus.value = SyncStatus.PENDING
            return SyncStatus.PENDING
        }

        _syncStatus.value = SyncStatus.SYNCING
        var allSucceeded = true

        // 1. Connect or restore Google-linked Firestore profile without duplicating or overwriting cloud data
        val connectRes = sessionRepository.connectAuthenticatedAccount(
            userId = userId,
            googleDisplayName = displayName,
            gradeLevel = gradeLevel,
            preferredSubject = preferredSubject
        )
        if (connectRes.isFailure) {
            allSucceeded = false
        } else if (connectRes.getOrNull() == true) {
            // Reconcile latest grade / preferred subject if modified locally offline after last cloud sync
            val localUpdatedAt = prefsFor(userId)?.getLong(KEY_PROFILE_UPDATED_AT, 0L) ?: 0L
            val lastCloudSyncAt = prefsFor(userId)?.getLong(KEY_LAST_SYNC_AT, 0L) ?: 0L
            if (localUpdatedAt > lastCloudSyncAt) {
                if (sessionRepository.updateUserProfile(userId, displayName, gradeLevel, preferredSubject).isFailure) {
                    allSucceeded = false
                }
            }
        }

        // 2. Migrate any guest progress stats recorded before sign-in
        runCatching { progressRepository.migrateGuestProgressToUser(userId) }
            .onFailure { allSucceeded = false }

        // 3. Reconcile local & cloud tutor memories
        if (memoryRepository != null) {
            val memRes = memoryRepository.syncLocalMemoriesToCloud(userId)
            if (memRes.isFailure) {
                allSucceeded = false
            }
        }

        if (allSucceeded) {
            savePendingOps(userId, emptyList())
            prefsFor(userId)?.edit()?.putLong(KEY_LAST_SYNC_AT, System.currentTimeMillis())?.apply()
            _syncStatus.value = SyncStatus.SYNCED
        } else {
            enqueueSyncOperation(userId, "workspace_state")
            _syncStatus.value = SyncStatus.RETRYING
        }
        return _syncStatus.value
    }

    fun isDeviceOnline(): Boolean {
        val ctx = context ?: return true
        return runCatching {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)
    }

    private fun readPendingOps(userId: String): List<String> {
        val raw = prefsFor(userId)?.getString(KEY_PENDING_OPS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun savePendingOps(userId: String, ops: List<String>) {
        val arr = JSONArray()
        ops.forEach { arr.put(it) }
        prefsFor(userId)?.edit()?.putString(KEY_PENDING_OPS, arr.toString())?.apply()
    }

    fun readCachedSnapshotSummary(userId: String): JSONObject? {
        val prefs = prefsFor(userId) ?: return null
        if (!prefs.contains(KEY_LAST_SYNC_AT) && !prefs.contains(KEY_PROFILE_UPDATED_AT)) return null
        return JSONObject().apply {
            put("displayName", prefs.getString(KEY_DISPLAY_NAME, ""))
            put("gradeLevel", prefs.getString(KEY_GRADE_LEVEL, ""))
            put("section", prefs.getString(KEY_SECTION, ""))
            put("subject", prefs.getString(KEY_SUBJECT, ""))
            put("lastSyncAt", prefs.getLong(KEY_LAST_SYNC_AT, 0L))
            put("pendingCount", readPendingOps(userId).size)
        }
    }

    companion object {
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_GRADE_LEVEL = "grade_level"
        private const val KEY_SECTION = "section"
        private const val KEY_SUBJECT = "preferred_subject"
        private const val KEY_PROFILE_UPDATED_AT = "profile_updated_at"
        private const val KEY_LAST_SYNC_AT = "last_sync_at"
        private const val KEY_PENDING_OPS = "pending_ops_json"

        fun reconcileUpdatedAt(localUpdatedAt: Long, remoteUpdatedAt: Long): Long =
            maxOf(localUpdatedAt, remoteUpdatedAt)
    }
}
