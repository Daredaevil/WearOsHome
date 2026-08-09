package com.arcos.launcher.domain

import com.arcos.launcher.data.model.AppCategory
import com.arcos.launcher.data.model.ClusterContext
import com.arcos.launcher.data.model.ContextSignal
import com.arcos.launcher.data.model.DayBucket
import com.arcos.launcher.data.model.InstalledApp
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ClusterRankingEngineTest {

    private val fitnessApp = InstalledApp("com.fitness", "Fitness", null, AppCategory.Fitness)
    private val mediaApp = InstalledApp("com.media", "Media", null, AppCategory.Media)
    private val navApp = InstalledApp("com.nav", "Nav", null, AppCategory.Navigation)
    private val apps = listOf(fitnessApp, mediaApp, navApp)

    @Test
    fun `fitness app boosted when movement intensity is high`() {
        val context = ClusterContext(
            movement = ContextSignal.Movement(0.8f)
        )
        
        val ranked = ClusterRankingEngine.rank(context, apps, emptyMap())
        
        assertThat(ranked.first()).isEqualTo(fitnessApp)
    }

    @Test
    fun `media app boosted in the evening`() {
        val context = ClusterContext(
            timeOfDay = ContextSignal.TimeOfDay(DayBucket.Evening)
        )
        
        val ranked = ClusterRankingEngine.rank(context, apps, emptyMap())
        
        assertThat(ranked.first()).isEqualTo(mediaApp)
    }

    @Test
    fun `ranking works with absent signals`() {
        val context = ClusterContext()
        val ranked = ClusterRankingEngine.rank(context, apps, emptyMap())
        
        assertThat(ranked).hasSize(3)
    }
}
