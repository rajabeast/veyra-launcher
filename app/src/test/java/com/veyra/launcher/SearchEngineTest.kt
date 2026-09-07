package com.veyra.launcher

import com.veyra.launcher.data.model.AppInfo
import com.veyra.launcher.domain.search.LaunchAction
import com.veyra.launcher.domain.search.SearchEngine
import com.veyra.launcher.domain.search.SearchHit
import com.veyra.launcher.domain.search.SearchKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchEngineTest {

    private fun app(label: String, pkg: String, key: String = "$pkg/A") =
        AppInfo(packageName = pkg, activityName = "A", label = label, key = key, enabled = true, isSystemApp = false)

    private val engine = SearchEngine()

    private val apps = listOf(
        app("Calculator", "com.google.android.calculator"),
        app("Calendar", "com.google.android.calendar"),
        app("Camera", "com.google.android.GoogleCamera"),
        app("Chrome", "com.android.chrome"),
    )

    @Test
    fun blankQueryReturnsNothing() {
        assertTrue(engine.search("   ", apps, emptyList()).isEmpty())
    }

    @Test
    fun matchesAppsByLabelPrefix() {
        val hits = engine.search("cal", apps, emptyList())
        val appHits = hits.filter { (it as? SearchHit)?.kind == SearchKind.APP }
        assertTrue(appHits.any { it.title == "Calculator" })
        assertTrue(appHits.any { it.title == "Calendar" })
    }

    @Test
    fun exactLabelScoresAboveSubstring() {
        val hits = engine.search("Calculator", apps, emptyList())
        val calculator = hits.first { it.id == "app:com.google.android.calculator/A" } as SearchHit
        val calendar = hits.firstOrNull { it.id == "app:com.google.android.calendar/A" } as SearchHit?
        assertTrue(calculator.score > (calendar?.score ?: 0))
    }

    @Test
    fun resolvesWifiSettingsAction() {
        val hits = engine.search("wifi", apps, emptyList())
        val wifi = hits.firstOrNull { (it as? SearchHit)?.action is LaunchAction.OpenSettings }
        assertTrue(wifi != null)
        assertEquals("wifi", ((wifi as SearchHit).action as LaunchAction.OpenSettings).action.key)
    }

    @Test
    fun resolvesBluetoothAction() {
        val hits = engine.search("bluetooth", apps, emptyList())
        assertTrue(hits.any { (it as? SearchHit)?.action is LaunchAction.OpenSettings })
    }

    @Test
    fun resolvesVeyraSettingsRoute() {
        val hits = engine.search("gestures", apps, emptyList())
        assertTrue(hits.any { (it as? SearchHit)?.action == LaunchAction.SettingsRoute("gestures") })
    }

    @Test
    fun appLaunchCarriesPackageAndActivity() {
        val hits = engine.search("chrome", apps, emptyList())
        val chrome = hits.first { it.id == "app:com.android.chrome/A" } as SearchHit
        val open = chrome.action as LaunchAction.OpenApp
        assertEquals("com.android.chrome", open.packageName)
        assertEquals("A", open.activityName)
    }

    @Test
    fun excludeHiddenFiltersApps() {
        val hits = engine.search("chrome", apps, emptyList(), excludeHidden = setOf("com.android.chrome"))
        assertTrue(hits.none { it.id == "app:com.android.chrome/A" })
    }

    @Test
    fun recentSearchesAreLowerPriority() {
        val hits = engine.search("cal", apps, listOf("calendar"))
        val recent = hits.firstOrNull { (it as? SearchHit)?.kind == SearchKind.RECENT_SEARCH }
        val appHits = hits.filter { (it as? SearchHit)?.kind == SearchKind.APP }
        assertTrue(recent != null)
        assertTrue(hits.indexOf(recent!!) > appHits.indexOfFirst { it.id == "app:com.google.android.calendar/A" })
    }
}