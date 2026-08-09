package com.arcos.launcher.service

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.*
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceService
import com.arcos.launcher.ui.OrbitHomeActivity

class ArcComplicationService : ComplicationDataSourceService() {

    override fun onComplicationRequest(
        request: ComplicationRequest,
        listener: ComplicationRequestListener
    ) {
        val intent = Intent(this, OrbitHomeActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val complicationData = when (request.complicationType) {
            ComplicationType.SHORT_TEXT -> {
                ShortTextComplicationData.Builder(
                    text = PlainComplicationText.Builder("Arc").build(),
                    contentDescription = PlainComplicationText.Builder("Open Arc OS").build()
                )
                .setTapAction(pendingIntent)
                .build()
            }
            ComplicationType.MONOCHROMATIC_IMAGE -> {
                MonochromaticImageComplicationData.Builder(
                    monochromaticImage = MonochromaticImage.Builder(
                        Icon.createWithResource(this, android.R.drawable.ic_menu_compass)
                    ).build(),
                    contentDescription = PlainComplicationText.Builder("Open Arc OS").build()
                )
                .setTapAction(pendingIntent)
                .build()
            }
            else -> null
        }
        
        if (complicationData != null) {
            listener.onComplicationData(complicationData)
        }
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return when (type) {
            ComplicationType.SHORT_TEXT -> {
                ShortTextComplicationData.Builder(
                    text = PlainComplicationText.Builder("Arc").build(),
                    contentDescription = PlainComplicationText.Builder("Arc OS").build()
                ).build()
            }
            else -> null
        }
    }
}
