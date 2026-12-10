package com.example.smartorganizer

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build

object AppCategorizer {

    private const val PREFS_NAME = "smart_organizer_overrides"

    fun loadAndCategorizeApps(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val seen = HashSet<String>()
        val result = mutableListOf<AppEntry>()

        for (ri in resolved) {
            val pkg = ri.activityInfo.packageName
            if (pkg == context.packageName || !seen.add(pkg)) continue
            val appInfo = ri.activityInfo.applicationInfo
            val label = ri.loadLabel(pm).toString()
            val icon = ri.loadIcon(pm)

            val savedCatName = prefs.getString("cat_$pkg", null)
            val category = if (savedCatName != null) {
                try { AppCategory.valueOf(savedCatName) } catch (_: Exception) { detectCategory(pkg, label, appInfo) }
            } else {
                detectCategory(pkg, label, appInfo)
            }

            result.add(AppEntry(pkg, label, icon, category))
        }

        return result.sortedBy { it.label.lowercase() }
    }

    fun saveCategoryOverride(context: Context, packageName: String, category: AppCategory) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("cat_$packageName", category.name)
            .apply()
    }

    fun clearAllOverrides(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    private fun detectCategory(pkg: String, label: String, appInfo: ApplicationInfo): AppCategory {
        val p = pkg.lowercase()
        val l = label.lowercase()

        // 1. Check Android system category first (Android 8.0+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.STUDY
                ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_AUDIO -> return AppCategory.MEDIA
            }
        }

        // 2. Smart keyword & package matching
        val gameKeywords = listOf("game", "roblox", "pubg", "genshin", "freefire", "cod", "minecraft", "chess", "brawl", "clash", "efootball", "fifa", "fc24", "playgames", "steam")
        if (gameKeywords.any { p.contains(it) || l.contains(it) }) return AppCategory.GAMES

        val socialKeywords = listOf("whatsapp", "telegram", "instagram", "facebook", "messenger", "tiktok", "snapchat", "discord", "twitter", "x.android", "reddit", "threads", "viber", "imo", "linkedin")
        if (socialKeywords.any { p.contains(it) || l.contains(it) }) return AppCategory.SOCIAL

        val studyKeywords = listOf("docs", "sheets", "slides", "drive", "notion", "moodle", "classroom", "pdf", "office", "word", "excel", "powerpoint", "zoom", "meet", "teams", "keep", "notes", "focuslock", "mathalarm", "translate", "khan", "udemy", "coursera", "quizlet", "anki", "github", "chatgpt", "gemini", "claude")
        if (studyKeywords.any { p.contains(it) || l.contains(it) }) return AppCategory.STUDY

        val mediaKeywords = listOf("youtube", "spotify", "netflix", "anghami", "soundcloud", "shahid", "watchit", "vlc", "mxplayer", "music", "gallery", "photos", "camera", "podcast", "twitch")
        if (mediaKeywords.any { p.contains(it) || l.contains(it) }) return AppCategory.MEDIA

        return AppCategory.TOOLS
    }
}
