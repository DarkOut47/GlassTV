package glasstv.sber

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog

/** Боковая стеклянная шторка в духе tvOS. */
class Sheet(private val ctx: Context, private val title: String) {

    private val col = LinearLayout(ctx)
    private var dialog: AlertDialog? = null

    init {
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(Glass.dp(ctx, 26f).toInt(), Glass.dp(ctx, 22f).toInt(),
            Glass.dp(ctx, 26f).toInt(), Glass.dp(ctx, 18f).toInt())
        col.background = GradientPanel(ctx)
        col.addView(TextView(ctx).apply {
            text = title
            setTextAppearance(R.style.GlassText_Title)
            textSize = 24f
        }, LinearLayout.LayoutParams(-1, -2).also { it.bottomMargin = Glass.dp(ctx, 10f).toInt() })
    }

    fun hint(t: String) = body(t)

    fun body(t: String) {
        col.addView(TextView(ctx).apply {
            text = t
            setTextAppearance(R.style.GlassText_Subtitle)
            setLineSpacing(0f, 1.25f)
        }, LinearLayout.LayoutParams(-1, -2).also { it.bottomMargin = Glass.dp(ctx, 14f).toInt() })
    }

    fun custom(v: View) {
        col.addView(v, LinearLayout.LayoutParams(-1, -2).also { it.bottomMargin = Glass.dp(ctx, 12f).toInt() })
    }

    fun button(label: String, danger: Boolean = false, onClick: () -> Unit) {
        val b = TextView(ctx).apply {
            text = label
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(if (danger) 0xFFFF6B6B.toInt() else ctx.getColor(R.color.txt_primary))
            background = Glass.tile(ctx, false, 16f)
            setPadding(0, Glass.dp(ctx, 13f).toInt(), 0, Glass.dp(ctx, 13f).toInt())
            isFocusable = true
            setOnFocusChangeListener { _, f -> Glass.spring(this, f, 1.04f) }
            setOnClickListener { onClick() }
        }
        col.addView(b, LinearLayout.LayoutParams(-1, -2).also { it.bottomMargin = Glass.dp(ctx, 9f).toInt() })
    }

    fun show() {
        val sv = ScrollView(ctx)
        sv.isVerticalScrollBarEnabled = false
        sv.addView(col)
        val wrap = LinearLayout(ctx)
        wrap.gravity = Gravity.END
        wrap.addView(sv, LinearLayout.LayoutParams(Glass.dp(ctx, 380f).toInt(), -1))
        dialog = AlertDialog.Builder(ctx).setView(wrap).create()
        dialog?.window?.apply {
            setLayout(-1, -1)
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.55f)
        }
        dialog?.show()
        Glass.slideUpIn(col, 40f, 280)
        col.getChildAt(0)?.requestFocus()
    }

    fun dismiss() { dialog?.dismiss() }
}

private class GradientPanel(c: Context) : android.graphics.drawable.GradientDrawable() {
    init {
        cornerRadius = Glass.dp(c, 26f)
        val blur = Prefs.blur.coerceIn(0, 4)
        val a = (0xEC - blur * 0x0C).coerceIn(0xB8, 0xF4)
        setColor(Glass.withAlpha(c.getColor(R.color.sheet_bg), a shr 0 or 0))
        setStroke(Glass.dp(c, 1f).toInt(), Glass.withAlpha(0xFFFFFF, 0x2E))
    }
}
