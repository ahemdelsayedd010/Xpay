package com.example.xpay.data.sms

import com.example.xpay.data.model.Category
import com.example.xpay.data.model.TransactionType
import java.math.BigDecimal

/**
 * Pure Kotlin parser (no Android classes) so it can be unit-tested on the JVM.
 *
 * Pipeline: normalize digits -> reject OTP/failed -> require card/account context
 * -> detect type -> extract amount -> extract currency/balance/merchant.
 */
class SmsTransactionParser {

    fun parse(body: String): ParsedSms? {
        if (body.isBlank()) return null

        val text = convertArabicDigits(body)
        val lower = text.lowercase()

        if (isOtpOrFailed(lower)) return null

        val last4 = extractLast4(text)
        if (last4 == null && !hasCardOrAccountContext(lower)) return null

        val isOutgoingTransfer = containsAny(lower, OUTGOING_TRANSFER)
        val (type, category) = detectTypeAndCategory(lower) ?: return null

        val amountCents = extractAmountCents(text) ?: return null

        return ParsedSms(
            last4 = last4,
            type = type,
            amountCents = amountCents,
            currency = extractCurrency(text),
            balanceCents = extractBalanceCents(text),
            merchant = extractMerchant(text, isOutgoingTransfer),
            category = category
        )
    }

    // ---------- filtering ----------

    private fun isOtpOrFailed(lower: String) =
        containsAny(lower, OTP_KEYWORDS) || containsAny(lower, FAILED_KEYWORDS)

    private fun hasCardOrAccountContext(lower: String) = containsAny(lower, CONTEXT_KEYWORDS)

    // ---------- type detection ----------

    private fun detectTypeAndCategory(lower: String): Pair<TransactionType, Category>? {
        // Remove descriptors that contain payment/credit words but say nothing about direction
        var text = lower
        NEUTRAL_PHRASES.forEach { text = text.replace(it, "") }

        val isOutgoingTransfer = containsAny(text, OUTGOING_TRANSFER)
        val isIncomingTransfer = containsAny(text, INCOMING_TRANSFER)
        val isExpense = containsAny(text, EXPENSE_KEYWORDS)
        val isIncome = containsAny(text, INCOME_KEYWORDS)

        return when {
            isOutgoingTransfer -> TransactionType.EXPENSE to Category.TRANSFERS
            isIncomingTransfer -> TransactionType.INCOME to Category.INCOME
            isIncome && !isExpense -> TransactionType.INCOME to Category.INCOME
            isExpense -> TransactionType.EXPENSE to Category.OTHER // expense wins when both appear
            else -> null
        }
    }

    // ---------- field extraction ----------

    private fun extractLast4(text: String): String? =
        LAST4_FULL_CARD.find(text)?.groupValues?.get(1)
            ?: LAST4_MASKED.find(text)?.groupValues?.get(1)
            ?: LAST4_KEYWORD.find(text)?.groupValues?.get(1)
            ?: LAST4_NUMBER_WORD.find(text)?.groupValues?.get(1)

    private fun extractAmountCents(text: String): Long? =
        AMOUNT.findAll(text).firstNotNullOfOrNull { match ->
            toCents(match.groupValues[1].ifEmpty { match.groupValues[2] })?.takeIf { it > 0 }
        }

    private fun extractBalanceCents(text: String): Long? =
        BALANCE.find(text)?.let { toCents(it.groupValues[1]) }

    private fun extractCurrency(text: String): String? = when {
        text.contains("EGP", ignoreCase = true) || text.contains("ج.م") ||
            text.contains("جم") || text.contains("جنيه") -> "EGP"
        text.contains("USD", ignoreCase = true) || text.contains("$") -> "USD"
        text.contains("EUR", ignoreCase = true) || text.contains("€") -> "EUR"
        else -> null
    }

    private fun extractMerchant(text: String, isOutgoingTransfer: Boolean): String? {
        if (isOutgoingTransfer) {
            RECIPIENT.find(text)?.groupValues?.get(1)?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { return it }
        }
        return MERCHANT.findAll(text)
            .map { it.groupValues[1].trim() }
            .firstOrNull { candidate ->
                val firstWord = candidate.substringBefore(" ")
                candidate.isNotEmpty() && IGNORED_MERCHANTS.none {
                    candidate.equals(it, ignoreCase = true) || firstWord.equals(it, ignoreCase = true)
                }
            }
            // "PACU 11500201" is a terminal code, show it as an ATM
            ?.let { if (it.startsWith(ATM_TERMINAL_PREFIX, ignoreCase = true)) "ATM" else it }
    }

    // ---------- helpers ----------

    private fun containsAny(text: String, keywords: List<String>) = keywords.any { text.contains(it) }

    /** "4,588.30" -> 458830. Returns null if the text is not a number. */
    private fun toCents(raw: String): Long? = try {
        BigDecimal(raw.replace(",", "")).movePointRight(2).toLong()
    } catch (_: NumberFormatException) {
        null
    }

