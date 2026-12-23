package com.example.xpay.data.sms

import com.example.xpay.data.model.Category
import com.example.xpay.data.model.TransactionType

/** Result of parsing one bank SMS. Money is always in cents. */
data class ParsedSms(
    val last4: String? = null,
    val type: TransactionType,
    val amountCents: Long,
    val currency: String? = null,
    val balanceCents: Long? = null,
    val merchant: String? = null,
    val category: Category = if (type == TransactionType.INCOME) Category.INCOME else Category.OTHER
)

sealed interface ImportResult {
    data object Imported : ImportResult
    data object Duplicate : ImportResult
    /** Not returned right now: unknown cards fall back to the default account. Kept for the UI summary. */
    data object UnknownCard : ImportResult
    data object NotATransaction : ImportResult
}
