package com.aksell.voicerecorder
import android.app.Activity
import android.os.Bundle
class RecordTrampolineActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecorderService.send(this, RecorderService.ACTION_START, intent.getIntExtra("key", 0))
        finish()
    }
}
