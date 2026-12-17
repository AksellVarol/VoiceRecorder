package com.aksell.voicerecorder
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Only intercepts volume keys. Short press = normal volume change.
 * Long press = start/stop recording; opposite button while recording = cancel.
 * Screen content is never read (canRetrieveWindowContent=false).
 *
 * IMPORTANT: key filtering needs BOTH android:canRequestFilterKeyEvents="true"
 * and flagRequestFilterKeyEvents in accessibility_service_config.xml.
 * Without the capability attribute the flag is ignored and onKeyEvent
 * is never called (that was the v0.1.0 bug).
 */
class VolumeKeyService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val tracker = KeyPressTracker()
    private val longPress = Runnable {
        val key = tracker.onTimer()
        if (key != 0) trigger(key)
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onServiceConnected() {
        super.onServiceConnected()
        try {
            val info = serviceInfo ?: AccessibilityServiceInfo()
            info.flags = info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
            serviceInfo = info
        } catch (e: Exception) { Log.e(TAG, "setServiceInfo failed", e) }
        Log.i(TAG, "connected, key filtering requested")
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val key = when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> 1
            KeyEvent.KEYCODE_VOLUME_DOWN -> -1
            else -> return false
        }
        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (tracker.onDown(key, event.repeatCount)) {
                    handler.removeCallbacks(longPress)
                    handler.postDelayed(longPress, KeyLogic.LONG_PRESS_MS)
                }
                return true
            }
            KeyEvent.ACTION_UP -> {
                handler.removeCallbacks(longPress)
                if (tracker.onUp(key)) adjustVolume(key)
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
        Log.i(TAG, "long press key=$key recording=${RecorderService.recording}")
        when (KeyLogic.onLongPress(key, RecorderService.recording, RecorderService.startKey)) {
            KeyLogic.Action.START -> {
                val i = Intent(this, RecordTrampolineActivity::class.java)
                    .putExtra("key", key).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                try { startActivity(i) }
                catch (e: Exception) {
                    Log.e(TAG, "trampoline failed, starting service directly", e)
                    try { RecorderService.send(this, RecorderService.ACTION_START, key) }
                    catch (e2: Exception) { Log.e(TAG, "direct start failed", e2) }
                }
            }
            KeyLogic.Action.STOP_SAVE -> RecorderService.send(this, RecorderService.ACTION_STOP)
            KeyLogic.Action.CANCEL -> RecorderService.send(this, RecorderService.ACTION_CANCEL)
            KeyLogic.Action.NONE -> {}
        }
    }
    companion object { private const val TAG = "VoiceRecorderKeys" }
}
