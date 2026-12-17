package com.aksell.voicerecorder
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Build
import android.provider.Settings
import android.view.View
import android.view.WindowManager

/** Glowing border around the screen edges while recording (instead of vibration). */
class EdgeLight(private val ctx: Context) {
    private var view: View? = null
    fun show() {
        if (view != null || !Prefs.edgeLight(ctx)) return
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(ctx)) return
        val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val v = object : View(ctx) {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = 14f; color = Color.rgb(93, 226, 174)
                setShadowLayer(28f, 0f, 0f, Color.rgb(93, 226, 174))
            }
            override fun onDraw(c: Canvas) {
                val r = RectF(8f, 8f, width - 8f, height - 8f)
                c.drawRoundRect(r, 48f, 48f, paint)
            }
        }
        val type = if (Build.VERSION.SDK_INT >= 26)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
            PixelFormat.TRANSLUCENT)
        try { wm.addView(v, lp); view = v } catch (e: Exception) { view = null }
    }
    fun hide() {
        val v = view ?: return; view = null
        try { (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) }
        catch (e: Exception) { }
    }
}
