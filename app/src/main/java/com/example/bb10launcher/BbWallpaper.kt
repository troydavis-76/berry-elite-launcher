package com.example.bb10launcher

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.Log
import com.example.bb10launcher.data.LauncherPrefs

/** Fond sombre maison (dégradé anthracite + halo bleu discret), posé une seule fois sur accueil et verrouillage. */
object BbWallpaper {

    /** Un coloris de fond : haut du dégradé, milieu, couleur du halo (RGB). */
    data class Theme(
        val name: String,
        val top: Int,
        val mid: Int,
        val glow: Int,
        val light: Boolean = false,
        val bottom: Int = 0xFF000000.toInt()
    )

    /** Vrai quand le fond posé est clair (ou une photo) : le launcher assombrit un peu plus pour garder les textes lisibles. */
    val lightWallpaper = androidx.compose.runtime.mutableStateOf(false)

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE)
        lightWallpaper.value = prefs.getBoolean(KEY_LIGHT, false)
    }

    fun markCustomWallpaper(context: Context) {
        context.getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_LIGHT, true).putInt(KEY_THEME, -1).apply()
        lightWallpaper.value = true
    }

    val themes = listOf(
        Theme("Anthracite", 0xFF1C2026.toInt(), 0xFF0B0D10.toInt(), 0x00A8E8),
        Theme("Bleu nuit", 0xFF10264A.toInt(), 0xFF060F1F.toInt(), 0x2E8BFF),
        Theme("Émeraude", 0xFF0E2E25.toInt(), 0xFF06130F.toInt(), 0x00C98D),
        Theme("Bordeaux", 0xFF3A111D.toInt(), 0xFF16070B.toInt(), 0xE53950),
        Theme("Violet", 0xFF29174A.toInt(), 0xFF0F0A1C.toInt(), 0x9B6BFF),
        Theme("Graphite", 0xFF2C2C2C.toInt(), 0xFF121212.toInt(), 0xCFCFCF),
        Theme("Ambre", 0xFF38260B.toInt(), 0xFF150F05.toInt(), 0xFFA726),
        Theme("Pétrole", 0xFF0C2D34.toInt(), 0xFF051316.toInt(), 0x00BCD4),
        // Coloris clairs
        Theme("Perle", 0xFFF1F3F6.toInt(), 0xFFC9CED6.toInt(), 0xFFFFFF, true, 0xFF8A919C.toInt()),
        Theme("Ciel", 0xFFD6ECFB.toInt(), 0xFF93BEDF.toInt(), 0xFFFFFF, true, 0xFF4F7FA6.toInt()),
        Theme("Menthe", 0xFFDAF3E8.toInt(), 0xFF95D1B8.toInt(), 0xFFFFFF, true, 0xFF4E9479.toInt()),
        Theme("Sable", 0xFFF4EAD6.toInt(), 0xFFD3BE97.toInt(), 0xFFFFFF, true, 0xFF96805A.toInt()),
        Theme("Lavande", 0xFFE8DFF7.toInt(), 0xFFB6A4DA.toInt(), 0xFFFFFF, true, 0xFF7562A3.toInt()),
        Theme("Rose", 0xFFF9DEE5.toInt(), 0xFFD8A0AE.toInt(), 0xFFFFFF, true, 0xFF9E6271.toInt())
    )

    const val TARGET_HOME = 0
    const val TARGET_LOCK = 1
    const val TARGET_BOTH = 2

    fun selectedTheme(context: Context): Int =
        context.getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_THEME, 0)

    /** Pose le coloris choisi sur l'accueil, le verrouillage ou les deux. */
    fun applyTheme(context: Context, index: Int, target: Int, onDone: (Boolean) -> Unit = {}) {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE)
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        Thread {
            val ok = try {
                val wm = WallpaperManager.getInstance(app)
                val metrics = app.resources.displayMetrics
                val bmp = render(metrics.widthPixels, metrics.heightPixels, themes[index.coerceIn(themes.indices)])
                val flags = when (target) {
                    TARGET_HOME -> WallpaperManager.FLAG_SYSTEM
                    TARGET_LOCK -> WallpaperManager.FLAG_LOCK
                    else -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                }
                wm.setBitmap(bmp, null, true, flags)
                val light = themes[index.coerceIn(themes.indices)].light
                if (target != TARGET_LOCK) main.post { lightWallpaper.value = light }
                prefs.edit().putInt(KEY_THEME, index).apply {
                    if (target != TARGET_LOCK) putBoolean(KEY_LIGHT, light)
                }.putBoolean(LauncherPrefs.KEY_WALLPAPER_APPLIED, true).apply()
                true
            } catch (e: Exception) {
                Log.w("BB10Wallpaper", "wallpaper theme failed: ${e.message}", e)
                false
            }
            main.post { onDone(ok) }
        }.start()
    }

    private const val KEY_THEME = "bb_wallpaper_theme"
    private const val KEY_LIGHT = "bb_wallpaper_light"

    fun applyOnce(context: Context, force: Boolean = false) {
        val prefs = context.getSharedPreferences(LauncherPrefs.PREFS_NAME, Context.MODE_PRIVATE)
        if (!force && prefs.getBoolean(LauncherPrefs.KEY_WALLPAPER_APPLIED, false)) return
        Thread {
            try {
                val wm = WallpaperManager.getInstance(context)
                val metrics = context.resources.displayMetrics
                val bmp = render(metrics.widthPixels, metrics.heightPixels)
                wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                prefs.edit().putBoolean(LauncherPrefs.KEY_WALLPAPER_APPLIED, true).apply()
            } catch (e: Exception) {
                Log.w("BB10Wallpaper", "wallpaper failed: ${e.message}", e)
            }
        }.start()
    }

    fun render(w: Int, h: Int, theme: Theme = themes[0]): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val base = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(theme.top, theme.mid, theme.bottom),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), base)
        val glow = Paint().apply {
            shader = RadialGradient(
                w * 0.5f, h * 1.05f, w * 0.9f,
                intArrayOf(0x40000000 or theme.glow, theme.glow and 0x00FFFFFF),
                null,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glow)
        // Fines lignes diagonales très discrètes
        val line = Paint().apply {
            color = if (theme.light) 0x0F000000 else 0x0AFFFFFF
            strokeWidth = 2f
            isAntiAlias = true
        }
        var x = -h.toFloat()
        while (x < w) {
            c.drawLine(x, h.toFloat(), x + h * 0.6f, 0f, line)
            x += w / 6f
        }
        return bmp
    }
}
