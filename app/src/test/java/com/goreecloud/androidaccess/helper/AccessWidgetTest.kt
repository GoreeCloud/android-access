package com.goreecloud.androidaccess.helper

import org.junit.Assert.assertEquals
import org.junit.Test

class AccessWidgetTest {
    @Test fun realAccessIsNeverHidden() {
        for (setUp in listOf(true, false)) {
            assertEquals(WidgetState.RUNNING, widgetState(setUp, HelperPhase.RUNNING))
            assertEquals(WidgetState.WAITING, widgetState(setUp, HelperPhase.WAITING))
        }
    }

    @Test fun aCodeOnTheScreenIsNotAccess() {
        assertEquals(WidgetState.NOTHING, widgetState(true, HelperPhase.OFFERED))
        assertEquals(WidgetState.NOTHING, widgetState(true, HelperPhase.IDLE))
        assertEquals(WidgetState.NOT_SET_UP, widgetState(false, HelperPhase.IDLE))
    }

    @Test fun theLargestSizeThatFitsIsUsed() {
        assertEquals(WidgetSize.WIDE, widgetSize(342, 164))
        assertEquals("Stop everything would be cut here", WidgetSize.SMALL, widgetSize(270, 164))
        assertEquals(WidgetSize.SMALL, widgetSize(164, 164))
        assertEquals(WidgetSize.LONG, widgetSize(342, 76))
        assertEquals("the word left would be squeezed here", WidgetSize.SLIM, widgetSize(266, 76))
        assertEquals(WidgetSize.NARROW, widgetSize(230, 76))
        assertEquals(WidgetSize.TINY, widgetSize(120, 60))
        assertEquals(WidgetSize.TINY, widgetSize(0, 0))
    }
}
