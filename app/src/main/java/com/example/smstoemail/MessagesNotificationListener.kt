package com.example.smstoemail

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat

/**
 * Optional mode: forwards whatever Google Messages shows as a notification,
 * which covers RCS ("chat") messages as well as SMS.
 * Only active when "Also forward RCS" is switched on in the app.
 * Limits: no notification = nothing forwarded (e.g. a muted conversation, or you
 * already have the conversation open on screen), and the sender is shown by contact name.
 */
class MessagesNotificationListener : NotificationListenerService() {

    // Remember the newest message time already sent per conversation, so updates
    // to the same notification don't resend old messages.
    private val lastSent = HashMap<String, Long>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != MESSAGES_PKG) return
        val prefs = Prefs(this)
        if (!prefs.enabled || !prefs.isConfigured || !prefs.useNotifications) return

        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n)
        val key = sbn.key
        val since = lastSent[key] ?: (System.currentTimeMillis() - 60_000)

        if (style != null) {
            val fresh = style.messages.filter { it.timestamp > since && it.person != null && it.text != null }
            fresh.forEach { m ->
                val who = m.person?.name?.toString() ?: style.conversationTitle?.toString() ?: "Unknown"
                val chat = style.conversationTitle?.toString()
                val from = if (style.isGroupConversation && chat != null) "$who ($chat)" else who
                MailWorker.enqueue(this, from, m.text.toString(), m.timestamp, "Message")
            }
            fresh.maxOfOrNull { it.timestamp }?.let { lastSent[key] = it }
        } else {
            // Fallback for plain notifications
            val title = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
            val text = n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: n.extras.getCharSequence(Notification.EXTRA_TEXT) ?: return
            if (sbn.postTime <= since) return
            lastSent[key] = sbn.postTime
            MailWorker.enqueue(this, title, text.toString(), sbn.postTime, "Message")
        }
    }

    companion object {
        const val MESSAGES_PKG = "com.google.android.apps.messaging"
    }
}
