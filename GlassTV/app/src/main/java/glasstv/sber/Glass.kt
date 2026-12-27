package glasstv.sber

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator

object Glass {

    fun dp(ctx: Context, v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.resources.displayMetrics)

    /**
     * «Живое стекло»: полупрозрачная заливка + светящаяся обводка.
     * Сила размытия из настроек влияет на плотность подложки и яркость канта.
     */
    fun tile(ctx: Context, focused: Boolean, radiusDp: Float = 22f): GradientDrawable {
        val blur = Prefs.blur.coerceIn(0, 4)
        val base = if (focused) 0x1A + blur * 0x08 else 0x10 + blur * 0x06
        val accent = Prefs.accent
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        d.cornerRadius = dp(ctx, radiusDp)
        d.setColor(withAlpha(accent, (base).coerceAtMost(0x5C)))
        val strokeCol = if (focused) withAlpha(accent, 0xD9) else 0x33FFFFFF
        d.setStroke(dp(ctx, if (focused) 1.6f else 1f).toInt(), strokeCol)
        return d
    }

    fun panel(ctx: Context, radiusDp: Float = 26f): GradientDrawable {
        val blur = Prefs.blur.coerceIn(0, 4)
        val fill = 0xE0 - blur * 0x10 // сильнее стекло -> прозрачнее панель
        val d = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(withAlpha(0xFFFFFF, 0x14), withAlpha(0xFFFFFF, 0x06))
        )
        d.cornerRadius = dp(ctx, radiusDp)
        d.setColor(fill and 0x00FFFFFF or glassTint())
        d.setStroke(dp(ctx, 1f).toInt(), 0x26FFFFFF)
        return d
    }

    private fun glassTint(): Int {
        val night = (Prefs.themeMode == Prefs.THEME_DARK) ||
                (Prefs.themeMode == Prefs.THEME_AUTO && isSystemNight())
        return if (night) 0x14 else 0xF2.toInt() and 0xFF
    }

    @Suppress("DEPRECATION")
    private fun isSystemNight(): Boolean {
        val mode = android.content.res.Configuration.UI_MODE_NIGHT_MASK
        return false // решается делегатом AppCompat; здесь консервативно
    }

    fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or ((alpha and 0xFF) shl 24)

    /** Пружинный фокус как на tvOS: подъём + лёгкий overshoot. */
    fun spring(v: View, focused: Boolean, scaleFocused: Float = 1.12f) {
        val mul = Prefs.animMul()
        val targetS = if (focused) scaleFocused else 1f
        val targetTy = if (focused) -dp(v.context, 6f) else 0f
        v.animate().cancel()
        v.animate()
            .scaleX(targetS).scaleY(targetS)
            .translationY(targetTy)
            .setStartDelay(if (focused) 0L else 40L)
            .setDuration((240L * mul).toLong())
            .setInterpolator(if (focused) OvershootInterpolator(0.9f) else DecelerateInterpolator(1.6f))
            .start()
    }

    fun fadeIn(v: View, durationMs: Long = 260, delayMs: Long = 0) {
        v.alpha = 0f
        v.visibility = View.VISIBLE
        v.animate().cancel()
        v.animate().alpha(1f)
            .setStartDelay((delayMs * Prefs.animMul()).toLong())
            .setDuration((durationMs * Prefs.animMul()).toLong())
            .setInterpolator(DecelerateInterpolator(1.4f))
            .start()
    }

    fun slideUpIn(v: View, distanceDp: Float = 28f, durationMs: Long = 300) {
        v.translationY = dp(v.context, distanceDp)
        fadeIn(v, durationMs)
        v.animate().translationY(0f)
            .setDuration((durationMs * Prefs.animMul()).toLong())
            .setInterpolator(DecelerateInterpolator(1.5f))
            .start()
    }
}
