package com.veyra.launcher.core.util

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build

/**
 * Gesture/system actions the launcher can genuinely perform on Android.
 * Anything Android does not allow is surfaced as an explanatory message instead
 * of a fake toggle.
 */
class SystemActions(private val context: Context) {
    private var torchOn = false

    fun toggleFlashlight(): Message {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return Message.NotSupported("Flashlight toggling needs Android 6+")
        val camera = context.getSystemService(CameraManager::class.java)
        val flashId = camera.cameraIdList.firstOrNull { flashSupported(camera, it) }
            ?: return Message.NotSupported("No camera flashlight available")
        return try {
            camera.setTorchMode(flashId, !torchOn)
            torchOn = !torchOn
            Message.Done("Flashlight ${if (torchOn) "on" else "off"}")
        } catch (t: Throwable) {
            torchOn = false
            Message.Failed("Flashlight unavailable: ${t.message}")
        }
    }

    /**
     * Toggle for SDK < S only (where BLUETOOTH_CONNECT is not a runtime
     * permission). On Android 12+ the global toggle requires the system UI.
     */
    @SuppressLint("MissingPermission")
    fun toggleBluetooth(on: Boolean): Message {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            val adapter = android.bluetooth.BluetoothAdapter.getDefaultAdapter() ?: return Message.NotSupported("No Bluetooth")
            val ok = if (on) adapter.enable() else adapter.disable()
            return if (ok) Message.Done("Bluetooth ${if (on) "on" else "off"}") else Message.Failed("Could not change Bluetooth")
        }
        return Message.NotSupported("Android 12+ requires opening system settings to change Bluetooth")
    }

    fun wifiSettings(): Message {
        return try {
            context.startActivity(android.content.Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            Message.Done("Opening Wi-Fi settings")
        } catch (_: Exception) {
            Message.Failed("Could not open Wi-Fi settings")
        }
    }

    private fun flashSupported(camera: CameraManager, id: String): Boolean {
        return try {
            camera.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) ?: false
        } catch (_: Exception) {
            false
        }
    }

    sealed interface Message {
        val text: String
        data class Done(override val text: String) : Message
        data class Failed(override val text: String) : Message
        data class NotSupported(override val text: String) : Message
    }

    companion object {
        fun openNotificationShade(): Message =
            Message.NotSupported("Android doesn't allow launchers to open the notification shade")

        fun lockScreen(): Message =
            Message.NotSupported("Locking the screen requires device-admin access")

        fun overview(): Message =
            Message.NotSupported("Opening Overview requires system access")
    }
}