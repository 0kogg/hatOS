/*
 * Copyright (C) 2023-2026 The Android Open Source Project
 * Modified for hatOS (`:hui-launcher`). Licensed under the Apache License, Version 2.0.
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Ports InvariantDeviceProfile, DeviceProfile, DeviceProfileBuilder, WorkspaceProfile,
 * HotseatProfile, AllAppsProfile, FolderProfile, SizeSpec, CalculatedResponsiveSpec,
 * DisplayOption, and phone fallback XML resources (`android17-qpr2-release`).
 */
package com.hui.launcher.profile

import com.hui.tokens.dimen.UiConfiguration
import com.hui.tokens.type.AndroidFontScaling
import org.jetbrains.skia.Data
import org.jetbrains.skia.Font
import org.jetbrains.skia.FontMgr
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

private const val ICON_VISIBLE_AREA_FACTOR = 0.92f
private const val ICON_OVERLAP_FACTOR = 1.125f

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

data class CellSpecRule(
    val maxAspectRatio: Float,
    val maxAvailableSize: Int,
    val iconSize: SizeSpec,
    val iconTextSize: SizeSpec,
    val iconDrawablePadding: SizeSpec,
    val maxLineCount: Int = 1,
)

data class CalculatedCellMetrics(
    val iconSizePx: Int,
    val iconTextSizePx: Int,
    val iconDrawablePaddingPx: Int,
    val maxLineCount: Int = 1,
)

data class CalculatedAxis(val start: Int, val end: Int, val gutter: Int, val cell: Int) {
    fun used(cells: Int) = start + end + gutter * (cells - 1) + cell * cells
    fun position(index: Int) = start + index * (cell + gutter)
}

data class GridOption(
    val name: String,
    val rows: Int,
    val columns: Int,
    val hotseat: Int,
    val folderRows: Int,
    val folderColumns: Int,
    val allAppsRows: Int,
    val allAppsColumns: Int,
)

data class DisplayOption(val grid: GridOption, val width: Float, val height: Float, val iconDp: Float)
data class InvariantProfile(val grid: GridOption, val interpolatedIconDp: Float)
data class InsetsPx(val left: Int = 0, val top: Int = 0, val right: Int = 0, val bottom: Int = 0)
data class CellRect(val x: Int, val y: Int, val width: Int, val height: Int)

data class WorkspacePaddingPx(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
)

data class HotseatProfileMetrics(
    val barSizePx: Int,
    val barBottomSpacePx: Int,
    val qsbSpacePx: Int,
    val qsbHeightPx: Int,
    val qsbShadowHeightPx: Int,
    val qsbVisualHeightPx: Int,
    val cellHeightPx: Int,
    val widthPx: Int,
    val numShownIcons: Int,
    val columnSpan: Int,
    val borderSpacePx: Int,
    val qsbWidthPx: Int,
)

data class AllAppsProfileMetrics(
    val numColumns: Int,
    val iconSizePx: Int,
    val iconTextSizePx: Int,
    val iconDrawablePaddingPx: Int,
    val maxTextLineCount: Int,
    val cellWidthPx: Int,
    val cellHeightPx: Int,
    val gutterX: Int,
    val gutterY: Int,
    val padding: WorkspacePaddingPx,
)

data class FolderProfileMetrics(
    val numRows: Int,
    val numColumns: Int,
    val labelTextSizePx: Int,
    val childIconSizePx: Int,
    val childTextSizePx: Int,
    val childDrawablePaddingPx: Int,
    val maxChildLineCount: Int,
    val gutterX: Int,
    val gutterY: Int,
    val contentPaddingLeftRight: Int,
    val contentPaddingTop: Int,
    val footerHeightPx: Int,
    val cellWidthPx: Int,
    val cellHeightPx: Int,
    val folderIconSizePx: Int,
    val folderIconOffsetYPx: Int,
)

/**
 * Full AOSP Launcher3 `DeviceProfile` port (`android17-qpr2-release`).
 * Values are physical pixels; convert once at the Compose boundary.
 */
