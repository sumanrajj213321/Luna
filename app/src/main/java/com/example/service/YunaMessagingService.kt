package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.security.MessageDigest

class YunaMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        saveToken(applicationContext, uid, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        if (message.data["type"] != "CHAT_TEXT") return
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val prefs = getSharedPreferences("yuna_notification_settings_$uid", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("messages_enabled", true)) return
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return

        val channelId = "yuna_messages"
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(channelId) == null) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "Messages", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Private, group and family text messages"
                    enableVibration(true)
                }
            )
        }
        val openApp = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(
            this, 0, openApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = message.notification?.title ?: message.data["title"] ?: "New message"
        val body = message.notification?.body ?: message.data["body"] ?: "You received a message"
        val id = (message.data["messageId"] ?: System.currentTimeMillis().toString()).hashCode()
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI)
            .setContentIntent(pending)
            .build()
        NotificationManagerCompat.from(this).notify(id, notification)
    }

    companion object {
        private fun ensureMessageChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel("yuna_messages") == null) {
                manager.createNotificationChannel(
                    NotificationChannel("yuna_messages", "Messages", NotificationManager.IMPORTANCE_HIGH).apply {
                        description = "Private, group and family text messages"
                        enableVibration(true)
                    }
                )
            }
        }

        fun syncToken(context: Context, uid: String) {
            ensureMessageChannel(context)
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                saveToken(context.applicationContext, uid, token)
            }
        }

        private fun saveToken(context: Context, uid: String, token: String) {
            val prefs = context.getSharedPreferences("yuna_notification_settings_$uid", Context.MODE_PRIVATE)
            val enabled = prefs.getBoolean("messages_enabled", true)
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(token.toByteArray()).joinToString("") { "%02x".format(it) }
            val databaseId = context.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(databaseId)
                .collection("push_tokens").document(uid)
                .collection("devices").document(digest)
                .set(mapOf("token" to token, "messagesEnabled" to enabled))
        }
    }
}
