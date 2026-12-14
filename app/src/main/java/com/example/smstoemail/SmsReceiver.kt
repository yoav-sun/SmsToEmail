package com.example.smstoemail

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/**
 * Receives every incoming SMS from the system. Google Messages (the default SMS app)
 * still gets and shows the message - this app only reads a copy.
 */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val prefs = Prefs(context)
        if (!prefs.enabled || !prefs.isConfigured || prefs.useNotifications) return

        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        // Long SMS arrive in several parts: join them per sender.
        parts.groupBy { it.displayOriginatingAddress ?: "Unknown" }.forEach { (sender, msgs) ->
            val text = msgs.joinToString("") { it.displayMessageBody ?: "" }
            val time = msgs.first().timestampMillis
            MailWorker.enqueue(context, sender, text, time, "SMS")
        }
    }
}
