package com.veyra.launcher.domain.search

import com.veyra.launcher.data.model.AppInfo
import java.util.Locale

/**
 * Pure matching & ranking engine for Universal Search. No Android dependencies so
 * it is fully unit-testable and trivially fast to run inside a debounce.
 */
class SearchEngine(val limit: Int = 60) {

    fun search(
        queryRaw: String,
        apps: List<AppInfo>,
        recentSearches: List<String>,
        excludeHidden: Set<String> = emptySet(),
    ): List<SearchResult> {
        val query = queryRaw.trim()
        if (query.isEmpty()) return emptyList()

        val q = query.lowercase(Locale.getDefault())
        val tokens = q.split(Regex("[\\s._-]+")).filter { it.isNotEmpty() }

        val results = ArrayList<SearchResult>()

        // 1. Settings system actions
        SettingsAction.find(q)?.let { action ->
            results += SearchHit(
                id = "settings:${action.key}",
                title = action.label,
                subtitle = action.description,
                score = if (q == action.key) 1000 else 900 - q.length,
                kind = SearchKind.ACTION,
                action = LaunchAction.OpenSettings(action),
                keywords = action.key,
            )
        }

        // 2. Installed apps (prefix beats substring)
        for (app in apps) {
            if (app.packageName in excludeHidden) continue
            val label = app.label.lowercase(Locale.getDefault())
            val pkg = app.packageName.lowercase(Locale.getDefault())
            val score = when {
                label == q -> 950
                label.startsWith(q) -> 850
                pkg.contains(q) -> 700
                containsAllTokens(label, tokens) -> 500
                label.contains(q) -> 450
                else -> continue
            }
            results += SearchHit(
                id = "app:${app.key}",
                title = app.label,
                subtitle = app.category.displayName,
                score = score,
                kind = SearchKind.APP,
                appKey = app.key,
                action = LaunchAction.OpenApp(app.packageName, app.activityName),
                keywords = "$label $pkg",
            )
        }

        // 3. Veyra settings routes
        for ((route, title, desc) in LauncherActionCatalog.settingsRoutes) {
            if (tokens.any { route.contains(it, ignoreCase = true) } || route.contains(q)) {
                results += SearchHit(
                    id = "veyra:$route",
                    title = title,
                    subtitle = desc,
                    score = 820 - q.length,
                    kind = SearchKind.SETTING,
                    action = LaunchAction.SettingsRoute(route),
                    keywords = route,
                )
            }
        }

        // 4. Recent searches
        if (recentSearches.isNotEmpty()) {
            for (term in recentSearches) {
                if (term.lowercase(Locale.getDefault()).contains(q)) {
                    results += SearchHit(
                        id = "recent:$term",
                        title = term,
                        subtitle = "Recent search",
                        score = 200,
                        kind = SearchKind.RECENT_SEARCH,
                        keywords = term,
                    )
                }
            }
        }

        return results.sortedByDescending { it.score }.take(limit)
    }

    private fun containsAllTokens(label: String, tokens: List<String>): Boolean =
        label.isNotEmpty() && tokens.all { label.contains(it) }
}