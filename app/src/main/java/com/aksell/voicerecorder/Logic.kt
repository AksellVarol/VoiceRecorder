package com.aksell.voicerecorder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Pure long-press decision logic, unit-tested. Keys: +1 volume up, -1 volume down. */
object KeyLogic {
    const val LONG_PRESS_MS = 600L
    enum class Action { START, STOP_SAVE, CANCEL, NONE }
    fun onLongPress(key: Int, recording: Boolean, startKey: Int): Action = when {
        !recording -> Action.START
        key == startKey -> Action.STOP_SAVE
        else -> Action.CANCEL
    }
    fun isLongPress(downAtMs: Long, nowMs: Long) = nowMs - downAtMs >= LONG_PRESS_MS
}
object Names {
    fun fileName(now: Date = Date()): String =
        "voice-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(now) + ".m4a"
    fun durationText(seconds: Long): String =
        String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60)
}

/** Tracks one volume-key press. Pure logic, unit-tested. */
class KeyPressTracker {
    var downKey = 0; private set
    var fired = false; private set
    /** Returns true when a long-press timer should be scheduled. */
    fun onDown(key: Int, repeatCount: Int): Boolean {
        if (repeatCount != 0) return false
        downKey = key; fired = false; return true
    }
    /** Long-press timer elapsed: returns the key to trigger, or 0. */
    fun onTimer(): Int {
        if (downKey == 0 || fired) return 0
        fired = true; return downKey
    }
    /** Returns true when this release was a short press (normal volume). */
    fun onUp(key: Int): Boolean {
        val short = !fired && downKey == key
        if (downKey == key) { downKey = 0; fired = false }
        return short
    }
}
