package com.arcos.launcher.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.wear.compose.material3.*
import com.arcos.launcher.domain.RankingUseCase
import com.arcos.launcher.service.ContextSignalManager
import com.arcos.launcher.ui.ambient.AmbientGlanceScreen
import com.arcos.launcher.ui.ambient.ArcAmbientController
import com.arcos.launcher.ui.ambient.LocalAmbientModeManager
import com.arcos.launcher.ui.orbit.OrbitCanvas
import com.arcos.launcher.ui.theme.ArcOsTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class OrbitHomeActivity : ComponentActivity() {

    @Inject
    lateinit var rankingUseCase: RankingUseCase
    
    @Inject
    lateinit var contextSignalManager: ContextSignalManager

    private lateinit var ambientController: ArcAmbientController

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        
        ambientController = ArcAmbientController(this, contextSignalManager)
        
        setContent {
            CompositionLocalProvider(
                LocalAmbientModeManager provides ambientController.ambientState
            ) {
                ArcOsTheme {
                    val ambientState = LocalAmbientModeManager.current
                    if (ambientState.isAmbient) {
                        AmbientGlanceScreen(ambientTick = ambientController.ambientTick.value)
                    } else {
                        val apps by rankingUseCase.rankedApps.collectAsState(initial = emptyList())
                        
                        Box(modifier = Modifier.fillMaxSize()) {
                            OrbitCanvas(
                                apps = apps,
                                onAppClick = { app ->
                                    val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName)
                                    if (launchIntent != null) {
                                        startActivity(launchIntent)
                                    } else {
                                        Toast.makeText(this@OrbitHomeActivity, "Could not launch ${app.label}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

