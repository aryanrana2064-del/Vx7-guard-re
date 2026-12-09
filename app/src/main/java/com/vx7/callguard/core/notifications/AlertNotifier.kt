package com.vx7.callguard.core.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.vx7.callguard.MainActivity
import com.vx7.callguard.R
import com.vx7.callguard.core.permissions.Permissions
import com.vx7.callguard.domain.model.AppSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlertNotifier @Inject constructor(@ApplicationContext private val context: Context) {
    private val ids = AtomicInteger(1000)

    /**
     * Android freezes a channel's sound and vibration once created, so each combination of
     * the user's choices gets its own channel.
     */
    fun channelFor(settings: AppSettings): String {
        val sound = settings.soundEnabled && !settings.silentMode
        val vibrate = settings.vibrationEnabled && !settings.silentMode
        val id = "alerts_s${if (sound) 1 else 0}_v${if (vibrate) settings.vibrationStyle.name else "OFF"}"
        val importance = if (sound || vibrate) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_LOW
        val channel = NotificationChannel(id, "Alerts (${if (sound) "sound" else "no sound"}, ${if (vibrate) settings.vibrationStyle.name.lowercase() else "no"} vibration)", importance)
        if (!sound) channel.setSound(null, null)
        channel.enableVibration(vibrate)
        if (vibrate) channel.vibrationPattern = settings.vibrationStyle.pattern
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        return id
    }

    @SuppressLint("MissingPermission")
    fun alert(title: String, message: String, sessionId: Long, settings: AppSettings) {
        if (!Permissions.notificationsAllowed(context)) return
        val open = PendingIntent.getActivity(
            context, sessionId.toInt(),
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_SESSION, sessionId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, channelFor(settings))
            .setSmallIcon(R.drawable.ic_stat_guard)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        NotificationManagerCompat.from(context).notify(ids.getAndIncrement(), notification)
    }
}
