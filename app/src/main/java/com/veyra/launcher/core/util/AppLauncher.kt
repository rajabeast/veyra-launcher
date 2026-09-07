package com.veyra.launcher.core.util

import android.content.Context
import android.content.Intent
import com.veyra.launcher.data.apps.AppRepository
import com.veyra.launcher.data.model.AppInfo

sealed interface LaunchOutcome {
    data class Launched(val app: AppInfo) : LaunchOutcome
    data class Failed(val reason: String) : LaunchOutcome
}

/**
 * Safe application launching. The intent is re-resolved before start; every
 * failure path returns a message instead of crashing the launcher.
 */
class AppLauncher(
    private val context: Context,
    private val appRepository: AppRepository,
    private val onLaunched: (String, String) -> Unit = { _, _ -> },
) {

    fun launch(app: AppInfo): LaunchOutcome {
        if (!appRepository.isLaunchable(app)) {
            return LaunchOutcome.Failed("${app.label} is no longer available")
        }
        return try {
            context.startActivity(app.launchIntent)
            onLaunched(app.packageName, app.key)
            LaunchOutcome.Launched(app)
        } catch (t: Throwable) {
            LaunchOutcome.Failed("Couldn't open ${app.label}")
        }
    }

    fun openSettingsDestination(packageName: String): LaunchOutcome {
        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(android.net.Uri.parse("package:$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return try {
            context.startActivity(intent)
            LaunchOutcome.Launched(
                appRepository.findByPackage(packageName)
                    ?: AppInfo(packageName, "", packageName, packageName, true, false),
            )
        } catch (_: Exception) {
            LaunchOutcome.Failed("Couldn't open app settings")
        }
    }

    fun openShare(app: AppInfo): LaunchOutcome {
        val text = "\uD83D\uDE80 Launch via Veyra: ${app.label}"
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(send, "Share ${app.label}")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(chooser)
            LaunchOutcome.Launched(app)
        } catch (_: Exception) {
            LaunchOutcome.Failed("No app can handle sharing")
        }
    }
}