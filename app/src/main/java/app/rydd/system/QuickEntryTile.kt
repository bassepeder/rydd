package app.rydd.system

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.TileService
import app.rydd.QuickEntryActivity

class QuickEntryTile : TileService() {
    override fun onClick() {
        val intent = Intent(this, QuickEntryActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            startBeforeU(intent)
        }
    }

    // The PendingIntent version only exists from Android 14, so older ones still need this.
    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun startBeforeU(intent: Intent) = startActivityAndCollapse(intent)
}
