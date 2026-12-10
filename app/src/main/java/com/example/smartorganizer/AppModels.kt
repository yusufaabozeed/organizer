package com.example.smartorganizer

import android.graphics.drawable.Drawable

enum class AppCategory(val titleAr: String) {
    GAMES("ألعاب"),
    SOCIAL("سوشيال وتواصل"),
    STUDY("مذاكرة وإنتاجية"),
    MEDIA("فيديو وصوتيات"),
    TOOLS("أدوات والنظام")
}

data class AppEntry(
    val packageName: String,
    val label: String,
    val icon: Drawable,
    var category: AppCategory
)
