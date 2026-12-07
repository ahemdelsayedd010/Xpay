package com.example.xpay.data.sms

import androidx.room.withTransaction
import com.example.xpay.data.local.AppDatabase
import com.example.xpay.data.local.entities.TransactionEntity
import com.example.xpay.data.model.Category
import com.example.xpay.data.model.TransactionStatus
import com.example.xpay.data.model.TransactionType
import java.math.BigDecimal
import java.security.MessageDigest

data class ParsedSms(
    val last4: String,
    val type: TransactionType,
    val amountCents: Long,
    val currency: String? = null,
    val balanceCents: Long? = null,
    val merchant: String? = null
)

sealed interface ImportResult {
    data object Imported : ImportResult
    data object Duplicate : ImportResult
    data object UnknownCard : ImportResult
    data object NotATransaction : ImportResult
}

/**
 * Pure Kotlin SMS Parser with support for:
 * - Strict filtering of OTPs, ads, and non-transactions
 * - Arabic (٠-٩) and ASCII (0-9) digit normalization
 * - BigDecimal parsing for amounts and balances
 */
class SmsTransactionParser {

    private val otpKeywords = listOf(
        "otp", "verification", "passcode", "password", "activation",
        "رمز التحقق", "كود التفعيل", "رمز تفعيل", "الكود otp"
    )

    private val expenseKeywords = listOf(
        "debit", "debited", "purchase", "spent", "paid", "withdrawn", "payment", "atm",
        "خصم", "شراء", "دفع", "سحب", "مشتريات"
    )

    private val incomeKeywords = listOf(
        "credit", "credited", "received", "deposited", "refund", "added", "salary",
        "إيداع", "إضافة", "استرداد", "تحويل وارد", "إضافة الراتب"
    )

    fun parse(body: String): ParsedSms? {
        if (body.isBlank()) return null

        val normalizedBody = convertArabicDigits(body)
        val lowerBody = normalizedBody.lowercase()

        // 1. Unconditionally ignore OTPs / verification codes
        if (otpKeywords.any { lowerBody.contains(it) }) {
            return null
        }

        // 2. Extract Card Last4 (matches "card ****1713", "card 1713", "ending in 1713", "xxxx-1713", "بطاقة 1713")
        val last4 = extractLast4(normalizedBody) ?: return null

        // 3. Determine transaction type (EXPENSE vs INCOME)
        val isExpense = expenseKeywords.any { lowerBody.contains(it) }
        val isIncome = incomeKeywords.any { lowerBody.contains(it) }

        if (!isExpense && !isIncome) return null
        val type = if (isIncome && !isExpense) TransactionType.INCOME else TransactionType.EXPENSE

        // 4. Extract Amount using BigDecimal
        val amountCents = extractAmountCents(normalizedBody) ?: return null

        // 5. Extract optional Currency, Balance, and Merchant
        val currency = extractCurrency(normalizedBody)
        val balanceCents = extractBalanceCents(normalizedBody)
        val merchant = extractMerchant(normalizedBody)

        return ParsedSms(
            last4 = last4,
            type = type,
            amountCents = amountCents,
            currency = currency,
            balanceCents = balanceCents,
            merchant = merchant
        )
    }

    private fun extractLast4(text: String): String? {
        val regex = Regex("""(?i)(?:card|account|acct|ending|#|\*|بطاقة|حساب|رقم)?\s*(?:in|with|\*|x|-)*\s*(\d{4})""")
        return regex.find(text)?.groupValues?.get(1)
    }

    private fun extractAmountCents(text: String): Long? {
        val regex = Regex("""(?i)(?:debited by|credited with|amount|egp|usd|eur|ج\.م|جنيه|بمبلغ|مبلغ)\s*(?:egp|usd|eur|ج\.m)?\s*([\d,]+\.\d{2}|[\d,]+)""")
        for (match in regex.findAll(text)) {
            val rawStr = match.groupValues[1].replace(",", "")
            try {
                val bd = BigDecimal(rawStr)
                if (bd > BigDecimal.ZERO) {
                    return (bd * BigDecimal(100)).toLong()
                }
            } catch (_: NumberFormatException) {
            }
        }
        return null
    }

