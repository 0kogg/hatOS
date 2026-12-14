/*
 * Copyright (C) 2023-2026 The Android Open Source Project
 * Modified for HUI OS. Licensed under the Apache License, Version 2.0.
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Ports SizeSpec, CalculatedResponsiveSpec, DisplayOption and the phone fallback
 * resources. Android window insets are supplied by the desktop host explicitly.
 */
package com.hui.launcher.profile

import com.hui.tokens.dimen.UiConfiguration
import com.hui.tokens.type.AndroidFontScaling
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.ceil
import org.jetbrains.skia.Data
import org.jetbrains.skia.Font
import org.jetbrains.skia.FontMgr

data class SizeSpec(
    val fixedSize: Float = 0f,
    val ofAvailableSpace: Float = 0f,
    val ofRemainderSpace: Float = 0f,
    val matchWorkspace: Boolean = false,
    val maxSize: Int = Int.MAX_VALUE,
) {
    init {
        require(fixedSize >= 0 && maxSize >= 0)
        require(ofAvailableSpace in 0f..1f && ofRemainderSpace in 0f..1f)
        require(listOf(fixedSize > 0, ofAvailableSpace > 0, ofRemainderSpace > 0, matchWorkspace).count { it } <= 1)
    }

    fun calculate(available: Int, workspace: Int = 0): Int = when {
        fixedSize > 0 -> fixedSize.roundToInt()
        matchWorkspace -> workspace
        ofAvailableSpace > 0 -> (ofAvailableSpace * available).roundToInt()
        else -> 0
    }.coerceAtMost(maxSize)

    fun remainder(space: Int, default: Int, factor: Int = 1): Int =
        (if (ofRemainderSpace > 0) (ofRemainderSpace * space / factor.coerceAtLeast(1)).roundToInt() else default)
            .coerceAtMost(maxSize)
}

data class AxisSpec(val start: SizeSpec, val end: SizeSpec, val gutter: SizeSpec, val cell: SizeSpec) {
    fun calculate(available: Int, cells: Int, workspace: CalculatedAxis? = null): CalculatedAxis {
        require(available > 0 && cells > 0)
        val startPx = start.calculate(available, workspace?.start ?: 0)
        val endPx = end.calculate(available, workspace?.end ?: 0)
        val gutterPx = gutter.calculate(available, workspace?.gutter ?: 0)
        val cellPx = cell.calculate(available, workspace?.cell ?: 0)
        val remaining = available - startPx - endPx - gutterPx * (cells - 1) - cellPx * cells
        return CalculatedAxis(
            start.remainder(remaining, startPx), end.remainder(remaining, endPx),
            gutter.remainder(remaining, gutterPx, cells - 1), cell.remainder(remaining, cellPx, cells),
        )
    }
}

data class CalculatedAxis(val start: Int, val end: Int, val gutter: Int, val cell: Int) {
    fun used(cells: Int) = start + end + gutter * (cells - 1) + cell * cells
    fun position(index: Int) = start + index * (cell + gutter)
}

data class GridOption(
    val name: String, val rows: Int, val columns: Int, val hotseat: Int,
    val folderRows: Int, val folderColumns: Int, val allAppsRows: Int,
)

data class DisplayOption(val grid: GridOption, val width: Float, val height: Float, val iconDp: Float)
data class InvariantProfile(val grid: GridOption, val interpolatedIconDp: Float)
data class InsetsPx(val left: Int = 0, val top: Int = 0, val right: Int = 0, val bottom: Int = 0)
data class CellRect(val x: Int, val y: Int, val width: Int, val height: Int)

