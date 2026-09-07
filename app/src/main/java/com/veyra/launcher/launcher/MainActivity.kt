package com.veyra.launcher.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.data.apps.PackageEventsReceiver
import com.veyra.launcher.launcher.ui.VeyraAppRoot
import kotlinx.coroutines.launch

/**
 * The launcher root. Registered as HOME via the manifest intent filters, listens
 * for package changes while alive, and refreshes app discovery on every resume.
 */
class MainActivity : ComponentActivity() {

    private var packageReceiver: PackageEventsReceiver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = appContainerInstance()

        val isHomeLaunch = intent?.action == Intent.ACTION_MAIN &&
            intent.categories?.contains(Intent.CATEGORY_HOME) == true

        setContent {
            VeyraAppRoot(startAsHome = isHomeLaunch)
        }

        // Refresh discovery whenever the launcher returns to the foreground.
        // Cold start / process recreation re-scan; warm resumes reuse the cache.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.appRepository.refresh()
            }
        }

        registerPackageReceiver(container)
    }

    private fun registerPackageReceiver(container: com.veyra.launcher.core.AppContainer) {
        val receiver = PackageEventsReceiver { onPackagesChanged(container) }
        try {
            registerReceiver(receiver, PackageEventsReceiver.intentFilter(), RECEIVER_EXPORTED)
            packageReceiver = receiver
        } catch (_: Exception) {
            packageReceiver = null
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(packageReceiver)
        } catch (_: Exception) {
        }
        packageReceiver = null
    }

    private fun onPackagesChanged(container: com.veyra.launcher.core.AppContainer) {
        lifecycleScope.launch {
            container.appRepository.refresh(force = true)
        }
    }

    private fun appContainerInstance(): com.veyra.launcher.core.AppContainer =
        (application as com.veyra.launcher.VeyraApp).container

    private companion object {
        const val RECEIVER_EXPORTED = android.content.Context.RECEIVER_EXPORTED
    }
}