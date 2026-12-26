package dz.oran.ilham.core.prayer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.content.pm.ServiceInfo
import android.content.res.AssetFileDescriptor
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.IBinder
import android.os.PowerManager
import dz.oran.ilham.MainActivity
import dz.oran.ilham.R

class AdhanService : Service() {
    private var player: MediaPlayer? = null
    private var descriptor: AssetFileDescriptor? = null

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.adhan_channel), NotificationManager.IMPORTANCE_HIGH))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(1001, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        if (player != null) return START_NOT_STICKY
        try {
            val file = assets.openFd("audio/adhan.mp3")
            descriptor = file
            player = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                setDataSource(file.fileDescriptor, file.startOffset, file.length)
                setWakeMode(this@AdhanService, PowerManager.PARTIAL_WAKE_LOCK)
                setVolume(1f, 1f)
                setOnPreparedListener { start() }
                setOnCompletionListener { stopSelf() }
                setOnErrorListener { _, _, _ -> stopSelf(); true }
                prepareAsync()
            }
        } catch (_: Exception) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        player?.release()
        player = null
        descriptor?.close()
        descriptor = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun notification(): Notification = notification(this)

    companion object {
        private const val CHANNEL = "ilham_adhan"

        fun showFallbackNotification(context: android.content.Context) {
            if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            val manager = context.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.adhan_channel), NotificationManager.IMPORTANCE_HIGH))
            manager.notify(1001, notification(context, ongoing=false))
        }

        private fun notification(context: android.content.Context, ongoing: Boolean = true): Notification {
            val pending = PendingIntent.getActivity(
                context, 1002, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            return Notification.Builder(context, CHANNEL)
                .setContentTitle(context.getString(R.string.adhan_notification_title))
                .setContentText(context.getString(R.string.adhan_notification_text))
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentIntent(pending)
                .setOngoing(ongoing)
                .build()
        }
    }
}
