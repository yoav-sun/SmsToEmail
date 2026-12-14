package com.example.smstoemail

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs(this)

        val yahoo = findViewById<EditText>(R.id.yahoo)
        val pass = findViewById<EditText>(R.id.password)
        val to = findViewById<EditText>(R.id.forwardTo)
        val enabled = findViewById<Switch>(R.id.enabled)
        val notif = findViewById<Switch>(R.id.useNotifications)

        yahoo.setText(prefs.senderAddress)
        pass.setText(prefs.appPassword)
        to.setText(prefs.forwardTo)
        enabled.isChecked = prefs.enabled
        notif.isChecked = prefs.useNotifications

        findViewById<Button>(R.id.save).setOnClickListener {
            prefs.senderAddress = yahoo.text.toString()
            prefs.appPassword = pass.text.toString()
            prefs.forwardTo = to.text.toString()
            prefs.enabled = enabled.isChecked
            prefs.useNotifications = notif.isChecked
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
            if (prefs.useNotifications && !hasNotificationAccess()) {
                Toast.makeText(this, "Grant notification access to SMS to Email", Toast.LENGTH_LONG).show()
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
            refreshStatus()
        }

        findViewById<Button>(R.id.test).setOnClickListener {
            if (!prefs.isConfigured) { Toast.makeText(this, "Fill in and save first", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            lifecycleScope.launch {
                val err = withContext(Dispatchers.IO) {
                    runCatching { Mailer.send(prefs, "SMS to Email test", "If you can read this, forwarding works.") }
                        .exceptionOrNull()
                }
                Toast.makeText(this@MainActivity,
                    if (err == null) "Test email sent to ${prefs.forwardTo}" else "Failed: ${err.message}",
                    Toast.LENGTH_LONG).show()
            }
        }

        findViewById<Button>(R.id.battery).setOnClickListener {
            // Ask Android to stop putting this app to sleep
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECEIVE_SMS), 1)
        }
    }

    override fun onResume() { super.onResume(); refreshStatus() }

    private fun hasNotificationAccess() =
        NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)

    private fun refreshStatus() {
        val sms = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        val battery = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
        val lines = listOf(
            "SMS permission: " + if (sms) "OK" else "MISSING",
            "Notification access: " + if (hasNotificationAccess()) "OK" else if (prefs.useNotifications) "MISSING" else "not needed",
            "Battery unrestricted: " + if (battery) "OK" else "no (tap the button below)",
            "Settings: " + if (prefs.isConfigured) "OK" else "incomplete",
        )
        findViewById<TextView>(R.id.status).text = lines.joinToString("\n")
    }
}
