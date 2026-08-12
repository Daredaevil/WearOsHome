package com.arcos.launcher.domain

import android.content.Context
import androidx.wear.tiles.TileService
import com.arcos.launcher.data.model.InstalledApp
import com.arcos.launcher.data.repository.InstalledAppsRepository
import com.arcos.launcher.service.ArcOrbitTileService
import com.arcos.launcher.service.ContextSignalManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RankingUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appRepository: InstalledAppsRepository,
    private val contextManager: ContextSignalManager,
    private val scope: CoroutineScope
) {
    private val _usageStats = MutableStateFlow<Map<String, Int>>(emptyMap())

    // Increase debounce to reduce background re-ranking churn
    var debounceMs: Long = 15000

    @OptIn(kotlinx.coroutines.FlowPreview::class)
    val rankedApps: Flow<List<InstalledApp>> = combine(
        contextManager.contextFlow,
        appRepository.installedApps,
        _usageStats
    ) { context, apps, stats ->
        ClusterRankingEngine.rank(context, apps, stats)
    }
    .distinctUntilChanged()
    .debounce { debounceMs } 
    .onEach { updateTile() }
    // SharingStarted.WhileSubscribed ensures the pipeline STOPS when no UI is visible.
    // This is critical for battery life.
    .stateIn(scope, SharingStarted.WhileSubscribed(1000), emptyList())

    private fun updateTile() {
        TileService.getUpdater(context).requestUpdate(ArcOrbitTileService::class.java)
    }
}
