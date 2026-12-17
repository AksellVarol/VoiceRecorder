package com.aksell.voicerecorder
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import java.io.File

class RecorderService : Service() {
    companion object {
        const val ACTION_START = "start"; const val ACTION_STOP = "stop"; const val ACTION_CANCEL = "cancel"
        @Volatile var recording = false; @Volatile var startKey = 0; @Volatile var startedAt = 0L
        var listener: (() -> Unit)? = null
        fun send(ctx: Context, action: String, key: Int = 0) {
            val i = Intent(ctx, RecorderService::class.java).setAction(action).putExtra("key", key)
            if (action == ACTION_START && Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i)
            else ctx.startService(i)
        }
    }
    private var recorder: MediaRecorder? = null
    private var tempFile: File? = null
    private lateinit var edge: EdgeLight
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() { if (recording) { notifyOngoing(); handler.postDelayed(this, 1000) } }
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onCreate() { super.onCreate(); edge = EdgeLight(this); makeChannels() }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> if (!recording) start(intent.getIntExtra("key", 0))
            ACTION_STOP -> finish(save = true)
            ACTION_CANCEL -> finish(save = false)
        }
        return START_NOT_STICKY
    }

    private fun start(key: Int) {
        var r: MediaRecorder? = null
        try {
            if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED)
                throw SecurityException("microphone permission not granted")
            // Foreground FIRST, microphone second: on Android 14+ a
            // microphone FGS must be promoted while the app is visible,
            // and the mic may only be opened after that.
            startedAt = System.currentTimeMillis()
            val n = ongoingNotification()
            if (Build.VERSION.SDK_INT >= 29)
                startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            else startForeground(1, n)
            val file = File(cacheDir, Names.fileName())
            @Suppress("DEPRECATION") r = MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(128000); r.setAudioSamplingRate(44100)
            r.setOutputFile(file.absolutePath); r.prepare(); r.start()
            recorder = r; tempFile = file; recording = true; startKey = key
            edge.show(); handler.post(ticker); buzz(60)
            notifyEvent(2, Texts.t(this, "ضبط شروع شد", "Recording started"),
                Texts.t(this, "برای قطع، دکمه صدا را نگه دار", "Hold the volume key to stop"))
            android.util.Log.i("VoiceRecorder", "recording started key=$key")
        } catch (e: Exception) {
            android.util.Log.e("VoiceRecorder", "start failed", e)
            recording = false; startedAt = 0L
            try { r?.release() } catch (ignored: Exception) { }
            recorder = null
            try { stopForeground(STOP_FOREGROUND_REMOVE) } catch (ignored: Exception) { }
            notifyEvent(3, Texts.t(this, "ضبط شروع نشد", "Recording failed"),
                e.javaClass.simpleName + ": " + (e.message ?: ""))
            stopSelf()
        }
        listener?.invoke()
    }

    private fun finish(save: Boolean) {
        if (!recording) { stopSelf(); return }
        recording = false; handler.removeCallbacks(ticker); edge.hide()
        try { recorder?.stop() } catch (e: Exception) { }
        recorder?.release(); recorder = null
        val file = tempFile; tempFile = null
        if (file != null) {
            if (save) {
                val inChosen = Store.saveToChosenFolder(this, file)
                val where = if (inChosen != null)
                    Texts.t(this, "در پوشه انتخابی ذخیره شد: ", "Saved in chosen folder: ") + inChosen
                else {
                    val dest = File(Store.fallbackDir(this), file.name)
                    try { file.copyTo(dest, overwrite = true); file.delete() } catch (e: Exception) { }
                    Texts.t(this, "ذخیره شد: ", "Saved: ") + dest.name
                }
                notifyEvent(4, Texts.t(this, "ضبط تمام شد", "Recording finished"), where)
            } else {
                file.delete()
                notifyEvent(5, Texts.t(this, "ضبط لغو شد", "Recording cancelled"),
                    Texts.t(this, "فایل ذخیره نشد", "File was not saved"))
            }
        }
        buzz(if (save) 120 else 200)
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); listener?.invoke()
    }

    private fun buzz(ms: Long) {
        if (!Prefs.vibration(this)) return
        try {
            val v = getSystemService(Vibrator::class.java)
            v?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (e: Exception) { }
    }

    private fun makeChannels() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel("rec", "Recording", NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel("events", "Events", NotificationManager.IMPORTANCE_DEFAULT))
    }
    private fun pending(action: String, code: Int): PendingIntent {
        val i = Intent(this, RecorderService::class.java).setAction(action)
        return PendingIntent.getService(this, code, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
    private fun ongoingNotification(): Notification {
        val secs = if (startedAt == 0L) 0 else (System.currentTimeMillis() - startedAt) / 1000
        val open = PendingIntent.getActivity(this, 9, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, "rec")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(Texts.t(this, "در حال ضبط ", "Recording ") + Names.durationText(secs))
            .setContentText(Texts.t(this, "دکمه صدا را نگه دار تا قطع شود", "Hold volume key to stop"))
            .setContentIntent(open).setOngoing(true)
            .addAction(Notification.Action.Builder(null, Texts.t(this, "قطع و ذخیره", "Stop & save"), pending(ACTION_STOP, 1)).build())
            .addAction(Notification.Action.Builder(null, Texts.t(this, "لغو", "Cancel"), pending(ACTION_CANCEL, 2)).build())
            .build()
    }
    private fun notifyOngoing() {
        getSystemService(NotificationManager::class.java)?.notify(1, ongoingNotification())
        listener?.invoke()
    }
    private fun notifyEvent(id: Int, title: String, text: String) {
        val n = Notification.Builder(this, "events")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(title).setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text)).setAutoCancel(true).build()
        getSystemService(NotificationManager::class.java)?.notify(id, n)
    }
    override fun onDestroy() { edge.hide(); handler.removeCallbacks(ticker); super.onDestroy() }
}
