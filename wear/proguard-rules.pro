# Arc OS ProGuard Rules

# Keep Hilt generated classes
-keep class dagger.hilt.** { *; }
-keep class com.arcos.launcher.di.** { *; }

# Keep Services referred in Manifest
-keep class com.arcos.launcher.service.ArcOrbitTileService { *; }
-keep class com.arcos.launcher.service.ArcMediaSessionListener { *; }
-keep class com.arcos.launcher.service.ArcPassiveListenerService { *; }

# Keep App and Activity
-keep class com.arcos.launcher.ArcOsApp { *; }
-keep class com.arcos.launcher.ui.OrbitHomeActivity { *; }

# Keep for Health Services
-keep class androidx.health.services.client.** { *; }

# Keep for Protolayout / Tiles
-keep class androidx.wear.protolayout.** { *; }
-keep class androidx.wear.tiles.** { *; }