/** Values are physical pixels; convert once at the Compose boundary. */
data class LauncherProfile(
    val width: Int, val height: Int, val density: Float, val insets: InsetsPx,
    val invariant: InvariantProfile, val workspaceX: CalculatedAxis, val workspaceY: CalculatedAxis,
    val allAppsX: CalculatedAxis, val allAppsY: CalculatedAxis, val folderX: CalculatedAxis, val folderY: CalculatedAxis,
    val iconSize: Int, val labelSize: Int, val iconLabelPadding: Int,
    val hotseatTop: Int, val hotseatHeight: Int, val qsbTop: Int, val qsbHeight: Int,
    val widgetPaddingX: Int, val widgetPaddingY: Int,
    val isVerticalDock: Boolean = false, val hotseatLeft: Int = 0, val hotseatWidth: Int = width,
) {
    val rows get() = invariant.grid.rows
    val columns get() = invariant.grid.columns
    val qsbWidth get() = (columns - 1) * (workspaceX.cell + workspaceX.gutter) + (iconSize * .92f).roundToInt()
    val qsbLeft get() = insets.left + (width - insets.left - insets.right - qsbWidth) / 2
    fun cell(column: Int, row: Int, rtl: Boolean = false, spanX: Int = 1, spanY: Int = 1): CellRect {
        require(column >= 0 && row >= 0 && spanX > 0 && spanY > 0 && column + spanX <= columns && row + spanY <= rows)
        val physicalColumn = if (rtl) columns - column - spanX else column
        return CellRect(
            insets.left + workspaceX.position(physicalColumn), insets.top + workspaceY.position(row),
            workspaceX.cell * spanX + workspaceX.gutter * (spanX - 1),
            workspaceY.cell * spanY + workspaceY.gutter * (spanY - 1),
        )
    }

    companion object {
        fun create(config: UiConfiguration, gridName: String? = null, insets: InsetsPx? = null): LauncherProfile {
            require(config.widthPx > 0 && config.heightPx > 0 && config.effectiveDensity.isFinite() && config.effectiveDensity > 0)
            require(config.fontScale.isFinite() && config.fontScale > 0)
            val density = config.effectiveDensity
            fun px(dp: Float) = (dp * density).roundToInt()
            val width = config.orientedWidthPx
            val height = config.orientedHeightPx
            val safe = insets ?: InsetsPx(top = px(32f), bottom = px(if (config.gestureNav) 24f else 48f))
            require(listOf(safe.left, safe.top, safe.right, safe.bottom).all { it >= 0 })
            val availableWidth = width - safe.left - safe.right
            require(availableWidth > 0 && height > safe.top + safe.bottom + px(140f))
            val inv = LauncherResources.invariant(
                min(width, height) / density,
                (maxOf(width, height) - safe.top - safe.bottom) / density, gridName,
            )
            // Fallback workspace cell spec, not the interpolated icon bitmap size.
            val icon = LauncherResources.dimension("iconSize52dp", density, config.fontScale).roundToInt()
            val qsb = px(51f) // qsb_widget_height=63dp minus 2 * qsb_shadow_height=6dp
            var qsbSpace = px(24f)
            var minQsbMargin = px(8f)
            val edgePadding = px(20f)
            val bottomSpace = if (safe.bottom + minQsbMargin > edgePadding) {
                val space = qsbSpace - (safe.bottom - edgePadding)
                if (space > 0) {
                    if (space < minQsbMargin * 2) {
                        minQsbMargin = space / 2
                        qsbSpace = minQsbMargin
                    } else qsbSpace -= minQsbMargin
                }
                safe.bottom + minQsbMargin
            } else edgePadding
            val verticalDock = width > height
            val hotseatHeight = if (verticalDock) height - safe.top - safe.bottom else icon + qsbSpace + qsb + bottomSpace
            val availableHeight = if (verticalDock) height - safe.top - safe.bottom else height - safe.top - hotseatHeight
            val workspaceWidth = availableWidth - if (verticalDock) icon else 0
            val x = LauncherResources.axis("workspace", "width", density).calculate(workspaceWidth, inv.grid.columns)
            val y = LauncherResources.axis("workspace", "height", density).calculate(availableHeight, inv.grid.rows)
            val allApps = LauncherResources.axis("all_apps", "width", density).calculate(availableWidth, inv.grid.columns, x)
            val allAppsY = LauncherResources.axis("all_apps", "height", density).calculate(height - safe.top, inv.grid.allAppsRows, y)
            val textSize = px(AndroidFontScaling.spToDp(12f, config.fontScale))
            val steps = LauncherResources.iconSteps(density, config.fontScale)
            val sizedIcon = if (x.cell < icon) steps.smallerThan(x.cell) else icon
            val visibleIcon = (sizedIcon * .92f).roundToInt()
            val padding = maxOf(0, (if (verticalDock) px(4f) else 0) - (sizedIcon - visibleIcon) / 2)
            val content = CellContentDimensions(sizedIcon, padding, textSize)
            content.fit(y.cell, steps, LauncherTextMetrics::height)
            return LauncherProfile(
                width, height, density, safe, inv, x, y, allApps, allAppsY,
                LauncherResources.axis("folder", "width", density).calculate(availableWidth, inv.grid.folderColumns),
                LauncherResources.axis("folder", "height", density).calculate(availableHeight, inv.grid.folderRows),
                content.icon, content.label, content.padding,
                if (verticalDock) safe.top else height - hotseatHeight, hotseatHeight,
                if (verticalDock) 0 else height - bottomSpace - qsb, if (verticalDock) 0 else qsb,
                (px(6f) - x.gutter).coerceAtLeast(0), (px(6f) - y.gutter).coerceAtLeast(0),
                verticalDock, if (verticalDock) width - safe.right - icon else safe.left,
                if (verticalDock) icon else availableWidth,
            )
        }
    }
}

private object LauncherTextMetrics {
    private val roboto by lazy {
        val bytes = requireNotNull(javaClass.getResourceAsStream("/fonts/Roboto.ttf")).use { it.readBytes() }
        Data.makeFromBytes(bytes).use { requireNotNull(FontMgr.default.makeFromData(it)) }
    }
    fun height(size: Int): Int = Font(roboto, size.toFloat()).use { ceil(it.metrics.bottom - it.metrics.top).toInt() }
}

