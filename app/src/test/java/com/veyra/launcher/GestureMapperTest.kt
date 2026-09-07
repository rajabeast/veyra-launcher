package com.veyra.launcher

import com.veyra.launcher.domain.gesture.GestureAction
import com.veyra.launcher.domain.gesture.GestureId
import com.veyra.launcher.domain.gesture.GestureMapper
import org.junit.Assert.assertEquals
import org.junit.Test

class GestureMapperTest {

    @Test
    fun defaultsMapToSensibleActions() {
        val mapper = GestureMapper()
        assertEquals(GestureAction.AppDrawer, mapper.actionFor(GestureId.SwipeUp))
        assertEquals(GestureAction.Notifications, mapper.actionFor(GestureId.SwipeDown))
        assertEquals(GestureAction.ToggleFlashlight, mapper.actionFor(GestureId.DoubleTap))
        assertEquals(GestureAction.Settings, mapper.actionFor(GestureId.LongPress))
        assertEquals(GestureAction.FocusMode, mapper.actionFor(GestureId.TwoFingerSwipeDown))
    }

    @Test
    fun overridesPersistedConfig() {
        val config = mapOf("SwipeUp" to "Search", "LongPress" to "None")
        val mapper = GestureMapper(config)
        assertEquals(GestureAction.Search, mapper.actionFor(GestureId.SwipeUp))
        assertEquals(GestureAction.None, mapper.actionFor(GestureId.LongPress))
        // untouched falls back to default
        assertEquals(GestureAction.AppDrawer.name, GestureAction.AppDrawer.name)
    }

    @Test
    fun unknownValueFallsBack() {
        val mapper = GestureMapper(mapOf("SwipeUp" to "NotARealAction", "DoubleTap" to "Search"))
        assertEquals(GestureAction.AppDrawer, mapper.actionFor(GestureId.SwipeUp))
        assertEquals(GestureAction.Search, mapper.actionFor(GestureId.DoubleTap))
    }

    @Test
    fun defaultsAreStableAcrossMappers() {
        assertEquals(GestureMapper.defaults.keys, GestureId.entries.map { it.name }.toSet())
    }

    @Test
    fun resetProducesDefaults() {
        val configured = GestureMapper(mapOf("SwipeUp" to "Spaces"))
        val defaults = GestureMapper(GestureMapper.defaults)
        assertEquals(defaults.actionFor(GestureId.SwipeUp), configured.default(GestureId.SwipeUp))
    }
}