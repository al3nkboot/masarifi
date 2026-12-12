package com.midroid.masarifi.ui

import com.midroid.masarifi.ui.components.FloatingNavScroll
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 3.2.0: floating bottom nav hides on scroll down and returns on scroll up. */
class FloatingNavScrollTest {

    @Test fun hidesAfterScrollingDownPastThreshold() {
        val nav = FloatingNavScroll(thresholdPx = 48f)
        assertTrue(nav.onScroll(-20f))
        assertTrue(nav.onScroll(-20f))
        assertFalse(nav.onScroll(-20f)) // 60px accumulated
        assertFalse(nav.onScroll(-100f))
    }

    @Test fun returnsAfterScrollingUpPastThreshold() {
        val nav = FloatingNavScroll(thresholdPx = 48f)
        nav.onScroll(-100f)
        assertFalse(nav.visible)
        assertFalse(nav.onScroll(20f))
        assertTrue(nav.onScroll(40f))
    }

    @Test fun directionChangeResetsAccumulation() {
        val nav = FloatingNavScroll(thresholdPx = 48f)
        nav.onScroll(-40f)
        nav.onScroll(10f) // jitter up resets the down accumulation
        assertTrue(nav.onScroll(-40f))
        assertFalse(nav.onScroll(-10f))
    }

    @Test fun showResetsAndZeroDeltasAreIgnored() {
        val nav = FloatingNavScroll(thresholdPx = 48f)
        nav.onScroll(-100f)
        assertFalse(nav.onScroll(0f))
        nav.show()
        assertTrue(nav.visible)
        assertTrue(nav.onScroll(-40f))
    }
}
