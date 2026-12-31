package com.example.core.crash

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.example.ui.components.NoviqAnimatedDialog
import com.example.ui.components.rememberRetainedValue

data class RecordedCrashReport(
    val summary: String,
    val detail: String,
    val timestampMillis: Long
)

/**
 * Lightweight startup crash persistence & recovery shield for downloaded APKs on Android 11+.
 * Ensures any unexpected initialization exception can recover cleanly into Guest/Offline Safe Mode.
 */
object NoviqCrashGuard {

    private const val PREFS_NAME = "noviq_crash_guard"
    private const val KEY_SUMMARY = "last_crash_summary"
    private const val KEY_DETAIL = "last_crash_detail"
    private const val KEY_TIMESTAMP = "last_crash_timestamp"

    fun recordCrash(context: Context, throwable: Throwable) {
        runCatching {
            val root = generateSequence(throwable) { it.cause }.lastOrNull() ?: throwable
            val summary = "${root.javaClass.simpleName}: ${root.message?.take(180).orEmpty().ifBlank { "Error inesperado de inicio" }}"
            val formattedFrames = root.stackTrace
                .take(32)
                .map { "at ${it.className.substringAfterLast('.')}.${it.methodName}(${it.fileName ?: "?"}:${it.lineNumber})" }
            val appFrames = root.stackTrace
                .filter { it.className.startsWith("com.example.") }
                .take(5)
                .map { "at ${it.className.substringAfterLast('.')}.${it.methodName}(${it.fileName ?: "?"}:${it.lineNumber})" }
                .filter { it !in formattedFrames }
            val traceSnippet = formattedFrames.joinToString("\n")
            val detail = buildString {
                append("Noviq v${com.example.BuildConfig.VERSION_NAME}\n")
                append(summary)
                if (traceSnippet.isNotBlank()) {
                    append("\n")
                    append(traceSnippet)
                }
                if (appFrames.isNotEmpty()) {
                    append("\n---")
                    appFrames.forEach { appFrame ->
                        append("\nApp: ")
                        append(appFrame)
                    }
                }
            }
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit(commit = true) {
                    putString(KEY_SUMMARY, summary)
                    putString(KEY_DETAIL, detail)
                    putLong(KEY_TIMESTAMP, System.currentTimeMillis())
                }
        }
    }

    fun peekLastCrash(context: Context): RecordedCrashReport? {
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val summary = prefs.getString(KEY_SUMMARY, null).orEmpty()
            if (summary.isBlank()) return null
            val detail = prefs.getString(KEY_DETAIL, summary).orEmpty()
            val ts = prefs.getLong(KEY_TIMESTAMP, 0L)
            RecordedCrashReport(summary = summary, detail = detail, timestampMillis = ts)
        }.getOrNull()
    }

    fun clear(context: Context) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit(commit = true) {
                    remove(KEY_SUMMARY)
                    remove(KEY_DETAIL)
                    remove(KEY_TIMESTAMP)
                }
        }
    }
}

@Composable
fun NoviqStartupRecoveryDialog(
    report: RecordedCrashReport?,
    onContinueSafeGuest: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val retainedReport = rememberRetainedValue(report)

    NoviqAnimatedDialog(
        visible = report != null,
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("noviq_startup_recovery_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.HealthAndSafety,
                contentDescription = "Recuperación segura",
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Recuperación automática de Noviq",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            val activeReport = retainedReport
            if (activeReport != null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Detectamos un cierre inesperado en la sesión anterior. Puedes abrir Noviq en Modo invitado seguro sin perder tu acceso al tutor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = activeReport.summary,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    TextButton(
                        onClick = {
                            runCatching {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Detalle de error Noviq", activeReport.detail))
                                Toast.makeText(context, "Detalle copiado al portapapeles", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("recovery_copy_detail_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Copiar detalle")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onContinueSafeGuest,
                modifier = Modifier.testTag("recovery_safe_guest_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Modo invitado seguro")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.testTag("recovery_retry_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Reintentar")
            }
        }
    )
}
