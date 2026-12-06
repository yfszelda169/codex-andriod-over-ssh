package com.codex.remote.ui.layout

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponsiveLayoutTest {
    @Test
    fun widthBreakpointsSeparatePhoneAndTabletLayouts() {
        assertEquals(ResponsiveLayoutMode.COMPACT, responsiveLayoutMode(599.dp))
        assertEquals(ResponsiveLayoutMode.MEDIUM, responsiveLayoutMode(600.dp))
        assertEquals(ResponsiveLayoutMode.MEDIUM, responsiveLayoutMode(839.dp))
        assertEquals(ResponsiveLayoutMode.EXPANDED, responsiveLayoutMode(840.dp))
    }

    @Test
    fun tabletsUsePermanentSidebarWithRoomForConversation() {
        assertFalse(ResponsiveLayoutMode.COMPACT.hasPermanentSidebar)
        assertTrue(ResponsiveLayoutMode.MEDIUM.hasPermanentSidebar)
        assertTrue(ResponsiveLayoutMode.EXPANDED.hasPermanentSidebar)

        assertEquals(252.dp, ResponsiveLayoutMode.MEDIUM.sidebarWidth)
        assertEquals(286.dp, ResponsiveLayoutMode.EXPANDED.sidebarWidth)
    }

    @Test
    fun padThreePaneLayoutStartsAtOneThousandDp() {
        assertFalse(isPadThreePaneWidth(999.dp))
        assertTrue(isPadThreePaneWidth(1000.dp))
        assertEquals(380.dp, PadToolPanelWidth)
        assertEquals(52.dp, PadToolRailWidth)
    }
}