internal object LauncherResources {
    private const val NS = "http://schemas.android.com/apk/res-auto"
    private fun Element.attr(name: String) = getAttributeNS(NS, name)
    private fun Element.int(name: String, default: Int) = attr(name).toIntOrNull() ?: default
    private val config by lazy { document("config") }
    fun dimension(name: String, density: Float, fontScale: Float): Float {
        val dims = config.getElementsByTagName("dimen")
        val value = (0 until dims.length).map { dims.item(it) as Element }.first { it.getAttribute("name") == name }.textContent.trim()
        return when {
            value.endsWith("sp") -> AndroidFontScaling.spToDp(value.removeSuffix("sp").toFloat(), fontScale) * density
            value.endsWith("dp") -> value.removeSuffix("dp").toFloat() * density
            else -> error("Unsupported launcher dimension: $value")
        }
    }
    fun iconSteps(density: Float, fontScale: Float): IconSizeSteps {
        val arrays = config.getElementsByTagName("integer-array")
        val array = (0 until arrays.length).map { arrays.item(it) as Element }.first { it.getAttribute("name") == "icon_size_steps" }
        val items = array.getElementsByTagName("item")
        return IconSizeSteps((0 until items.length).map { dimension(items.item(it).textContent.trim().removePrefix("@dimen/"), density, fontScale).toInt() }.sorted(),
            dimension("minimum_icon_label_size", density, fontScale).roundToInt())
    }
    private fun document(name: String): Element {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setFeature("http://xml.org/sax/features/external-general-entities", false)
            setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            isXIncludeAware = false
            isExpandEntityReferences = false
        }
        return requireNotNull(javaClass.getResourceAsStream("/launcher3/$name.xml")) { "Missing launcher resource: $name" }
            .use { factory.newDocumentBuilder().parse(it).documentElement }
    }

    private val displayOptions by lazy {
        val grids = document("device_profiles").getElementsByTagName("grid-option")
        buildList {
            for (i in 0 until grids.length) {
                val element = grids.item(i) as Element
                if (!element.attr("deviceCategory").split('|').contains("phone") || element.attr("isFixedLandscape") == "true") continue
                val grid = GridOption(element.attr("name"), element.int("numRows", 5), element.int("numColumns", 5),
                    element.int("numHotseatIcons", 5), element.int("numFolderRows", 4), element.int("numFolderColumns", 4),
                    element.int("numAllAppsRowsForCellHeightCalculation", 7))
                val displays = element.getElementsByTagName("display-option")
                for (j in 0 until displays.length) {
                    val display = displays.item(j) as Element
                    if (display.attr("canBeDefault") == "true") add(DisplayOption(grid,
                        display.attr("minWidthDps").toFloat(), display.attr("minHeightDps").toFloat(), display.attr("iconImageSize").toFloat()))
                }
            }
        }
    }

    fun invariant(width: Float, height: Float, gridName: String?): InvariantProfile {
        val options = if (gridName == null) displayOptions else displayOptions.filter { it.grid.name == gridName }.also {
            require(it.isNotEmpty()) { "Unsupported phone grid: $gridName" }
        }
        fun DisplayOption.distance() = hypot(this.width - width, this.height - height)
        val points = options.sortedBy { it.distance() }
        val closest = points.first()
        if (closest.distance() == 0f) return InvariantProfile(closest.grid, closest.iconDp)
        var weightSum = 0f
        var iconSum = 0f
        for (point in points.take(3)) {
            val weight = 100000f / point.distance().pow(5f)
            weightSum += weight
            iconSum += weight * point.iconDp
        }
        return InvariantProfile(closest.grid, min(iconSum / weightSum, closest.iconDp))
    }

    fun axis(type: String, dimension: String, density: Float): AxisSpec {
        val root = document("spec_fallback_$type")
        val specs = root.getElementsByTagName(if (type == "all_apps") "allAppsSpec" else "${type}Spec")
        val element = (0 until specs.length).map { specs.item(it) as Element }.first { it.attr("dimensionType") == dimension }
        fun size(name: String): SizeSpec {
            val node = element.getElementsByTagName(name).item(0) as Element
            fun fixed(name: String): Float = node.attr(name).let {
                when { it.endsWith("dp") -> it.removeSuffix("dp").toFloat() * density; else -> it.toFloatOrNull() ?: 0f }
            }
            return SizeSpec(fixed("fixedSize"), fixed("ofAvailableSpace"), fixed("ofRemainderSpace"), node.attr("matchWorkspace") == "true")
        }
        return AxisSpec(size("startPadding"), size("endPadding"), size("gutter"), size("cellSize"))
    }
}
