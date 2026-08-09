package com.arcos.launcher.ui.orbit

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.MutableCubic

class MorphPolygonShape(
    private val morph: Morph,
    private val progress: Float
) : Shape {

    private val mutableCubic = MutableCubic()
    
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        var first = true
        
        // Morph is normalized to [0, 1] range via .normalized() in node
        morph.forEachCubic(progress, mutableCubic) { cubic ->
            if (first) {
                path.moveTo(
                    cubic.anchor0X * size.width,
                    cubic.anchor0Y * size.height
                )
                first = false
            }
            path.cubicTo(
                cubic.control0X * size.width,
                cubic.control0Y * size.height,
                cubic.control1X * size.width,
                cubic.control1Y * size.height,
                cubic.anchor1X * size.width,
                cubic.anchor1Y * size.height
            )
        }
        path.close()
        return Outline.Generic(path)
    }
}
