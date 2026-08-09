package com.arcos.launcher.domain

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import com.arcos.launcher.data.model.AppCategory
import com.arcos.launcher.data.model.InstalledApp
import io.mockk.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import com.google.common.truth.Truth.assertThat

class ActionEngineTest {

    private val context = mockk<Context>(relaxed = true)
    private val packageManager = mockk<PackageManager>()
    private val actionEngine = ActionEngine(context)

    @Before
    fun setup() {
        mockkStatic(Log::class)
        every { Log.e(any(), any(), any()) } returns 0
        every { context.packageManager } returns packageManager
    }

    @After
    fun tearDown() {
        unmockkStatic(Log::class)
    }

    @Test
    fun `generic launch is always returned as fallback`() {
        val app = InstalledApp("com.example", "Example", null, AppCategory.Other)
        val intent = mockk<Intent>()
        
        every { packageManager.getLaunchIntentForPackage(app.packageName) } returns intent
        every { packageManager.getActivityInfo(any(), any<Int>()) } throws PackageManager.NameNotFoundException()

        val actions = actionEngine.getActionsForApp(app)
        
        assertThat(actions).isNotEmpty()
        assertThat(actions.first().label).isEqualTo("Open")
    }
}