    private fun convertArabicDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val index = ARABIC_INDIC.indexOf(ch).takeIf { it != -1 } ?: EASTERN_ARABIC_INDIC.indexOf(ch)
            sb.append(if (index != -1) '0' + index else ch)
        }
        return sb.toString()
    }

    private companion object {
        const val ARABIC_INDIC = "٠١٢٣٤٥٦٧٨٩"
        const val EASTERN_ARABIC_INDIC = "۰۱۲۳۴۵۶۷۸۹"

        val OTP_KEYWORDS = listOf(
            "otp", "verification", "passcode", "password", "activation", "v-pass", "one time",
            "رمز التحقق", "كود التفعيل", "رمز تفعيل", "الكود otp", "كود سرى", "الكود سرى",
            "عدم مشاركته", "عدم مشاركة", "لا تشاركه", "الرمز السري", "رمز سرى"
        )
        val FAILED_KEYWORDS = listOf(
            "تم رفض", "رفض المعاملة", "معاملة مرفوضة", "عملية مرفوضة", "مرفوضة", "غير ناجحة",
            "declined", "rejected", "failed transaction", "unsuccessful"
        )
        val OUTGOING_TRANSFER = listOf(
            "تم تنفيذ تحويل لحظي", "تحويل لحظي من", "تحويل صادر", "تم تحويل", "تحويل من", "تحويل مبلغ",
            "sent transfer", "outgoing transfer", "transfer to", "transferred to"
        )
        val INCOMING_TRANSFER = listOf(
            "تم إضافة تحويل لحظي", "تحويل لحظي لبطاقتكم", "تحويل لحظي لحسابكم", "تحويل وارد",
            "تحويل إلى", "تحويل الي", "تم قيد", "incoming transfer", "transfer from"
        )
        val EXPENSE_KEYWORDS = listOf(
            "debit", "debited", "purchase", "spent", "paid", "withdrawn", "payment", "atm", "bill",
            "خصم", "تم خصم", "عملية خصم", "خصمت", "تم سحب", "تم الخصم", "شراء", "دفع", "سحب", "مشتريات",
            "سداد", "فاتورة", "دفع فاتورة"
        )
        val INCOME_KEYWORDS = listOf(
            "credit", "credited", "received", "deposited", "refund", "added", "salary",
            "إيداع", "إضافة", "تم إضافة", "عملية إضافة", "قيد لصالحكم", "تم القيد", "استرداد",
            "تم استلام مبلغ","تحويل وارد", "إضافة الراتب", "قيد لحسابكم"
        )
        val CONTEXT_KEYWORDS = listOf(
            "card", "account", "acct", "al ahly", "nbe", "ahly", "vf-cash",
            "بطاقة", "بطاقتكم", "بطاقه", "حساب", "حسابكم", "حساباتكم", "تحويل لحظي",
            "الاهلي", "الأهلي", "عملية", "تحويل"
        )
        /** Card descriptors that must not be read as a direction ("prepaid" contains "دفع"). */
        val NEUTRAL_PHRASES = listOf("مسبقة الدفع", "مسبوقة الدفع", "credit card", "بطاقة ائتمان")

        const val ATM_TERMINAL_PREFIX = "PACU"

        val IGNORED_MERCHANTS = setOf("بطاقة", "بطاقتكم", "بطاقه", "حساب", "حسابكم")

        // 1234567890121713, xxxx-xxxx-xxxx-1713, **** **** **** 1713
        val LAST4_FULL_CARD = Regex("""(?<!\d)(?:[*x\d]{4}[-\s]?){3}(\d{4})(?!\d)""", RegexOption.IGNORE_CASE)
        // ****1713, xxxx-1713, *1713, **4321
        val LAST4_MASKED = Regex("""[*x.-]{2,}\s*(\d{4})(?!\d)""", RegexOption.IGNORE_CASE)
        // Card 1713, account ending in 1713, بطاقة رقم 0987, حسابكم 4321, المنتهي ب 4321
        val LAST4_KEYWORD = Regex(
            """(?iu)(?<![\p{L}\p{N}])(?:card|account|acct|ending(?:\s+with|\s+in)?|بطاقة|بطاقتكم|بطاقه|حساب|حسابكم|حساباتكم|المنتهي\s*(?:بـ|ب)?)(?![\p{L}\p{N}])[^\d\n]{0,40}?(?:رقم|no\.?|#)?\s*[*x.-]*(\d{4})(?!\d)"""
        )
        // "رقم 1713" but not "رقم مرجعي ..."
        val LAST4_NUMBER_WORD = Regex("""(?iu)(?<![\p{L}\p{N}])رقم\s+(?!مرجعي\b)(\d{4})(?!\d)""")

        val AMOUNT = Regex(
            """(?i)(?:debited by|credited with|amount|egp|usd|eur|ج\.م|جم|جنيه|بمبلغ|مبلغ|بقيمة|قيمة|خصم|تم خصم|عملية خصم|إضافة|تم إضافة|عملية إضافة|سحب|شراء|سداد)\s*(?:egp|usd|eur|ج\.م|جم)?\s*([\d,]+(?:\.\d{1,2})?)|([\d,]+(?:\.\d{1,2})?)\s*(?:egp|usd|eur|ج\.م|جم|جنيه|le|l\.e)"""
        )
        val BALANCE = Regex(
            """(?i)(?:bal|balance|available|available bal|available balance|الرصيد المتاح|الرصيد الحالى|الرصيد الحالي|الرصيد|رصيد|المتاح)\s*(?:now|is|:)?\s*(?:egp|usd|eur|ج\.م|جم)?\s*([\d,]+(?:\.\d{1,2})?)"""
        )

        private const val STOP_WORDS =
            """on|date|card|bal|available|EGP|USD|EUR|ج\.م|جم|يوم|في|بتاريخ|الساعة|رقم|بطاقة|بطاقتكم|لعدم|للمزيد|المتاح|من|من خلال"""
        private const val NAME_CHARS = """[A-Za-z0-9\u0600-\u06FF\s._*-]+?"""
        private const val NAME_END = """(?=\s+(?:$STOP_WORDS)(?=\s|$|\.|,)|\.|,|$)"""

        val RECIPIENT = Regex("""(?i)(?:إلى|الى|to)\s+($NAME_CHARS)$NAME_END""")
        val MERCHANT = Regex(
            """(?i)(?:من\s+خلال|عبر|at|from|لدى|عند|من|التاجر|تاجر)\s+($NAME_CHARS)$NAME_END"""
        )
    }
}
