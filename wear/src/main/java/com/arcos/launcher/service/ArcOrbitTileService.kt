package com.arcos.launcher.service

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.concurrent.futures.CallbackToFutureAdapter
import androidx.wear.protolayout.*
import androidx.wear.protolayout.ActionBuilders.LaunchAction
import androidx.wear.protolayout.LayoutElementBuilders.*
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.ResourceBuilders.*
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.arcos.launcher.data.model.InstalledApp
import com.arcos.launcher.domain.RankingUseCase
import com.arcos.launcher.ui.OrbitHomeActivity
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayOutputStream
import javax.inject.Inject

@AndroidEntryPoint
class ArcOrbitTileService : TileService() {

    @Inject
    lateinit var rankingUseCase: RankingUseCase

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val topApps = runBlocking { rankingUseCase.rankedApps.first().take(4) }
        
        return CallbackToFutureAdapter.getFuture { completer ->
            val row = Row.Builder()
            
            topApps.forEach { app ->
                row.addContent(
                    Box.Builder()
                        .addContent(
                            Image.Builder()
                                .setResourceId(app.packageName)
                                .setWidth(DimensionBuilders.dp(40f))
                                .setHeight(DimensionBuilders.dp(40f))
                                .build()
                        )
                        .setModifiers(
                            ModifiersBuilders.Modifiers.Builder()
                                .setClickable(
                                    Clickable.Builder()
                                        .setId(app.packageName)
                                        .setOnClick(
                                            LaunchAction.Builder()
                                                .setAndroidActivity(
                                                    ActionBuilders.AndroidActivity.Builder()
                                                        .setPackageName(packageName)
                                                        .setClassName(OrbitHomeActivity::class.java.name)
                                                        .build()
                                                )
                                                .build()
                                        )
                                        .build()
                                )
                                .build()
                        )
                        .build()
                )
                row.addContent(Spacer.Builder().setWidth(DimensionBuilders.dp(8f)).build())
            }

            val tile = TileBuilders.Tile.Builder()
                .setResourcesVersion("1")
                .setTileTimeline(
                    TimelineBuilders.Timeline.Builder()
                        .addTimelineEntry(
                            TimelineBuilders.TimelineEntry.Builder()
                                .setLayout(
                                    LayoutElementBuilders.Layout.Builder()
                                        .setRoot(row.build())
                                        .build()
                                )
                                .build()
                        )
                        .build()
                )
                .build()
            
            completer.set(tile)
            "ArcOrbitTileResponse"
        }
    }

    override fun onTileResourcesRequest(requestParams: RequestBuilders.ResourcesRequest): ListenableFuture<androidx.wear.protolayout.ResourceBuilders.Resources> {
        val topApps = runBlocking { rankingUseCase.rankedApps.first().take(4) }
        
        return CallbackToFutureAdapter.getFuture { completer ->
            val resourcesBuilder = androidx.wear.protolayout.ResourceBuilders.Resources.Builder().setVersion("1")
            
            topApps.forEach { app ->
                app.icon?.let { drawable ->
                    val bitmap = drawableToBitmap(drawable)
                    val stream = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                    val byteArray = stream.toByteArray()
                    
                    resourcesBuilder.addIdToImageMapping(
                        app.packageName,
                        ImageResource.Builder()
                            .setInlineResource(
                                InlineImageResource.Builder()
                                    .setData(byteArray)
                                    .setWidthPx(bitmap.width)
                                    .setHeightPx(bitmap.height)
                                    .setFormat(ResourceBuilders.IMAGE_FORMAT_RGB_565)
                                    .build()
                            )
                            .build()
                    )
                }
            }
            
            completer.set(resourcesBuilder.build())
            "ArcOrbitResourcesResponse"
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable) return drawable.bitmap
        val bitmap = Bitmap.createBitmap(
            drawable.intrinsicWidth.coerceAtLeast(1),
            drawable.intrinsicHeight.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
