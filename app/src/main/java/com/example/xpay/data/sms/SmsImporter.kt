package com.example.xpay.data.sms

import androidx.room.withTransaction
import com.example.xpay.data.local.AppDatabase
import com.example.xpay.data.local.DatabaseSeeder
import com.example.xpay.data.local.entities.TransactionEntity
import com.example.xpay.data.model.TransactionStatus
import java.security.MessageDigest

/**
 * Parses an SMS and saves it, all inside one Room transaction:
 * sender check -> parse -> find card by last4 -> insert (dedupe by hash) -> update balance.
 */
class SmsImporter(private val db: AppDatabase) {

    private val parser = SmsTransactionParser()

    /** [allowedSenders] is required: an empty set means "import nothing". */
    suspend fun import(
        sender: String?,
        body: String,
        receivedAt: Long,
        allowedSenders: Set<String>
    ): ImportResult {
        if (!isAllowedSender(sender, allowedSenders)) return ImportResult.NotATransaction
        val parsed = parser.parse(body) ?: return ImportResult.NotATransaction

        val smsHash = sha256("$sender:${parsed.last4.orEmpty()}:${parsed.amountCents}:$receivedAt:$body")

        return db.withTransaction {
            val card = parsed.last4?.let { db.cardDao().findByLast4(it) }
            // Unknown card or no last4 -> default account, no card link
            val accountId = card?.accountId ?: DatabaseSeeder.ensureDefaultAccount(db).id

            val transaction = TransactionEntity(
                accountId = accountId,
                cardId = card?.id,
                smsHash = smsHash,
                category = parsed.category,
                type = parsed.type,
                amountCents = parsed.amountCents,
                balanceAfterTransaction = parsed.balanceCents,
                status = TransactionStatus.COMPLETED,
                merchant = parsed.merchant ?: sender ?: DEFAULT_MERCHANT,
                timestamp = receivedAt
            )

            if (db.transactionDao().insertIfNew(transaction) == -1L) {
                return@withTransaction ImportResult.Duplicate
            }

            parsed.balanceCents?.let { newBalance ->
                db.userAccountDao().updateBalance(
                    accountId = accountId,
                    newBalanceCents = newBalance,
                    timestamp = receivedAt
                )
            }
            ImportResult.Imported
        }
    }

    private fun sha256(input: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray())
            .joinToString("") { "%02x".format(it) }

    private companion object {
        const val DEFAULT_MERCHANT = "Bank Transaction"
    }
}

/** Exact match (ignoring case and spaces). `contains` would let "CIBOFFERS" pass as "CIB". */
internal fun isAllowedSender(sender: String?, allowedSenders: Set<String>): Boolean {
    val clean = sender?.trim().orEmpty()
    return clean.isNotEmpty() && allowedSenders.any { it.trim().equals(clean, ignoreCase = true) }
}