    private fun extractBalanceCents(text: String): Long? {
        val regex = Regex("""(?i)(?:bal|balance|available|الرصيد|المتاح)\s*(?:now|is|:)?\s*(?:egp|usd|eur|ج\.م)?\s*([\d,]+\.\d{2}|[\d,]+)""")
        val match = regex.find(text)
        if (match != null) {
            val rawStr = match.groupValues[1].replace(",", "")
            try {
                val bd = BigDecimal(rawStr)
                return (bd * BigDecimal(100)).toLong()
            } catch (_: NumberFormatException) {
            }
        }
        return null
    }

    private fun extractCurrency(text: String): String? {
        return when {
            text.contains("EGP", ignoreCase = true) || text.contains("ج.م") || text.contains("جنيه") -> "EGP"
            text.contains("USD", ignoreCase = true) || text.contains("$") -> "USD"
            text.contains("EUR", ignoreCase = true) || text.contains("€") -> "EUR"
            else -> null
        }
    }

    private fun extractMerchant(text: String): String? {
        val regex = Regex("""(?i)(?:at|from|لدى|عند)\s+([A-Za-z0-9\s._-]+?)(?=\s+(?:on|date|card|bal|available|EGP|ج\.م)|\.|,|$)""")
        return regex.find(text)?.groupValues?.get(1)?.trim()
    }

    private fun convertArabicDigits(input: String): String {
        val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        val easternDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        val builder = StringBuilder(input.length)

        for (ch in input) {
            val idx = arabicDigits.indexOf(ch)
            if (idx != -1) {
                builder.append(('0' + idx))
                continue
            }
            val eastIdx = easternDigits.indexOf(ch)
            if (eastIdx != -1) {
                builder.append(('0' + eastIdx))
                continue
            }
            builder.append(ch)
        }
        return builder.toString()
    }
}

/**
 * Cross-table importer running inside a Room Database transaction (`db.withTransaction`).
 * Deduplicates using SHA-256 hash, links transactions to matching CardEntity by last4,
 * and updates Account balance if an updated balance is provided by SMS.
 */
class SmsImporter(private val db: AppDatabase) {

    private val parser = SmsTransactionParser()

    suspend fun import(sender: String?, body: String, receivedAt: Long, configuredBankSender: String? = null): ImportResult {
        if (!configuredBankSender.isNullOrBlank()) {
            if (sender == null || !sender.contains(configuredBankSender, ignoreCase = true)) {
                return ImportResult.NotATransaction
            }
        }
        val parsed = parser.parse(body) ?: return ImportResult.NotATransaction

        // Deduplication hash based on SMS body and metadata
        val smsHash = generateHash("$sender:${parsed.last4}:${parsed.amountCents}:$receivedAt:$body")

        return db.withTransaction {
            val card = db.cardDao().findByLast4(parsed.last4)
                ?: return@withTransaction ImportResult.UnknownCard

            val transaction = TransactionEntity(
                accountId = card.accountId,
                cardId = card.id,
                smsHash = smsHash,
                category = Category.OTHER,
                type = parsed.type,
                amountCents = parsed.amountCents,
                balanceAfterTransaction = parsed.balanceCents,
                status = TransactionStatus.COMPLETED,
                merchant = parsed.merchant ?: (sender ?: "Bank Transaction"),
                timestamp = receivedAt
            )

            val rowId = db.transactionDao().insertIfNew(transaction)
            if (rowId == -1L) {
                return@withTransaction ImportResult.Duplicate
            }

            // Update account balance if SMS included updated balance
            parsed.balanceCents?.let { newBalance ->
                db.userAccountDao().updateBalance(
                    accountId = card.accountId,
                    newBalanceCents = newBalance,
                    timestamp = receivedAt
                )
            }

            ImportResult.Imported
        }
    }

    private fun generateHash(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
