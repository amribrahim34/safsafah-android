package com.example.core.push

import com.example.SafsafahApplication
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives FCM events. While the app is in the background, Android shows notification messages
 * itself (on [PushNotifications.CHANNEL_ID]) and a tap opens MainActivity with the data extras;
 * while it is open, they arrive here and are shown the same way.
 */
class SafsafahMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        (application as? SafsafahApplication)?.container?.pushRegistrar?.onNewToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val notification = message.notification
        val title = notification?.title ?: message.data["title"] ?: return
        val body = notification?.body ?: message.data["body"].orEmpty()
        val image = notification?.imageUrl?.toString() ?: message.data["image"]
        PushNotifications.show(this, title, body, image, message.data[PushNotifications.EXTRA_LINK])
    }
}
