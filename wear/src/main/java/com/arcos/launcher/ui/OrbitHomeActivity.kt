package com.arcos.launcher.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.wear.compose.material3.*
import com.arcos.launcher.domain.RankingUseCase
import com.arcos.launcher.service.ContextSignalManager
import com.arcos.launcher.ui.ambient.AmbientGlanceScreen
import com.arcos.launcher.ui.ambient.ArcAmbientController
import com.arcos.launcher.ui.ambient.LocalAmbientModeManager
import com.arcos.launcher.ui.orbit.OrbitCanvas
import com.arcos.launcher.ui.orbit.PlanetAppDrawer
import com.arcos.launcher.ui.theme.ArcOsTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

enum class LauncherScreen {
    Home, Drawer
}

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
                        var currentScreen by remember { mutableStateOf(LauncherScreen.Home) }
                        val apps by rankingUseCase.rankedApps.collectAsState(initial = emptyList())
                        
                        AnimatedContent(
                            targetState = currentScreen,
                            transitionSpec = {
                                if (targetState == LauncherScreen.Drawer) {
                                    // Scale in from 6 o'clock
                                    (scaleIn(
                                        animationSpec = spring(stiffness = Spring.StiffnessLow),
                                        initialScale = 0.1f,
                                        transformOrigin = TransformOrigin(0.5f, 1f)
                                    ) + fadeIn()).togetherWith(
                                        scaleOut(targetScale = 1.5f) + fadeOut()
                                    )
                                } else {
                                    (scaleIn(initialScale = 1.5f) + fadeIn()).togetherWith(
                                        scaleOut(
                                            targetScale = 0.1f,
                                            transformOrigin = TransformOrigin(0.5f, 1f)
                                        ) + fadeOut()
                                    )
                                }
                            },
                            label = "screenTransition"
                        ) { screen ->
                            when (screen) {
                                LauncherScreen.Home -> {
                                    OrbitCanvas(
                                        apps = apps,
                                        onAppClick = { app -> launchApp(app.packageName) },
                                        onDrawerClick = { currentScreen = LauncherScreen.Drawer }
                                    )
                                }
                                LauncherScreen.Drawer -> {
                                    PlanetAppDrawer(
                                        apps = apps,
                                        onAppClick = { app -> launchApp(app.packageName) }
                                    )
                                }
                            }
                        }

                        // Back press to home
                        if (currentScreen == LauncherScreen.Drawer) {
                            androidx.activity.compose.BackHandler {
                                currentScreen = LauncherScreen.Home
                            }
                        }
                    }
                }
            }
        }
    }

    private fun launchApp(packageName: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            Toast.makeText(this, "Could not launch app", Toast.LENGTH_SHORT).show()
        }
    }
}