data class LauncherProfile(
    val width: Int,
    val height: Int,
    val density: Float,
    val insets: InsetsPx,
    val invariant: InvariantProfile,
    val workspaceX: CalculatedAxis,
    val workspaceY: CalculatedAxis,
    val allAppsX: CalculatedAxis,
    val allAppsY: CalculatedAxis,
    val folderX: CalculatedAxis,
    val folderY: CalculatedAxis,
    val iconSize: Int,
    val labelSize: Int,
    val iconLabelPadding: Int,
    val cellWidthPx: Int,
    val cellHeightPx: Int,
    val workspacePadding: WorkspacePaddingPx,
    val cellLayoutPadding: WorkspacePaddingPx,
    val hotseatTop: Int,
    val hotseatHeight: Int,
    val qsbTop: Int,
    val qsbHeight: Int,
    val qsbWidth: Int,
    val widgetPaddingX: Int,
    val widgetPaddingY: Int,
    val isVerticalDock: Boolean = false,
    val isSeascape: Boolean = false,
    val hotseatLeft: Int = 0,
    val hotseatWidth: Int = width,
    val pageIndicatorHeightPx: Int = 0,
    val hotseatMetrics: HotseatProfileMetrics,
    val allAppsMetrics: AllAppsProfileMetrics,
    val folderMetrics: FolderProfileMetrics,
) {
    val rows get() = invariant.grid.rows
    val columns get() = invariant.grid.columns
    val qsbLeft get() = insets.left + (width - insets.left - insets.right - qsbWidth) / 2

    fun cell(column: Int, row: Int, rtl: Boolean = false, spanX: Int = 1, spanY: Int = 1): CellRect {
        require(column >= 0 && row >= 0 && spanX > 0 && spanY > 0 && column + spanX <= columns && row + spanY <= rows)
        val physicalColumn = if (rtl) columns - column - spanX else column
        val startX = insets.left + workspacePadding.left + cellLayoutPadding.left +
            physicalColumn * (cellWidthPx + workspaceX.gutter)
        val startY = insets.top + workspacePadding.top + cellLayoutPadding.top +
            row * (cellHeightPx + workspaceY.gutter)
        return CellRect(
            x = startX,
            y = startY,
            width = cellWidthPx * spanX + workspaceX.gutter * (spanX - 1),
            height = cellHeightPx * spanY + workspaceY.gutter * (spanY - 1),
        )
    }

    /** Exact Launcher3 AppWidget host bounds after subtracting `WorkspaceProfile.widgetPadding`. */
    fun widgetCell(column: Int, row: Int, rtl: Boolean = false, spanX: Int = 1, spanY: Int = 1): CellRect {
        val raw = cell(column, row, rtl, spanX, spanY)
        return CellRect(
            x = raw.x + widgetPaddingX,
            y = raw.y + widgetPaddingY,
            width = (raw.width - widgetPaddingX * 2).coerceAtLeast(1),
            height = (raw.height - widgetPaddingY * 2).coerceAtLeast(1),
        )
    }

    companion object {
        private const val EDGE_MARGIN_DP = 10.77f
        private const val CELL_LAYOUT_PADDING_DP = 10.77f
        private const val PAGE_INDICATOR_HEIGHT_DP = 24f
        private const val MIN_WIDGET_PADDING_DP = 6f
        private const val QSB_WIDGET_HEIGHT_DP = 63f
        private const val QSB_SHADOW_HEIGHT_DP = 6f
        private const val MIN_QSB_MARGIN_DP = 8f
        private const val MIN_HOTSEAT_ICON_SPACE_DP = 18f
        private const val MAX_HOTSEAT_ICON_SPACE_DP = 50f
        private const val MIN_FOLDER_TEXT_SIZE_SP = 16f
        private const val FOLDER_LABEL_TEXT_SCALE = 1.14f

        private fun getIconVisibleSizePx(iconSizePx: Int): Int =
            (ICON_VISIBLE_AREA_FACTOR * iconSizePx).roundToInt()

        private fun getNormalizedIconDrawablePadding(iconSizePx: Int, iconDrawablePadding: Int): Int =
            max(0, iconDrawablePadding - ((iconSizePx - getIconVisibleSizePx(iconSizePx)) / 2))

        private fun insetPadding(paddings: WorkspacePaddingPx, insetsArgs: WorkspacePaddingPx): Pair<WorkspacePaddingPx, WorkspacePaddingPx> {
            val ins = WorkspacePaddingPx(
                min(insetsArgs.left, paddings.left),
                min(insetsArgs.top, paddings.top),
                min(insetsArgs.right, paddings.right),
                min(insetsArgs.bottom, paddings.bottom),
            )
            return WorkspacePaddingPx(
                paddings.left - ins.left,
                paddings.top - ins.top,
                paddings.right - ins.right,
                paddings.bottom - ins.bottom,
            ) to ins
        }

        fun create(
            config: UiConfiguration,
            gridName: String? = null,
            insets: InsetsPx? = null,
            isSeascape: Boolean = false,
        ): LauncherProfile {
            require(config.widthPx > 0 && config.heightPx > 0 && config.effectiveDensity.isFinite() && config.effectiveDensity > 0)
            require(config.fontScale.isFinite() && config.fontScale > 0)
            val density = config.effectiveDensity
            fun px(dp: Float) = (dp * density).roundToInt()
            fun spPx(sp: Float, scale: Float = config.fontScale) = px(AndroidFontScaling.spToDp(sp, scale))

            val width = config.orientedWidthPx
            val height = config.orientedHeightPx
            val safe = insets ?: InsetsPx(top = px(32f), bottom = px(if (config.gestureNav) 24f else 48f))
            require(listOf(safe.left, safe.top, safe.right, safe.bottom).all { it >= 0 })
            val availableWidth = width - safe.left - safe.right
            require(availableWidth > 0 && height > safe.top + safe.bottom + px(140f))

            val isVerticalDock = width > height
            val inv = LauncherResources.invariant(
                min(width, height) / density,
                (maxOf(width, height) - safe.top - safe.bottom) / density,
                gridName,
            )

            // 1. Hotseat initial values (HotseatProfileInitialValues.kt)
            val responsiveAspectRatio = width.toFloat() / height.toFloat()
            val hotseatSpec = LauncherResources.axis("hotseat", if (isVerticalDock) "width" else "height", density)
            val qsbSpaceDefault = px(24f)
            val edgePadding = px(20f)
            val minQsbMarginInit = px(MIN_QSB_MARGIN_DP)
            var qsbSpace = hotseatSpec.start.calculate(height).takeIf { it > 0 } ?: qsbSpaceDefault
            var minQsbMargin = minQsbMarginInit
            val barBottomSpace = if (safe.bottom + minQsbMargin > edgePadding) {
                val availSpace = qsbSpace - (safe.bottom - edgePadding)
                if (availSpace > 0) {
                    if (availSpace < minQsbMargin * 2) {
                        minQsbMargin = availSpace / 2
                        qsbSpace = minQsbMargin
                    } else {
                        qsbSpace -= minQsbMargin
                    }
                }
                safe.bottom + minQsbMargin
            } else {
                edgePadding
            }
            val qsbFullHeight = px(QSB_WIDGET_HEIGHT_DP)
            val qsbShadowHeight = px(QSB_SHADOW_HEIGHT_DP)
            val qsbVisualHeight = qsbFullHeight - 2 * qsbShadowHeight

            val wsCellMetrics = LauncherResources.cellMetrics(
                type = "workspace_cell",
                aspectRatio = responsiveAspectRatio,
                availableHeight = height - safe.top,
                density = density,
                fontScale = config.fontScale,
            )
            val initialHotseatBarSize = if (isVerticalDock) {
                wsCellMetrics.iconSizePx
            } else {
                wsCellMetrics.iconSizePx + qsbSpace + qsbVisualHeight + barBottomSpace
            }

            // 2. Responsive Workspace, All Apps, and Folder specs (DeviceProfileBuilder.kt)
            val availResponsiveW = availableWidth - if (isVerticalDock) initialHotseatBarSize else 0
            val availResponsiveH = height - safe.top - if (isVerticalDock) 0 else initialHotseatBarSize
            val x = LauncherResources.axis("workspace", "width", density).calculate(availResponsiveW, inv.grid.columns)
            val y = LauncherResources.axis("workspace", "height", density).calculate(availResponsiveH, inv.grid.rows)

            val allAppsX = LauncherResources.axis("all_apps", "width", density)
                .calculate(availableWidth, inv.grid.allAppsColumns, x)
            val allAppsY = LauncherResources.axis("all_apps", "height", density)
                .calculate(height - safe.top, inv.grid.allAppsRows, y)

            val folderX = LauncherResources.axis("folder", "width", density)
                .calculate(availResponsiveW, inv.grid.folderColumns, x)
            val folderY = LauncherResources.axis("folder", "height", density)
                .calculate(availResponsiveH, inv.grid.folderRows, y)

            val steps = LauncherResources.iconSteps(density, config.fontScale)

            // 3. WorkspaceProfile icon reduction & padding recalculation (WorkspaceProfile.kt)
            var wsIconSize = if (x.cell < wsCellMetrics.iconSizePx) steps.smallerThan(x.cell) else wsCellMetrics.iconSizePx
            val wsIconVisible = getIconVisibleSizePx(wsIconSize)
            val wsNormPad = if (isVerticalDock) {
                max(0, px(4f) - (wsIconSize - wsIconVisible) / 2)
            } else {
                getNormalizedIconDrawablePadding(wsIconSize, wsCellMetrics.iconDrawablePaddingPx)
            }
            val wsContent = CellContentDimensions(wsIconSize, wsNormPad, wsCellMetrics.iconTextSizePx, wsCellMetrics.maxLineCount)
            val wsContentHeight = wsContent.fit(y.cell, steps, LauncherTextMetrics::height)
            wsIconSize = wsContent.icon

            val finalHotseatBarSize = if (isVerticalDock) wsIconSize else wsIconSize + qsbSpace + qsbVisualHeight + barBottomSpace
            val hotseatTop = if (isVerticalDock) safe.top else height - finalHotseatBarSize
            val qsbTop = if (isVerticalDock) 0 else height - barBottomSpace - qsbVisualHeight

            val edgeMarginPx = px(EDGE_MARGIN_DP)
            val cellLayoutPadScalar = px(CELL_LAYOUT_PADDING_DP)
            val noInsetWsPad = if (isVerticalDock) {
                val endMargin = finalHotseatBarSize + x.end
                WorkspacePaddingPx(
                    left = if (isSeascape) endMargin else x.start,
                    top = y.start,
                    right = if (isSeascape) x.start else endMargin,
                    bottom = max(0, y.end - safe.bottom),
                )
            } else {
                WorkspacePaddingPx(
                    left = x.start,
                    top = y.start,
                    right = x.end,
                    bottom = finalHotseatBarSize + y.end - safe.bottom,
                )
            }
            val (workspacePadding, cellLayoutPadding) = insetPadding(
                noInsetWsPad,
                WorkspacePaddingPx(cellLayoutPadScalar, cellLayoutPadScalar, cellLayoutPadScalar, cellLayoutPadScalar),
            )

            // Final cellWidth / cellHeight using DeviceProfile.calculateCellWidth / calculateCellHeight
            val availHeightNoInsets = height - safe.top - safe.bottom
            val containerW = (availableWidth - workspacePadding.left - workspacePadding.right) -
                (cellLayoutPadding.left + cellLayoutPadding.right)
            val containerH = (availHeightNoInsets - workspacePadding.top - workspacePadding.bottom) -
                (cellLayoutPadding.top + cellLayoutPadding.bottom)
            val cellWidthPx = ((containerW - (inv.grid.columns - 1) * x.gutter) / inv.grid.columns).coerceAtLeast(1)
            val cellHeightPx = ((containerH - (inv.grid.rows - 1) * y.gutter) / inv.grid.rows).coerceAtLeast(1)

            // Re-run CellContentDimensions against actual rendered cellHeightPx if insets shrunk landscape height
            if (wsContent.height(LauncherTextMetrics::height) > cellHeightPx) {
                wsContent.fit(cellHeightPx, steps, LauncherTextMetrics::height)
                wsIconSize = wsContent.icon
            }

            // Widget padding (WorkspaceProfile.kt lines 396-406)
            val minWidgetSpacing = px(MIN_WIDGET_PADDING_DP)
            val widgetPadX = max(0, minWidgetSpacing - x.gutter)
            val widgetPadY = max(0, minWidgetSpacing - y.gutter)

            // 4. AllAppsProfile (AllAppsProfile.kt)
            val allAppsCellMetrics = LauncherResources.cellMetrics(
                type = "all_apps_cell",
                aspectRatio = responsiveAspectRatio,
                availableHeight = height - safe.top,
                density = density,
                fontScale = config.fontScale,
                workspaceCell = wsCellMetrics,
            )
            var aaIcon = if (allAppsX.cell < allAppsCellMetrics.iconSizePx) steps.smallerThan(allAppsX.cell) else allAppsCellMetrics.iconSizePx
            val aaNormPad = getNormalizedIconDrawablePadding(aaIcon, allAppsCellMetrics.iconDrawablePaddingPx)
            val aaContent = CellContentDimensions(aaIcon, aaNormPad, allAppsCellMetrics.iconTextSizePx, allAppsCellMetrics.maxLineCount)
            if (allAppsY.cell < aaContent.height(LauncherTextMetrics::height)) {
                if (isVerticalDock) {
                    if (allAppsY.cell < aaIcon) aaContent.icon = steps.smallerThan(allAppsY.cell)
                } else {
                    aaContent.fit(allAppsY.cell, steps, LauncherTextMetrics::height)
                }
            }
            var aaCellHeight = allAppsY.cell + allAppsY.gutter
            if (isVerticalDock) {
                val textH = LauncherTextMetrics.height(aaContent.label) * aaContent.lines
                aaCellHeight = aaContent.icon + aaContent.padding + textH + textH * 2
            }
            val halfBorder = allAppsX.gutter / 2
            val allAppsMetrics = AllAppsProfileMetrics(
                numColumns = inv.grid.allAppsColumns,
                iconSizePx = aaContent.icon,
                iconTextSizePx = aaContent.label,
                iconDrawablePaddingPx = aaContent.padding,
                maxTextLineCount = aaContent.lines,
                cellWidthPx = allAppsX.cell,
                cellHeightPx = aaCellHeight,
                gutterX = allAppsX.gutter,
                gutterY = allAppsY.gutter,
                padding = WorkspacePaddingPx(
                    left = max(0, allAppsX.start - halfBorder),
                    top = safe.top,
                    right = max(0, allAppsX.end - halfBorder),
                    bottom = 0,
                ),
            )

            // 5. FolderProfile (FolderProfile.kt)
            var fChildIcon = if (folderX.cell < wsCellMetrics.iconSizePx) steps.smallerThan(folderX.cell) else wsCellMetrics.iconSizePx
            val fContent = CellContentDimensions(
                fChildIcon,
                wsCellMetrics.iconDrawablePaddingPx,
                wsCellMetrics.iconTextSizePx,
                wsCellMetrics.maxLineCount,
            )
            fContent.fit(folderY.cell, steps, LauncherTextMetrics::height)
            fChildIcon = fContent.icon
            val folderIconSizePx = getIconVisibleSizePx(wsIconSize)
            val minFolderLabelPx = px(AndroidFontScaling.spToDp(MIN_FOLDER_TEXT_SIZE_SP, 1f))
            val folderMetrics = FolderProfileMetrics(
                numRows = inv.grid.folderRows,
                numColumns = inv.grid.folderColumns,
                labelTextSizePx = max(minFolderLabelPx, (fContent.label * FOLDER_LABEL_TEXT_SCALE).toInt()),
                childIconSizePx = fChildIcon,
                childTextSizePx = fContent.label,
                childDrawablePaddingPx = fContent.padding,
                maxChildLineCount = fContent.lines,
                gutterX = folderX.gutter,
                gutterY = folderY.gutter,
                contentPaddingLeftRight = folderX.start,
                contentPaddingTop = folderY.start,
                footerHeightPx = folderY.end,
                cellWidthPx = folderX.cell,
                cellHeightPx = folderY.cell,
                folderIconSizePx = folderIconSizePx,
                folderIconOffsetYPx = (wsIconSize - folderIconSizePx) / 2,
            )

            // 6. HotseatProfile width, borderSpace, and QSB width (HotseatProfile.kt)
            fun iconToIconWidth(cols: Int): Int {
                val horizSpace = cellWidthPx - wsIconSize
                return cols * cellWidthPx + (cols - 1) * x.gutter - horizSpace
            }
            val minIconSpace = px(MIN_HOTSEAT_ICON_SPACE_DP)
            val maxIconSpace = Int.MAX_VALUE
            fun hotseatBorder(w: Int, shown: Int): Int {
                val borders = shown - 1
                if (borders <= 0) return 0
                return min((w - wsIconSize * shown) / borders, maxIconSpace)
            }
            var hotseatSpan = inv.grid.columns
            var hotseatW = iconToIconWidth(hotseatSpan)
            var hotseatBorderSpace = hotseatBorder(hotseatW, inv.grid.hotseat)
            while (!isVerticalDock && hotseatBorderSpace < minIconSpace && hotseatSpan < inv.grid.columns) {
                hotseatSpan += 2
                hotseatW = iconToIconWidth(hotseatSpan)
                hotseatBorderSpace = hotseatBorder(hotseatW, inv.grid.hotseat)
            }
            val iconExtraSpace = wsIconSize - wsIconVisible
            val qsbWidthPx = if (isVerticalDock) 0 else iconToIconWidth(hotseatSpan) - iconExtraSpace
            val hotseatMetrics = HotseatProfileMetrics(
                barSizePx = finalHotseatBarSize,
                barBottomSpacePx = barBottomSpace,
                qsbSpacePx = qsbSpace,
                qsbHeightPx = qsbFullHeight,
                qsbShadowHeightPx = qsbShadowHeight,
                qsbVisualHeightPx = qsbVisualHeight,
                cellHeightPx = ceil(wsIconSize * ICON_OVERLAP_FACTOR).toInt(),
                widthPx = hotseatW,
                numShownIcons = inv.grid.hotseat,
                columnSpan = hotseatSpan,
                borderSpacePx = if (isVerticalDock) y.gutter else hotseatBorderSpace,
                qsbWidthPx = qsbWidthPx,
            )

            return LauncherProfile(
                width = width,
                height = height,
                density = density,
                insets = safe,
                invariant = inv,
                workspaceX = x,
                workspaceY = y,
                allAppsX = allAppsX,
                allAppsY = allAppsY,
                folderX = folderX,
                folderY = folderY,
                iconSize = wsIconSize,
                labelSize = wsContent.label,
                iconLabelPadding = wsContent.padding,
                cellWidthPx = cellWidthPx,
                cellHeightPx = cellHeightPx,
                workspacePadding = workspacePadding,
                cellLayoutPadding = cellLayoutPadding,
                hotseatTop = hotseatTop,
                hotseatHeight = if (isVerticalDock) height - safe.top - safe.bottom else finalHotseatBarSize,
                qsbTop = qsbTop,
                qsbHeight = if (isVerticalDock) 0 else qsbVisualHeight,
                qsbWidth = qsbWidthPx,
                widgetPaddingX = widgetPadX,
                widgetPaddingY = widgetPadY,
                isVerticalDock = isVerticalDock,
                isSeascape = isVerticalDock && isSeascape,
                hotseatLeft = if (isVerticalDock) {
                    if (isSeascape) safe.left else width - safe.right - finalHotseatBarSize
                } else safe.left,
                hotseatWidth = if (isVerticalDock) finalHotseatBarSize else availableWidth,
                pageIndicatorHeightPx = px(PAGE_INDICATOR_HEIGHT_DP),
                hotseatMetrics = hotseatMetrics,
                allAppsMetrics = allAppsMetrics,
                folderMetrics = folderMetrics,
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
        return resolveValue(value, density, fontScale)
    }

    private fun resolveValue(raw: String, density: Float, fontScale: Float): Float = when {
        raw.startsWith("@dimen/") -> dimension(raw.removePrefix("@dimen/"), density, fontScale)
        raw.endsWith("sp") -> AndroidFontScaling.spToDp(raw.removeSuffix("sp").toFloat(), fontScale) * density
        raw.endsWith("dp") -> raw.removeSuffix("dp").toFloat() * density
        else -> raw.toFloatOrNull() ?: 0f
    }

    private fun resolveFloatDimen(raw: String): Float = when {
        raw == "@dimen/aspect_ratio_portrait" -> 1.0f
        raw == "@dimen/aspect_ratio_portrait_and_square" -> 1.05f
        raw == "@dimen/aspect_ratio_landscape" -> 10.0f
        else -> raw.toFloatOrNull() ?: 10.0f
    }

    fun iconSteps(density: Float, fontScale: Float): IconSizeSteps {
        val arrays = config.getElementsByTagName("integer-array")
        val array = (0 until arrays.length).map { arrays.item(it) as Element }.first { it.getAttribute("name") == "icon_size_steps" }
        val items = array.getElementsByTagName("item")
        return IconSizeSteps(
            (0 until items.length).map { dimension(items.item(it).textContent.trim().removePrefix("@dimen/"), density, fontScale).toInt() }.sorted(),
            dimension("minimum_icon_label_size", density, fontScale).roundToInt(),
        )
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
                val cols = element.int("numColumns", 5)
                val allAppsCols = element.int("numAllAppsColumns", cols)
                val grid = GridOption(
                    element.attr("name"),
                    element.int("numRows", 5),
                    cols,
                    element.int("numHotseatIcons", 5),
                    element.int("numFolderRows", 4),
                    element.int("numFolderColumns", 4),
                    element.int("numAllAppsRowsForCellHeightCalculation", 7),
                    allAppsCols,
                )
                val displays = element.getElementsByTagName("display-option")
                for (j in 0 until displays.length) {
                    val display = displays.item(j) as Element
                    if (display.attr("canBeDefault") == "true") add(
                        DisplayOption(
                            grid,
                            display.attr("minWidthDps").toFloat(),
                            display.attr("minHeightDps").toFloat(),
                            display.attr("iconImageSize").toFloat(),
                        )
                    )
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

    fun cellMetrics(
        type: String,
        aspectRatio: Float,
        availableHeight: Int,
        density: Float,
        fontScale: Float,
        workspaceCell: CalculatedCellMetrics? = null,
    ): CalculatedCellMetrics {
        val root = document("spec_fallback_$type")
        val groups = root.getElementsByTagName("specs")
        var selectedGroup: Element? = null
        var bestRatio = Float.MAX_VALUE
        for (i in 0 until groups.length) {
            val g = groups.item(i) as Element
            val maxRatio = resolveFloatDimen(g.attr("maxAspectRatio"))
            if (aspectRatio <= maxRatio && maxRatio < bestRatio) {
                bestRatio = maxRatio
                selectedGroup = g
            }
        }
        val group = selectedGroup ?: (groups.item(groups.length - 1) as Element)
        val cellSpecs = group.getElementsByTagName("cellSpec")
        val specEl = cellSpecs.item(0) as Element
        fun sizeSpec(tag: String): SizeSpec {
            val node = specEl.getElementsByTagName(tag).item(0) as Element
            val fixed = node.attr("fixedSize").takeIf { it.isNotEmpty() }?.let { resolveValue(it, density, fontScale) } ?: 0f
            val ofAvail = node.attr("ofAvailableSpace").toFloatOrNull() ?: 0f
            val ofRem = node.attr("ofRemainderSpace").toFloatOrNull() ?: 0f
            val match = node.attr("matchWorkspace") == "true"
            return SizeSpec(fixed, ofAvail, ofRem, match)
        }
        val iconSpec = sizeSpec("iconSize")
        val textSpec = sizeSpec("iconTextSize")
        val padSpec = sizeSpec("iconDrawablePadding")
        return CalculatedCellMetrics(
            iconSizePx = iconSpec.calculate(availableHeight, workspaceCell?.iconSizePx ?: 0),
            iconTextSizePx = textSpec.calculate(availableHeight, workspaceCell?.iconTextSizePx ?: 0),
            iconDrawablePaddingPx = padSpec.calculate(availableHeight, workspaceCell?.iconDrawablePaddingPx ?: 0),
        )
    }

    fun axis(type: String, dimension: String, density: Float): AxisSpec {
        val root = document("spec_fallback_$type")
        val tagName = when (type) {
            "all_apps" -> "allAppsSpec"
            "hotseat" -> "hotseatSpec"
            else -> "${type}Spec"
        }
        val specs = root.getElementsByTagName(tagName)
        val elements = (0 until specs.length).map { specs.item(it) as Element }
        val element = elements.firstOrNull { it.attr("dimensionType") == dimension }
            ?: elements.first()
        fun size(name: String): SizeSpec {
            val list = element.getElementsByTagName(name)
            if (list.length == 0) return SizeSpec()
            val node = list.item(0) as Element
            fun fixed(attrName: String): Float = node.attr(attrName).let {
                when {
                    it.endsWith("dp") -> it.removeSuffix("dp").toFloat() * density
                    else -> it.toFloatOrNull() ?: 0f
                }
            }
            return SizeSpec(fixed("fixedSize"), fixed("ofAvailableSpace"), fixed("ofRemainderSpace"), node.attr("matchWorkspace") == "true")
        }
        return if (type == "hotseat") {
            AxisSpec(size("hotseatQsbSpace"), size("edgePadding"), SizeSpec(), SizeSpec())
        } else {
            AxisSpec(size("startPadding"), size("endPadding"), size("gutter"), size("cellSize"))
        }
    }
}
