package com.arcos.launcher.domain

import app.cash.turbine.test
import com.arcos.launcher.data.model.AppCategory
import com.arcos.launcher.data.model.ClusterContext
import com.arcos.launcher.data.model.InstalledApp
import com.arcos.launcher.data.repository.InstalledAppsRepository
import com.arcos.launcher.service.ContextSignalManager
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RankingUseCaseTest {

    private val appRepository = mockk<InstalledAppsRepository>()
    private val contextManager = mockk<ContextSignalManager>()
    private val testDispatcher = UnconfinedTestDispatcher()

    private val appsFlow = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val contextFlow = MutableStateFlow(ClusterContext())

    init {
        every { appRepository.installedApps } returns appsFlow
        every { contextManager.contextFlow } returns contextFlow
    }

    @Test
    fun `rankedApps emits ranked list`() = runTest(testDispatcher) {
        val app1 = InstalledApp("com.app1", "App 1", null, AppCategory.Other)
        appsFlow.value = listOf(app1)
        
        val useCase = RankingUseCase(appRepository, contextManager, backgroundScope)
        useCase.debounceMs = 0
        
        useCase.rankedApps.test {
            val item = awaitItem()
            if (item.isEmpty()) {
                assertThat(awaitItem()).containsExactly(app1)
            } else {
                assertThat(item).containsExactly(app1)
            }
        }
    }
}
