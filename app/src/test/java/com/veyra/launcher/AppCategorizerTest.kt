package com.veyra.launcher

import com.veyra.launcher.data.model.AppCategory
import com.veyra.launcher.data.model.AppInfo
import com.veyra.launcher.domain.category.AppCategorizer
import org.junit.Assert.assertEquals
import org.junit.Test

class AppCategorizerTest {

    private fun app(label: String, pkg: String, key: String = pkg) =
        AppInfo(packageName = pkg, activityName = "Act", label = label, key = key, enabled = true, isSystemApp = false)

    private val categorizer = AppCategorizer()

    @Test
    fun communication() {
        assertEquals(AppCategory.Communication, categorizer.byRules("WhatsApp", "com.whatsapp"))
        assertEquals(AppCategory.Communication, categorizer.byRules("Telegram", "org.telegram.messenger"))
        assertEquals(AppCategory.Communication, categorizer.byRules("Messages", "com.google.android.apps.messaging"))
        assertEquals(AppCategory.Communication, categorizer.byRules("Slack", "com.slack"))
    }

    @Test
    fun social() {
        assertEquals(AppCategory.Social, categorizer.byRules("Instagram", "com.instagram.android"))
        assertEquals(AppCategory.Social, categorizer.byRules("TikTok", "com.zhiliaoapp.musically"))
    }

    @Test
    fun financeAndShopping() {
        assertEquals(AppCategory.Finance, categorizer.byRules("Banking App", "com.mybank.app"))
        assertEquals(AppCategory.Shopping, categorizer.byRules("Amazon", "com.amazon.mShop.android.shopping"))
    }

    @Test
    fun mediaAndEntertainment() {
        assertEquals(AppCategory.Media, categorizer.byRules("Spotify", "com.spotify.music"))
        assertEquals(AppCategory.Entertainment, categorizer.byRules("Twitch", "tv.twitch.android.app"))
    }

    @Test
    fun travelProductivityAndTools() {
        assertEquals(AppCategory.Travel, categorizer.byRules("Maps", "com.google.android.apps.maps"))
        assertEquals(AppCategory.Productivity, categorizer.byRules("Calendar", "com.google.android.calendar"))
        assertEquals(AppCategory.Tools, categorizer.byRules("Calculator", "com.google.android.calculator"))
    }

    @Test
    fun fallbackIsOther() {
        assertEquals(AppCategory.Other, categorizer.byRules("Zorbax", "com.zorbax.zx"))
    }

    @Test
    fun overridesWin() {
        val withOverride = categorizer.withNamedOverrides(mapOf("com.zorbax.zx" to "Games"))
        val app = app("Zorbax", "com.zorbax.zx")
        assertEquals(AppCategory.Games, withOverride.categorize(app))
    }

    @Test
    fun categorizeListProducesMapByKey() {
        val list = listOf(app("Gmail", "com.google.android.gm", "com.google.android.gm/Activ"))
        val map = categorizer.categorize(list)
        assertEquals(AppCategory.Communication, map["com.google.android.gm/Activ"])
    }
}