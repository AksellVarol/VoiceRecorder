package com.aksell.voicerecorder
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private var player: MediaPlayer? = null
    private var playingName: String? = null
    private lateinit var status: TextView
    private lateinit var listBox: LinearLayout
    private val dark get() = Prefs.dark(this)
    private fun bg() = if (dark) Color.rgb(10, 14, 16) else Color.rgb(247, 250, 248)
    private fun fg() = if (dark) Color.rgb(234, 245, 239) else Color.rgb(21, 36, 32)
    private fun accent() = if (dark) Color.rgb(93, 226, 174) else Color.rgb(15, 162, 114)
    private fun t(fa: String, en: String) = Texts.t(this, fa, en)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecorderService.listener = { runOnUiThread { refreshStatus() } }
        buildUi(); requestBasicPermissions()
    }
    override fun onResume() { super.onResume(); refreshStatus(); refreshList() }
    override fun onDestroy() { player?.release(); super.onDestroy() }

    private fun label(text: String, size: Float = 16f, bold: Boolean = false) = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(fg())
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        setPadding(0, 14, 0, 6)
    }
    private fun btn(text: String, click: () -> Unit) = Button(this).apply {
        this.text = text; setOnClickListener { click() }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { setMargins(0, 6, 0, 6) }
    }
    private fun toggle(text: String, value: Boolean, change: (Boolean) -> Unit) = Switch(this).apply {
        this.text = text; isChecked = value; setTextColor(fg()); textSize = 16f
        setPadding(0, 10, 0, 10); setOnCheckedChangeListener { _, v -> change(v) }
    }

    private fun buildUi() {
        val fa = Prefs.lang(this) == "fa"
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(bg())
            setPadding(40, 40, 40, 40)
            layoutDirection = if (fa) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }
        root.addView(label(t("ضبط صدا", "Voice Recorder"), 26f, true))
        status = label("", 18f); status.setTextColor(accent()); root.addView(status)
        root.addView(btn(t("شروع / قطع ضبط", "Start / Stop recording")) {
            if (RecorderService.recording) RecorderService.send(this, RecorderService.ACTION_STOP)
            else RecorderService.send(this, RecorderService.ACTION_START, 1)
        })
        root.addView(label(t(
            "دکمه صدا را نگه دار تا ضبط شروع شود؛ دوباره نگه دار تا قطع و ذخیره شود. دکمه مخالف هنگام ضبط یعنی لغو.",
            "Hold a volume key to start; hold again to stop and save. The opposite key while recording cancels."), 14f))

        root.addView(label(t("دسترسی‌ها", "Permissions"), 20f, true))
        root.addView(btn(t("۱. دسترسی دکمه صدا (Accessibility)", "1. Volume key access (Accessibility)")) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
        root.addView(btn(t("۲. نور دور صفحه (نمایش روی برنامه‌ها)", "2. Edge light (display over apps)")) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName"))) })
        root.addView(btn(t("۳. باتری بدون محدودیت", "3. Battery unrestricted")) {
            val pm = getSystemService(PowerManager::class.java)
            if (pm?.isIgnoringBatteryOptimizations(packageName) != true)
                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName")))
            else Toast.makeText(this, t("قبلاً فعال شده", "Already on"), Toast.LENGTH_SHORT).show()
        })

        root.addView(label(t("تنظیمات", "Settings"), 20f, true))
        root.addView(btn(t("انتخاب پوشه ذخیره", "Choose save folder")) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), 42) })
        root.addView(label(folderText(), 13f))
        root.addView(toggle(t("نور دور صفحه هنگام ضبط", "Edge light while recording"),
            Prefs.edgeLight(this)) { Prefs.setEdgeLight(this, it) })
        root.addView(toggle(t("ویبره", "Vibration"), Prefs.vibration(this)) {
            Prefs.setVibration(this, it) })
        root.addView(toggle(t("تم تیره", "Dark theme"), dark) { Prefs.setDark(this, it); recreate() })
        root.addView(btn(if (fa) "English" else "فارسی") {
            Prefs.setLang(this, if (fa) "en" else "fa"); recreate() })

        root.addView(label(t("ضبط‌ها", "Recordings"), 20f, true))
        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(listBox)
        setContentView(ScrollView(this).apply { setBackgroundColor(bg()); addView(root) })
        refreshStatus(); refreshList()
    }

    private fun folderText(): String {
        val uri = Prefs.folderUri(this)
        return if (uri == null) t("پوشه انتخاب نشده؛ در پوشه خود برنامه ذخیره می‌شود",
            "No folder chosen; saves in the app folder")
        else t("پوشه ذخیره انتخاب شده است", "Save folder is chosen")
    }
    private fun refreshStatus() {
        if (!::status.isInitialized) return
        status.text = if (RecorderService.recording) {
            val secs = (System.currentTimeMillis() - RecorderService.startedAt) / 1000
            t("در حال ضبط ", "Recording ") + Names.durationText(secs)
        } else t("آماده ضبط", "Ready")
        status.gravity = Gravity.START
    }
    private fun refreshList() {
        if (!::listBox.isInitialized) return
        listBox.removeAllViews()
        val items = Store.list(this)
        if (items.isEmpty()) { listBox.addView(label(t("هنوز ضبطی نیست", "No recordings yet"), 14f)); return }
        for (item in items) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 10, 0, 10) }
            row.addView(label(item.name, 15f))
            val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            fun small(text: String, click: () -> Unit) = Button(this).apply {
                this.text = text; setOnClickListener { click() }
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            buttons.addView(small(if (playingName == item.name) t("قطع پخش", "Stop") else t("پخش", "Play")) { play(item) })
            buttons.addView(small(t("اشتراک", "Share")) { share(item) })
            buttons.addView(small(t("حذف", "Delete")) {
                if (Store.delete(this, item)) refreshList()
                else Toast.makeText(this, t("حذف نشد", "Delete failed"), Toast.LENGTH_SHORT).show()
            })
            row.addView(buttons); listBox.addView(row)
        }
    }
    private fun play(item: RecordingItem) {
        if (playingName == item.name) { player?.stop(); player?.release(); player = null; playingName = null; refreshList(); return }
        player?.release()
        player = MediaPlayer().apply {
            setDataSource(this@MainActivity, item.uri); prepare(); start()
            setOnCompletionListener { playingName = null; refreshList() }
        }
        playingName = item.name; refreshList()
    }
    private fun share(item: RecordingItem) {
        val uri = if (item.isDocument) item.uri
            else Uri.parse("content://com.aksell.voicerecorder.files/${item.name}")
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "audio/mp4"; putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(i, item.name))
    }
    private fun requestBasicPermissions() {
        val wanted = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) wanted += Manifest.permission.POST_NOTIFICATIONS
        val missing = wanted.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 7)
    }
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 42 && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            try { contentResolver.takePersistableUriPermission(uri, flags) } catch (e: Exception) { }
            Prefs.setFolderUri(this, uri.toString()); recreate()
        }
    }
}
