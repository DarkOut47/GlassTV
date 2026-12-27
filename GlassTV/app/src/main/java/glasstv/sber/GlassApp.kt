package glasstv.sber

import android.app.Application

class GlassApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        Prefs.applyThemeDelegate()
        if (Prefs.netGuard) {
            try { startService(android.content.Intent(this, NetGuardService::class.java)) } catch (_: Exception) {}
        }
    }
}
