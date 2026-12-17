package com.aksell.voicerecorder
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Only intercepts volume keys. Short press = normal volume change.
 * Long press = start/stop recording; opposite button while recording = cancel.
 * Screen content is never read (canRetrieveWindowContent=false).
 */
class VolumeKeyService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var downKey = 0; private var downAt = 0L; private var fired = false
    private val longPress = Runnable {
        if (downKey != 0 && !fired) { fired = true; trigger(downKey) }
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val key = when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> 1
            KeyEvent.KEYCODE_VOLUME_DOWN -> -1
            else -> return false
        }
        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount == 0) {
                    downKey = key; downAt = System.currentTimeMillis(); fired = false
                    handler.postDelayed(longPress, KeyLogic.LONG_PRESS_MS)
                }
                return true // consumed; short press replays volume on release
            }
            KeyEvent.ACTION_UP -> {
                handler.removeCallbacks(longPress)
                if (!fired && downKey == key) adjustVolume(key)
                downKey = 0; fired = false
                return true
            }
        }
        return false
    }

    private fun adjustVolume(key: Int) {
        val am = getSystemService(AudioManager::class.java) ?: return
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
            if (key > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI)
    }

    private fun trigger(key: Int) {
        when (KeyLogic.onLongPress(key, RecorderService.recording, RecorderService.startKey)) {
            KeyLogic.Action.START -> {
                // Visible trampoline over the lock screen so the microphone
                // foreground service may start; it finishes immediately.
                val i = Intent(this, RecordTrampolineActivity::class.java)
                    .putExtra("key", key).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                try { startActivity(i) } catch (e: Exception) { RecorderService.send(this, RecorderService.ACTION_START, key) }
            }
            KeyLogic.Action.STOP_SAVE -> RecorderService.send(this, RecorderService.ACTION_STOP)
            KeyLogic.Action.CANCEL -> RecorderService.send(this, RecorderService.ACTION_CANCEL)
            KeyLogic.Action.NONE -> {}
        }
    }
}
