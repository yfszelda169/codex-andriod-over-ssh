package com.codex.remote.ui.layout

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val CompactWidthBreakpoint = 600.dp
internal val ExpandedWidthBreakpoint = 840.dp
internal val PadThreePaneBreakpoint = 1000.dp

internal enum class ResponsiveLayoutMode {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

internal fun responsiveLayoutMode(width: Dp): ResponsiveLayoutMode = when {
    width >= ExpandedWidthBreakpoint -> ResponsiveLayoutMode.EXPANDED
    width >= CompactWidthBreakpoint -> ResponsiveLayoutMode.MEDIUM
    else -> ResponsiveLayoutMode.COMPACT
}

internal val ResponsiveLayoutMode.hasPermanentSidebar: Boolean
    get() = this != ResponsiveLayoutMode.COMPACT

internal val ResponsiveLayoutMode.sidebarWidth: Dp
    get() = when (this) {
        ResponsiveLayoutMode.COMPACT -> 0.dp
        ResponsiveLayoutMode.MEDIUM -> 252.dp
        ResponsiveLayoutMode.EXPANDED -> 286.dp
    }

internal fun isPadThreePaneWidth(width: Dp): Boolean = width >= PadThreePaneBreakpoint

internal val PadToolPanelWidth: Dp = 380.dp
internal val PadToolRailWidth: Dp = 52.dp
