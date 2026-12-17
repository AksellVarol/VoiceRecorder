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
