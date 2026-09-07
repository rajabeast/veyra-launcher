package com.veyra.launcher

import com.veyra.launcher.data.model.AppInfo
import com.veyra.launcher.domain.sort.AppSorter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSorterTest {

    private fun app(label: String, key: String, count: Int = 0, last: Long = 0L) =
        AppInfo(
            packageName = key.split("/")[0],
            activityName = "Act",
            label = label,
            key = key,
            enabled = true,
            isSystemApp = false,
            usageCount = count,
            lastUsed = last,
        )

    @Test
    fun alphabeticalIgnoresCase() {
        val apps = listOf(app("Zeta", "z"), app("alpha", "a"), app("Beta", "b"))
        val sorted = AppSorter.alphabetical(apps)
        assertEquals(listOf("alpha", "Beta", "Zeta"), sorted.map { it.label })
    }

    @Test
    fun recentlyUsedSortsByUsageThenName() {
        val apps = listOf(
            app("A", "a", count = 2, last = 100),
            app("B", "b", count = 9, last = 200),
            app("C", "c", count = 9, last = 50),
        )
        val sorted = AppSorter.recentlyUsed(apps)
        assertEquals(listOf("B", "C", "A"), sorted.map { it.label })
    }

    @Test
    fun customOrderThenUnrankedAlphabetical() {
        val apps = listOf(
            app("Alpha", "a"),
            app("Beta", "b"),
            app("Gamma", "g"),
        )
        val sorted = AppSorter.custom(apps, listOf("g", "a"))
        assertEquals(listOf("Gamma", "Alpha", "Beta"), sorted.map { it.label })
    }

    @Test
    fun emptyInputIsStable() {
        assertTrue(AppSorter.alphabetical(emptyList()).isEmpty())
        assertTrue(AppSorter.recentlyUsed(emptyList()).isEmpty())
    }
}