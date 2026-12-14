package com.hui.render

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import java.awt.image.BufferedImage

/**
 * Offscreen Skia/Compose host for HUI (HelloUI) Prototype intended for Fabric DynamicTexture binding.
 */
class HuiHeadlessHost(
    val pixelWidth: Int = 720,
    val pixelHeight: Int = 1520,
    densityScale: Float = 2f,
    private val content: @Composable () -> Unit,
) : AutoCloseable {
    private val scene: ImageComposeScene = ImageComposeScene(
        width = pixelWidth,
        height = pixelHeight,
        density = Density(densityScale),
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

    fun sendScroll(xPx: Float, yPx: Float, deltaY: Float) {
        scene.sendPointerEvent(
            eventType = PointerEventType.Scroll,
            position = Offset(xPx, yPx),
            scrollDelta = Offset(0f, deltaY),
        )
    }

    override fun close() {
        scene.close()
    }
}
