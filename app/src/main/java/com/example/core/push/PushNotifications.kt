package com.example.core.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.net.HttpURLConnection
import java.net.URL

/** The notification channel and how a received push is shown while the app is open. */
object PushNotifications {
    /** Same id the backend sends as android.notification.channel_id. */
    const val CHANNEL_ID = "safsafah_offers"

    /** Intent extra (and FCM data key) holding the link to open when the notification is tapped. */
    const val EXTRA_LINK = "link"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val arabic = com.example.core.AppLanguage.isArabic
        val channel = NotificationChannel(
            CHANNEL_ID,
            if (arabic) "الطلبات والعروض" else "Orders and offers",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = if (arabic) "عروض صفصافة وتحديثات طلباتك" else "Safsafah offers and order updates"
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** Opens MainActivity (reusing it when already open) with the link to follow. */
    fun openIntent(context: Context, link: String?, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!link.isNullOrBlank()) putExtra(EXTRA_LINK, link)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Called off the main thread by the messaging service, so the image can be downloaded here. */
    fun show(context: Context, title: String, body: String, imageUrl: String?, link: String?) {
        if (!canPost(context)) return
        val id = (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF237971.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openIntent(context, link, id))

        imageUrl?.let(::downloadImage)?.let { bitmap ->
            builder.setLargeIcon(bitmap)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(bitmap)
                    .bigLargeIcon(null as Bitmap?)
                    .setSummaryText(body)
            )
        }

        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
            // Permission was revoked between the check and now.
        }
    }

    private fun downloadImage(url: String): Bitmap? = runCatching {
        if (!url.startsWith("https://")) return null
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 8_000
        connection.readTimeout = 8_000
        connection.inputStream.use { BitmapFactory.decodeStream(it) }
    }.getOrNull()
}
