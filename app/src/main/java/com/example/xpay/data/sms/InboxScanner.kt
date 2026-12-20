package com.example.xpay.data.sms

import android.content.Context
import android.net.Uri
import android.provider.Telephony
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

class InboxScanner(
    private val context: Context,
    private val db: AppDatabase
) {

    private val importer = SmsImporter(db)
    private val parser = SmsTransactionParser()

    suspend fun discoverSenders(selectedSenders: Set<String> = emptySet()): List<DiscoveredSender> = withContext(Dispatchers.IO) {
        val uri: Uri = Telephony.Sms.Inbox.CONTENT_URI
        val projection = arrayOf(
            Telephony.Sms.Inbox.ADDRESS,
            Telephony.Sms.Inbox.BODY
        )

        val senderCounts = mutableMapOf<String, Int>()

        val cursor = context.contentResolver.query(
            uri,
            projection,
            null,
            null,
            null
        )

        cursor?.use { c ->
            val addressIndex = c.getColumnIndex(Telephony.Sms.Inbox.ADDRESS)
            val bodyIndex = c.getColumnIndex(Telephony.Sms.Inbox.BODY)

            while (c.moveToNext()) {
                val rawSender = if (addressIndex != -1) c.getString(addressIndex) else null
                val body = if (bodyIndex != -1) c.getString(bodyIndex) else ""

                val sender = rawSender?.trim()
                if (!sender.isNullOrBlank() && body.isNotBlank()) {
                    if (parser.parse(body) != null) {
                        senderCounts[sender] = (senderCounts[sender] ?: 0) + 1
                    }
                }
            }
        }

        senderCounts.map { (sender, count) ->
            DiscoveredSender(
                sender = sender,
                transactionCount = count,
                isSelected = selectedSenders.any { it.equals(sender, ignoreCase = true) }
            )
        }.sortedByDescending { it.transactionCount }
    }

    suspend fun scanInbox(allowedSenders: Set<String>? = null): ScanSummary = withContext(Dispatchers.IO) {
        if (allowedSenders != null && allowedSenders.isEmpty()) {
            return@withContext ScanSummary(
                totalScanned = 0,
                importedCount = 0,
                duplicateCount = 0,
                unknownCardCount = 0
            )
        }

        val uri: Uri = Telephony.Sms.Inbox.CONTENT_URI
        val projection = arrayOf(
            Telephony.Sms.Inbox.ADDRESS,
            Telephony.Sms.Inbox.BODY,
            Telephony.Sms.Inbox.DATE
        )

        var totalScanned = 0
        var importedCount = 0
        var duplicateCount = 0
        var unknownCardCount = 0

        // Process oldest to newest so newest balance is applied last
        val cursor = context.contentResolver.query(
            uri,
            projection,
            null,
            null,
            "${Telephony.Sms.Inbox.DATE} ASC"
        )

        cursor?.use { c ->
            val addressIndex = c.getColumnIndex(Telephony.Sms.Inbox.ADDRESS)
            val bodyIndex = c.getColumnIndex(Telephony.Sms.Inbox.BODY)
            val dateIndex = c.getColumnIndex(Telephony.Sms.Inbox.DATE)

            while (c.moveToNext()) {
                totalScanned++
                val sender = if (addressIndex != -1) c.getString(addressIndex) else null
                val body = if (bodyIndex != -1) c.getString(bodyIndex) else ""
                val date = if (dateIndex != -1) c.getLong(dateIndex) else System.currentTimeMillis()

                if (body.isNotBlank()) {
                    try {
                        val result = importer.import(sender, body, date, allowedSenders)
                        if (result != ImportResult.NotATransaction) {
                            android.util.Log.d("XpaySms", "Bank SMS found: result=$result, sender=$sender, body=$body")
                        }
                        when (result) {
                            ImportResult.Imported -> importedCount++
                            ImportResult.Duplicate -> duplicateCount++
                            ImportResult.UnknownCard -> unknownCardCount++
                            ImportResult.NotATransaction -> { /* ignore non-transactions */ }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("XpaySms", "Error processing SMS: ${e.message}", e)
                    }
                }
            }
        }

        ScanSummary(
            totalScanned = totalScanned,
            importedCount = importedCount,
            duplicateCount = duplicateCount,
            unknownCardCount = unknownCardCount
        )
    }
}
