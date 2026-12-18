@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.hui.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.hui.launcher.*
import com.hui.launcher.profile.LauncherProfile
import com.hui.launcher.tokens.*
import com.hui.tokens.effects.aospSurfaceBlur
import com.hui.tokens.motion.AospInterpolators
import com.hui.tokens.motion.HuiMotionTokens
import com.hui.tokens.motion.LocalAnimScale
import com.hui.tokens.type.HuiSymbol
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Parallax wallpaper driven by continuous pager progress, AOSP depth zoom, and real-time surface blur.
 */
@Composable
internal fun ParallaxWallpaper(
    style: Int,
    pageProgress: Float,
    pageCount: Int,
    depth: Float,
    isRtl: Boolean,
    modifier: Modifier = Modifier,
) {
    val animScale = LocalAnimScale.current
    val animatedDepth by animateFloatAsState(
        targetValue = depth.coerceIn(0f, 1f),
        animationSpec = HuiMotionTokens.aospTween(LauncherDepthTokens.WALLPAPER_OFFSET_ANIMATION_MS, animScale = animScale),
        label = "wallpaperDepth",
    )
    val scale = LauncherDepthTokens.wallpaperScaleForDepth(animatedDepth)
    val parallax = LauncherDepthTokens.parallaxFraction(pageProgress, pageCount, isRtl)

    Box(modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .aospSurfaceBlur(
                    progressProvider = { animatedDepth },
                    maxRadiusDp = LauncherDepthTokens.maxDepthBlurRadius,
                ),
        ) {
            val blue = style == 0
            val dark = style == 2
            drawRect(
                Brush.verticalGradient(
                    when {
                        dark -> WallpaperTokens.darkGradient
                        blue -> listOf(Color(0xFF142F4B), Color(0xFF6B8DAB), Color(0xFFC0CDD3))
                        else -> listOf(Color(0xFF263E35), Color(0xFF799888), Color(0xFFD2D7B7))
                    },
                ),
            )
            val shift = (parallax - 0.5f) * size.width * 0.22f
            drawCircle(
                color = when {
                    dark -> WallpaperTokens.darkGlowTop
                    blue -> Color(0xFF9AAFC7)
                    else -> Color(0xFFBAC6A3)
                },
                radius = size.width * 0.92f,
                center = Offset(size.width * 1.02f - shift, size.height * 0.4f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = when {
                        dark -> listOf(WallpaperTokens.darkGlowBottom, WallpaperTokens.darkGlowDeep)
                        blue -> listOf(Color(0xFFC3D3E0), Color(0xFF728FAE))
                        else -> listOf(Color(0xFFD8DFBE), Color(0xFF7B9881))
                    },
                    center = Offset(size.width * 0.5f, size.height * 0.7f),
                    radius = size.height * 0.6f,
                ),
                radius = size.width * 1.22f,
                center = Offset(size.width * 0.02f - shift, size.height * 0.88f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    if (dark) listOf(WallpaperTokens.darkGlowDeep, Color(0xFF05070D))
                    else listOf(Color(0xFF384F68), Color(0xFF162B40)),
                ),
                radius = size.width * 0.84f,
                center = Offset(size.width * 1.1f - shift, size.height * 1.02f),
            )
        }
        if (animatedDepth > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f * animatedDepth)),
            )
        }
    }
}

/**
 * AOSP PageIndicatorDots: 6dp dots, 4dp gap, 128/255 inactive alpha, and continuous pill stretch
 * during swipe across pages.
 */
