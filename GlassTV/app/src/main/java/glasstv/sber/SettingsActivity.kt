package glasstv.sber

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(b: Bundle?) {
        Prefs.init(this)
        Prefs.applyThemeDelegate()
        super.onCreate(b)
        setContentView(build())
    }

    private fun build(): View {
        val pad = Glass.dp(this, 30f).toInt()
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(pad, pad, pad, pad)

        col.addView(header(getString(R.string.tab_settings)))

        col.addView(section(getString(R.string.settings_theme)))
        col.addView(choiceRow(themeLabels()[Prefs.themeMode]) { pickTheme() })
        col.addView(section(getString(R.string.settings_accent)))
        col.addView(choiceRow(accentNames()[accentIndex()]) { pickAccent() })
        col.addView(section(getString(R.string.settings_blur)))
        col.addView(choiceRow(blurNames()[Prefs.blur]) { pickBlur() })
        col.addView(section(getString(R.string.settings_anim)))
        col.addView(choiceRow(speedNames()[Prefs.animSpeed]) { pickSpeed() })
        col.addView(toggleRow(getString(R.string.settings_clock), Prefs.clockOn) { v -> Prefs.clockOn = v; recreate() })
        col.addView(toggleRow(getString(R.string.settings_compact), Prefs.compactRow) { v -> Prefs.compactRow = v; recreate() })
        col.addView(toggleRow(getString(R.string.settings_autostart), Prefs.autostart) { v -> Prefs.autostart = v })
        col.addView(actionRow("Сделать GlassTV главным экраном") { askHome() })

        col.addView(section(getString(R.string.settings_net)))
        col.addView(toggleRow(getString(R.string.net_guard), Prefs.netGuard) { v ->
            Prefs.netGuard = v
            if (v) startService(Intent(this, NetGuardService::class.java))
            else stopService(Intent(this, NetGuardService::class.java))
        })
        col.addView(actionRow(getString(R.string.net_ping)) { pingTest() })

        col.addView(section(getString(R.string.settings_clean)))
        for (t in Cleaner.targets) {
            if (!Cleaner.present(this, t.pkg)) continue
            val on = Cleaner.isEnabled(this, t.pkg)
            col.addView(row(
                title = t.title + (if (on) "" else " · отключено"),
                sub = t.note,
                trailing = if (on) getString(R.string.clean_disable) else getString(R.string.clean_enable)
            ) {
                if (!Cleaner.toggle(this, t.pkg, enable = !on)) {
                    toast(getString(R.string.clean_need_write))
                    Cleaner.openAppDetails(this, t.pkg)
                }
                recreate()
            })
        }
        col.addView(actionRow("ADB-команды для полной очистки") { showAdbHelp() })

        col.addView(section(getString(R.string.settings_tips)))
        col.addView(textBlock(getString(R.string.tips_body)))

        val sv = ScrollView(this)
        sv.isVerticalScrollBarEnabled = false
        sv.addView(col)
        return sv
    }

    private fun header(t: String) = TextView(this).apply {
        text = t
        setTextAppearance(R.style.GlassText_Title)
        setPadding(0, 0, 0, Glass.dp(this@SettingsActivity, 16f).toInt())
    }

    private fun section(t: String) = TextView(this).apply {
        text = t.uppercase()
        setTextAppearance(R.style.GlassText_Caption)
        setTextColor(Prefs.accent)
        letterSpacing = 0.08f
        setPadding(Glass.dp(this@SettingsActivity, 4f).toInt(),
            Glass.dp(this@SettingsActivity, 20f).toInt(), 0,
            Glass.dp(this@SettingsActivity, 8f).toInt())
    }

    private fun row(title: String, sub: String?, trailing: String?, onClick: () -> Unit): View {
        val r = LinearLayout(this)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        r.background = Glass.tile(this, false, 18f)
        r.isFocusable = true
        r.setPadding(Glass.dp(this, 18f).toInt(), Glass.dp(this, 14f).toInt(),
            Glass.dp(this, 18f).toInt(), Glass.dp(this, 14f).toInt())
        r.setOnFocusChangeListener { _, f -> Glass.spring(r, f, 1.02f); r.background = Glass.tile(this, f, 18f) }
        r.setOnClickListener { onClick() }
        val txt = LinearLayout(this)
        txt.orientation = LinearLayout.VERTICAL
        txt.addView(TextView(this).apply {
            text = title; textSize = 15f
            setTextColor(getColor(R.color.txt_primary))
        })
        if (sub != null) txt.addView(TextView(this).apply {
            text = sub; textSize = 12f
            setTextColor(getColor(R.color.txt_secondary))
        })
        r.addView(txt, LinearLayout.LayoutParams(0, -2, 1f))
        if (trailing != null) r.addView(TextView(this).apply {
            text = trailing; textSize = 13f
            setTextColor(Prefs.accent)
        })
        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.bottomMargin = Glass.dp(this, 9f).toInt()
        r.layoutParams = lp
        return r
    }

    private fun choiceRow(value: String, onClick: () -> Unit) =
        row(value, null, "Изменить…", onClick)

    private fun toggleRow(title: String, on: Boolean, onChange: (Boolean) -> Unit): View {
        val sw = View(this).apply {
            val size = Glass.dp(context, 22f).toInt()
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(if (on) Prefs.accent else Color.argb(0x33, 255, 255, 255))
                setStroke(Glass.dp(context, 1f).toInt(), Glass.withAlpha(0xFFFFFF, 0x4D))
            }
        }
        val r = row(title, null, null) { onChange(!on) } as LinearLayout
        r.addView(sw)
        return r
    }

    private fun actionRow(title: String, onClick: () -> Unit) = row(title, null, "›", onClick)

    private fun textBlock(t: String) = TextView(this).apply {
        text = t
        setTextAppearance(R.style.GlassText_Subtitle)
        setLineSpacing(0f, 1.35f)
        setPadding(Glass.dp(this@SettingsActivity, 4f).toInt(), 0, 0, Glass.dp(this@SettingsActivity, 12f).toInt())
    }

    private fun themeLabels() = arrayOf(getString(R.string.theme_dark), getString(R.string.theme_light), getString(R.string.theme_auto))
    private fun blurNames() = arrayOf("Выкл", "Слабое", "Среднее", "Сильное", "Максимум")
    private fun speedNames() = arrayOf("Медленно", "Обычно", "Быстро", "Без анимаций")
    private fun accentNames() = ACCENTS.map { it.second }.toTypedArray()
    private fun accentIndex() = ACCENTS.indexOfFirst { it.first == Prefs.accent }.coerceAtLeast(0)

    private fun pickTheme() {
        val cur = Prefs.themeMode
        Prefs.themeMode = (cur + 1) % 3
        Prefs.applyThemeDelegate()
        recreate()
    }

    private fun pickAccent() {
        val items = accentNames()
        AlertDialog.Builder(this)
            .setItems(items) { _, i -> Prefs.accent = ACCENTS[i].first; recreate() }
            .create().show()
    }

    private fun pickBlur() {
        Prefs.blur = (Prefs.blur + 1) % 5
        recreate()
    }

    private fun pickSpeed() {
        Prefs.animSpeed = (Prefs.animSpeed + 1) % 4
        recreate()
    }

    private fun askHome() {
        try {
            val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            startActivity(i)
            toast("Выберите GlassTV → «Всегда»")
        } catch (e: Exception) {
            toast("Откройте Настройки → Приложения → GlassTV → Значения по умолчанию")
        }
    }

    private fun pingTest() {
        Thread {
            val ok = try {
                val u = java.net.URL("https://connectivitycheck.gstatic.com/generate_204")
                val c = u.openConnection() as java.net.HttpURLConnection
                c.connectTimeout = 4000; c.readTimeout = 4000
                val code = c.responseCode
                code in 200..399
            } catch (e: Exception) { false }
            runOnUiThread { toast(if (ok) "Интернет есть ✔" else "Нет соединения с интернетом ✖") }
        }.start()
    }

    private fun showAdbHelp() {
        val sb = StringBuilder("Подключитесь по ADB и выполните:\n\n")
        for (t in Cleaner.targets) sb.append("adb shell pm disable-user --user 0 ${t.pkg}\n")
        sb.append("\nWi-Fi не засыпал:\nadb shell settings put global wifi_sleep_policy 2\n")
        sb.append("\nGlassTV лаунчером по умолчанию:\nadb shell cmd package set-home-activity glasstv.sber/.MainActivity")
        AlertDialog.Builder(this).setTitle("Очистка через ADB").setMessage(sb.toString())
            .setPositiveButton(getString(R.string.ok), null).show()
    }

    private fun toast(t: String) = android.widget.Toast.makeText(this, t, android.widget.Toast.LENGTH_LONG).show()

    companion object {
        val ACCENTS = listOf(
            0xFF5AC8FA.toInt() to "Небо (Apple)",
            0xFFBF5AF2.toInt() to "Фиолет",
            0xFFFF9F0A.toInt() to "Янтарь",
            0xFF30D158.toInt() to "Мята",
            0xFFFF375F.toInt() to "Фуксия",
            0xFFFFD60A.toInt() to "Лимон"
        )
    }
}
