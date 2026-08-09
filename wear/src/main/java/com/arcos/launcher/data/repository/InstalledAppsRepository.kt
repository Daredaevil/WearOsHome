package com.arcos.launcher.data.repository

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import com.arcos.launcher.data.model.AppCategory
import com.arcos.launcher.data.model.InstalledApp
import com.arcos.launcher.di.DefaultDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InstalledAppsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scope: CoroutineScope,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) {
    private val packageManager = context.packageManager

    private val _refreshTrigger = MutableSharedFlow<Unit>(replay = 1)
    
    init {
        _refreshTrigger.tryEmit(Unit)
        registerPackageReceiver()
    }

    @OptIn(kotlinx.coroutines.FlowPreview::class)
    val installedApps: Flow<List<InstalledApp>> = _refreshTrigger
        .debounce(500)
        .map {
            withContext(defaultDispatcher) {
                queryInstalledApps()
            }
        }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun queryInstalledApps(): List<InstalledApp> {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        
        val resolveInfos: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }

        return resolveInfos.map { resolveInfo ->
            val appInfo = resolveInfo.activityInfo.applicationInfo
            InstalledApp(
                packageName = appInfo.packageName,
                label = resolveInfo.loadLabel(packageManager).toString(),
                icon = resolveInfo.loadIcon(packageManager),
                categoryTag = getAppCategory(appInfo)
            )
        }
    }

    private fun getAppCategory(appInfo: ApplicationInfo): AppCategory {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> AppCategory.Media
                ApplicationInfo.CATEGORY_MAPS -> AppCategory.Navigation
                ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.Communication
                ApplicationInfo.CATEGORY_GAME -> AppCategory.Other
                else -> inferCategoryFromPackage(appInfo.packageName)
            }
        } else {
            inferCategoryFromPackage(appInfo.packageName)
        }
    }

    private fun inferCategoryFromPackage(packageName: String): AppCategory {
        val lower = packageName.lowercase()
        return when {
            lower.contains("music") || lower.contains("audio") || 
            lower.contains("spotify") || lower.contains("youtube") -> AppCategory.Media
            lower.contains("maps") || lower.contains("navigation") || 
            lower.contains("geo") -> AppCategory.Navigation
            lower.contains("health") || lower.contains("fitness") || 
            lower.contains("workout") -> AppCategory.Fitness
            lower.contains("messaging") || lower.contains("talk") || 
            lower.contains("mail") || lower.contains("whatsapp") -> AppCategory.Communication
            else -> AppCategory.Other
        }
    }

    private fun registerPackageReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                _refreshTrigger.tryEmit(Unit)
            }
        }
        context.registerReceiver(receiver, filter)
    }
}
