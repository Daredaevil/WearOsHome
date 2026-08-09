package com.arcos.launcher.domain

import com.arcos.launcher.data.model.AppCategory
import com.arcos.launcher.data.model.ClusterContext
import com.arcos.launcher.data.model.DayBucket
import com.arcos.launcher.data.model.InstalledApp

/**
 * A pure function ranking engine for app sorting based on context and usage.
 */
object ClusterRankingEngine {

    fun rank(
        context: ClusterContext,
        apps: List<InstalledApp>,
        usageStats: Map<String, Int> // Package name to launch count
    ): List<InstalledApp> {
        return apps.sortedByDescending { app ->
            calculateScore(app, context, usageStats[app.packageName] ?: 0)
        }
    }

    private fun calculateScore(app: InstalledApp, context: ClusterContext, usageCount: Int): Float {
        var score = usageCount.toFloat()

        // Contextual Boosts
        when (app.categoryTag) {
            AppCategory.Fitness -> {
                if (context.movement.intensity > 0.5f) {
                    score += 50f
                }
            }
            AppCategory.Media -> {
                if (context.timeOfDay.bucket == DayBucket.Evening || context.timeOfDay.bucket == DayBucket.Night) {
                    score += 30f
                }
                if (context.ambientLight.lux < 10f) { // Dim light boost
                    score += 10f
                }
            }
            AppCategory.Navigation -> {
                if (context.timeOfDay.bucket == DayBucket.Morning) {
                    score += 20f
                }
            }
            else -> {}
        }

        return score
    }
}