@Composable
internal fun WorkspacePageIndicatorDots(
    pageCount: Int,
    pagePosition: Float,
    isRtl: Boolean,
    modifier: Modifier = Modifier,
    onSelectPage: (Int) -> Unit,
) {
    if (pageCount <= 0) return
    val density = LocalDensity.current
    val dotPx = with(density) { PageIndicatorTokens.dotSize.toPx() }
    val gapPx = with(density) { PageIndicatorTokens.gapWidth.toPx() }
    val slotSize = PageIndicatorTokens.slotSize
    val totalWidth = PageIndicatorTokens.dotSize * pageCount + PageIndicatorTokens.gapWidth * (pageCount - 1).coerceAtLeast(0)

    Box(
        modifier = modifier.height(PageIndicatorTokens.barHeight),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(totalWidth).height(PageIndicatorTokens.barHeight)) {
            Canvas(Modifier.fillMaxSize()) {
                val clampedPos = pagePosition.coerceIn(0f, (pageCount - 1).toFloat())
                val pitch = dotPx + gapPx
                val dotRadius = dotPx / 2f
                val cy = (size.height - dotPx) / 2f

                for (i in 0 until pageCount) {
                    val leftX = if (isRtl) size.width - (i * pitch + dotPx) else i * pitch
                    drawCircle(
                        color = Color.White.copy(alpha = PageIndicatorTokens.INACTIVE_DOT_ALPHA),
                        radius = dotRadius,
                        center = Offset(leftX + dotRadius, size.height / 2f),
                    )
                }

                // Active sliding pill matching PageIndicatorDots.onDraw two-phase stretch
                val base = floor(clampedPos).toInt().coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                val next = (base + 1).coerceAtMost(pageCount - 1)
                val frac = (clampedPos - base).coerceIn(0f, 1f)
                val rawLeft = if (frac <= 0.5f) {
                    base * pitch
                } else {
                    base * pitch + ((frac - 0.5f) / 0.5f) * (next - base) * pitch
                }
                val rawRight = if (frac <= 0.5f) {
                    base * pitch + dotPx + (frac / 0.5f) * (next - base) * pitch
                } else {
                    next * pitch + dotPx
                }
                val startX = if (isRtl) size.width - rawRight else rawLeft
                val endX = if (isRtl) size.width - rawLeft else rawRight
                drawRoundRect(
                    color = Color.White.copy(alpha = PageIndicatorTokens.ACTIVE_DOT_ALPHA),
                    topLeft = Offset(startX, cy),
                    size = Size((endX - startX).coerceAtLeast(dotPx), dotPx),
                    cornerRadius = CornerRadius(dotRadius, dotRadius),
                )
            }
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                for (p in 0 until pageCount) {
                    Box(
                        Modifier
                            .width(if (p == 0 || p == pageCount - 1) slotSize - 1.dp else slotSize)
                            .fillMaxHeight()
                            .semantics { contentDescription = "Home screen page ${p + 1} of $pageCount" }
                            .clickable { onSelectPage(p) },
                    )
                }
            }
        }
    }
}

/**
 * Pixel At a Glance / Smartspace header aligned to page 0's row 0 inset band.
 */
