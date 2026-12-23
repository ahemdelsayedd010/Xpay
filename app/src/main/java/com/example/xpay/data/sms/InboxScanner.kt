package com.example.xpay.data.sms

import android.content.Context
import android.provider.Telephony
import android.util.Log
import com.example.xpay.data.local.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ScanSummary(
    val totalScanned: Int,
    val importedCount: Int,
    val duplicateCount: Int,
    val unknownCardCount: Int
)

data class DiscoveredSender(
    val sender: String,
    val transactionCount: Int,
    val isSelected: Boolean = false
)

private data class RawSms(val sender: String?, val body: String, val date: Long)

class InboxScanner(
    private val context: Context,
    db: AppDatabase
) {

    private val importer = SmsImporter(db)
    private val parser = SmsTransactionParser()

    /** Lists senders whose messages parse as bank transactions, most active first. */
    suspend fun discoverSenders(
        selectedSenders: Set<String> = emptySet()
    ): List<DiscoveredSender> = withContext(Dispatchers.IO) {
        val counts = mutableMapOf<String, Int>()

        forEachInboxSms(newestFirst = true) { sms ->
            val sender = sms.sender?.trim()
            if (!sender.isNullOrEmpty() && parser.parse(sms.body) != null) {
                counts.merge(sender, 1, Int::plus)
            }
        }

        counts.map { (sender, count) ->
            DiscoveredSender(
                sender = sender,
                transactionCount = count,
                isSelected = isAllowedSender(sender, selectedSenders)
            )
        }.sortedByDescending { it.transactionCount }
    }

    /** Imports old SMS from [allowedSenders] only. An empty set imports nothing. */
    suspend fun scanInbox(allowedSenders: Set<String>): ScanSummary = withContext(Dispatchers.IO) {
        var total = 0
        var imported = 0
        var duplicates = 0
        var unknownCards = 0

        if (allowedSenders.isNotEmpty()) {
            // Oldest first so the newest balance is applied last
            forEachInboxSms(newestFirst = false) { sms ->
                total++
                try {
                    when (importer.import(sms.sender, sms.body, sms.date, allowedSenders)) {
                        ImportResult.Imported -> imported++
                        ImportResult.Duplicate -> duplicates++
                        ImportResult.UnknownCard -> unknownCards++
                        ImportResult.NotATransaction -> Unit
                    }
                } catch (e: Exception) {
                    // Never log the SMS body: it contains private financial data
                    Log.e(TAG, "Failed to import one SMS from ${sms.sender}", e)
                }
            }
        }

        ScanSummary(total, imported, duplicates, unknownCards)
    }

    /** Single place that reads the inbox, so both functions above share the same cursor code. */
    private inline fun forEachInboxSms(newestFirst: Boolean, action: (RawSms) -> Unit) {
        val order = "${Telephony.Sms.Inbox.DATE} ${if (newestFirst) "DESC" else "ASC"}"
        val cursor = context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Sms.Inbox.ADDRESS, Telephony.Sms.Inbox.BODY, Telephony.Sms.Inbox.DATE),
            null,
            null,
            order
        )
        cursor?.use { c ->
            val addressIdx = c.getColumnIndexOrThrow(Telephony.Sms.Inbox.ADDRESS)
            val bodyIdx = c.getColumnIndexOrThrow(Telephony.Sms.Inbox.BODY)
            val dateIdx = c.getColumnIndexOrThrow(Telephony.Sms.Inbox.DATE)
            while (c.moveToNext()) {
                val body = c.getString(bodyIdx).orEmpty()
                if (body.isBlank()) continue
                action(RawSms(c.getString(addressIdx), body, c.getLong(dateIdx)))
            }
        }
    }

    private companion object {
        const val TAG = "XpaySms"
    }
}