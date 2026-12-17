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
    @Test fun trackerShortPressIsVolume() {
        val t = KeyPressTracker()
        assertTrue(t.onDown(1, 0))
        assertTrue(t.onUp(1))
        assertEquals(0, t.onTimer())
    }
    @Test fun trackerLongPressFiresOnce() {
        val t = KeyPressTracker()
        assertTrue(t.onDown(-1, 0))
        assertFalse(t.onDown(-1, 3)) // key repeats do not reschedule
        assertEquals(-1, t.onTimer())
        assertEquals(0, t.onTimer()) // fires only once
        assertFalse(t.onUp(-1)) // release after long press is not volume
    }
    @Test fun trackerWrongKeyReleaseIgnored() {
        val t = KeyPressTracker()
        assertTrue(t.onDown(1, 0))
        assertFalse(t.onUp(-1))
        assertEquals(1, t.onTimer())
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
