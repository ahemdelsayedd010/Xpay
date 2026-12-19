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
        "otp", "verification", "passcode", "password", "activation", "v-pass", "one time",
        "رمز التحقق", "كود التفعيل", "رمز تفعيل", "الكود otp", "كود سرى", "الكود سرى",
        "عدم مشاركته", "عدم مشاركة", "لا تشاركه", "الرمز السري", "رمز سرى"
    )

    private val failedTransaction = listOf(
        "تم رفض", "رفض المعاملة", "معاملة مرفوضة", "عملية مرفوضة",
        "declined", "rejected", "failed transaction", "unsuccessful"
    )

    private val outgoingTransferKeywords = listOf(
        "تم تنفيذ تحويل لحظي", "تحويل لحظي من", "تحويل صادر", "تم تحويل",
        "sent transfer", "outgoing transfer", "transfer to"
    )

    private val incomingTransferKeywords = listOf(
        "تم إضافة تحويل لحظي", "تحويل لحظي لبطاقتكم", "تحويل لحظي لحسابكم", "تحويل وارد"
    )

    private val expenseKeywords = listOf(
        "debit", "debited", "purchase", "spent", "paid", "withdrawn", "payment", "atm",
        "خصم", "تم خصم", "شراء", "دفع", "سحب", "مشتريات"
    )

    private val incomeKeywords = listOf(
        "credit", "credited", "received", "deposited", "refund", "added", "salary",
        "إيداع", "إضافة", "تم إضافة", "استرداد", "تحويل وارد", "إضافة الراتب"
    )

    fun parse(body: String): ParsedSms? {
        if (body.isBlank()) return null

        val normalizedBody = convertArabicDigits(body)
        val lowerBody = normalizedBody.lowercase()

        // 1. Unconditionally ignore OTPs / verification codes and declined/failed transactions
        if (otpKeywords.any { lowerBody.contains(it) } || failedTransaction.any { lowerBody.contains(it) }) {
            return null
        }

        // 2. Extract Card Last4 if present, otherwise require explicit card/account context
        val last4 = extractLast4(normalizedBody)
        if (last4 == null && !hasCardOrAccountContext(lowerBody)) {
            return null
        }

        // 3. Determine transaction type (EXPENSE vs INCOME) and category
        // Remove card descriptor "مسبقة الدفع" (prepaid) so "دفع" inside it is not mistaken for payment keyword
        val textForTypeAnalysis = lowerBody.replace("مسبقة الدفع", "").replace("مسبوقة الدفع", "")
        val isOutgoingTransfer = outgoingTransferKeywords.any { textForTypeAnalysis.contains(it) }
        val isIncomingTransfer = incomingTransferKeywords.any { textForTypeAnalysis.contains(it) }
        val isExpense = expenseKeywords.any { textForTypeAnalysis.contains(it) }
        val isIncome = incomeKeywords.any { textForTypeAnalysis.contains(it) }

        if (!isOutgoingTransfer && !isIncomingTransfer && !isExpense && !isIncome) return null

        val (type, category) = when {
            isOutgoingTransfer -> TransactionType.EXPENSE to Category.TRANSFERS
            isIncomingTransfer -> TransactionType.INCOME to Category.INCOME
            isIncome && !isExpense -> TransactionType.INCOME to Category.INCOME
            else -> TransactionType.EXPENSE to Category.OTHER
        }

        // 4. Extract Amount using BigDecimal
        val amountCents = extractAmountCents(normalizedBody) ?: return null

        // 5. Extract optional Currency, Balance, and Merchant
        val currency = extractCurrency(normalizedBody)
        val balanceCents = extractBalanceCents(normalizedBody)
        val merchant = extractMerchant(normalizedBody, isOutgoingTransfer = isOutgoingTransfer)

        return ParsedSms(
            last4 = last4,
            type = type,
            amountCents = amountCents,
            currency = currency,
            balanceCents = balanceCents,
            merchant = merchant,
            category = category
        )
    }

    private fun hasCardOrAccountContext(lowerText: String): Boolean {
        val contextKeywords = listOf(
            "card", "account", "acct",
            "بطاقة", "بطاقتكم", "بطاقه", "حساب", "حسابكم", "تحويل لحظي"
        )
        return contextKeywords.any { lowerText.contains(it) }
    }

    private fun extractLast4(text: String): String? {
        // 1. Masked card pattern: ****1713, xxxx-1713, etc.
        val maskedRegex = Regex("""(?i)[*x.-]{2,}\s*(\d{4})\b""")
        maskedRegex.find(text)?.groupValues?.get(1)?.let { return it }

        // 2. Card/Account keyword pattern: card 1713, بطاقة رقم 0987, account ending in 1713
        val keywordRegex = Regex("""(?iU)(?:card|account|acct|ending|بطاقة|بطاقتكم|حساب|حسابكم)\b\D{0,30}?(?:رقم|no\.?|#|\*|x|-)*\s*(\d{4})\b""")
        keywordRegex.find(text)?.groupValues?.get(1)?.let { return it }

        // 3. Fallback for "رقم 1713" when not "رقم مرجعي"
        val refExclusionRegex = Regex("""(?iU)(?<!مرجعي\s)رقم\s*(\d{4})\b""")
        refExclusionRegex.find(text)?.groupValues?.get(1)?.let { return it }

        return null
    }

    private fun extractAmountCents(text: String): Long? {
        val regex = Regex("""(?i)(?:debited by|credited with|amount|egp|usd|eur|ج\.م|جم|جنيه|بمبلغ|مبلغ|خصم|تم خصم|إضافة|تم إضافة)\s*(?:egp|usd|eur|ج\.م|جم)?\s*([\d,]+(?:\.\d{1,2})?)|([\d,]+(?:\.\d{1,2})?)\s*(?:egp|usd|eur|ج\.م|جم|جنيه|le|l\.e)""")
        for (match in regex.findAll(text)) {
            val rawStr = (match.groupValues[1].ifEmpty { match.groupValues[2] }).replace(",", "")
            if (rawStr.isNotEmpty()) {
                try {
                    val bd = BigDecimal(rawStr)
                    if (bd > BigDecimal.ZERO) {
                        return (bd * BigDecimal(100)).toLong()
                    }
                } catch (_: NumberFormatException) {
                }
            }
        }
        return null
    }

    private fun extractBalanceCents(text: String): Long? {
        val regex = Regex("""(?i)(?:bal|balance|available|الرصيد|المتاح)\s*(?:now|is|:)?\s*(?:egp|usd|eur|ج\.م|جم)?\s*([\d,]+(?:\.\d{1,2})?)""")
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
            text.contains("EGP", ignoreCase = true) || text.contains("ج.م") || text.contains("جم") || text.contains("جنيه") -> "EGP"
            text.contains("USD", ignoreCase = true) || text.contains("$") -> "USD"
            text.contains("EUR", ignoreCase = true) || text.contains("€") -> "EUR"
            else -> null
        }
    }

    private fun extractMerchant(text: String, isOutgoingTransfer: Boolean = false): String? {
        val stopWords = """on|date|card|bal|available|EGP|USD|EUR|ج\.م|جم|يوم|في|بتاريخ|الساعة|رقم|بطاقة|بطاقتكم|لعدم|للمزيد|المتاح|من|من خلال"""
        val allowedChars = """[A-Za-z0-9\u0600-\u06FF\s._*-]+?"""

        if (isOutgoingTransfer) {
            val recipientRegex = Regex("""(?i)(?:إلى|الى|to)\s+($allowedChars)(?=\s+(?:$stopWords)(?=\s|$|\.|,)|\.|,|$)""")
            recipientRegex.find(text)?.groupValues?.get(1)?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { return it }
        }

        val regex = Regex("""(?i)(?:من\s+خلال|عبر|at|from|لدى|عند|من|التاجر|تاجر)\s+($allowedChars)(?=\s+(?:$stopWords)(?=\s|$|\.|,)|\.|,|$)""")
        val ignoredCandidates = setOf("بطاقة", "بطاقتكم", "بطاقه", "حساب", "حسابكم")
        for (match in regex.findAll(text)) {
            val candidate = match.groupValues[1].trim()
            val firstWord = candidate.substringBefore(" ")
            if (candidate.isNotEmpty() && ignoredCandidates.none { candidate.equals(it, ignoreCase = true) || firstWord.equals(it, ignoreCase = true) }) {
                if (candidate.startsWith("PACU", ignoreCase = true)) {
                    return "ATM"
                }
                return candidate
            }
        }
        return null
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
        val smsHash = generateHash("$sender:${parsed.last4.orEmpty()}:${parsed.amountCents}:$receivedAt:$body")

        return db.withTransaction {
            val (accountId, cardId) = if (parsed.last4 != null) {
                val card = db.cardDao().findByLast4(parsed.last4)
                    ?: return@withTransaction ImportResult.UnknownCard
                card.accountId to card.id
            } else {
                val account = db.userAccountDao().getFirstAccount()
                    ?: return@withTransaction ImportResult.UnknownCard
                account.id to null
            }

            val transaction = TransactionEntity(
                accountId = accountId,
                cardId = cardId,
                smsHash = smsHash,
                category = parsed.category,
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
                    accountId = accountId,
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
