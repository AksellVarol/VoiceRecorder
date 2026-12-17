package com.aksell.voicerecorder
import android.content.Context
object Prefs {
    private fun p(ctx: Context) = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
    fun lang(ctx: Context) = p(ctx).getString("lang", "fa") ?: "fa"
    fun setLang(ctx: Context, v: String) = p(ctx).edit().putString("lang", v).apply()
    fun dark(ctx: Context) = p(ctx).getBoolean("dark", true)
    fun setDark(ctx: Context, v: Boolean) = p(ctx).edit().putBoolean("dark", v).apply()
    fun edgeLight(ctx: Context) = p(ctx).getBoolean("edge", true)
    fun setEdgeLight(ctx: Context, v: Boolean) = p(ctx).edit().putBoolean("edge", v).apply()
    fun vibration(ctx: Context) = p(ctx).getBoolean("vibration", false)
    fun setVibration(ctx: Context, v: Boolean) = p(ctx).edit().putBoolean("vibration", v).apply()
    fun folderUri(ctx: Context) = p(ctx).getString("folder", null)
    fun setFolderUri(ctx: Context, v: String?) = p(ctx).edit().putString("folder", v).apply()
}
object Texts {
    fun t(ctx: Context, fa: String, en: String) = if (Prefs.lang(ctx) == "fa") fa else en
}
