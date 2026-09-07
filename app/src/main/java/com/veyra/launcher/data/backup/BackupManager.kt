package com.veyra.launcher.data.backup

import android.content.Context
import android.net.Uri
import android.os.Build
import com.veyra.launcher.data.prefs.BackupInfo
import com.veyra.launcher.data.prefs.SettingsRepository
import com.veyra.launcher.domain.backup.BackupValidation
import com.veyra.launcher.domain.backup.BackupValidator
import com.veyra.launcher.domain.backup.VeyraBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Result wrapper for backup operations with a user-displayable message. */
sealed interface BackupResult {
    data class Success(val message: String) : BackupResult
    data class Failure(val reason: String) : BackupResult
}

/**
 * Export/restore of launcher configuration to .veyra files.
 * Current configuration is only replaced after a fully validated import; a failed
 * restore never destroys existing data.
 */
class BackupManager(
    private val context: Context,
    private val settings: SettingsRepository,
) {

    fun suggestedFileName(): String {
        val stamp = SimpleDateFormat("MMM-dd.yyyy", Locale.US).format(Date())
        return "Veyra-Backup-$stamp.veyra"
    }

    suspend fun export(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        try {
            val prefs = settings.valueNow()
            val payload = VeyraBackup(
                exportedAt = System.currentTimeMillis(),
                appVersion = APP_VERSION,
                deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
                settings = prefs,
            )
            val json = VeyraBackup.CODEC.encodeToString(VeyraBackup.serializer(), payload)
            val out = context.contentResolver.openOutputStream(uri)
                ?: return@withContext BackupResult.Failure("Could not open destination file")
            val writer = BufferedWriter(OutputStreamWriter(out, Charsets.UTF_8))
            writer.use { it.write(json) }

            val name = suggestedFileName()
            settings.update {
                it.copy(lastBackup = BackupInfo(System.currentTimeMillis(), name))
            }
            BackupResult.Success("Backup exported successfully")
        } catch (t: Throwable) {
            BackupResult.Failure("Export failed: ${t.message ?: "unknown error"}")
        }
    }

    /** Reads + validates a backup from [uri] without applying it. */
    suspend fun readAndValidate(uri: Uri): BackupValidation = withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext BackupValidation.Invalid("Could not read file")
            val text = with(BufferedReader(InputStreamReader(input, Charsets.UTF_8))) {
                use { it.readText() }
            }
            BackupValidator.validateSerialized(text)
        } catch (t: Throwable) {
            BackupValidation.Invalid("Could not read file: ${t.message ?: "unknown error"}")
        }
    }

    /** Validates then applies a backup. Existing config is untouched on failure. */
    suspend fun restore(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        when (val v = readAndValidate(uri)) {
            is BackupValidation.Invalid -> BackupResult.Failure(v.reason)
            is BackupValidation.Valid -> {
                val migrated = com.veyra.launcher.data.prefs.LauncherPrefs.migrate(v.backup.settings)
                settings.update { migrated }
                BackupResult.Success("Backup restored successfully")
            }
        }
    }

    private companion object {
        const val APP_VERSION = "1.0.0"
    }
}