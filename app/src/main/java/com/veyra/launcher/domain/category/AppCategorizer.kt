package com.veyra.launcher.domain.category

import com.veyra.launcher.data.model.AppCategory
import com.veyra.launcher.data.model.AppInfo

/**
 * Local, deterministic, rule-based smart categorization.
 *
 * The engine is intentionally a plain table so it can evolve (e.g. into a
 * learned model) without the UI caring. Users can always override each app,
 * and [overrides] are applied last.
 */
class AppCategorizer(private val overrides: Map<String, AppCategory> = emptyMap()) {

    fun withOverrides(overrides: Map<String, AppCategory>): AppCategorizer =
        AppCategorizer(overrides)

    /** Build from persisted string->string override map. */
    fun withNamedOverrides(overrides: Map<String, String>): AppCategorizer =
        AppCategorizer(overrides.mapNotNull { (key, name) ->
            AppCategory.entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) }?.let { key to it }
        }.toMap())

    fun categorize(apps: List<AppInfo>): Map<String, AppCategory> =
        apps.associate { it.key to categorize(it) }

    fun categorize(app: AppInfo): AppCategory {
        overrides[app.key]?.let { return it }
        return byRules(app.label, app.packageName)
    }

    /** Single keyword rule set. Pure & unit-testable. */
    fun byRules(label: String, packageName: String): AppCategory {
        val word = label.trim().lowercase()
        val pkg = packageName.lowercase()
        val text = "$word $pkg"
        val match = { tokens: List<String> -> tokens.any { text.contains(it, ignoreCase = true) } }

        return when {
            match(communicationTokens) -> AppCategory.Communication
            match(socialTokens) -> AppCategory.Social
            match(financeTokens) -> AppCategory.Finance
            match(shoppingTokens) -> AppCategory.Shopping
            match(gamesTokens) -> AppCategory.Games
            match(workTokens) -> AppCategory.Work
            match(entertainmentTokens) -> AppCategory.Entertainment
            match(mediaTokens) -> AppCategory.Media
            match(travelTokens) -> AppCategory.Travel
            match(productivityTokens) -> AppCategory.Productivity
            match(educationTokens) -> AppCategory.Education
            match(toolsTokens) -> AppCategory.Tools
            match(systemTokens) -> AppCategory.System
            else -> AppCategory.Other
        }
    }

    private val communicationTokens = listOf(
        "whatsapp", "telegram", "signal", "messenger", "messages", "message",
        "messaging", "sms", "mms", "chat", "talk", "skype", "slack", "discord",
        "line", "kakaotalk", "wechat", "im", "contact", "dialer", "phone", "telephone",
        "duo", "meet", "hangout", "viber", "threema", "wire", "gmail", "mail", "email",
    )
    private val socialTokens = listOf(
        "instagram", "twitter", "facebook", "tiktok", "reddit", "snapchat",
        "linkedin", "pinterest", "tumblr", "clubhouse", "threads", "social",
    )
    private val financeTokens = listOf(
        "bank", "banking", "paypal", "venmo", "pay", "money", "cashapp", "finance",
        "wallet", "credit", "trading", "ininvest", "robinhood", "stocks", "bitcoin",
    )
    private val shoppingTokens = listOf(
        "amazon", "shop", "shopping", "wish", "flipkart", "walmart", "ebay",
        "ali", "etsy", "target", "bestbuy", "mall",
    )
    private val gamesTokens = listOf(
        "game", "games", "arcade", "roblox", "angry", "minecraft", "fortnite",
        "solitaire", "cod", "pubg", "candy", "chess", "poker",
    )
    private val workTokens = listOf(
        "zoom", "teams", "work", "office", "outlook", "workplace", "linkedin",
        "jira", "confluence", "asana", "trello", "workday",
    )
    private val mediaTokens = listOf(
        "spotify", "music", "player", "podcast", "photos", "gallery", "video",
        "movie", "movies", "netflix", "youtube", "prime", "disney", "hulu",
        "crunchyroll", "apple tv", "pandora", "soundcloud", "audiobooks", "youtu",
    )
    private val entertainmentTokens = listOf(
        "entertain", "twitch", "stream", "game", "show", "theatre", "esports",
    )
    private val travelTokens = listOf(
        "maps", "map", "travel", "flight", "uber", "lyft", "airbnb", "tripadvisor",
        "booking", "hotel", "railway", "navigation", "transit", "oyster",
    )
    private val productivityTokens = listOf(
        "calendar", "notes", "note", "memo", "todo", "tasks", "gmail", "mail",
        "email", "drive", "docs", "doc", "pdf", "excel", "word", "powerpoint",
        "notion", "reminder", "reminders", "acrobat", "sheets", "slides", "keep",
    )
    private val educationTokens = listOf(
        "learn", "course", "udemy", "khan", "edx", "coursera", "duolingo",
        "grammar", "dictionary", "wikipedia", "test", "study", "school", "classroom",
    )
    private val systemTokens = listOf(
        "settings", "play store", "playstore", "system", "google", "files by", "gboard",
        "samsung", "systemui",
    )
    private val toolsTokens = listOf(
        "calculator", "clock", "calendar", "camera", "browser", "chrome", "firefox",
        "edge", "files", "storage", "weather", "lock", "security", "antivirus",
        "vpn", "flashlight", "barcode", "compass", "speedtest", "translator",
        "translate", "alarm", "recorder", "flash light",
    )
}