@Composable
internal fun SmartspaceHeader(
    dateLabel: String,
    isLandscape: Boolean,
    modifier: Modifier = Modifier,
    onOpenCalendar: () -> Unit,
) {
    val textShadow = remember { Shadow(Color(0x77000000), Offset(0f, 1.5f), 4f) }
    // Date only: this host has no weather/smartspace data source, and the
    // reference home frame shows the date element without weather. The
    // previously fabricated sun+28° row was invented preview content.
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenCalendar)
            .padding(vertical = if (isLandscape) 2.dp else 4.dp)
            .semantics { contentDescription = "At a Glance: $dateLabel" },
    ) {
        Text(
            text = dateLabel,
            color = AppIconTokens.workspaceTextLight,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = SmartspaceTokens.TITLE_TEXT_SP.sp,
                letterSpacing = (SmartspaceTokens.TITLE_TEXT_SP * SmartspaceTokens.LETTER_SPACING_FRACTION).sp,
                fontWeight = FontWeight.Normal,
                shadow = textShadow,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Pixel Quick Search Box (QSB) in Hotseat built against QsbTokens metrics.
 */
@Composable
internal fun QsbSearchPill(
    onOpenSearch: () -> Unit,
    onOpenCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .shadow(2.dp, CircleShape)
            .clip(CircleShape)
            .clickable(onClick = onOpenSearch)
            .semantics { contentDescription = "Search apps and web" },
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = CircleShape,
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(start = QsbTokens.searchIconPaddingStart, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(QsbTokens.searchIconTapSize.coerceAtMost(40.dp))
                    .padding(end = QsbTokens.searchIconPaddingEnd),
                contentAlignment = Alignment.Center,
            ) {
                HuiSymbol("search", size = 24.dp, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier
                    .size(36.dp)
                    .semantics { contentDescription = "Voice search" },
            ) {
                HuiSymbol("mic", size = 21.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(4.dp))
            IconButton(
                onClick = onOpenCamera,
                modifier = Modifier
                    .size(36.dp)
                    .semantics { contentDescription = "Visual search" },
            ) {
                HuiSymbol("center_focus_strong", size = 21.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Adaptive icon badge with AOSP ShadowGenerator shadows and DotRenderer notification badge.
 */
@Composable
internal fun AppCell(
    app: LauncherApp,
    state: LauncherState,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    iconSize: Dp = 52.dp,
    labelSize: TextUnit = 12.sp,
    labelPadding: Dp = 0.dp,
    labelColor: Color = AppIconTokens.workspaceTextLight,
    interactive: Boolean = true,
    anchorKey: String? = null,
    onAnchorPositioned: ((String, Rect) -> Unit)? = null,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val hasDot = app.id == "messages" && state.notificationDots
    val labelShadow = remember(labelColor) {
        if (labelColor == Color.White) Shadow(Color(0x88000000), Offset(0f, 1.dp.value), 3f) else null
    }
    var cellRect by remember { mutableStateOf<Rect?>(null) }

    Column(
        modifier
            .onGloballyPositioned { coords ->
                val bounds = coords.boundsInRoot()
                cellRect = bounds
                if (onAnchorPositioned != null) {
                    onAnchorPositioned(anchorKey ?: app.id, bounds)
                }
            }
            .then(
                if (interactive) {
                    Modifier.combinedClickable(
                        onClick = { state.launch(app.id) },
                        onLongClick = {
                            if (onAnchorPositioned != null) {
                                cellRect?.let { r -> onAnchorPositioned(app.id, r) }
                            }
                            state.shortcutsFor = app.id
                        },
                    )
                } else {
                    Modifier
                },
            )
            .semantics { contentDescription = "Open ${app.label}" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) {
            val plateFraction = AppIconTokens.ICON_VISIBLE_AREA_FACTOR
            val dotColor = if (isDark) AppIconTokens.dotColorDark else AppIconTokens.dotColorLight
            val outlineColor = if (isDark) AppIconTokens.dotOutlineDark else AppIconTokens.dotOutlineLight

            // ShadowGenerator ambient + key shadows beneath icon circle
            Canvas(Modifier.fillMaxSize()) {
                val badgeRadius = (size.minDimension * plateFraction) / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val blurPad = size.minDimension * AppIconTokens.SHADOW_BLUR_FACTOR
                val keyDy = size.minDimension * AppIconTokens.KEY_SHADOW_DISTANCE_FACTOR

                drawCircle(
                    brush = Brush.radialGradient(
                        0.72f to Color.Black.copy(alpha = AppIconTokens.AMBIENT_SHADOW_ALPHA),
                        1.0f to Color.Transparent,
                        center = center,
                        radius = badgeRadius + blurPad,
                    ),
                    radius = badgeRadius + blurPad,
                    center = center,
                )
                drawCircle(
                    color = Color.Black.copy(alpha = AppIconTokens.KEY_SHADOW_ALPHA),
                    radius = badgeRadius,
                    center = center + Offset(0f, keyDy),
                )
            }

            val plateColor = AppIconTokens.plateColors[app.id]
            Surface(
                modifier = Modifier.size(iconSize * plateFraction),
                shape = CircleShape,
                color = if (state.themedIcons) MaterialTheme.colorScheme.primaryContainer else plateColor ?: AppIconTokens.lightPlate,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (!state.themedIcons && app.id in AppIconTokens.artIds) {
                        AppForegroundArt(app.id, Modifier.size(iconSize * AppIconTokens.ART_FRACTION))
                    } else {
                        HuiSymbol(
                            name = app.symbol,
                            size = iconSize * AppIconTokens.GLYPH_FRACTION,
                            filled = true,
                            tint = if (state.themedIcons) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else if (plateColor != null) {
                                Color.White
                            } else {
                                Color(app.color)
                            },
                        )
                    }
                }
            }

            if (hasDot) {
                Canvas(Modifier.fillMaxSize()) {
                    val dotDiam = (AppIconTokens.DOT_SIZE_PERCENTAGE * size.minDimension).coerceAtLeast(1f)
                    val dotRadius = dotDiam / 2f
                    val outlineStroke = (dotRadius * AppIconTokens.DOT_OUTLINE_WIDTH_PERCENTAGE).coerceAtLeast(0.5f)
                    // 45-degree boundary point on the inner circular adaptive icon (matching DotRenderer.getPathPoint)
                    val cornerOffset = 0.5f + 0.5f * 0.7071f * plateFraction
                    val rawX = if (rtl) size.width * (1f - cornerOffset) else size.width * cornerOffset
                    val rawY = size.height * (1f - cornerOffset)
                    val cx = rawX.coerceIn(dotRadius, size.width - dotRadius)
                    val cy = rawY.coerceIn(dotRadius, size.height - dotRadius)

                    drawCircle(color = dotColor, radius = dotRadius, center = Offset(cx, cy))
                    drawCircle(
                        color = outlineColor,
                        radius = dotRadius,
                        center = Offset(cx, cy),
                        style = Stroke(width = outlineStroke),
                    )
                }
            }
        }
        if (showLabel) {
            if (labelPadding > 0.dp) Spacer(Modifier.height(labelPadding))
            Text(
                text = app.label,
                color = labelColor,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = labelSize,
                    lineHeight = labelSize * 1.15f,
                    fontWeight = FontWeight.Normal,
                    shadow = labelShadow,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/**
 * BUG-077 step 2: original multicolor foreground artwork for the white-plate apps
 * (batch 52). Geometry is authored here from primitives — not traced from the
 * proprietary reference icons; hues are the tokenized sampled families.
 */
@Composable
internal fun AppForegroundArt(id: String, modifier: Modifier = Modifier) {
    val red = AppIconTokens.artRed
    val yellow = AppIconTokens.artYellow
    val green = AppIconTokens.artGreen
    val blue = AppIconTokens.artBlue
    Canvas(modifier) {
        val u = size.minDimension
        fun p(x: Float, y: Float) = Offset(size.width * x, size.height * y)
        when (id) {
            "photos" -> {
                val c = Offset(size.width / 2f, size.height / 2f)
                val petals = listOf(red, yellow, green, blue)
                petals.forEachIndexed { index, color ->
                    withTransform({ rotate(index * 90f, c) }) {
                        val path = Path().apply {
                            moveTo(c.x, c.y)
                            quadraticBezierTo(c.x + u * 0.44f, c.y - u * 0.12f, c.x + u * 0.30f, c.y + u * 0.36f)
                            quadraticBezierTo(c.x + u * 0.08f, c.y + u * 0.24f, c.x, c.y)
                            close()
                        }
                        drawPath(path, color)
                    }
                }
            }
            "maps" -> {
                val tip = Path().apply {
                    moveTo(u * 0.30f, size.height * 0.52f)
                    lineTo(u * 0.70f, size.height * 0.52f)
                    lineTo(size.width * 0.5f, size.height * 0.92f)
                    close()
                }
                drawPath(tip, blue)
                val topLeft = Offset(size.width * 0.5f - u * 0.30f, size.height * 0.38f - u * 0.30f)
                val box = Size(u * 0.60f, u * 0.60f)
                drawArc(red, -90f, 95f, true, topLeft, box)
                drawArc(yellow, 5f, 85f, true, topLeft, box)
                drawArc(green, 90f, 95f, true, topLeft, box)
                drawArc(blue, 185f, 85f, true, topLeft, box)
                drawCircle(Color.White, u * 0.13f, p(0.5f, 0.38f))
            }
            "browser" -> {
                val topLeft = Offset(size.width * 0.5f - u * 0.36f, size.height * 0.5f - u * 0.36f)
                val box = Size(u * 0.72f, u * 0.72f)
                val stroke = Stroke(width = u * 0.15f, cap = StrokeCap.Round)
                drawArc(red, -95f, 120f, false, topLeft, box, style = stroke)
                drawArc(yellow, 25f, 115f, false, topLeft, box, style = stroke)
                drawArc(green, 145f, 120f, false, topLeft, box, style = stroke)
                drawCircle(blue, u * 0.17f, p(0.5f, 0.5f))
                drawCircle(Color.White, u * 0.17f, p(0.5f, 0.5f), style = Stroke(width = u * 0.035f))
            }
            "mail" -> {
                val w = u * 0.07f
                fun seg(a: Offset, b: Offset, color: Color) =
                    drawLine(color, a, b, strokeWidth = w, cap = StrokeCap.Round)
                seg(p(0.14f, 0.30f), p(0.14f, 0.70f), blue)
                seg(p(0.14f, 0.30f), p(0.50f, 0.56f), red)
                seg(p(0.86f, 0.30f), p(0.50f, 0.56f), yellow)
                seg(p(0.86f, 0.30f), p(0.86f, 0.70f), green)
                seg(p(0.14f, 0.70f), p(0.86f, 0.70f), red)
            }
            "phone" -> {
                // Original handset from primitives: earpiece/mouthpiece blocks
                // joined by a thick arc band, rotated into the diagonal pose.
                val glyph = AppIconTokens.artGlyphBlue
                withTransform({ rotate(-45f, p(0.5f, 0.5f)) }) {
                    drawRoundRect(glyph, Offset(size.width * 0.35f, size.height * 0.06f), Size(u * 0.30f, u * 0.36f), CornerRadius(u * 0.10f))
                    drawRoundRect(glyph, Offset(size.width * 0.35f, size.height * 0.58f), Size(u * 0.30f, u * 0.36f), CornerRadius(u * 0.10f))
                    drawArc(
                        glyph, 90f, 180f, false,
                        Offset(size.width * 0.10f, size.height * 0.18f), Size(u * 0.80f, u * 0.64f),
                        style = Stroke(width = u * 0.13f, cap = StrokeCap.Round),
                    )
                }
            }
            "messages" -> {
                val glyph = AppIconTokens.artGlyphBlue
                drawRoundRect(glyph, Offset(u * 0.16f, size.height * 0.20f), Size(u * 0.68f, u * 0.48f), CornerRadius(u * 0.18f))
                val tail = Path().apply {
                    moveTo(u * 0.28f, size.height * 0.66f)
                    lineTo(u * 0.28f, size.height * 0.88f)
                    lineTo(u * 0.48f, size.height * 0.66f)
                    close()
                }
                drawPath(tail, glyph)
                drawRoundRect(Color.White, Offset(u * 0.30f, size.height * 0.36f), Size(u * 0.40f, u * 0.055f), CornerRadius(u * 0.028f))
                drawRoundRect(Color.White, Offset(u * 0.30f, size.height * 0.50f), Size(u * 0.40f, u * 0.055f), CornerRadius(u * 0.028f))
            }
            "contacts" -> {
                val glyph = AppIconTokens.artGlyphBlue
                drawCircle(glyph, u * 0.17f, p(0.5f, 0.36f))
                drawOval(glyph, Offset(size.width * 0.20f, size.height * 0.58f), Size(u * 0.60f, u * 0.34f))
            }
            "calendar" -> {
                val body = Rect(p(0.16f, 0.24f), p(0.84f, 0.86f))
                drawRoundRect(blue, body.topLeft, body.size, CornerRadius(u * 0.08f), style = Stroke(width = u * 0.06f))
                drawRoundRect(blue, body.topLeft, Size(body.width, body.height * 0.30f), CornerRadius(u * 0.08f))
                drawLine(red, p(0.32f, 0.14f), p(0.32f, 0.30f), strokeWidth = u * 0.07f, cap = StrokeCap.Round)
                drawLine(green, p(0.68f, 0.14f), p(0.68f, 0.30f), strokeWidth = u * 0.07f, cap = StrokeCap.Round)
                val dots = listOf(red, green, blue, yellow, red, green)
                dots.forEachIndexed { index, color ->
                    val col = index % 3
                    val row = index / 3
                    drawCircle(color, u * 0.045f, p(0.30f + col * 0.20f, 0.56f + row * 0.17f))
                }
            }
        }
    }
}

/**
 * Folder miniature preview on the workspace cell using AOSP ClippedFolderIconLayoutRule positions.
 */
@Composable
internal fun FolderIconPreview(
    state: LauncherState,
    profile: LauncherProfile,
    isRtl: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val previewApps = state.folderApps.take(FolderTokens.MAX_NUM_ITEMS_IN_PREVIEW).map { LauncherApps.get(it) }
    val folderDiameterPx = profile.folderMetrics.folderIconSizePx.toFloat()
    val folderDiameterDp = with(density) { folderDiameterPx.toDp() }
    val cellIconSizeDp = with(density) { profile.iconSize.toDp() }
    val labelSize = with(density) { profile.folderMetrics.childTextSizePx.toSp() }
    val labelPad = with(density) { profile.iconLabelPadding.toDp() }
    val labelShadow = remember { Shadow(Color(0x88000000), Offset(0f, 1.dp.value), 3f) }

    val discColor = when {
        state.themedIcons -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f)
        isDark -> FolderTokens.previewDark.copy(alpha = 0.92f)
        else -> FolderTokens.previewLight
    }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(cellIconSizeDp), contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier
                    .size(folderDiameterDp)
                    .semantics { contentDescription = "Open ${state.folderName} folder" }
                    .clickable { state.folderOpen = true },
                shape = CircleShape,
                color = discColor,
                shadowElevation = 1.dp,
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = AbsoluteAlignment.TopLeft) {
                    previewApps.forEachIndexed { index, app ->
                        val (offsetPx, childSizePx) = FolderTokens.previewItemPlacement(
                            index = index,
                            curNumItems = previewApps.size,
                            availableSpacePx = folderDiameterPx,
                            isRtl = isRtl,
                        )
                        val childSizeDp = with(density) { childSizePx.toDp() }
                        Surface(
                            modifier = Modifier
                                .absoluteOffset { IntOffset(offsetPx.x.roundToInt(), offsetPx.y.roundToInt()) }
                                .size(childSizeDp),
                            shape = CircleShape,
                            color = if (state.themedIcons) MaterialTheme.colorScheme.primaryContainer else Color(0xFFF1F5FA),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (!state.themedIcons && app.id in AppIconTokens.artIds) {
                                    AppForegroundArt(app.id, Modifier.size(childSizeDp * 0.72f))
                                } else {
                                    HuiSymbol(
                                        name = app.symbol,
                                        size = childSizeDp * 0.60f,
                                        filled = true,
                                        tint = if (state.themedIcons) MaterialTheme.colorScheme.onPrimaryContainer else Color(app.color),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (labelPad > 0.dp) Spacer(Modifier.height(labelPad))
        Text(
            text = state.folderName,
            color = AppIconTokens.workspaceTextLight,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = labelSize,
                lineHeight = labelSize * 1.15f,
                fontWeight = FontWeight.Normal,
                shadow = labelShadow,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Open folder popup ported from Folder.java + FolderAnimationManager.java metrics and colors.
 */
@Composable
internal fun OpenFolderPopup(state: LauncherState, profile: LauncherProfile) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val animScale = LocalAnimScale.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val openProgress by animateFloatAsState(
        targetValue = if (visible) 1f else 0.92f,
        animationSpec = HuiMotionTokens.aospTween(
            durationMs = FolderTokens.EXPAND_DURATION_MS,
            easing = AospInterpolators.Standard,
            animScale = animScale,
        ),
        label = "folderExpand",
    )

    val containerBg = if (isDark) FolderTokens.bgDark else FolderTokens.bgLight
    val containerText = if (isDark) FolderTokens.textDark else FolderTokens.textLight
    val cols = profile.invariant.grid.folderColumns.coerceIn(2, 4)

    Box(
        Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f * openProgress))
                .clickable { state.folderOpen = false },
        )
        Surface(
            modifier = Modifier
                .widthIn(min = 280.dp, max = 356.dp)
                .fillMaxWidth(0.90f)
                .heightIn(max = 560.dp)
                .graphicsLayer {
                    scaleX = openProgress
                    scaleY = openProgress
                    alpha = openProgress
                },
            shape = RoundedCornerShape(28.dp),
            color = containerBg,
            contentColor = containerText,
            shadowElevation = 12.dp,
        ) {
            Column(
                Modifier
                    .padding(
                        start = FolderTokens.contentPaddingHoriz + 12.dp,
                        end = FolderTokens.contentPaddingHoriz + 12.dp,
                        top = FolderTokens.topPaddingDefault,
                        bottom = 16.dp,
                    )
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (state.folderApps.isEmpty()) {
                    Text("This folder is empty", style = MaterialTheme.typography.bodyLarge, color = containerText)
                    Spacer(Modifier.height(12.dp))
                } else {
                    for (row in state.folderApps.toList().chunked(cols)) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = FolderTokens.cellYPadding),
                            horizontalArrangement = Arrangement.spacedBy(FolderTokens.cellXPadding),
                        ) {
                            for (index in 0 until cols) {
                                val id = row.getOrNull(index)
                                if (id == null) {
                                    Spacer(Modifier.weight(1f))
                                } else {
                                    val app = LauncherApps.get(id)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        AppCell(
                                            app = app,
                                            state = state,
                                            modifier = Modifier.fillMaxWidth().height(84.dp),
                                            iconSize = 48.dp,
                                            labelColor = containerText,
                                        )
                                        if (state.editingWorkspace) {
                                            TextButton(
                                                onClick = { state.moveFolderAppToHome(id) },
                                                modifier = Modifier.semantics { contentDescription = "Move ${app.label} to Home" },
                                            ) {
                                                Text("Move out")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = FolderTokens.footerHeightDefault)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = state.folderName,
                        onValueChange = { state.folderName = it.take(40) },
                        label = { Text("Folder name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { state.folderOpen = false }) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

private data class DeepShortcutSpec(val label: String, val symbol: String)

private fun deepShortcutsForApp(app: LauncherApp): List<DeepShortcutSpec> = when (app.id) {
    "phone" -> listOf(
        DeepShortcutSpec("Dial voicemail", "voicemail"),
        DeepShortcutSpec("Add contact", "person_add"),
    )
    "messages" -> listOf(
        DeepShortcutSpec("New conversation", "edit_square"),
        DeepShortcutSpec("Starred messages", "star"),
    )
    "camera" -> listOf(
        DeepShortcutSpec("Take selfie", "camera_front"),
        DeepShortcutSpec("Record video", "videocam"),
    )
    "clock" -> listOf(
        DeepShortcutSpec("New alarm", "alarm_add"),
        DeepShortcutSpec("Start stopwatch", "timer"),
    )
    else -> listOf(
        DeepShortcutSpec("Open ${app.label}", app.symbol),
    )
}

/**
 * Anchored PopupContainerWithArrow from AOSP Launcher3 (bg_popup_item_width=216dp,
 * 52dp rows, segmented 24dp/4dp corners, 12x10dp directional triangle arrow).
 */
@Composable
internal fun PopupContainerWithArrow(
    state: LauncherState,
    appId: String,
    anchorRect: Rect?,
    parentSizePx: IntSize,
    isRtl: Boolean,
) {
    val density = LocalDensity.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val app = LauncherApps.get(appId)
    val deepShortcuts = remember(appId) { deepShortcutsForApp(app) }
    val showPinAction = true
    val isPinned = appId in state.pinnedApps

    val shadeFirst = if (isDark) PopupTokens.shadeFirstDark else PopupTokens.shadeFirstLight
    val shadeSecond = if (isDark) PopupTokens.shadeSecondDark else PopupTokens.shadeSecondLight
    val shadeThird = if (isDark) PopupTokens.shadeThirdDark else PopupTokens.shadeThirdLight
    val contentColor = if (isDark) Color(0xFFE3E3E3) else Color(0xFF1F1F1F)

    val popupWidthPx = with(density) { PopupTokens.itemWidth.toPx() }
    val arrowW = with(density) { PopupTokens.arrowWidth.toPx() }
    val arrowH = with(density) { PopupTokens.arrowHeight.toPx() }
    val marginPx = with(density) { 12.dp.toPx() }
    val gapPx = with(density) { PopupTokens.itemGap.toPx() }
    val rowHeightPx = with(density) { PopupTokens.itemHeight.toPx() }
    val estimatedCardHeightPx =
        with(density) { PopupTokens.systemShortcutHeaderHeight.toPx() } +
            gapPx +
            (deepShortcuts.size * (rowHeightPx + gapPx)) +
            rowHeightPx

    val resolvedAnchor = anchorRect ?: Rect(
        left = (parentSizePx.width - popupWidthPx) / 2f,
        top = parentSizePx.height * 0.45f,
        right = (parentSizePx.width + popupWidthPx) / 2f,
        bottom = parentSizePx.height * 0.52f,
    )
    val placeAbove = resolvedAnchor.top > estimatedCardHeightPx + arrowH + marginPx * 2f
    val popupLeftPx = (resolvedAnchor.center.x - popupWidthPx / 2f)
        .coerceIn(marginPx, (parentSizePx.width - popupWidthPx - marginPx).coerceAtLeast(marginPx))
    val popupTopPx = if (placeAbove) {
        (resolvedAnchor.top - estimatedCardHeightPx - arrowH - marginPx * 0.4f).coerceAtLeast(marginPx)
    } else {
        (resolvedAnchor.bottom + arrowH + marginPx * 0.4f)
            .coerceAtMost((parentSizePx.height - estimatedCardHeightPx - marginPx).coerceAtLeast(marginPx))
    }
    val arrowOffsetMin = with(density) { PopupTokens.arrowHorizontalCenterOffset.toPx() }
    val arrowCenterOffsetInCard = (resolvedAnchor.center.x - popupLeftPx)
        .coerceIn(arrowOffsetMin, (popupWidthPx - arrowOffsetMin).coerceAtLeast(arrowOffsetMin))

    val animScale = LocalAnimScale.current
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(appId) { shown = true }
    val reveal by animateFloatAsState(
        targetValue = if (shown) 1f else 0.9f,
        animationSpec = HuiMotionTokens.aospTween(PopupTokens.OPEN_DURATION_MS, animScale = animScale),
        label = "popupReveal",
    )

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.16f * reveal))
                .clickable { state.shortcutsFor = null },
        )
        Column(
            modifier = Modifier
                .absoluteOffset { IntOffset(popupLeftPx.roundToInt(), popupTopPx.roundToInt()) }
                .width(PopupTokens.itemWidth)
                .graphicsLayer {
                    scaleX = reveal
                    scaleY = reveal
                    alpha = reveal
                },
        ) {
            if (!placeAbove) {
                PopupArrowTip(
                    pointUp = true,
                    color = shadeFirst,
                    centerXInContainerPx = arrowCenterOffsetInCard,
                    arrowWidthPx = arrowW,
                    arrowHeightPx = arrowH,
                )
                Spacer(Modifier.height(PopupTokens.arrowVerticalOffset.coerceAtLeast(0.dp)))
            }

            // System shortcut icon header strip + segmented rows (ArrowPopup staggered shades)
            val topShape = RoundedCornerShape(
                topStart = PopupTokens.outerCornerRadius,
                topEnd = PopupTokens.outerCornerRadius,
                bottomStart = PopupTokens.innerCornerRadius,
                bottomEnd = PopupTokens.innerCornerRadius,
            )
            val middleShape = RoundedCornerShape(PopupTokens.innerCornerRadius)
            val bottomShape = RoundedCornerShape(
                topStart = PopupTokens.innerCornerRadius,
                topEnd = PopupTokens.innerCornerRadius,
                bottomStart = PopupTokens.outerCornerRadius,
                bottomEnd = PopupTokens.outerCornerRadius,
            )

            // 1. System shortcut header icons (App info, Widgets, Pin/Remove, Close)
            Surface(
                modifier = Modifier.fillMaxWidth().height(PopupTokens.systemShortcutHeaderHeight),
                shape = topShape,
                color = shadeFirst,
                contentColor = contentColor,
                shadowElevation = PopupTokens.elevation,
            ) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = PopupTokens.systemShortcutHeaderPaddingOuter / 2),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { state.show(LauncherSurface.HOME_SETTINGS) },
                        modifier = Modifier
                            .size(PopupTokens.systemShortcutHeaderTouchSize)
                            .semantics { contentDescription = "App info for ${app.label}" },
                    ) {
                        HuiSymbol("info", size = PopupTokens.systemShortcutIconSize)
                    }
                    IconButton(
                        onClick = { state.show(LauncherSurface.WIDGETS) },
                        modifier = Modifier
                            .size(PopupTokens.systemShortcutHeaderTouchSize)
                            .semantics { contentDescription = "Widgets" },
                    ) {
                        HuiSymbol("widgets", size = PopupTokens.systemShortcutIconSize)
                    }
                    if (showPinAction) {
                        IconButton(
                            onClick = {
                                if (isPinned) {
                                    state.pinnedApps.remove(appId)
                                    state.shortcutsFor = null
                                } else {
                                    state.pin(appId)
                                }
                            },
                            modifier = Modifier
                                .size(PopupTokens.systemShortcutHeaderTouchSize)
                                .semantics {
                                    contentDescription = if (isPinned) "Quick remove" else "Quick pin"
                                },
                        ) {
                            HuiSymbol(
                                name = if (isPinned) "delete" else "add_to_home_screen",
                                size = PopupTokens.systemShortcutIconSize,
                            )
                        }
                    }
                    IconButton(
                        onClick = { state.shortcutsFor = null },
                        modifier = Modifier
                            .size(PopupTokens.systemShortcutHeaderTouchSize)
                            .semantics { contentDescription = "Done" },
                    ) {
                        HuiSymbol("close", size = PopupTokens.systemShortcutIconSize)
                    }
                }
            }

            // 2. Deep shortcut rows (35dp icon, 52dp row height)
            deepShortcuts.forEachIndexed { idx, shortcut ->
                Spacer(Modifier.height(PopupTokens.itemGap))
                val rowBg = if (idx % 2 == 0) shadeSecond else shadeThird
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(PopupTokens.itemHeight)
                        .clip(middleShape)
                        .clickable { state.launch(appId) },
                    shape = middleShape,
                    color = rowBg,
                    contentColor = contentColor,
                    shadowElevation = PopupTokens.elevation,
                ) {
                    Row(
                        Modifier
                            .fillMaxSize()
                            .padding(start = PopupTokens.paddingStart, end = PopupTokens.paddingEnd),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            modifier = Modifier.size(PopupTokens.deepShortcutIconSize),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                HuiSymbol(shortcut.symbol, size = 18.dp, filled = true)
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = shortcut.label,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 3. Explicit text action row (Add/Remove from Home screen) matching bottom pill rounding
            Spacer(Modifier.height(PopupTokens.itemGap))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PopupTokens.itemHeight)
                    .clip(bottomShape)
                    .clickable {
                        if (isPinned) {
                            state.pinnedApps.remove(appId)
                            state.shortcutsFor = null
                        } else {
                            state.pin(appId)
                        }
                    },
                shape = bottomShape,
                color = if (placeAbove) shadeFirst else shadeThird,
                contentColor = contentColor,
                shadowElevation = PopupTokens.elevation,
            ) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(start = PopupTokens.systemShortcutMarginStart, end = PopupTokens.paddingEnd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HuiSymbol(
                        name = if (isPinned) "delete_outline" else "add_circle_outline",
                        size = PopupTokens.systemShortcutIconSize,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = if (isPinned) "Remove from Home screen" else "Add to Home screen",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (placeAbove) {
                PopupArrowTip(
                    pointUp = false,
                    color = shadeFirst,
                    centerXInContainerPx = arrowCenterOffsetInCard,
                    arrowWidthPx = arrowW,
                    arrowHeightPx = arrowH,
                )
            }
        }
    }
}

@Composable
private fun PopupArrowTip(
    pointUp: Boolean,
    color: Color,
    centerXInContainerPx: Float,
    arrowWidthPx: Float,
    arrowHeightPx: Float,
) {
    Canvas(Modifier.fillMaxWidth().height(with(LocalDensity.current) { arrowHeightPx.toDp() })) {
        val leftX = (centerXInContainerPx - arrowWidthPx / 2f).coerceIn(0f, (size.width - arrowWidthPx).coerceAtLeast(0f))
        val rightX = leftX + arrowWidthPx
        val cx = leftX + arrowWidthPx / 2f
        val path = Path().apply {
            if (pointUp) {
                moveTo(leftX, size.height)
                lineTo(cx, 0f)
                lineTo(rightX, size.height)
            } else {
                moveTo(leftX, 0f)
                lineTo(cx, size.height)
                lineTo(rightX, 0f)
            }
            close()
        }
        drawPath(path = path, color = color)
    }
}
