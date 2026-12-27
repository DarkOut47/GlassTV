package glasstv.sber

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var clockTv: TextView
    private lateinit var greetTv: TextView
    private lateinit var rowPinned: LinearLayout
    private lateinit var rowAll: LinearLayout
    private lateinit var searchBox: EditText
    private lateinit var chipsRow: LinearLayout
    private var lastBack = 0L
    private var allEntries: List<AppEntry> = emptyList()

    private val timeTick = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) { updateClock() }
    }

    override fun onCreate(b: Bundle?) {
        Prefs.init(this)
        Prefs.applyThemeDelegate()
        super.onCreate(b)
        if (Prefs.netGuard) startService(Intent(this, NetGuardService::class.java))
        setContentView(buildUi())
        reload()
        updateClock()
    }

    private fun buildUi(): View {
        val pad = Glass.dp(this, 28f).toInt()
        val fl = FrameLayout(this)

        val wall = ImageView(this)
        wall.scaleType = ImageView.ScaleType.CENTER_CROP
        wall.setImageResource(R.drawable.bg_wallpaper)
        fl.addView(wall, FrameLayout.LayoutParams(-1, -1))
        drift(wall)

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(pad, pad, pad, (pad * 0.6f).toInt())
        fl.addView(col, FrameLayout.LayoutParams(-1, -1))

        // верхняя панель
        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL

        val left = LinearLayout(this)
        left.orientation = LinearLayout.VERTICAL
        clockTv = TextView(this).apply {
            setTextColor(getColor(R.color.txt_primary)); textSize = 15f; alpha = 0.75f
        }
        greetTv = TextView(this).apply { setTextAppearance(R.style.GlassText_Title) }
        left.addView(clockTv)
        left.addView(greetTv)
        top.addView(left, LinearLayout.LayoutParams(0, -2, 1f))

        searchBox = EditText(this).apply {
            hint = getString(R.string.search_hint)
            setHintTextColor(getColor(R.color.txt_secondary))
            setTextColor(getColor(R.color.txt_primary))
            background = Glass.tile(this@MainActivity, false, 18f)
            isSingleLine = true
            textSize = 14f
            val px = Glass.dp(context, 16f).toInt(); val py = Glass.dp(context, 10f).toInt()
            setPadding(px, py, px, py)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { filter(s?.toString() ?: "") }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        val slp = LinearLayout.LayoutParams(Glass.dp(this, 250f).toInt(), -2)
        slp.marginEnd = Glass.dp(this, 14f).toInt()
        top.addView(searchBox, slp)

        chipsRow = LinearLayout(this)
        chipsRow.orientation = LinearLayout.HORIZONTAL
        for ((idx, t) in listOf(getString(R.string.tab_home), getString(R.string.tab_live),
                                getString(R.string.tab_apps), getString(R.string.tab_settings)).withIndex()) {
            val c = chip(t, idx == 0)
            c.setOnClickListener { focusSection(idx) }
            val lp = LinearLayout.LayoutParams(-2, -2)
            lp.marginEnd = Glass.dp(this, 8f).toInt()
            chipsRow.addView(c, lp)
        }
        top.addView(chipsRow, LinearLayout.LayoutParams(-2, -2))
        col.addView(top, LinearLayout.LayoutParams(-1, -2))

        // ряд «Мои приложения» (крупная полка tvOS) + кнопка добавить
        rowPinned = stripRow(getString(R.string.row_my), big = true)
        val lpPin = LinearLayout.LayoutParams(-1, -2)
        lpPin.topMargin = Glass.dp(this, 22f).toInt()
        col.addView(rowPinned.parent as View, lpPin)

        rowAll = stripRow(getString(R.string.row_all), big = false)
        val lpAll = LinearLayout.LayoutParams(-1, -2)
        lpAll.topMargin = Glass.dp(this, 18f).toInt()
        col.addView(rowAll.parent as View, lpAll)

        return fl
    }

    private fun drift(v: View) {
        v.scaleX = 1f; v.scaleY = 1f
        v.animate().scaleX(1.05f).scaleY(1.05f).setDuration(36_000).withEndAction {
            v.animate().scaleX(1f).scaleY(1f).setDuration(36_000).withEndAction { drift(v) }.start()
        }.start()
    }

    private fun chip(text: String, activeNow: Boolean): TextView {
        val c = TextView(this).apply {
            text = this@MainActivity.let { text }
            textSize = 13f
            setTextColor(getColor(R.color.txt_primary))
            val px = Glass.dp(context, 14f).toInt(); val py = Glass.dp(context, 8f).toInt()
            setPadding(px, py, px, py)
            isFocusable = true
            paintChip(this, activeNow)
            setOnFocusChangeListener { _, f -> alpha = if (f) 1f else 0.7f }
        }
        return c
    }

    private fun paintChip(c: TextView, active: Boolean) {
        val ctx = this
        c.background = if (active) android.graphics.drawable.GradientDrawable().apply {
            cornerRadius = Glass.dp(ctx, 14f)
            setColor(Glass.withAlpha(Prefs.accent, 0x33))
            setStroke(Glass.dp(ctx, 1f).toInt(), Glass.withAlpha(Prefs.accent, 0xAA))
        } else Glass.tile(ctx, false, 14f)
    }

    private fun focusSection(idx: Int) {
        when (idx) {
            0 -> rowPinned.getChildAt(0)?.requestFocus()
            1 -> openLive()
            2 -> rowAll.getChildAt(0)?.requestFocus()
            3 -> startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    private fun openLive() {
        val ott = Apps.byPkgs(this, listOf("ru.sberdevices.sberbox.ott", "tv.sber.sberbox")).firstOrNull()
        if (ott != null && Apps.open(this, ott)) return
        toast("Раздел «Каналы»: закрепите IPTV/OTT-плеер через «Добавить приложение»")
    }

    /** возвращает полоску тайлов; parent — строка с заголовком */
    private fun stripRow(title: String, big: Boolean): LinearLayout {
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        val header = TextView(this).apply {
            text = title
            setTextAppearance(R.style.GlassText_RowHeader)
        }
        val hm = LinearLayout.LayoutParams(-2, -2)
        hm.bottomMargin = Glass.dp(this, 8f).toInt()
        wrap.addView(header, hm)

        val scroll = HorizontalScrollView(this)
        scroll.isHorizontalScrollBarEnabled = false
        val strip = LinearLayout(this)
        strip.orientation = LinearLayout.HORIZONTAL
        scroll.addView(strip)
        wrap.addView(scroll, LinearLayout.LayoutParams(-1, -2))
        strip.tag = big
        rowWrap = wrap
        return strip
    }

    private fun bindRow(strip: LinearLayout, entries: List<AppEntry>, mode: Int) {
        // mode: 0 = pinned (+add, long-press remove), 1 = all (+add at end), 2 = picker
        strip.removeAllViews()
        val big = strip.tag == true
        if (mode == 0) strip.addView(tile(strip, AppEntry("+", getString(R.string.add_app), null, null, false, true), mode, big))
        for (e in entries) strip.addView(tile(strip, e, mode, big))
        if (mode != 0 && entries.isEmpty()) {
            strip.addView(TextView(this).apply {
                text = getString(R.string.empty_row)
                setTextColor(getColor(R.color.txt_secondary)); textSize = 13f
            })
        }
    }

    private fun tile(strip: LinearLayout, e: AppEntry, mode: Int, big: Boolean): View {
        val plus = e.pkg == "+"
        val w = if (big) (if (Prefs.compactRow) 118f else 150f) else (if (Prefs.compactRow) 96f else 118f)
        val h = if (big) w * 0.62f else w * 0.78f

        val cell = LinearLayout(this)
        cell.orientation = LinearLayout.VERTICAL
        cell.gravity = Gravity.CENTER_HORIZONTAL
        val lp = LinearLayout.LayoutParams(Glass.dp(this, w).toInt(), Glass.dp(this, h + 26f).toInt())
        lp.marginEnd = Glass.dp(this, 12f).toInt()
        cell.layoutParams = lp

        val box = FrameLayout(this)
        box.background = Glass.tile(this, false, 22f)
        box.clipToOutline = true
        val img = ImageView(this)
        img.scaleType = ImageView.ScaleType.FIT_CENTER
        val iconSize = Glass.dp(this, if (big) 44f else 36f).toInt()
        val blp = FrameLayout.LayoutParams(iconSize, iconSize)
        blp.gravity = Gravity.CENTER
        if (plus) {
            img.setImageResource(R.drawable.ic_add)
            img.setColorFilter(Prefs.accent)
        } else img.setImageDrawable(e.icon)
        box.addView(img, blp)
        cell.addView(box, LinearLayout.LayoutParams(-1, 0, 1f))

        val label = TextView(this).apply {
            text = e.label
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextAppearance(R.style.GlassText_Caption)
            gravity = Gravity.CENTER
            setPadding(Glass.dp(this@MainActivity, 4f).toInt(), Glass.dp(this@MainActivity, 6f).toInt(), 0, 0)
        }
        cell.addView(label, LinearLayout.LayoutParams(-1, -2))

        cell.isFocusable = true
        cell.setOnFocusChangeListener { _, f ->
            Glass.spring(cell, f, if (big) 1.12f else 1.08f)
            box.background = Glass.tile(this@MainActivity, f, 22f)
            label.setTextColor(if (f) Prefs.accent else getColor(R.color.txt_primary))
        }
        cell.setOnClickListener {
            when {
                plus -> showPicker()
                mode == 2 -> { addToPinned(e); }
                !Apps.open(this, e) -> toast("${e.label}: не удалось запустить")
            }
        }
        cell.setOnLongClickListener {
            if (mode == 0 && !plus) confirmRemove(e) else if (!plus) infoSheet(e)
            true
        }
        return cell
    }

    private fun addToPinned(e: AppEntry) {
        if (!Prefs.pinned.contains(e.pkg)) Prefs.pinned = Prefs.pinned + e.pkg
        reload()
        toast("«${e.label}» добавлен на главную")
        rowPinned.getChildAt(if (Prefs.pinned.size >= 1) Prefs.pinned.size else 0)?.requestFocus()
    }

    private fun confirmRemove(e: AppEntry) {
        val sheet = Sheet(this, e.label)
        sheet.body("Убрать «${e.label}» с главной? Приложение останется в системе.")
        sheet.button(getString(R.string.remove), danger = true) {
            Prefs.pinned = Prefs.pinned.filter { it != e.pkg }
            reload(); sheet.dismiss()
        }
        sheet.button(getString(R.string.info)) { sheet.dismiss(); infoSheet(e) }
        sheet.button(getString(R.string.cancel)) { sheet.dismiss() }
        sheet.show()
    }

    private fun infoSheet(e: AppEntry) {
        val sheet = Sheet(this, e.label)
        sheet.body("Пакет: ${e.pkg}\nСистемное: ${if (e.system) "да" else "нет"}\n\nЗдесь можно остановить приложение, очистить кэш или удалить обновления через настройки Android.")
        sheet.button(getString(R.string.open)) { sheet.dismiss(); Apps.open(this, e) }
        sheet.button("Открыть в настройках") { sheet.dismiss(); Cleaner.openAppDetails(this, e.pkg) }
        sheet.button(getString(R.string.cancel)) { sheet.dismiss() }
        sheet.show()
    }

    private fun showPicker() {
        val sheet = Sheet(this, getString(R.string.add_app))
        sheet.hint(getString(R.string.add_app_hint))
        val q = EditText(this).apply {
            hint = getString(R.string.search_hint)
            setTextColor(getColor(R.color.txt_primary))
            setHintTextColor(getColor(R.color.txt_secondary))
            background = Glass.tile(this@MainActivity, false, 14f)
            val px = Glass.dp(context, 12f).toInt(); val py = Glass.dp(context, 8f).toInt()
            setPadding(px, py, px, py)
        }
        val pickerStrip = LinearLayout(this)
        pickerStrip.orientation = LinearLayout.HORIZONTAL
        pickerStrip.tag = false
        val pScroll = HorizontalScrollView(this)
        pScroll.isHorizontalScrollBarEnabled = false
        pScroll.addView(pickerStrip)
        fun fill(f: String) {
            val lf = f.lowercase(Locale.getDefault())
            val list = allEntries.filter { !Prefs.pinned.contains(it.pkg) &&
                    (lf.isEmpty() || it.label.lowercase().contains(lf) || it.pkg.lowercase().contains(lf)) }
            bindRow(pickerStrip, list.take(50), mode = 2)
        }
        fill("")
        q.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { fill(s?.toString() ?: "") }
            override fun afterTextChanged(s: Editable?) {}
        })
        sheet.custom(q)
        sheet.custom(pScroll)
        sheet.button(getString(R.string.close)) { sheet.dismiss() }
        sheet.show()
    }

    private fun reload() {
        allEntries = Apps.loadAll(this)
        bindRow(rowPinned, Apps.byPkgs(this, Prefs.pinned), mode = 0)
        bindRow(rowAll, allEntries.filter { !it.system || it.pkg.startsWith("com.google") }.take(60), mode = 1)
    }

    private fun filter(q: String) {
        if (q.isBlank()) { reload(); return }
        val lq = q.lowercase(Locale.getDefault())
        bindRow(rowAll, allEntries.filter {
            it.label.lowercase().contains(lq) || it.pkg.lowercase().contains(lq)
        }.take(60), mode = 1)
    }

    private fun updateClock() {
        if (!Prefs.clockOn) { clockTv.text = ""; return }
        clockTv.text = SimpleDateFormat("HH:mm · d MMMM", Locale("ru")).format(Calendar.getInstance().time)
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        greetTv.text = getString(
            when (h) { in 5..11 -> R.string.greet_morning; in 12..17 -> R.string.greet_day;
                in 18..22 -> R.string.greet_evening; else -> R.string.greet_night }
        )
    }

    override fun onResume() {
        super.onResume()
        registerReceiver(timeTick, IntentFilter(Intent.ACTION_TIME_TICK))
        reload(); updateClock()
    }

    override fun onPause() {
        super.onPause()
        try { unregisterReceiver(timeTick) } catch (_: Exception) {}
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            val now = System.currentTimeMillis()
            if (now - lastBack < 2200) { moveTaskToBack(true); return true }
            lastBack = now
            toast("Ещё раз — свернуть (GlassTV останется лаунчером)")
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun toast(t: String) = android.widget.Toast.makeText(this, t, android.widget.Toast.LENGTH_SHORT).show()
}
