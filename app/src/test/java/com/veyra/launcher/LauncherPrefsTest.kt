package com.veyra.launcher

import com.veyra.launcher.core.design.AccentColor
import com.veyra.launcher.core.design.AnimationIntensity
import com.veyra.launcher.core.design.IconStyle
import com.veyra.launcher.core.design.ThemeConfig
import com.veyra.launcher.core.design.ThemePreset
import com.veyra.launcher.data.prefs.DrawerMode
import com.veyra.launcher.data.prefs.FocusLevel
import com.veyra.launcher.data.prefs.LauncherPrefs
import com.veyra.launcher.data.prefs.SpaceConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherPrefsTest {

    @Test
    fun defaultSpacesAreFive() {
        assertEquals(5, SpaceConfig.defaults().size)
        assertEquals("personal", SpaceConfig.defaults().first().id)
    }

    @Test
    fun activeSpaceFallsBackToFirst() {
        val prefs = LauncherPrefs(activeSpaceId = "missing")
        assertEquals("personal", prefs.activeSpace().id)
    }

    @Test
    fun withActiveSpaceOnlyReplacesMatching() {
        val prefs = LauncherPrefs()
        val updated = prefs.withActiveSpace(prefs.activeSpace().copy(name = "Renamed"))
        assertEquals("Renamed", updated.activeSpace().name)
        assertEquals(prefs.spaces.size, updated.spaces.size)
    }

    @Test
    fun themeResolution() {
        val t = ThemeConfig(presetId = "aurora", accentName = "Purple", animationIntensity = "Low", iconStyle = "Outlined")
        assertEquals(ThemePreset.Aurora, t.preset)
        assertEquals(AccentColor.Purple, t.accent)
        assertEquals(AnimationIntensity.Low, t.animation)
        assertEquals(IconStyle.Outlined, t.iconStyleEnum)
    }

    @Test
    fun drawerModeResolution() {
        assertEquals(DrawerMode.Hybrid, DrawerMode.fromName("Hybrid"))
        assertEquals(DrawerMode.Grid, DrawerMode.fromName("garbage"))
    }

    @Test
    fun focusLevelResolution() {
        assertEquals(FocusLevel.Deep, FocusLevel.fromName("Deep"))
        assertEquals(FocusLevel.Medium, FocusLevel.fromName("nonsense"))
    }

    @Test
    fun gesturesAlwaysPresent() {
        val prefs = LauncherPrefs()
        assertTrue(prefs.gestures.isNotEmpty())
        assertTrue(prefs.gestures.containsKey("SwipeUp"))
    }

    @Test
    fun migrationIsIdentityForCurrentVersion() {
        val prefs = LauncherPrefs()
        assertEquals(prefs, LauncherPrefs.migrate(prefs))
    }
}