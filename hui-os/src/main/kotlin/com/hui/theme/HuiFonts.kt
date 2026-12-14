package com.hui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import kotlin.io.path.exists
import kotlin.io.path.fileSize

data class FontAsset(val fileName: String, val minBytes: Long, val url: String)

object ColdStartFontManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    var fontStatus by mutableStateOf("Initializing HUI fonts...")
        private set
    var fontsReady by mutableStateOf(false)
        private set
    var revision by mutableStateOf(0)
        private set

    private var codepointMap: Map<String, String> = emptyMap()

    var brandFamily: FontFamily by mutableStateOf(FontFamily.SansSerif)
        private set
    var plainFamily: FontFamily by mutableStateOf(FontFamily.SansSerif)
        private set
    var monoFamily: FontFamily by mutableStateOf(FontFamily.Monospace)
        private set
    var symbolOutlinedFamily: FontFamily? by mutableStateOf(null)
        private set
    var symbolFilledFamily: FontFamily? by mutableStateOf(null)
        private set

    private val assets = listOf(
        FontAsset(
            "GoogleSansFlex.ttf",
            500_000L,
            "https://raw.githubusercontent.com/google/fonts/main/ofl/googlesansflex/GoogleSansFlex%5BROND%2Copsz%2Cslnt%2Cwdth%2Cwght%5D.ttf",
        ),
        FontAsset(
            "RobotoFlex.ttf",
            500_000L,
            "https://raw.githubusercontent.com/google/fonts/main/ofl/robotoflex/RobotoFlex%5BGRAD%2Copsz%2Cslnt%2Cwdth%2Cwght%5D.ttf",
        ),
        FontAsset(
            "JetBrainsMono.ttf",
            150_000L,
            "https://raw.githubusercontent.com/google/fonts/main/ofl/jetbrainsmono/JetBrainsMono%5Bwght%5D.ttf",
        ),
        FontAsset(
            "MaterialSymbolsRounded.ttf",
            1_000_000L,
            "https://raw.githubusercontent.com/google/material-design-icons/master/variablefont/MaterialSymbolsRounded%5BFILL%2CGRAD%2Copsz%2Cwght%5D.ttf",
        ),
        FontAsset(
            "MaterialSymbolsRounded.codepoints",
            10_000L,
            "https://raw.githubusercontent.com/google/material-design-icons/master/variablefont/MaterialSymbolsRounded%5BFILL%2CGRAD%2Copsz%2Cwght%5D.codepoints",
        ),
    )

    fun resolveCacheDir(): Path {
        val candidates = listOf(
            Path.of("cache", "fonts"),
            Path.of("..", "cache", "fonts"),
            Path.of(System.getProperty("user.home"), ".hui", "fonts"),
        )
        return candidates.firstOrNull { Files.exists(it.resolve("MaterialSymbolsRounded.ttf")) }
            ?: Path.of("cache", "fonts")
    }

    fun initialize(cacheDir: Path = resolveCacheDir()) {
        val allCached = assets.all {
            val f = cacheDir.resolve(it.fileName)
            f.exists() && f.fileSize() >= it.minBytes
        }
        if (allCached) {
            loadFromDisk(cacheDir)
            fontStatus = "Warm cache (${cacheDir.toAbsolutePath().normalize()})"
            return
        }

        fontStatus = "Cold start: fetching HelloUI fonts..."
        scope.launch {
            runCatching {
                Files.createDirectories(cacheDir)
                val client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .connectTimeout(Duration.ofSeconds(15))
                    .build()
                for (asset in assets) {
                    val target = cacheDir.resolve(asset.fileName)
                    if (target.exists() && target.fileSize() >= asset.minBytes) continue
                    val req = HttpRequest.newBuilder(URI.create(asset.url))
                        .timeout(Duration.ofSeconds(45))
                        .GET()
                        .build()
                    val resp = client.send(req, HttpResponse.BodyHandlers.ofByteArray())
                    if (resp.statusCode() in 200..299) {
                        Files.write(target, resp.body())
                    }
                }
                Files.writeString(cacheDir.resolve(".ready"), "ok\n")
            }.onSuccess {
                loadFromDisk(cacheDir)
                fontStatus = "Fetched & cached"
            }.onFailure { err ->
                loadFromDisk(cacheDir)
                fontStatus = "Offline fallback (${err.message})"
            }
        }
    }

    private fun loadFromDisk(cacheDir: Path) {
        val cpFile = cacheDir.resolve("MaterialSymbolsRounded.codepoints").toFile()
        if (cpFile.exists()) {
            val map = HashMap<String, String>(4500)
            cpFile.forEachLine { line ->
                val parts = line.trim().split(' ')
                if (parts.size == 2) {
                    val code = parts[1].toIntOrNull(16)
                    if (code != null) {
                        map[parts[0]] = String(Character.toChars(code))
                    }
                }
            }
            codepointMap = map
        }

        val gsFile = cacheDir.resolve("GoogleSansFlex.ttf").toFile()
        if (gsFile.exists()) {
            brandFamily = FontFamily(
                Font(gsFile, FontWeight.Normal, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(400), FontVariation.Setting("ROND", 100f))),
                Font(gsFile, FontWeight.Medium, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(500), FontVariation.Setting("ROND", 100f))),
                Font(gsFile, FontWeight.SemiBold, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(600), FontVariation.Setting("ROND", 100f))),
                Font(gsFile, FontWeight.Bold, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(700), FontVariation.Setting("ROND", 100f))),
            )
        }

        val rfFile = cacheDir.resolve("RobotoFlex.ttf").toFile()
        if (rfFile.exists()) {
            plainFamily = FontFamily(
                Font(rfFile, FontWeight.Normal, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(400))),
                Font(rfFile, FontWeight.Medium, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(500))),
                Font(rfFile, FontWeight.SemiBold, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(600))),
                Font(rfFile, FontWeight.Bold, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(700))),
            )
        }

        val jmFile = cacheDir.resolve("JetBrainsMono.ttf").toFile()
        if (jmFile.exists()) {
            monoFamily = FontFamily(
                Font(jmFile, FontWeight.Normal, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(400))),
                Font(jmFile, FontWeight.Medium, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(500))),
                Font(jmFile, FontWeight.SemiBold, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(600))),
                Font(jmFile, FontWeight.Bold, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(700))),
            )
        }

        val symFile = cacheDir.resolve("MaterialSymbolsRounded.ttf").toFile()
        if (symFile.exists()) {
            symbolOutlinedFamily = FontFamily(
                Font(
                    symFile,
                    FontWeight.Normal,
                    FontStyle.Normal,
                    FontVariation.Settings(
                        FontVariation.Setting("FILL", 0f),
                        FontVariation.Setting("wght", 400f),
                        FontVariation.Setting("GRAD", 0f),
                        FontVariation.Setting("opsz", 24f),
                    ),
                ),
            )
            symbolFilledFamily = FontFamily(
                Font(
                    symFile,
                    FontWeight.Medium,
                    FontStyle.Normal,
                    FontVariation.Settings(
                        FontVariation.Setting("FILL", 1f),
                        FontVariation.Setting("wght", 500f),
                        FontVariation.Setting("GRAD", 0f),
                        FontVariation.Setting("opsz", 24f),
                    ),
                ),
            )
        }

        fontsReady = true
        revision++
    }

    fun glyphFor(name: String): String = codepointMap[name] ?: codepointMap["help"] ?: "?"

    fun createTypography(): Typography {
        val brand = brandFamily
        val plain = plainFamily
        return Typography(
            displayLarge = TextStyle(fontFamily = brand, fontWeight = FontWeight.Medium, fontSize = 57.sp, lineHeight = 64.sp, letterSpacing = (-0.25).sp),
            displayMedium = TextStyle(fontFamily = brand, fontWeight = FontWeight.Medium, fontSize = 45.sp, lineHeight = 52.sp),
            displaySmall = TextStyle(fontFamily = brand, fontWeight = FontWeight.Normal, fontSize = 36.sp, lineHeight = 44.sp),
            headlineLarge = TextStyle(fontFamily = brand, fontWeight = FontWeight.Normal, fontSize = 32.sp, lineHeight = 40.sp),
            headlineMedium = TextStyle(fontFamily = brand, fontWeight = FontWeight.Medium, fontSize = 28.sp, lineHeight = 36.sp),
            headlineSmall = TextStyle(fontFamily = brand, fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 32.sp),
            titleLarge = TextStyle(fontFamily = brand, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp),
            titleMedium = TextStyle(fontFamily = plain, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.15.sp),
            titleSmall = TextStyle(fontFamily = plain, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
            bodyLarge = TextStyle(fontFamily = plain, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.25.sp),
            bodyMedium = TextStyle(fontFamily = plain, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
            bodySmall = TextStyle(fontFamily = plain, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
            labelLarge = TextStyle(fontFamily = plain, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
            labelMedium = TextStyle(fontFamily = plain, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp),
            labelSmall = TextStyle(fontFamily = plain, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp),
        )
    }
}

@Composable
fun MaterialSymbol(
    name: String,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    size: Dp = 22.dp,
    tint: Color = LocalContentColor.current,
) {
    val family = if (filled) ColdStartFontManager.symbolFilledFamily else ColdStartFontManager.symbolOutlinedFamily
    if (family == null) {
        Text(
            text = name.take(1).uppercase(),
            modifier = modifier,
            color = tint,
            fontSize = (size.value * 0.72f).sp,
            style = MaterialTheme.typography.labelLarge,
        )
        return
    }
    Text(
        text = ColdStartFontManager.glyphFor(name),
        modifier = modifier,
        color = tint,
        fontFamily = family,
        fontSize = size.value.sp,
        lineHeight = size.value.sp,
    )
}
