package com.example.smstoemail

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.mail.AuthenticationFailedException

/**
 * Sends one forwarded message. WorkManager waits for a network connection and
 * retries with backoff, so messages received offline are sent later.
 */
class MailWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        if (!prefs.isConfigured) return Result.failure()

        val from = inputData.getString(KEY_FROM) ?: "Unknown"
        val text = inputData.getString(KEY_TEXT) ?: ""
        val time = inputData.getLong(KEY_TIME, System.currentTimeMillis())
        val source = inputData.getString(KEY_SOURCE) ?: "SMS"
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(time))

        val subject = "$source from $from"
        val body = "From: $from\nReceived: $stamp\nVia: $source\n\n$text"

        return try {
            Mailer.send(prefs, subject, body)
            Log.i(TAG, "Forwarded message from $from")
            Result.success()
        } catch (e: AuthenticationFailedException) {
            Log.e(TAG, "SMTP rejected the login - check address / app password", e)
            Result.failure() // retrying won't help
        } catch (e: Exception) {
            Log.w(TAG, "Send failed (attempt ${runAttemptCount + 1}), will retry", e)
            if (runAttemptCount < 10) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val TAG = "SmsToEmail"
        private const val KEY_FROM = "from"
        private const val KEY_TEXT = "text"
        private const val KEY_TIME = "time"
        private const val KEY_SOURCE = "source"

        fun enqueue(context: Context, from: String, text: String, time: Long, source: String) {
            val req = OneTimeWorkRequestBuilder<MailWorker>()
                .setInputData(workDataOf(KEY_FROM to from, KEY_TEXT to text, KEY_TIME to time, KEY_SOURCE to source))
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueue(req)
        }
    }
}
