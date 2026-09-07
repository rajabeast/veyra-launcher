package com.veyra.launcher.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.veyra.launcher.VeyraApp

/** Provides the app container to any composable. */
@Composable
@ReadOnlyComposable
fun appContainer(): AppContainer {
    val context = LocalContext.current
    return (context.applicationContext as VeyraApp).container
}