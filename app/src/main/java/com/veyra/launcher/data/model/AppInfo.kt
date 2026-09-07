package com.veyra.launcher.data.model

import android.content.Intent
import android.graphics.drawable.Drawable

/** A launchable application the user can open. */
data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val key: String, // "package/activity", stable identifier
    val enabled: Boolean,
    val isSystemApp: Boolean,
    val category: AppCategory = AppCategory.Tools,
    val usageCount: Int = 0,
    val lastUsed: Long = 0L,
) {
    val launchIntent: Intent
        get() = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(packageName, activityName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
}

/** Icon payload decoupled from the list model so the list stays immutable & cheap. */
data class AppIcon(val drawable: Drawable?, val key: String)

/** Smart categories assigned locally (fully overridable by the user). */
enum class AppCategory(val displayName: String) {
    Communication("Communication"),
    Social("Social"),
    Work("Work"),
    Finance("Finance"),
    Shopping("Shopping"),
    Entertainment("Entertainment"),
    Media("Media"),
    Travel("Travel"),
    Productivity("Productivity"),
    Games("Games"),
    Tools("Tools"),
    Education("Education"),
    System("System"),
    Other("Other");

    companion object {
        val stableOrder: List<AppCategory> = entries.toList()
    }
}