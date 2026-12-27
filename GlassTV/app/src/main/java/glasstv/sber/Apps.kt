package glasstv.sber

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable

data class AppEntry(
    val pkg: String,
    val label: String,
    val icon: Drawable?,
    val launch: Intent?,
    val system: Boolean,
    val enabled: Boolean
)

object Apps {

    fun loadAll(ctx: Context): List<AppEntry> {
        val pm = ctx.packageManager
        val out = ArrayList<AppEntry>()
        for (ai in pm.getInstalledApplications(0)) {
            if (!ai.enabled) continue
            if ((ai.flags and ApplicationInfo.FLAG_STOPPED) != 0 && isHiddenCore(ai.packageName)) continue
            val launch = pm.getLaunchIntentForPackage(ai.packageName)
            val label = try { pm.getApplicationLabel(ai).toString() } catch (e: Exception) { ai.packageName }
            val icon = try { pm.getApplicationIcon(ai) } catch (e: Exception) { null }
            val sys = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            out += AppEntry(ai.packageName, label, icon, launch, sys, true)
        }
        out.sortBy { it.label.lowercase() }
        return out
    }

    private fun isHiddenCore(pkg: String) = pkg.startsWith("com.android.") || pkg == "android"

    fun byPkgs(ctx: Context, pkgs: List<String>): List<AppEntry> {
        val all = loadAll(ctx).associateBy { it.pkg }
        return pkgs.mapNotNull { all[it] }
    }

    fun open(ctx: Context, e: AppEntry): Boolean {
        val i = e.launch ?: ctx.packageManager.getLaunchIntentForPackage(e.pkg) ?: return false
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(i); true
        } catch (ex: Exception) {
            false
        }
    }
}
