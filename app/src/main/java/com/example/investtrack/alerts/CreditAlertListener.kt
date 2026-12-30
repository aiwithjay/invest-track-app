package com.example.investtrack.alerts

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.investtrack.MainActivity
import com.example.investtrack.R
import com.example.investtrack.data.AppDatabase
import com.example.investtrack.data.CreditEventEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.security.MessageDigest

class CreditAlertListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = sbn.notification.extras
        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)
            ?: extras.getCharSequence("android.text")
            ?: return
        val raw = text.toString().trim()
        if (raw.isEmpty()) return

        val lower = raw.lowercase()
        if (Regex("\\botp\\b|one[- ]time password|verification code", RegexOption.IGNORE_CASE)
                .containsMatchIn(raw)
        ) return

        val amount = parseAmount(raw) ?: return
        if (!isCredit(lower)) return

        val kind = classify(raw)
        val accountTail = parseAccountTail(raw)
        val referenceId = parseReference(raw)
        val timestamp = if (sbn.postTime > 0) sbn.postTime else System.currentTimeMillis()
        val dedupText = "${kind}|${amount}|${accountTail ?: ""}|${referenceId ?: ""}|${timestamp / 60000}"
        val dedupKey = MessageDigest.getInstance("SHA-256")
            .digest(dedupText.toByteArray())
            .joinToString("") { "%02x".format(it) }

        CoroutineScope(Dispatchers.IO).launch {
            val dao = AppDatabase.get(applicationContext).creditDao()
            if (dao.countForKey(dedupKey) > 0) return@launch
            val event = CreditEventEntity(
                kind = kind,
                amount = amount,
                accountTail = accountTail,
                referenceId = referenceId,
                sourcePackage = sbn.packageName,
                rawText = raw,
                timestampMillis = timestamp,
                dedupKey = dedupKey
            )
            if (dao.insertIfNew(event) > 0) postCreditNotification(event)
        }
    }

    private fun postCreditNotification(event: CreditEventEntity) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val intent = Intent(applicationContext, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            applicationContext,
            event.dedupKey.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(applicationContext, "credits_channel")
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Investment credit detected")
            .setContentText("₹${"%.2f".format(event.amount)} • ${event.kind}")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext)
            .notify(event.dedupKey.hashCode(), notification)
    }

    private fun parseAmount(text: String): Double? {
        val regex = Regex(
            "(?:INR|Rs\\.?|₹)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)",
            RegexOption.IGNORE_CASE
        )
        val match = regex.find(text) ?: return null
        return match.groupValues[1].replace(",", "").toDoubleOrNull()
    }

    private fun parseAccountTail(text: String): String? {
        val regex = Regex(
            "(?:account|a/c|acct)[^0-9]{0,12}(?:\\*+|x+)?(\\d{4})",
            RegexOption.IGNORE_CASE
        )
        return regex.find(text)?.groupValues?.get(1)
    }

    private fun parseReference(text: String): String? {
        val regex = Regex(
            "(?:ref(?:erence)?|UTR|RRN)[^A-Za-z0-9]{0,4}([A-Za-z0-9-]{6,30})",
            RegexOption.IGNORE_CASE
        )
        return regex.find(text)?.groupValues?.get(1)
    }

    private fun isCredit(text: String): Boolean {
        val creditWords = listOf(
            "credited", "received", "deposit", "deposited",
            "interest", "dividend", "pension", "cashback"
        )
        val debitWords = listOf("debited", "withdrawn", "sent", "payment of", "purchase")
        return creditWords.any { text.contains(it) } &&
            debitWords.none { text.contains(it) }
    }

    private fun classify(text: String): String {
        val lower = text.lowercase()
        return when {
            lower.contains("pension") -> "PENSION"
            lower.contains("dividend") -> "DIVIDEND"
            lower.contains("fd") || lower.contains("fixed deposit") -> "FD_INTEREST"
            lower.contains("interest") -> "INTEREST_OTHER"
            else -> "UNKNOWN"
        }
    }
}
