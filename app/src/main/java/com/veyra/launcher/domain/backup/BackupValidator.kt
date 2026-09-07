package com.veyra.launcher.domain.backup

import com.veyra.launcher.data.prefs.LauncherPrefs
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Versioned backup container. Only JSON-serializable configuration is stored —
 * never framework objects. Older versions roll forward through [LauncherPrefs.migrate].
 */
@Serializable
data class VeyraBackup(
    val format: String = FORMAT,
    val version: Int = CURRENT_VERSION,
    val exportedAt: Long,
    val appVersion: String,
    val deviceModel: String,
    val settings: LauncherPrefs,
) {
    companion object {
        const val FORMAT = "veyra"
        const val CURRENT_VERSION = 1
        const val MIN_SUPPORTED_VERSION = 1

        val CODEC = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = false }
    }
}

sealed interface BackupValidation {
    data class Valid(val backup: VeyraBackup) : BackupValidation
    data class Invalid(val reason: String) : BackupValidation
}

/**
 * Pure validation for imported backups — fully unit-testable, no Android I/O.
 * Rejects non-Veyra files and unknown/higher versions without touching settings.
 */
object BackupValidator {

    fun validateSerialized(json: String): BackupValidation {
        if (json.isBlank()) return BackupValidation.Invalid("File is empty")
        val parsed: VeyraBackup = try {
            VeyraBackup.CODEC.decodeFromString<VeyraBackup>(json)
        } catch (t: Throwable) {
            return BackupValidation.Invalid("Not a valid Veyra backup (${t.message ?: "parse error"})")
        }
        if (!parsed.format.equals(VeyraBackup.FORMAT, ignoreCase = true)) {
            return BackupValidation.Invalid("Unsupported file format")
        }
        if (parsed.version < VeyraBackup.MIN_SUPPORTED_VERSION) {
            return BackupValidation.Invalid("Backup version too old")
        }
        if (parsed.version > VeyraBackup.CURRENT_VERSION) {
            return BackupValidation.Invalid("Backup was created by a newer version of Veyra")
        }
        if (parsed.settings.spaces.isEmpty()) {
            return BackupValidation.Invalid("Backup contains an invalid space configuration")
        }
        return BackupValidation.Valid(parsed)
    }
}