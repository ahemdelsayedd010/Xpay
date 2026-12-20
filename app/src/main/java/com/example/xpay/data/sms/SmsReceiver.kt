package com.example.xpay.data.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.xpay.XpayApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val sender = messages.firstOrNull()?.originatingAddress
        val bodyBuilder = StringBuilder()
        var timestamp = System.currentTimeMillis()

        for (smsMessage in messages) {
            smsMessage.messageBody?.let { bodyBuilder.append(it) }
            timestamp = smsMessage.timestampMillis
        }

        val fullBody = bodyBuilder.toString()
        if (fullBody.isBlank()) return

        val app = context.applicationContext as XpayApp
        val appDatabase = app.database
        val importer = SmsImporter(appDatabase)
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val allowedSenders = app.bankSenderRepository.getSelectedSendersSync()
                importer.import(
                    sender = sender,
                    body = fullBody,
                    receivedAt = timestamp,
                    allowedSenders = allowedSenders
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
