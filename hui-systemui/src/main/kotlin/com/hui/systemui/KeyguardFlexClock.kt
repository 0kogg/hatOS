package com.hui.systemui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.hui.tokens.keyguard.KeyguardClockLayout
import com.hui.tokens.type.HuiTypefaces
import org.jetbrains.skia.Data
import org.jetbrains.skia.Font
import org.jetbrains.skia.FontVariation
import org.jetbrains.skia.FontMgr
import com.hui.tokens.keyguard.KeyguardClockTokens

/**
 * Large Flex clock: four single-digit views laid out as `FlexClockViewGroup` does (hour row over minute row,
 * each digit centred in a cell sized by the largest digit's ink bounds, `clock_vertical_digit_buffer` between rows).
 * Layout math: [KeyguardClockLayout]; sizes: [KeyguardClockTokens].
 */
@Composable
internal fun FlexLargeClock(hour: String, minute: String, family: FontFamily, color: Color) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val digits = remember(hour, minute) { (hour.padStart(2, '0') + minute.padStart(2, '0')).toList() }
    val style = remember(family, density) {
        TextStyle(fontFamily = family, color = color, fontSize = with(density) { KeyguardClockTokens.fontSizeDp(large = true).dp.toSp() })
    }
    val yBufferPx = with(density) { KeyguardClockTokens.CLOCK_VERTICAL_DIGIT_BUFFER_DP.dp.toPx() }
    val axes = LocalClockAxes.current
    val fontSizePx = with(density) { KeyguardClockTokens.fontSizeDp(large = true).dp.toPx() }
    val layout = remember(digits, style, axes, fontSizePx) {
        // Android's DigitalClockTextView measures the digit's glyph ink bounds (Paint text bounds), not the line box.
        val inkFont = glyphInkFont(axes, fontSizePx)
        val ink = digits.map { ch ->
            val r = inkFont.measureText(ch.toString())          // relative to the baseline origin
            val baseline = measurer.measure(AnnotatedString(ch.toString()), style).firstBaseline
            androidx.compose.ui.geometry.Rect(r.left, baseline + r.top, r.right, baseline + r.bottom)
        }
        val sizes = ink.map { KeyguardClockLayout.Size(it.width, it.height) }
        Triple(KeyguardClockLayout.groupSize(sizes, yBufferPx), KeyguardClockLayout.childFrames(sizes, yBufferPx), ink)
    }
    val (group, frames, ink) = layout
    Box(Modifier.size(with(density) { group.w.toDp() }, with(density) { group.h.toDp() })) {
        digits.forEachIndexed { i, ch ->
            val dx = (frames[i].left - ink[i].left).toInt()
            val dy = (frames[i].top - ink[i].top).toInt()
            Text(ch.toString(), style = style, softWrap = false,
                modifier = Modifier.layout { m, c -> val p = m.measure(c.copy(maxWidth = Int.MAX_VALUE, maxHeight = Int.MAX_VALUE)); layout(0, 0) { p.place(IntOffset(dx, dy)) } })
        }
    }
}

/** Axes the clock is drawn with, so ink measurement uses the same variation settings as the text. */
internal val LocalClockAxes = androidx.compose.runtime.staticCompositionLocalOf { KeyguardClockTokens.lockscreenAxes }

private fun glyphInkFont(axes: KeyguardClockTokens.Axes, sizePx: Float): Font {
    val base = FontMgr.default.makeFromData(Data.makeFromBytes(HuiTypefaces.googleSansFlexFontBytes))!!
    val tf = base.makeClone(arrayOf(
        FontVariation("wght", axes.weight), FontVariation("wdth", axes.width), FontVariation("ROND", axes.round), FontVariation("opsz", 72f)))
    return Font(tf, sizePx)
}
