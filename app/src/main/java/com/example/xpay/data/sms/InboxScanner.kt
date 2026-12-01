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

class InboxScanner(
    private val context: Context,
    private val db: AppDatabase
) {

    private val importer = SmsImporter(db)

    suspend fun scanInbox(): ScanSummary = withContext(Dispatchers.IO) {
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
                    when (importer.import(sender, body, date)) {
                        ImportResult.Imported -> importedCount++
                        ImportResult.Duplicate -> duplicateCount++
                        ImportResult.UnknownCard -> unknownCardCount++
                        ImportResult.NotATransaction -> { /* ignore non-transactions */ }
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
