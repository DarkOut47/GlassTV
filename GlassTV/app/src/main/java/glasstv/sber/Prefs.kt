package glasstv.sber

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import org.json.JSONArray

object Prefs {
    const val THEME_DARK = 0
    const val THEME_LIGHT = 1
    const val THEME_AUTO = 2

    const val SPEED_SLOW = 0
    const val SPEED_NORMAL = 1
    const val SPEED_FAST = 2
    const val SPEED_OFF = 3

    private lateinit var sp: SharedPreferences

    fun init(c: Context) {
        if (!::sp.isInitialized) sp = c.getSharedPreferences("glass", Context.MODE_PRIVATE)
    }

    var themeMode: Int
        get() = sp.getInt("theme", THEME_DARK)
        set(v) = sp.edit().putInt("theme", v).apply()

    var accent: Int
        get() = sp.getInt("accent", 0xFF5AC8FA.toInt())
        set(v) = sp.edit().putInt("accent", v).apply()

    var blur: Int // 0..4
        get() = sp.getInt("blur", 2)
        set(v) = sp.edit().putInt("blur", v).apply()

    var animSpeed: Int
        get() = sp.getInt("anim", SPEED_NORMAL)
        set(v) = sp.edit().putInt("anim", v).apply()

    var clockOn: Boolean
        get() = sp.getBoolean("clock", true)
        set(v) = sp.edit().putBoolean("clock", v).apply()

    var compactRow: Boolean
        get() = sp.getBoolean("compact", false)
        set(v) = sp.edit().putBoolean("compact", v).apply()

    var autostart: Boolean
        get() = sp.getBoolean("autostart", true)
        set(v) = sp.edit().putBoolean("autostart", v).apply()

    var netGuard: Boolean
        get() = sp.getBoolean("netguard", true)
        set(v) = sp.edit().putBoolean("netguard", v).apply()

    var pinned: List<String>
        get() {
            val raw = sp.getString("pinned", null) ?: return defaultPinned()
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { arr.getString(it) }
            } catch (e: Exception) {
                defaultPinned()
            }
        }
        set(v) = sp.edit().putString("pinned", JSONArray(v).toString()).apply()

    private fun defaultPinned(): List<String> = listOf(
        "ru.tvide.yandex", "ru.sberdevices.sberbox.ott", "com.android.tv.settings"
    )

    fun animMul(): Float = when (animSpeed) {
        SPEED_SLOW -> 1.6f
        SPEED_FAST -> 0.55f
        SPEED_OFF -> 0.01f
        else -> 1.0f
    }

    fun applyThemeDelegate() {
        AppCompatDelegate.setDefaultNightMode(
            when (themeMode) {
                THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                THEME_AUTO -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                else -> AppCompatDelegate.MODE_NIGHT_YES
            }
        )
    }
}
