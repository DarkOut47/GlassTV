package glasstv.sber

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Prefs.init(ctx)
        if (!Prefs.autostart) return
        val i = Intent(ctx, MainActivity::class.java)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { ctx.startActivity(i) } catch (_: Exception) {}
        if (Prefs.netGuard) {
            try { ctx.startService(Intent(ctx, NetGuardService::class.java)) } catch (_: Exception) {}
        }
    }
}
