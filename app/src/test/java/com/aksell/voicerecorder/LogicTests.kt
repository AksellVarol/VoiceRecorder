package com.aksell.voicerecorder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class LogicTests {
    @Test fun longPressStartsWhenIdle() {
        assertEquals(KeyLogic.Action.START, KeyLogic.onLongPress(1, false, 0))
        assertEquals(KeyLogic.Action.START, KeyLogic.onLongPress(-1, false, 0))
    }
    @Test fun sameKeyStopsAndSaves() {
        assertEquals(KeyLogic.Action.STOP_SAVE, KeyLogic.onLongPress(1, true, 1))
        assertEquals(KeyLogic.Action.STOP_SAVE, KeyLogic.onLongPress(-1, true, -1))
    }
    @Test fun oppositeKeyCancels() {
        assertEquals(KeyLogic.Action.CANCEL, KeyLogic.onLongPress(-1, true, 1))
        assertEquals(KeyLogic.Action.CANCEL, KeyLogic.onLongPress(1, true, -1))
    }
    @Test fun longPressThreshold() {
        assertFalse(KeyLogic.isLongPress(1000, 1500))
        assertTrue(KeyLogic.isLongPress(1000, 1600))
    }
    @Test fun fileNameShape() {
        val cal = Calendar.getInstance().apply { set(2026, 11, 17, 15, 48, 10) }
        assertEquals("voice-20261217-154810.m4a", Names.fileName(cal.time))
    }
    @Test fun durationText() {
        assertEquals("00:00", Names.durationText(0))
        assertEquals("01:05", Names.durationText(65))
        assertEquals("61:01", Names.durationText(3661))
    }
}
