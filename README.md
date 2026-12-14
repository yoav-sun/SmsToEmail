# SMS to Email (Samsung S25 → Yahoo or Gmail)

A small Android app that forwards every incoming SMS to an email address through Yahoo or Gmail SMTP (picked from the sender address).
Google Messages keeps working normally, because this app only reads a copy of each message.

## How it works
- **SmsReceiver**: Android wakes it for every incoming SMS, even when the app is closed. Long SMS are joined into one message.
- **MailWorker** (WorkManager): sends the email. If you're offline it waits for a connection, and it retries failed sends.
- **MessagesNotificationListener** (optional): reads Google Messages' notifications so **RCS / "chat"** messages (blue bubbles) are forwarded too. RCS messages never reach a normal SMS receiver.
- Email goes out via `smtp.mail.yahoo.com:465` or `smtp.gmail.com:465` (SSL) using an **app password**.

## 1. Get an app password
The app sends from one account. A `@gmail.com` sender goes through Gmail; any other address goes through Yahoo.
Your normal login password **will not work** here, only an app password.

**Yahoo**
1. Yahoo → Account info → **Account security** → **Generate app password** (name it "SMS to Email").
2. Copy the 16-letter password.

**Gmail**
1. Turn on **2-Step Verification**: https://myaccount.google.com/signinoptions/twosv (app passwords don't exist without it).
2. Open https://myaccount.google.com/apppasswords, name it "SMS to Email" and tap **Create**.
3. Copy the 16-letter password (spaces are removed automatically).

Only want to *receive* in Gmail? Keep Yahoo as the sender and put the Gmail address in "Forward to".

## 2. Build and install
1. Install Android Studio and open this folder (`File > Open`). Let Gradle sync; accept any prompt to download the SDK or Gradle.
2. On the S25, turn on developer mode: Settings → About phone → Software information → tap **Build number** 7 times. Then Settings → Developer options → **USB debugging** on.
3. Connect the phone by USB and press **Run ▶** in Android Studio.

## 3. Set up on the phone
1. Open **SMS to Email** and allow the SMS permission.
   - If Android shows "Restricted setting" (common for apps not installed from the Play Store), go to Settings → Apps → SMS to Email → ⋮ (top right) → **Allow restricted settings**, then try again.
2. Enter your Yahoo or Gmail address, the app password, and optionally a different "forward to" address. Tap **Save**.
3. Tap **Send test email**. It should arrive within seconds.
4. Tap **Allow running in background**. Also, on Samsung: Settings → Battery → **Background usage limits**. Make sure the app is *not* in "Sleeping apps" / "Deep sleeping apps". Then Settings → Apps → SMS to Email → Battery → **Unrestricted**.

## SMS only vs. RCS too
| Mode | Gets | Trade-off |
|---|---|---|
| Default (switch off) | All SMS, full text, exact sender number | Misses RCS chat messages |
| "Also forward RCS" (switch on) | SMS + RCS, whatever Google Messages notifies | Needs notification access. Muted chats, or a chat you have open on screen, show no notification, so nothing is sent. Sender shows as contact name. |

If many of your messages are RCS (e.g. from other Android users with chat features on), switch it on. One-time codes from banks and services are plain SMS, so the default mode catches those.

## Notes
- Yahoo and Gmail each cap outgoing mail at roughly 500 per day.
- Settings are stored in the app's private storage. Anyone with physical, unlocked access to the phone and USB debugging could still read them. Use an app password, which you can revoke any time in your Yahoo or Google account.
- Forwarding codes (2FA/OTP) to email makes your email a second way into those accounts. Keep the email account protected with its own 2-step verification.
- "SMTP rejected the login" in the logs means a wrong address or app password. On Gmail, also check that the app password wasn't revoked (changing your Google password revokes them all).
- Logs: `adb logcat -s SmsToEmail`
