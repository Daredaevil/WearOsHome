package com.arcos.launcher.data.model

import android.content.Intent

data class ActionDefinition(
    val label: String,
    val intent: Intent?,
    val type: ActionType,
    val iconResId: Int? = null
)

enum class ActionType {
    Launch, DeepLink, MediaResume
}
