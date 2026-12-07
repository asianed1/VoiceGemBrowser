package com.example.notification

import android.app.Notification
import android.app.Person
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationManagerCompat

data class ExtractedNotificationContent(
    val sender: String,
    val text: String
)

class VoiceGemNotificationListenerService : NotificationListenerService() {

    private val spamPrefs: SpamFilterPreferences by lazy {
        SpamFilterPreferences(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return
        val activeNonSummaryGroupKeys = collectNonSummaryGroupKeys()
        processStatusBarNotification(sbn, activeNonSummaryGroupKeys)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        val key = sbn?.key
        NotificationReplyStore.onNotificationRemoved(key)
        NotificationQueueManager.onNotificationRemovedFromSystem(key)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.i("VoiceGemNotif", "VoiceGemNotificationListenerService connected successfully.")
        NotificationQueueManager.setListenerConnected(true, "Connected • Listening for messages")
        syncActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        Log.i("VoiceGemNotif", "VoiceGemNotificationListenerService disconnected.")
        NotificationQueueManager.setListenerConnected(false, "Disconnected — tap Reconnect or re-toggle Notification Access")
    }

    override fun onDestroy() {
        NotificationQueueManager.setListenerConnected(false)
        super.onDestroy()
    }

    private fun collectNonSummaryGroupKeys(): Set<String> {
        val currentActive = runCatching { activeNotifications }.getOrNull() ?: return emptySet()
        return currentActive
            .filter { (it.notification?.flags ?: 0) and Notification.FLAG_GROUP_SUMMARY == 0 }
            .mapNotNull { it.groupKey }
            .toSet()
    }

    private fun syncActiveNotifications() {
        val currentActive = runCatching { activeNotifications }.getOrNull() ?: return
        if (currentActive.isEmpty()) return

        val nonSummaryGroupKeys = currentActive
            .filter { (it.notification?.flags ?: 0) and Notification.FLAG_GROUP_SUMMARY == 0 }
            .mapNotNull { it.groupKey }
            .toSet()

        // Sort oldest -> newest so addMessage (which prepends at index 0) ends with newest first
        val sorted = currentActive.sortedBy { it.postTime }
        for (sbn in sorted) {
            processStatusBarNotification(sbn, nonSummaryGroupKeys)
        }
    }

    private fun processStatusBarNotification(
        sbn: StatusBarNotification,
        nonSummaryGroupKeys: Set<String>
    ) {
        val packageName = sbn.packageName ?: return
        if (packageName == this.packageName) return

        val notification = sbn.notification ?: return
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        if (isGroupSummary && sbn.groupKey != null && sbn.groupKey in nonSummaryGroupKeys) {
            return
        }

        if (!isTargetMessagingApp(packageName, notification.category)) return

        val extras = notification.extras ?: return
        val extracted = extractNotificationContent(extras, isGroupSummary = isGroupSummary)
        if (extracted == null) {
            NotificationQueueManager.recordDiagnosticNote(
                "Skipped empty or summary-only notification from ${resolveAppLabel(packageName)}"
            )
            return
        }

        val appLabel = resolveAppLabel(packageName)

        val verdict = LocalSpamFilter.evaluate(
            sender = extracted.sender,
            text = extracted.text,
            mutedSenders = spamPrefs.getMutedSendersSync(),
            mutedKeywords = spamPrefs.getMutedKeywordsSync(),
            promoFilterEnabled = spamPrefs.isSpamFilterEnabledSync()
        )

        val replyAction = if (verdict == FilterVerdict.ALLOW) {
            NotificationReplyStore.extractBestReplyAction(notification)
        } else {
            null
        }

        val captured = CapturedMessage(
            packageName = packageName,
            appName = appLabel,
            sender = extracted.sender,
            text = extracted.text,
            timestamp = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis(),
            canDirectReply = replyAction != null,
            notificationKey = sbn.key
        )

        when (verdict) {
            FilterVerdict.BLOCK_OTP_SENSITIVE -> {
                Log.d("VoiceGemNotif", "Blocked sensitive verification notification from $appLabel")
            }
            FilterVerdict.SPAM_PROMO -> {
                Log.d("VoiceGemNotif", "Filtered promo notification from $appLabel")
                NotificationQueueManager.addFilteredMessage(captured, "Promotional / Noise")
            }
            FilterVerdict.USER_MUTED -> {
                Log.d("VoiceGemNotif", "Filtered muted notification from $appLabel")
                NotificationQueueManager.addFilteredMessage(captured, "Muted Rule")
            }
            FilterVerdict.ALLOW -> {
                Log.d("VoiceGemNotif", "Queued unread message from $appLabel")
                NotificationReplyStore.recordReplyTarget(
                    message = captured,
                    notificationKey = sbn.key,
                    replyAction = replyAction
                )
                NotificationQueueManager.addMessage(captured)
                NotificationQueueManager.recordDiagnosticNote("Connected • Latest from $appLabel")
            }
        }
    }

    private fun resolveAppLabel(packageName: String): String {
        return try {
            val pm = packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            fallbackAppLabel(packageName)
        }
    }

    companion object {
        private val genericSummaryRegex = Regex(
            """^\d+\s+(?:new\s+|unread\s+)?(?:messages?|emails?|chats?|notifications?)$""",
            RegexOption.IGNORE_CASE
        )

        fun isNotificationAccessEnabled(context: Context): Boolean {
            return runCatching {
                NotificationManagerCompat.getEnabledListenerPackages(context)
                    .contains(context.packageName)
            }.getOrDefault(false)
        }

        fun requestRebindIfEnabled(context: Context): Boolean {
            if (!isNotificationAccessEnabled(context)) {
                NotificationQueueManager.setListenerConnected(false, "Notification Access off in Android Settings")
                return false
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching {
                    requestRebind(
                        ComponentName(context, VoiceGemNotificationListenerService::class.java)
                    )
                }
            }
            return true
        }

        internal fun isTargetMessagingApp(packageName: String, category: String?): Boolean {
            return when {
                packageName.contains("whatsapp", ignoreCase = true) -> true
                packageName.contains("telegram", ignoreCase = true) -> true
                packageName.contains("gm", ignoreCase = true) ||
                    packageName.contains("email", ignoreCase = true) ||
                    packageName.contains("outlook", ignoreCase = true) ||
                    packageName.contains("ymail", ignoreCase = true) ||
                    packageName.contains("proton", ignoreCase = true) -> true
                packageName.contains("viber", ignoreCase = true) -> true
                packageName.contains("messaging", ignoreCase = true) ||
                    packageName.contains("mms", ignoreCase = true) -> true
                packageName.contains("signal", ignoreCase = true) -> true
                packageName.contains("discord", ignoreCase = true) -> true
                packageName.contains("slack", ignoreCase = true) -> true
                category == Notification.CATEGORY_MESSAGE -> true
                category == Notification.CATEGORY_EMAIL -> true
                else -> false
            }
        }

        internal fun fallbackAppLabel(packageName: String): String {
            return when {
                packageName.contains("whatsapp", ignoreCase = true) -> "WhatsApp"
                packageName.contains("telegram", ignoreCase = true) -> "Telegram"
                packageName.contains("gm", ignoreCase = true) -> "Gmail"
                packageName.contains("outlook", ignoreCase = true) -> "Outlook"
                packageName.contains("viber", ignoreCase = true) -> "Viber"
                packageName.contains("messaging", ignoreCase = true) ||
                    packageName.contains("mms", ignoreCase = true) -> "SMS"
                packageName.contains("signal", ignoreCase = true) -> "Signal"
                else -> "Message"
            }
        }

        internal fun extractNotificationContent(
            extras: Bundle,
            isGroupSummary: Boolean = false
        ): ExtractedNotificationContent? {
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim().orEmpty()
            val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
            val plainText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            val summaryText = extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()?.trim().orEmpty()

            val messagingLatest = extractLatestMessagingStyleItem(extras)
            val inboxLatestLine = extractInboxStyleLine(extras)

            val candidateText = when {
                messagingLatest != null && messagingLatest.text.isNotBlank() -> messagingLatest.text
                bigText.isNotBlank() && (!isGroupSummary || !genericSummaryRegex.matches(bigText)) -> bigText
                plainText.isNotBlank() && (!isGroupSummary || !genericSummaryRegex.matches(plainText)) -> plainText
                !inboxLatestLine.isNullOrBlank() -> inboxLatestLine
                !isGroupSummary && summaryText.isNotBlank() && !genericSummaryRegex.matches(summaryText) -> summaryText
                else -> ""
            }

            if (candidateText.isBlank()) return null
            if (isGroupSummary && genericSummaryRegex.matches(candidateText)) return null

            val candidateSender = messagingLatest?.sender?.takeIf { it.isNotBlank() }
                ?: title.takeIf { it.isNotBlank() }
                ?: conversationTitle.takeIf { it.isNotBlank() }
                ?: subText.takeIf { it.isNotBlank() }
                ?: "Someone"

            return ExtractedNotificationContent(
                sender = candidateSender,
                text = candidateText
            )
        }

        @Suppress("DEPRECATION")
        private fun extractLatestMessagingStyleItem(extras: Bundle): ExtractedNotificationContent? {
            val rawMessages: Array<out Parcelable>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelableArray(Notification.EXTRA_MESSAGES, Parcelable::class.java)
            } else {
                extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            }
            if (rawMessages.isNullOrEmpty()) return null

            for (i in rawMessages.indices.reversed()) {
                val bundle = rawMessages[i] as? Bundle ?: continue
                val msgText = bundle.getCharSequence("text")?.toString()?.trim().orEmpty()
                if (msgText.isBlank()) continue

                var msgSender = bundle.getCharSequence("sender")?.toString()?.trim().orEmpty()
                if (msgSender.isBlank() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val person = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        bundle.getParcelable("sender_person", Person::class.java)
                    } else {
                        bundle.getParcelable("sender_person") as? Person
                    }
                    msgSender = person?.name?.toString()?.trim().orEmpty()
                }
                return ExtractedNotificationContent(sender = msgSender, text = msgText)
            }
            return null
        }

        private fun extractInboxStyleLine(extras: Bundle): String? {
            val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES) ?: return null
            for (line in lines) {
                val cleaned = line?.toString()?.trim().orEmpty()
                if (cleaned.isNotBlank() && !genericSummaryRegex.matches(cleaned)) {
                    return cleaned
                }
            }
            return null
        }
    }
}
