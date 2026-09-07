package com.veyra.launcher.domain.gesture

/** User-configurable home-screen gestures from the Gesture Mapping screen. */
enum class GestureId(
    val displayName: String,
    val locked: Boolean = false,
) {
    SwipeUp("Swipe Up"),
    SwipeDown("Swipe Down"),
    SwipeLeft("Swipe Left"),
    SwipeRight("Swipe Right"),
    DoubleTap("Double Tap"),
    LongPress("Long Press"),
    TwoFingerSwipeDown("Two-Finger Swipe Down"),
    TwoFingerSwipeUp("Two-Finger Swipe Up"),
    PinchIn("Pinch In"),
    PinchOut("Pinch Out"),
    LeftEdge("Swipe from Left Edge", locked = true),
    RightEdge("Swipe from Right Edge", locked = true),
    BottomUp("Swipe Up from Bottom", locked = true),
    ;

    companion object {
        fun fromName(name: String?): GestureId =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SwipeUp
    }
}

/** Everything a gesture can trigger. */
enum class GestureAction(val displayName: String) {
    AppDrawer("Open App Drawer"),
    Search("Open Search"),
    FlowRail("Open Flow Rail"),
    WidgetShelf("Open Widget Shelf"),
    Spaces("Open Spaces"),
    FocusMode("Toggle Focus Mode"),
    Settings("Open Settings"),
    LaunchCamera("Launch Camera"),
    Notifications("Open Notification Shade"),
    LockScreen("Lock Screen"),
    Overview("Overview"),
    ToggleFlashlight("Toggle Flashlight"),
    ToggleBluetooth("Toggle Bluetooth"),
    ToggleWifi("Toggle Wi-Fi"),
    Home("Home"),
    None("None");

    companion object {
        fun fromName(name: String?): GestureAction =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: None

        /** Actions exposed in the Gesture Mapping picker (shortlist from design). */
        val selectable: List<GestureAction>
            get() = listOf(AppDrawer, Search, FlowRail, WidgetShelf, Spaces, FocusMode, Settings, LaunchCamera, ToggleFlashlight, None)
    }
}

/** Resolves a persisted gesture→action map, falling back to sensible defaults. */
class GestureMapper(private val config: Map<String, String> = emptyMap()) {

    fun actionFor(gesture: GestureId): GestureAction {
        val stored = config[gesture.name] ?: return default(gesture)
        val parsed = GestureAction.fromName(stored)
        // An explicitly-remapped "None" is honored; an unparseable value falls back.
        return if (parsed == GestureAction.None && stored != GestureAction.None.name) default(gesture) else parsed
    }

    fun default(gesture: GestureId): GestureAction = when (gesture) {
        GestureId.SwipeUp -> GestureAction.AppDrawer
        GestureId.SwipeDown -> GestureAction.Notifications
        GestureId.SwipeLeft -> GestureAction.FlowRail
        GestureId.SwipeRight -> GestureAction.WidgetShelf
        GestureId.DoubleTap -> GestureAction.ToggleFlashlight
        GestureId.LongPress -> GestureAction.Settings
        GestureId.TwoFingerSwipeDown -> GestureAction.FocusMode
        GestureId.TwoFingerSwipeUp -> GestureAction.Overview
        GestureId.PinchIn -> GestureAction.WidgetShelf
        GestureId.PinchOut -> GestureAction.Spaces
        GestureId.LeftEdge -> GestureAction.Home
        GestureId.RightEdge -> GestureAction.Home
        GestureId.BottomUp -> GestureAction.Home
    }

    fun mapForPersistence(): Map<String, String> = config

    companion object {
        val defaults: Map<String, String> =
            GestureId.entries.associate { it.name to GestureMapper().default(it).name }
    }
}