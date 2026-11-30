package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.data.model.SavedStudyImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class StudyImageStorage(private val context: Context) {

    private fun userDir(userId: String): File {
        val safeId = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(context.filesDir, "noviq_images/$safeId").apply { mkdirs() }
    }

    private fun indexFile(userId: String): File = File(userDir(userId), "index.json")

    suspend fun loadImages(userId: String): List<SavedStudyImage> = withContext(Dispatchers.IO) {
        val file = indexFile(userId)
        if (!file.exists()) return@withContext emptyList()
        return@withContext try {
            val array = JSONArray(file.readText())
            val list = mutableListOf<SavedStudyImage>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val imgPath = obj.optString("filePath")
                if (imgPath.isNotBlank() && File(imgPath).exists()) {
                    list.add(
                        SavedStudyImage(
                            id = obj.optString("id"),
                            prompt = obj.optString("prompt"),
                            filePath = imgPath,
                            createdAtMillis = obj.optLong("createdAtMillis", 0L)
                        )
                    )
                }
            }
            list.sortedByDescending { it.createdAtMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun saveImage(userId: String, prompt: String, bitmap: Bitmap): SavedStudyImage =
        withContext(Dispatchers.IO) {
            val dir = userDir(userId)
            val id = UUID.randomUUID().toString()
            val outFile = File(dir, "$id.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
            }
            val item = SavedStudyImage(
                id = id,
                prompt = prompt.trim().take(180),
                filePath = outFile.absolutePath,
                createdAtMillis = System.currentTimeMillis()
            )
            val updated = listOf(item) + loadImages(userId)
            writeIndex(userId, updated)
            item
        }

    suspend fun deleteImage(userId: String, id: String) = withContext(Dispatchers.IO) {
        val current = loadImages(userId)
        val target = current.firstOrNull { it.id == id }
        if (target != null) {
            runCatching { File(target.filePath).delete() }
        }
        writeIndex(userId, current.filterNot { it.id == id })
    }

    fun decodeBitmap(filePath: String): Bitmap? = try {
        BitmapFactory.decodeFile(filePath)
    } catch (_: Exception) {
        null
    }

    private fun writeIndex(userId: String, items: List<SavedStudyImage>) {
        val array = JSONArray()
        items.take(40).forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("prompt", item.prompt)
                    put("filePath", item.filePath)
                    put("createdAtMillis", item.createdAtMillis)
                }
            )
        }
        indexFile(userId).writeText(array.toString())
    }
}
