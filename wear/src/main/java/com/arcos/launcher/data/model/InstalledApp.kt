package com.arcos.launcher.data.model

import android.graphics.drawable.Drawable

data class InstalledApp(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val categoryTag: AppCategory
)

enum class AppCategory {
    Media, Navigation, Fitness, Communication, Other
}
