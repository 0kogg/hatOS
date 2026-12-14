package com.hui.os.verify

import com.hui.os.ui.TokenSpecimenScreen
import com.hui.tokens.color.HuiDynamicColorEngine
import com.hui.tokens.color.HuiThemeStyle
import com.hui.tokens.dimen.UiConfiguration
import com.hui.tokens.feedback.SystemSoundAsset
import com.hui.tokens.motion.AospInterpolators
import java.io.File
import javax.imageio.ImageIO

fun main(args: Array<String>) {
    val outDir = File(args.firstOrNull() ?: "build/verify-screens")
    outDir.mkdirs()

    // 1. Numerical & curve checks for Section A tokens
    val sampleWallpaper = IntArray(64) { i -> if (i % 3 == 0) 0xFF00796B.toInt() else 0xFF004D40.toInt() }
    val extractedSeed = HuiDynamicColorEngine.extractSeedFromPixels(sampleWallpaper)
    val lightTheme = HuiDynamicColorEngine.resolve(isDark = false, style = HuiThemeStyle.TONAL_SPOT)
    val darkTheme = HuiDynamicColorEngine.resolve(isDark = true, style = HuiThemeStyle.TONAL_SPOT)
    println("ExtractedSeed=0x${extractedSeed.toUInt().toString(16)} DynamicSeed=0x${lightTheme.seedArgb.toUInt().toString(16)} LightPrimary=0x${lightTheme.colorScheme.primary.value.toString(16)} DarkPrimary=0x${darkTheme.colorScheme.primary.value.toString(16)}")

    val sampleTimes = listOf(0, 50, 100, 150, 200, 300)
    val emphasizedSamples = sampleTimes.joinToString { ms ->
        val t = (ms / 500f).coerceIn(0f, 1f)
        "${ms}ms=%.4f".format(AospInterpolators.Emphasized.transform(t))
    }
    println("EmphasizedInterpolator(500ms): $emphasizedSamples")

    val soundsFound = SystemSoundAsset.entries.count { it.resolveExtractedFile().exists() }
    println("SystemSoundAssets: $soundsFound/${SystemSoundAsset.entries.size} present in extracted/sounds/")

    // 2. Render reference Pixel 10 verification captures (1080x2424, 2.625f)
    fun captureProfile(name: String, config: UiConfiguration) {
        HuiHeadlessHost(
            pixelWidth = config.widthPx,
            pixelHeight = config.heightPx,
            densityScale = config.effectiveDensity,
            fontScale = config.fontScale,
        ) {
            TokenSpecimenScreen(config = config)
        }.use { host ->
            val nano = System.nanoTime()
            val img = host.renderFrame(nano)
            val dest = File(outDir, "$name.png")
            ImageIO.write(img, "PNG", dest)
            println("Captured ${dest.absolutePath} (${img.width}x${img.height})")
        }
    }

    captureProfile("A01_tokens_pixel10_light", UiConfiguration.Pixel10Primary)
    captureProfile("A02_tokens_pixel10_dark", UiConfiguration.Pixel10Primary.copy(isNightMode = true))
    captureProfile("A03_tokens_pixel10_font13", UiConfiguration.Pixel10Primary.copy(fontScale = 1.3f))
}
