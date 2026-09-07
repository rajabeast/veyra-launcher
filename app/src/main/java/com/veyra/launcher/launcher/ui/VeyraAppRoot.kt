package com.veyra.launcher.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.design.VeyraTheme
import com.veyra.launcher.feature.home.HomeScreen
import com.veyra.launcher.feature.onboarding.OnboardingScreen
import com.veyra.launcher.launcher.VeyraRoutes
import com.veyra.launcher.settings.ui.FocusModeScreen
import com.veyra.launcher.settings.ui.GestureMappingScreen
import com.veyra.launcher.settings.ui.SettingsScreen
import com.veyra.launcher.settings.ui.ThemingScreen
import com.veyra.launcher.settings.ui.SpacesScreen
import com.veyra.launcher.settings.ui.HiddenAppsScreen
import com.veyra.launcher.settings.ui.BackupRestoreScreen
import com.veyra.launcher.settings.ui.MigrationScreen
import com.veyra.launcher.settings.ui.SmartSuggestionsScreen
import com.veyra.launcher.settings.ui.PrivacyScreen
import com.veyra.launcher.settings.ui.AccessibilityScreen

/**
 * Composition root: applies the persisted theme, gates onboarding, and owns the
 * navigation graph (home + settings stack). Package/feature disruption is kept
 * above the graph so home survives around the settings stack.
 */
@Composable
fun VeyraAppRoot(startAsHome: Boolean) {
    val container = appContainer()
    val prefs by container.settingsRepository.prefs.collectAsState()

    val themeOverride = remember(container) { container.settingsRepository.theme }
    val themeConfig = prefs.theme

    VeyraTheme(config = themeConfig) {
        VeyraContent(
            container = container,
            startAsHome = startAsHome,
            onboardingDone = prefs.onboardingDone,
        )
    }
}

@Composable
private fun VeyraContent(
    container: com.veyra.launcher.core.AppContainer,
    startAsHome: Boolean,
    onboardingDone: Boolean,
) {
    val nav = rememberNavController()

    LaunchedEffect(startAsHome) {
        val start = if (!onboardingDone) {
            VeyraRoutes.ONBOARDING
        } else if (startAsHome) {
            VeyraRoutes.HOME
        } else {
            VeyraRoutes.SETTINGS
        }
        if (nav.currentDestination?.route != start) {
            nav.navigate(start) {
                popUpTo(nav.graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    BackHandler {
        if (nav.currentDestination?.route == VeyraRoutes.SETTINGS) {
            nav.popBackStack()
        } else if (nav.currentDestination?.route == VeyraRoutes.HOME) {
            // Launcher convention: HOME back does nothing (moves to system home)
        } else {
            nav.popBackStack()
        }
    }

    androidx.compose.foundation.layout.Box(modifier = Modifier) {
        NavHost(
            navController = nav,
            startDestination = VeyraRoutes.HOME,
            modifier = Modifier,
        ) {
            composable(VeyraRoutes.HOME) {
                HomeScreen(
                    onOpenSettings = { nav.navigate(VeyraRoutes.SETTINGS) },
                    onComplete = { nav.navigate(it) },
                )
            }
            composable(VeyraRoutes.ONBOARDING) {
                OnboardingScreen(
                    onDone = { nav.navigate(VeyraRoutes.HOME) { popUpTo(VeyraRoutes.ONBOARDING) { inclusive = true } } },
                    onSkip = { nav.navigate(VeyraRoutes.HOME) { popUpTo(VeyraRoutes.ONBOARDING) { inclusive = true } } },
                )
            }
            composable(VeyraRoutes.SETTINGS) {
                SettingsScreen(onBack = { nav.popBackStack() }, onNavigate = { nav.navigate(it) })
            }
            composable(VeyraRoutes.SETTINGS_FOCUS) {
                FocusModeScreen(onBack = { nav.popBackStack() })
            }
            composable(VeyraRoutes.SETTINGS_THEMING) {
                ThemingScreen(onBack = { nav.popBackStack() })
            }
            composable(VeyraRoutes.SETTINGS_HIDDEN) {
                HiddenAppsScreen(onBack = { nav.popBackStack() })
            }
            composable(VeyraRoutes.SETTINGS_SPACES) {
                SpacesScreen(onBack = { nav.popBackStack() })
            }
            composable(VeyraRoutes.SETTINGS_GESTURES) {
                GestureMappingScreen(onBack = { nav.popBackStack() })
            }
            composable(VeyraRoutes.SETTINGS_BACKUP) {
                BackupRestoreScreen(onBack = { nav.popBackStack() })
            }
            composable(VeyraRoutes.SETTINGS_MIGRATION) {
                MigrationScreen(onBack = { nav.popBackStack() })
            }
            composable(VeyraRoutes.SETTINGS_SUGGESTIONS) {
                SmartSuggestionsScreen(onBack = { nav.popBackStack() })
            }
            composable(VeyraRoutes.SETTINGS_PRIVACY) {
                PrivacyScreen(onBack = { nav.popBackStack() })
            }
            composable(VeyraRoutes.SETTINGS_ACCESSIBILITY) {
                AccessibilityScreen(onBack = { nav.popBackStack() })
            }
        }
    }
}