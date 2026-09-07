package com.veyra.launcher.domain.sort

import com.veyra.launcher.data.model.AppInfo
import java.util.Locale

/** Drawer sort strategies from Settings + the drawer. */
enum class DrawerSortOrder(val displayName: String) {
    Alphabetical("Alphabetical"),
    RecentlyUsed("Recently used"),
    Custom("Custom");

    companion object {
        fun fromName(name: String?): DrawerSortOrder =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: Alphabetical
    }
}

object AppSorter {

    fun alphabetical(apps: List<AppInfo>): List<AppInfo> =
        apps.sortedWith { a, b ->
            val c = collator(a.label).compareTo(collator(b.label))
            if (c != 0) c else a.key.compareTo(b.key)
        }

    fun recentlyUsed(apps: List<AppInfo>): List<AppInfo> =
        apps.sortedWith(
            compareByDescending<AppInfo> { it.usageCount }
                .thenByDescending { it.lastUsed }
                .thenBy { it.label.lowercase(Locale.getDefault()) },
        )

    fun custom(apps: List<AppInfo>, order: List<String>): List<AppInfo> {
        val rank = order.withIndex().associate { it.value to it.index }
        val (ranked, unranked) = apps.partition { rank.containsKey(it.key) }
        val withPos = ranked.map { it to (rank[it.key] ?: Int.MAX_VALUE) }
        val sorted = withPos.sortedBy { it.second }.map { it.first }
        return sorted + alphabetical(unranked)
    }

    private fun collator(s: String): String =
        s.lowercase(Locale.getDefault()).trim()
}

/** Category grouping helper used by Smart/Hybrid drawer modes. */
object CategoryOrder {
    val display = listOf(
        "Communication", "Social", "Work", "Finance", "Shopping", "Entertainment",
        "Media", "Travel", "Productivity", "Games", "Tools", "Education", "System", "Other",
    )
}