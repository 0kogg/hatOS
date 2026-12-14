package com.hui.os.verify

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import com.hui.tokens.type.AndroidDensity
import java.awt.image.BufferedImage
import java.io.Closeable

/**
 * Headless Pixel 10 (`1080 x 2424`, `2.625f` density) Skia offscreen Compose host
 * for deterministic Section 11 visual, motion-frame, and gesture verification.
 */
class HuiHeadlessHost(
    val pixelWidth: Int = 1080,
    val pixelHeight: Int = 2424,
    densityScale: Float = 2.625f,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit,
) : Closeable {
    private val scene = ImageComposeScene(
        width = pixelWidth,
        height = pixelHeight,
        density = AndroidDensity(density = densityScale, fontScale = fontScale),
        content = content,
    )

    fun renderFrame(nanoTime: Long = System.nanoTime()): BufferedImage {
        val image = scene.render(nanoTime)
        return image.toComposeImageBitmap().toAwtImage()
    }

    fun sendTouchDown(xPx: Float, yPx: Float) {
        scene.sendPointerEvent(PointerEventType.Press, Offset(xPx, yPx))
    }

    fun sendTouchMove(xPx: Float, yPx: Float) {
        scene.sendPointerEvent(PointerEventType.Move, Offset(xPx, yPx))
    }

    fun sendTouchUp(xPx: Float, yPx: Float) {
        scene.sendPointerEvent(PointerEventType.Release, Offset(xPx, yPx))
    }

    override fun close() {
        scene.close()
    }
}
