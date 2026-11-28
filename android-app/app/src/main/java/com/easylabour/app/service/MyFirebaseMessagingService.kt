package com.easylabour.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.easylabour.app.MainActivity
import com.easylabour.app.R
import com.easylabour.app.data.api.DeviceTokenRequest
import com.easylabour.app.data.api.NotificationApiService
import com.easylabour.app.data.repository.SessionManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
open class MyFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var notificationApiService: NotificationApiService

    @Inject
    lateinit var sessionManager: SessionManager

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // Always persist the new FCM token so logout can deregister it
        sessionManager.fcmToken = token
        if (sessionManager.isLoggedIn) {
            serviceScope.launch {
                try {
                    notificationApiService.registerToken(DeviceTokenRequest(token = token, deviceType = "ANDROID"))
                } catch (e: Exception) {
                    // Registration failure is non-fatal; token persisted for retry on next session
                }
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "Easy Labour Notification"
        val body = message.notification?.body ?: message.data["message"] ?: "You have a new update."
        showNotification(title, body)
    }

    private fun showNotification(title: String, message: String) {
        val channelId = "easy_labour_notifications"
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground) // fallback icon
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Easy Labour Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        notificationManager.notify(System.currentTimeMillis().toInt(), notificationBuilder.build())
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
    }
}
