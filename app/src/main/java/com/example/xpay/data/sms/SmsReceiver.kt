package com.example.xpay.data.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.example.xpay.XpayApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Receives live SMS and imports bank transactions from the senders the user selected. */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (parts.isNullOrEmpty()) return

        // A long SMS arrives in several parts: join them back into one message
        val sender = parts.first().originatingAddress
        val timestamp = parts.first().timestampMillis
        val body = parts.joinToString(separator = "") { it.messageBody.orEmpty() }
        if (body.isBlank()) return

        val app = context.applicationContext as XpayApp
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val allowedSenders = app.bankSenderRepository.getSelectedSendersSync()
                SmsImporter(app.database).import(sender, body, timestamp, allowedSenders)
            } catch (e: Exception) {
                // An uncaught exception here would crash the whole app
                Log.e(TAG, "Failed to import incoming SMS", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "XpaySms"
    }
}
