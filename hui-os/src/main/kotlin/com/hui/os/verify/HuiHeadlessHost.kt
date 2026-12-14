package com.hui.os.verify

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.hui.tokens.type.AndroidDensity
import java.awt.image.BufferedImage
import java.io.Closeable
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher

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
    private val renderThread = Thread.currentThread()
    private val pending = ConcurrentLinkedQueue<Runnable>()
    private val dispatcher = object : CoroutineDispatcher() {
        override fun isDispatchNeeded(context: CoroutineContext) = Thread.currentThread() !== renderThread
        override fun dispatch(context: CoroutineContext, block: Runnable) { pending.add(block) }
    }
    private val scene = ImageComposeScene(
        width = pixelWidth,
        height = pixelHeight,
        density = AndroidDensity(density = densityScale, fontScale = fontScale),
        coroutineContext = dispatcher,
        content = content,
    )

    fun renderFrame(nanoTime: Long = System.nanoTime()): BufferedImage {
        check(Thread.currentThread() === renderThread)
        while (true) (pending.poll() ?: break).run()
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

    fun centerOfLabel(label: String): Offset {
        fun nodes(node: SemanticsNode): Sequence<SemanticsNode> = sequence {
            yield(node)
            for (child in node.children) yieldAll(nodes(child))
        }
        return scene.semanticsOwners.asSequence().flatMap { nodes(it.rootSemanticsNode) }
            .firstOrNull { node ->
                !node.boundsInRoot.isEmpty && (
                    node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true ||
                        node.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true
                    )
            }?.boundsInRoot?.center ?: error("Couldn't find visible label: $label")
    }

    override fun close() {
        scene.close()
    }
}
