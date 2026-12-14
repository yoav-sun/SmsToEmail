package com.example.smstoemail

import android.content.Context

/** Settings stored in the app's private storage (only this app can read them). */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var senderAddress: String
        get() = sp.getString("yahoo", "") ?: ""
        set(v) = sp.edit().putString("yahoo", v.trim()).apply()

    /** Yahoo or Gmail *app password*, not your login password. */
    var appPassword: String
        get() = sp.getString("pass", "") ?: ""
        set(v) = sp.edit().putString("pass", v.replace(" ", "")).apply()

    /** Where to send forwarded messages. Defaults to the sender address itself. */
    var forwardTo: String
        get() = sp.getString("to", "")?.ifBlank { senderAddress } ?: senderAddress
        set(v) = sp.edit().putString("to", v.trim()).apply()

    var enabled: Boolean
        get() = sp.getBoolean("enabled", true)
        set(v) = sp.edit().putBoolean("enabled", v).apply()

    /**
     * false = forward plain SMS via SmsReceiver (full text, most reliable).
     * true  = forward everything Google Messages shows in notifications (SMS + RCS).
     * Only one source is active at a time so nothing is emailed twice.
     */
    var useNotifications: Boolean
        get() = sp.getBoolean("notif", false)
        set(v) = sp.edit().putBoolean("notif", v).apply()

    val isConfigured get() = senderAddress.isNotBlank() && appPassword.isNotBlank()
}
