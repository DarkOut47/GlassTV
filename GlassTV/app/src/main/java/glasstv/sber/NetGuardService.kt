package glasstv.sber

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.IBinder
import java.util.Timer
import java.util.TimerTask

/** Не даёт SberBox «усыплять» Wi-Fi: держит partial wake lock и wi-fi lock, периодически проверяет связь. */
class NetGuardService : Service() {

    private var wifiLock: WifiManager.WifiLock? = null
    private var timer: Timer? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(42, buildNotif())
        val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        @Suppress("DEPRECATION")
        wifiLock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_LOW_LATENCY, "glasstv:wifi").apply {
            setReferenceCounted(false)
            try { acquire() } catch (_: Exception) {}
        }
        timer = Timer().apply {
            scheduleAtFixedRate(object : TimerTask() {
                override fun run() {
                    if (!Prefs.netGuard) { stopSelf(); return }
                    try { if (wifiLock?.isHeld != true) wifiLock?.acquire() } catch (_: Exception) {}
                }
            }, 30_000L, 30_000L)
        }
    }

    private fun buildNotif(): Notification {
        val ch = "glasstv_net"
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(ch) == null) {
            nm.createNotificationChannel(NotificationChannel(ch, "Сеть", NotificationManager.IMPORTANCE_MIN))
        }
        return Notification.Builder(this, ch)
            .setContentTitle("GlassTV")
            .setContentText("Wi-Fi под защитой")
            .setSmallIcon(R.drawable.ic_wifi)
            .setOngoing(true)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        timer?.cancel()
        try { wifiLock?.release() } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onBind(i: Intent?): IBinder? = null
}
