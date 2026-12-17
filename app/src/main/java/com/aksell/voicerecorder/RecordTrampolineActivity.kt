package com.aksell.voicerecorder
import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.TextView

/**
 * Visible (also over the lock screen) while the microphone foreground
 * service starts. Microphone is a while-in-use permission on Android 14+,
 * so this activity must stay in the foreground until recording has
 * actually started; finishing immediately (v0.1.0) could make the
 * service start fail or record silence.
 */
class RecordTrampolineActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var waited = 0
    private val check = object : Runnable {
        override fun run() {
            waited += 100
            if (RecorderService.recording || waited >= 3000) finish()
            else handler.postDelayed(this, 100)
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply {
            text = Texts.t(this@RecordTrampolineActivity,
                "در حال شروع ضبط…", "Starting recording…")
            textSize = 20f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setBackgroundColor(Color.argb(160, 0, 0, 0))
        }
        setContentView(tv)
        try {
            RecorderService.send(this, RecorderService.ACTION_START,
                intent.getIntExtra("key", 0))
        } catch (e: Exception) {
            tv.text = Texts.t(this, "ضبط شروع نشد: ", "Recording failed: ") +
                (e.message ?: e.javaClass.simpleName)
            handler.postDelayed({ finish() }, 2500)
            return
        }
        handler.postDelayed(check, 100)
    }
    override fun onDestroy() { handler.removeCallbacks(check); super.onDestroy() }
}
