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
 * - Filter OTPs/ads/non-transactions
 * - Arabic (٠-٩) and ASCII (0-9) digit normalization
 * - BigDecimal parsing for amounts
 */
class SmsTransactionParser {

    private val otpKeywords = listOf(
        "otp", "code", "verification", "passcode", "password", "activation",
        "رمز التحقق", "كود التفعيل", "رمز", "تفعيل"
    )

    private val expenseKeywords = listOf(
        "debit", "purchase", "spent", "paid", "withdrawn", "payment", "atm",
        "خصم", "شراء", "دفع", "سحب", "مشتريات"
    )

    private val incomeKeywords = listOf(
        "credit", "received", "deposited", "refund", "added",
        "إيداع", "إضافة", "استرداد", "تحويل وارد"
    )

    fun parse(body: String): ParsedSms? {
        if (body.isBlank()) return null

        val normalizedBody = convertArabicDigits(body)
        val lowerBody = normalizedBody.lowercase()

        // 1. Ignore OTPs / non-financial messages
        if (otpKeywords.any { lowerBody.contains(it) } && !hasFinancialIndicators(lowerBody)) {
            return null
        }

        // 2. Extract Card Last4 (matches "card 4172", "ending in 4172", "**4172", "بطاقة 4172")
        val last4 = extractLast4(normalizedBody) ?: return null

        // 3. Determine transaction type (EXPENSE vs INCOME)
        val isExpense = expenseKeywords.any { lowerBody.contains(it) }
        val isIncome = incomeKeywords.any { lowerBody.contains(it) }

        if (!isExpense && !isIncome) return null
        val type = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE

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

    private fun hasFinancialIndicators(text: String): Boolean {
        return text.contains("egp") || text.contains("usd") || text.contains("eur") ||
                text.contains("ج.م") || text.contains("جنيه") || text.contains("card") || text.contains("بطاقة")
    }

    private fun extractLast4(text: String): String? {
        val regex = Regex("""(?i)(?:card|account|acct|ending|#|\*|بطاقة|حساب)?\s*(?:in|with|\*)*\s*(\d{4})""")
        return regex.find(text)?.groupValues?.get(1)
    }

    private fun extractAmountCents(text: String): Long? {
        val regex = Regex("""(?i)(?:amount|egp|usd|eur|ج\.م|جنيه|بمبلغ|مبلغ)?\s*([\d,]+\.?\d*)""")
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
        val regex = Regex("""(?i)(?:bal|balance|available|الرصيد|المتاح)?\s*(?:is|:)?\s*(?:egp|usd|eur|ج\.م)?\s*([\d,]+\.?\d*)""")
        val matches = regex.findAll(text).toList()
        if (matches.size > 1) {
            val rawStr = matches.last().groupValues[1].replace(",", "")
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
        val regex = Regex("""(?i)(?:at|at merchant|from|لدى|عند)\s+([A-Za-z0-9\s._-]+?)(?=\s+(?:on|date|card|bal|EGP|ج\.م)|\.|$)""")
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

    suspend fun import(sender: String?, body: String, receivedAt: Long): ImportResult {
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
