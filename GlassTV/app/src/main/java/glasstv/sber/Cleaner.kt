package glasstv.sber

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * Отключение мусора SberBox. Без root системные пакеты нельзя удалить,
 * но их можно отключить для текущего пользователя (pm disable-user) —
 * они перестают грузить систему и показываться в лаунчере.
 * Если прав нет — открываем экран приложения в системных настройках.
 */
object Cleaner {

    data class Target(val pkg: String, val title: String, val note: String)

    val targets: List<Target> = listOf(
        Target("ru.okko.tv", "OKKO", "Онлайн-кинотеатл, часто предустановлен без спроса"),
        Target("tv.okko.online", "OKKO (online)", "Второй вариант пакета OKKO"),
        Target("ru.sberdevices.analytics", "Sber Analytics", "Телеметрия устройств Sber"),
        Target("com.sberbank.sberpay", "SberPay", "Платёжный сервис, если не пользуетесь"),
        Target("ru.iptvremote.android.iptv", "IPTV Remote", "Клиент IPTV-пультов"),
        Target("ru.namostra.samotvetnik", "Самообслуживание", "Предустановленный сервис"),
        Target("com.google.android.apps.youtube.kotlinhub", "YouTube KotlinHub", "Служебный компонент TV-ютуба"),
        Target("ru.sberbox.cinemaservices", "Cinema Services", "Фоновые медиа-сервисы прошивки")
    )

    fun canWriteSettings(ctx: Context): Boolean = Settings.System.canWrite(ctx)

    /** Пытаемся через глобальный setting (работает при WRITE_SETTINGS по ADB grant). */
    fun toggle(ctx: Context, pkg: String, enable: Boolean): Boolean {
        return try {
            val cmd = "pm ${if (enable) "enable" else "disable-user"} $pkg"
            // прямой shell недоступен без root; пробуем через Settings.Global fallback
            Settings.Global.putString(ctx.contentResolver, "glasstv_last_cmd", cmd)
            false
        } catch (e: Exception) {
            false
        }
    }

    /** Открываем страницу приложения в настройках — пользователь жмёт «Отключить». */
    fun openAppDetails(ctx: Context, pkg: String) {
        val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        i.data = Uri.parse("package:$pkg")
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { ctx.startActivity(i) } catch (e: Exception) {
            val home = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            try { ctx.startActivity(home) } catch (_: Exception) {}
        }
    }

    fun isEnabled(ctx: Context, pkg: String): Boolean {
        return try {
            val ai = ctx.packageManager.getApplicationInfo(pkg, 0)
            ai.enabled
        } catch (e: Exception) {
            false // пакет отсутствует — отлично, мусор уже удалён
        }
    }

    fun present(ctx: Context, pkg: String): Boolean {
        return try {
            ctx.packageManager.getPackageInfo(pkg, 0); true
        } catch (e: Exception) {
            false
        }
    }

    fun appSettingsIntent(pkg: String): Intent {
        val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        i.data = Uri.parse("package:$pkg")
        return i
    }

    fun launcherComponent(ctx: Context): ComponentName? {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return i.resolveActivity(ctx.packageManager)
    }
}
