package com.vx7.callguard.core.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.vx7.callguard.R
import com.vx7.callguard.core.permissions.Permissions
import com.vx7.callguard.domain.model.CallSnapshot
import com.vx7.callguard.feature.monitoring.InCallActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Incoming call UI required of a default dialer. The system still plays the ringtone. */
@Singleton
class IncomingCallNotifier @Inject constructor(@ApplicationContext private val context: Context) {
    private var showing: String? = null

    @SuppressLint("MissingPermission")
    fun update(ringing: CallSnapshot?) {
        val manager = NotificationManagerCompat.from(context)
        if (ringing == null) {
            if (showing != null) manager.cancel(ID)
            showing = null
            return
        }
        if (showing == ringing.id) return
        showing = ringing.id
        if (!Permissions.notificationsAllowed(context)) {
            context.startActivity(Intent(context, InCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        val channel = NotificationChannel(CHANNEL, "Incoming calls", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(null, null)
            enableVibration(false)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val screen = PendingIntent.getActivity(
            context, 1, Intent(context, InCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        fun action(name: String, code: Int) = PendingIntent.getBroadcast(
            context, code,
            Intent(context, CallActionReceiver::class.java).setAction(name).putExtra(CallActionReceiver.EXTRA_CALL, ringing.id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_guard)
            .setContentTitle("Incoming call")
            .setContentText(ringing.number ?: "Number not available")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setContentIntent(screen)
            .setFullScreenIntent(screen, true)
            .addAction(0, "Decline", action(CallActionReceiver.REJECT, 2))
            .addAction(0, "Answer", action(CallActionReceiver.ANSWER, 3))
            .build()
        manager.notify(ID, notification)
    }

    private companion object {
        const val CHANNEL = "incoming_calls"
        const val ID = 1
    }
}
