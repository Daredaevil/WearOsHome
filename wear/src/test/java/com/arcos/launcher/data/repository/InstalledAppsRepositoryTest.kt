package com.arcos.launcher.data.repository

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InstalledAppsRepositoryTest {

    private val context = mockk<Context>(relaxed = true)
    private val packageManager = mockk<PackageManager>()
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        mockkConstructor(IntentFilter::class)
        every { anyConstructed<IntentFilter>().addAction(any()) } just Runs
        every { anyConstructed<IntentFilter>().addDataScheme(any()) } just Runs
        
        mockkConstructor(Intent::class)
        every { anyConstructed<Intent>().addCategory(any()) } returns mockk()
        
        every { context.packageManager } returns packageManager
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `installedApps emits list of apps`() = runTest(testDispatcher) {
        val resolveInfo = mockk<ResolveInfo>(relaxed = true)
        val activityInfo = mockk<ActivityInfo>(relaxed = true)
        val applicationInfo = mockk<ApplicationInfo>(relaxed = true)
        
        resolveInfo.activityInfo = activityInfo
        activityInfo.applicationInfo = applicationInfo
        applicationInfo.packageName = "com.test"
        
        every { resolveInfo.loadLabel(any()) } returns "Test App"
        
        every { 
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(any<Intent>(), any<Int>()) 
        } returns listOf(resolveInfo)

        // Use backgroundScope for the repository so it's cancelled after test
        val repository = InstalledAppsRepository(context, backgroundScope, testDispatcher)
        
        repository.installedApps.test {
            val item = awaitItem()
            if (item.isEmpty()) {
                val nextItem = awaitItem()
                assertThat(nextItem).isNotEmpty()
                assertThat(nextItem.first().packageName).isEqualTo("com.test")
            } else {
                assertThat(item).isNotEmpty()
                assertThat(item.first().packageName).isEqualTo("com.test")
            }
        }
    }
}
