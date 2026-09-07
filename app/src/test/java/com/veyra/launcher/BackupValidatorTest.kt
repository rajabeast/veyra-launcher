package com.veyra.launcher

import com.veyra.launcher.data.prefs.LauncherPrefs
import com.veyra.launcher.domain.backup.BackupValidation
import com.veyra.launcher.domain.backup.BackupValidator
import com.veyra.launcher.domain.backup.VeyraBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupValidatorTest {

    private fun validBackup() = VeyraBackup(
        exportedAt = System.currentTimeMillis(),
        appVersion = "1.0.0",
        deviceModel = "test-phone",
        settings = LauncherPrefs(onboardingDone = true, personality = "flow"),
    )

    @Test
    fun validBackupPasses() {
        val json = VeyraBackup.CODEC.encodeToString(VeyraBackup.serializer(), validBackup())
        val v = BackupValidator.validateSerialized(json)
        assertTrue(v is BackupValidation.Valid)
    }

    @Test
    fun blankFails() {
        assertTrue(BackupValidator.validateSerialized("") is BackupValidation.Invalid)
        assertTrue(BackupValidator.validateSerialized("   ") is BackupValidation.Invalid)
    }

    @Test
    fun garbageFails() {
        assertTrue(BackupValidator.validateSerialized("{ not json") is BackupValidation.Invalid)
    }

    @Test
    fun wrongFormatFails() {
        val backup = validBackup().copy(format = "nobody")
        val json = VeyraBackup.CODEC.encodeToString(VeyraBackup.serializer(), backup)
        val v = BackupValidator.validateSerialized(json)
        assertTrue(v is BackupValidation.Invalid)
    }

    @Test
    fun newerVersionFails() {
        val backup = validBackup().copy(version = VeyraBackup.CURRENT_VERSION + 1)
        val json = VeyraBackup.CODEC.encodeToString(VeyraBackup.serializer(), backup)
        assertTrue(BackupValidator.validateSerialized(json) is BackupValidation.Invalid)
    }

    @Test
    fun olderThanMinimumFails() {
        val backup = validBackup().copy(version = 0)
        val json = VeyraBackup.CODEC.encodeToString(VeyraBackup.serializer(), backup)
        assertTrue(BackupValidator.validateSerialized(json) is BackupValidation.Invalid)
    }

    @Test
    fun emptySpacesFails() {
        val backup = validBackup().copy(settings = LauncherPrefs().copy(spaces = emptyList()))
        val json = VeyraBackup.CODEC.encodeToString(VeyraBackup.serializer(), backup)
        assertTrue(BackupValidator.validateSerialized(json) is BackupValidation.Invalid)
    }

    @Test
    fun friendlyReasonPresent() {
        val v = BackupValidator.validateSerialized("x")
        assertTrue((v as BackupValidation.Invalid).reason.isNotBlank())
        assertEquals(true, v.reason.contains("Veyra"))
    }
}