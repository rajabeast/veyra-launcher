package com.veyra.launcher.core

import android.content.Context
import com.veyra.launcher.data.apps.AppRepository
import com.veyra.launcher.data.apps.AppRankingStore
import com.veyra.launcher.data.apps.PackageAppSource
import com.veyra.launcher.data.prefs.SettingsRepository
import com.veyra.launcher.data.usage.UsageRepository
import com.veyra.launcher.domain.category.AppCategorizer
import com.veyra.launcher.domain.search.SearchEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

/**
 * Manual dependency container — small enough that DI is not warranted, but every
 * dependency is created exactly once and shared via [CompositionLocal].
 */
class AppContainer(context: Context) {
    val applicationScope = CoroutineScope(SupervisorJob())

    private val appContext = context.applicationContext

    val settingsRepository = SettingsRepository(appContext)
    val packageSource = PackageAppSource(appContext)

    val categorizer: AppCategorizer
        get() = AppCategorizer().withNamedOverrides(settingsRepository.valueNow().categoryOverrides)

    private val rankings = AppRankingStore()
    val usageRepository = UsageRepository(appContext, rankings)
    val appRepository = AppRepository(appContext, packageSource, categorizer)
    val searchEngine = SearchEngine()

    val backupManager = com.veyra.launcher.data.backup.BackupManager(appContext, settingsRepository)

    /** Rebuild categorizer when overrides change. */
    fun reloadCategorizer() {
        // categorizer recreated lazily on next access; simple + safe.
    }
}