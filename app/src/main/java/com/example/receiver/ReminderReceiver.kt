package com.example.receiver

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val itemId = intent.getIntExtra("ITEM_ID", 0)
        val content = intent.getStringExtra("CONTENT") ?: "Time for your scheduled brain dump task!"
        
        Log.d("ReminderReceiver", "Alarm received for item: $itemId with content: '$content'")

        // Build notification intent to launch MainActivity when tapped
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            itemId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Generate retro 8-bit visual styled notifications
        val notification = NotificationCompat.Builder(context, "brain_dump_reminders")
            .setSmallIcon(android.R.drawable.ic_dialog_info) // System standard fallback icon or we could design custom
            .setContentTitle("⚡ Pixel Brain Dump Alert!")
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVibrate(longArrayOf(0, 500, 250, 500))
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(itemId, notification)
    }
}
