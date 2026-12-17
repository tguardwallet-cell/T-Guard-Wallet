package com.tguard.wallet

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/** Shows deposit notifications while the app is open (in the background the system shows them itself). */
class TGMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(msg: RemoteMessage) {
        val n = msg.notification ?: return
        ensureChannel(this)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify((System.currentTimeMillis() % 100000).toInt(), NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_notify).setContentTitle(n.title).setContentText(n.body)
            .setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH).build())
    }

    // the new token is registered with the server the next time the wallet is unlocked (signing needs the keys)
    override fun onNewToken(token: String) {
        getSharedPreferences("tg_push_v1", Context.MODE_PRIVATE).edit().putBoolean("token_changed", true).apply()
    }

    companion object {
        const val CHANNEL = "tguard_transactions"
        fun ensureChannel(ctx: Context) {
            if (Build.VERSION.SDK_INT >= 26) {
                val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.getNotificationChannel(CHANNEL) == null)
                    nm.createNotificationChannel(NotificationChannel(CHANNEL, "T-Guard", NotificationManager.IMPORTANCE_HIGH))
            }
        }
    }
}
