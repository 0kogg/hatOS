@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.hui.ui.chrome

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.hui.api.HuiAppSpec
import com.hui.theme.MaterialSymbol
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders authentic Android / Pixel adaptive icon artwork inside [shape] with
 * shape-clipped click + long-press (Launcher3 BubbleTextView shortcut menu),
 * honoring Material You [themed] monochrome mode when enabled in Wallpaper & Style.
 */
@Composable
fun HuiAdaptiveAppIcon(
    app: HuiAppSpec,
    shape: Shape,
    themed: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val tileBg = if (themed) cs.primaryContainer else Color.White

    Surface(
        shape = shape,
        color = tileBg,
        shadowElevation = 2.dp,
        modifier = modifier
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        if (themed) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                MaterialSymbol(app.iconName, filled = true, size = 27.dp, tint = cs.onPrimaryContainer)
            }
            return@Surface
        }

        when (app.id) {
            "dialer" -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF1A73E8), Color(0xFF1557B0)))),
                contentAlignment = Alignment.Center,
            ) {
                MaterialSymbol("call", filled = true, size = 27.dp, tint = Color.White)
            }

            "messages" -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF00897B), Color(0xFF00695C)))),
                contentAlignment = Alignment.Center,
            ) {
                MaterialSymbol("chat_bubble", filled = true, size = 25.dp, tint = Color.White)
            }

            "settings" -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF64748B), Color(0xFF475569)))),
                contentAlignment = Alignment.Center,
            ) {
                MaterialSymbol("settings", filled = true, size = 27.dp, tint = Color.White)
            }

            "files" -> Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(Color(0xFFECFEFF))
                val w = size.width
                val h = size.height
                drawRoundRect(
                    color = Color(0xFF0284C7),
                    topLeft = Offset(w * 0.16f, h * 0.24f),
                    size = Size(w * 0.34f, h * 0.16f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
                drawRoundRect(
                    color = Color(0xFF0EA5E9),
                    topLeft = Offset(w * 0.16f, h * 0.31f),
                    size = Size(w * 0.68f, h * 0.46f),
                    cornerRadius = CornerRadius(7.dp.toPx()),
                )
                drawRoundRect(
                    color = Color(0xFFFBBF24),
                    topLeft = Offset(w * 0.26f, h * 0.45f),
                    size = Size(w * 0.48f, h * 0.22f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
            }

            "notes" -> Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(Color(0xFFFEF3C7))
                val w = size.width
                val h = size.height
                drawRoundRect(
                    color = Color(0xFFF59E0B),
                    topLeft = Offset(w * 0.20f, h * 0.18f),
                    size = Size(w * 0.60f, h * 0.64f),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                )
                drawLine(Color.White, Offset(w * 0.32f, h * 0.42f), Offset(w * 0.68f, h * 0.42f), 2.5.dp.toPx(), StrokeCap.Round)
                drawLine(Color.White, Offset(w * 0.32f, h * 0.56f), Offset(w * 0.58f, h * 0.56f), 2.5.dp.toPx(), StrokeCap.Round)
            }

            "clock" -> Canvas(modifier = Modifier.fillMaxSize()) {
                val c = center
                val r = size.minDimension * 0.40f
                drawCircle(Color(0xFF1A73E8), radius = r, center = c)
                drawCircle(Color(0xFFE8F0FE), radius = r * 0.80f, center = c)
                drawLine(Color(0xFF1E3A8A), c, Offset(c.x - r * 0.14f, c.y - r * 0.38f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFF1A73E8), c, Offset(c.x + r * 0.45f, c.y + r * 0.15f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(Color(0xFFEA4335), radius = 2.2.dp.toPx(), center = c)
            }

            "calculator" -> Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(Color(0xFF1E3A8A))
                val pad = size.minDimension * 0.22f
                val s = size.minDimension
                drawLine(Color.White, Offset(pad, s * 0.34f), Offset(s * 0.42f, s * 0.34f), 2.2.dp.toPx(), StrokeCap.Round)
                drawLine(Color.White, Offset(s * 0.31f, pad), Offset(s * 0.31f, s * 0.45f), 2.2.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFF93C5FD), Offset(s * 0.58f, s * 0.34f), Offset(s - pad, s * 0.34f), 2.2.dp.toPx(), StrokeCap.Round)
                drawCircle(Color(0xFF2DD4BF), radius = s * 0.22f, center = Offset(s * 0.70f, s * 0.70f))
                drawLine(Color(0xFF0F172A), Offset(s * 0.60f, s * 0.65f), Offset(s * 0.80f, s * 0.65f), 2.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFF0F172A), Offset(s * 0.60f, s * 0.75f), Offset(s * 0.80f, s * 0.75f), 2.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFF93C5FD), Offset(pad, s * 0.62f), Offset(s * 0.42f, s * 0.78f), 2.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFF93C5FD), Offset(s * 0.42f, s * 0.62f), Offset(pad, s * 0.78f), 2.dp.toPx(), StrokeCap.Round)
            }

            "camera" -> Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(Color(0xFFF1F5F9))
                val c = center
                val bodyW = size.width * 0.68f
                val bodyH = size.height * 0.52f
                drawRoundRect(
                    color = Color(0xFF334155),
                    topLeft = Offset(c.x - bodyW / 2f, c.y - bodyH / 2f + 2.dp.toPx()),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                )
                drawRoundRect(
                    color = Color(0xFF334155),
                    topLeft = Offset(c.x - bodyW * 0.22f, c.y - bodyH / 2f - 2.5.dp.toPx()),
                    size = Size(bodyW * 0.44f, 6.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
                drawCircle(Color(0xFF94A3B8), radius = bodyH * 0.36f, center = Offset(c.x, c.y + 2.dp.toPx()))
                drawCircle(Color(0xFF0F172A), radius = bodyH * 0.28f, center = Offset(c.x, c.y + 2.dp.toPx()))
                drawCircle(Color(0xFF38BDF8), radius = bodyH * 0.11f, center = Offset(c.x - 2.dp.toPx(), c.y))
                drawCircle(Color(0xFFEF4444), radius = 2.dp.toPx(), center = Offset(c.x + bodyW * 0.32f, c.y - bodyH * 0.26f))
            }

            "photos" -> Canvas(modifier = Modifier.fillMaxSize()) {
                val c = center
                val r = size.minDimension * 0.21f
                drawCircle(Color(0xFFEA4335), r, Offset(c.x - r * 0.65f, c.y - r * 0.65f))
                drawCircle(Color(0xFFFBBC04), r, Offset(c.x + r * 0.65f, c.y - r * 0.65f))
                drawCircle(Color(0xFF34A853), r, Offset(c.x + r * 0.65f, c.y + r * 0.65f))
                drawCircle(Color(0xFF4285F4), r, Offset(c.x - r * 0.65f, c.y + r * 0.65f))
                drawCircle(Color.White, r * 0.38f, c)
            }

            "browser" -> Canvas(modifier = Modifier.fillMaxSize()) {
                val c = center
                val r = size.minDimension * 0.38f
                drawCircle(Color(0xFFE0F2FE), r * 1.15f, c)
                drawCircle(Color(0xFF1A73E8), r, c)
                drawCircle(Color.White, r * 0.56f, c)
                drawCircle(Color(0xFF1A73E8), r * 0.38f, c)
                rotate(35f, pivot = c) {
                    val needle = Path().apply {
                        moveTo(c.x, c.y - r * 0.85f)
                        lineTo(c.x + 3.5.dp.toPx(), c.y)
                        lineTo(c.x - 3.5.dp.toPx(), c.y)
                        close()
                    }
                    drawPath(needle, Color(0xFFEA4335))
                }
            }

            "recorder" -> Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(Color(0xFFFFFBEB))
                val c = center
                val barW = 3.2.dp.toPx()
                val heights = listOf(0.22f, 0.44f, 0.64f, 0.38f, 0.52f, 0.26f)
                val gap = 4.8.dp.toPx()
                val totalW = (heights.size - 1) * gap
                heights.forEachIndexed { idx, h ->
                    val x = c.x - totalW / 2f + idx * gap
                    val bh = size.height * h
                    drawLine(
                        color = if (idx == 2) Color(0xFFDC2626) else Color(0xFFEA580C),
                        start = Offset(x, c.y - bh / 2f),
                        end = Offset(x, c.y + bh / 2f),
                        strokeWidth = barW,
                        cap = StrokeCap.Round,
                    )
                }
            }

            "netmonster" -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF047857)))),
                contentAlignment = Alignment.Center,
            ) {
                MaterialSymbol("cell_tower", filled = true, size = 27.dp, tint = Color.White)
            }

            "speedtest" -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFF5B21B6)))),
                contentAlignment = Alignment.Center,
            ) {
                MaterialSymbol("speed", filled = true, size = 27.dp, tint = Color.White)
            }

            "root" -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF0F766E), Color(0xFF115E59)))),
                contentAlignment = Alignment.Center,
            ) {
                MaterialSymbol("admin_panel_settings", filled = true, size = 27.dp, tint = Color(0xFFA7F3D0))
            }

            "terminal" -> Box(
                modifier = Modifier.fillMaxSize().background(Color(0xFF18181B)),
                contentAlignment = Alignment.Center,
            ) {
                MaterialSymbol("terminal", filled = true, size = 27.dp, tint = Color(0xFF6EE7B7))
            }

            else -> {
                val fg = if (app.tintColorHex != null) Color(app.tintColorHex) else cs.primary
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    MaterialSymbol(app.iconName, filled = true, size = 28.dp, tint = fg)
                }
            }
        }
    }
}
