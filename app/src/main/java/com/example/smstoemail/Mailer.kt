package com.example.smstoemail

import java.util.Date
import java.util.Properties
import javax.mail.Message
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage

/** Sends one email via Gmail or Yahoo SMTP (port 465, SSL), picked by the sender's domain. Blocking: call off the main thread. */
object Mailer {
    fun send(prefs: Prefs, subject: String, body: String) {
        val gmail = prefs.senderAddress.lowercase().let { it.endsWith("@gmail.com") || it.endsWith("@googlemail.com") }
        val props = Properties().apply {
            put("mail.smtp.host", if (gmail) "smtp.gmail.com" else "smtp.mail.yahoo.com")
            put("mail.smtp.port", "465")
            put("mail.smtp.auth", "true")
            put("mail.smtp.ssl.enable", "true")
            put("mail.smtp.connectiontimeout", "20000")
            put("mail.smtp.timeout", "20000")
        }
        val session = Session.getInstance(props, object : javax.mail.Authenticator() {
            override fun getPasswordAuthentication() =
                PasswordAuthentication(prefs.senderAddress, prefs.appPassword)
        })
        val msg = MimeMessage(session).apply {
            setFrom(InternetAddress(prefs.senderAddress)) // both providers require From = the authenticated account
            setRecipients(Message.RecipientType.TO, InternetAddress.parse(prefs.forwardTo))
            setSubject(subject, "UTF-8")
            setText(body, "UTF-8")
            sentDate = Date()
        }
        Transport.send(msg)
    }
}
