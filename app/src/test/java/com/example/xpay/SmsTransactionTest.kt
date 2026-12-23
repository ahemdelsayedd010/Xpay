package com.example.xpay

import com.example.xpay.data.model.Category
import com.example.xpay.data.model.TransactionType
import com.example.xpay.data.sms.SmsTransactionParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SmsTransactionTest {

    private val parser = SmsTransactionParser()

    val sms1 = "Thank you for using BM card ****1713 now Debited by EGP 55.00 at Vodafone T on 02/12 ,available now EGP 20.60  for more info call 19888."
    val sms2 = "عميلنا العزيز، برجاء عدم الافصاح عن الكود OTP: 32642 الصالح لمره واحدة لإتمام معاملة الدفع بمبلغ EGP 14.29 من TOP UP ETISALAT EGYPT بطاقة رقم xxxx-xxxx-xxxx-1713 و عدم مشاركته مع أي طرف بأي وسيلة كانت."
    val sms3 = "عميلنا العزيز، تم إضافة الراتب لبطاقتكم اليوم. الان يمكنك الحصول على قرض شخصي خلال ساعة بدون مستندات أو مصاريف، للتقديم اضغط https://bnkmsr.com/41wzUrm"
    val sms4 = "Thank you for using BM card ****1713 now Debited by EGP 55.00 at Vodafone T on 02/12 ,available now EGP 20.60  for more info call 19888."
    val sms5 = "تم إضافة تحويل لحظي لبطاقتكم مسبقة الدفع بمبلغ 48.50 جم من ADAM MOHAMED SHAKER رقم مرجعي 413543692993 يوم 12-17 الساعة 11:21 للمزيد اتصل بـ 19623"
    val sms6 = "هذا الكود سرى 725294. يرجى عدم مشاركته مع أي شخص آخر، وهو مخصص لعملية الشراء التي تقوم بها الآن بمبلغ EGP 4,588.30 عند التاجر SuperApp في 17.12.2026 11:24 بالبطاقة رقم 0987."
    val sms7 = "تم خصم 4588.3 جم من بطاقة المرتبات رقم 0987  عند AMAN ELECTRONIC يوم 12-17 الساعة 15:51 المتاح 4.25 جم للمزيد اتصل ب 19623."
    val sms8 = "تم خصم مبلغ EGP 398.41 بتاريخ 24/10 الساعة 11:29:12 من بطاقة الخصم المباشر 5202 من خلال PACU 11500201"
    val sms9 = "تم رفض المعاملة التي تمت على 5202 من خلال CIB-Amoun Hotel بتاريخ 24/10 لعدم وجود رصيد كافي"
    val sms10 = "تم تنفيذ تحويل لحظي من بطاقتكم مسبقة الدفع بمبلغ 2.00 جم إلى السيد ا** ع*** رقم مرجعي 422967125692 يوم 10-06 الساعة 14:48 للمزيد اتصل بـ 19623"
    val sms10b = "تم تنفيذ تحويل لحظي من بطاقتكم مسبقة الدفع بمبلغ 21.00 جم إلى Ahmed E*** A**** H** رقم مرجعي 814795616692 يوم 12-13 الساعة 13:58 للمزيد اتصل بـ 19623"

    val smsAlAhly1 = "Al Ahly Net: تم خصم مبلغ 1,500.00 جم من حساب رقم **4321 لدى Carrefour بتاريخ 15/01. الرصيد المتاح 12,450.00 جم"
    val smsAlAhly2 = "تم خصم بقيمة 450.00 جم من حسابكم رقم **1234 لصلاحية سداد فاتورة كهرباء"
    val smsAlAhly3 = "Al Ahly Net: تم إضافة مبلغ 10,000.00 جم لحسابكم رقم **4321 تحويل وارد"
    val smsAlAhly4 = "تم سحب مبلغ 1,000.00 جم من ماكينة NBE بالبطاقة رقم **5897 الرصيد المتاح 4,000.00 جم"
    val vfCashSms = ""

    @Test
    fun testSms1_DebitTransaction_ParsedSuccessfully() {
        val result = parser.parse(sms1)
        assertNotNull("SMS 1 should be parsed as a valid debit transaction", result)
        assertEquals("1713", result?.last4)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals(5500L, result?.amountCents)
        assertEquals(2060L, result?.balanceCents)
        assertEquals("Vodafone T", result?.merchant)
    }

    @Test
    fun testSms2_OtpMessage_Ignored() {
        val result = parser.parse(sms2)
        assertNull("SMS 2 contains an OTP code and MUST be ignored (return null)", result)
    }

    @Test
    fun testSms3_LoanAdMessage_Ignored() {
        val result = parser.parse(sms3)
        assertNull("SMS 3 is a promotional loan ad and MUST be ignored (return null)", result)
    }

    @Test
    fun testSms4_DuplicateDebitTransaction_ParsedConsistently() {
        val result = parser.parse(sms4)
        assertNotNull("SMS 4 should parse consistently as a valid transaction", result)
        assertEquals("1713", result?.last4)
        assertEquals(5500L, result?.amountCents)
        assertEquals(2060L, result?.balanceCents)
    }

    @Test
    fun testSms5_IncomeTransferWithoutLast4_ParsedAsIncome() {
        val result = parser.parse(sms5)
        assertNotNull("SMS 5 is a real instant income transfer and should be parsed", result)
        assertNull("SMS 5 does not include card last4 digits", result?.last4)
        assertEquals(TransactionType.INCOME, result?.type)
        assertEquals(4850L, result?.amountCents)
        assertEquals("EGP", result?.currency)
        assertEquals("ADAM MOHAMED SHAKER", result?.merchant)
    }

    @Test
    fun testSms6_ArabicSecretOtpMessage_Ignored() {
        val result = parser.parse(sms6)
        assertNull("SMS 6 is a secret OTP verification code and MUST be ignored (return null)", result)
    }

    @Test
    fun testSms7_ArabicDebitTransaction_ParsedSuccessfully() {
        val result = parser.parse(sms7)
        assertNotNull("SMS 7 should be parsed as a valid Arabic debit transaction", result)
        assertEquals("0987", result?.last4)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals(458830L, result?.amountCents)
        assertEquals("EGP", result?.currency)
        assertEquals(425L, result?.balanceCents)
        assertEquals("AMAN ELECTRONIC", result?.merchant)
    }

    @Test
    fun testSms8_ArabicDebitTransaction_ParsedSuccessfully() {
        val result = parser.parse(sms8)
        assertNotNull("SMS 8 should be parsed as a valid Arabic debit transaction", result)
        assertEquals("5202", result?.last4)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals(39841L, result?.amountCents)
        assertEquals("EGP", result?.currency)
        assertNull(result?.balanceCents)
        assertEquals("ATM", result?.merchant)
    }

    @Test
    fun testSms5_WithCardNumber_ParsedAsIncome() {
        val sms5WithCard = "تم إضافة تحويل لحظي لبطاقتكم مسبقة الدفع رقم 1713 بمبلغ 48.50 جم من ADAM MOHAMED SHAKER رقم مرجعي 413543692993 يوم 12-17 الساعة 11:21 للمزيد اتصل بـ 19623"
        val result = parser.parse(sms5WithCard)
        assertNotNull("SMS 5 with card number should parse as income transaction", result)
        assertEquals("1713", result?.last4)
        assertEquals(TransactionType.INCOME, result?.type)
        assertEquals(4850L, result?.amountCents)
        assertEquals("EGP", result?.currency)
        assertEquals("ADAM MOHAMED SHAKER", result?.merchant)
    }

    @Test
    fun testSms9_DeclinedTransaction_Ignored() {
        val result = parser.parse(sms9)
        assertNull("SMS 9 is a declined transaction and MUST be ignored (return null)", result)
    }

    @Test
    fun testSms10_OutgoingTransferArabicRecipient_ParsedAsTransferExpense() {
        val result = parser.parse(sms10)
        assertNotNull("SMS 10 should be parsed as an outgoing transfer", result)
        assertNull("SMS 10 does not include card last4 digits", result?.last4)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals(Category.TRANSFERS, result?.category)
        assertEquals(200L, result?.amountCents)
        assertEquals("EGP", result?.currency)
        assertEquals("السيد ا** ع***", result?.merchant)
    }

    @Test
    fun testSms10b_OutgoingTransferEnglishRecipient_ParsedAsTransferExpense() {
        val result = parser.parse(sms10b)
        assertNotNull("SMS 10b should be parsed as an outgoing transfer", result)
        assertNull("SMS 10b does not include card last4 digits", result?.last4)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals(Category.TRANSFERS, result?.category)
        assertEquals(2100L, result?.amountCents)
        assertEquals("EGP", result?.currency)
        assertEquals("Ahmed E*** A**** H**", result?.merchant)
    }

    @Test
    fun testAlAhly1_DebitAccount_ParsedSuccessfully() {
        val result = parser.parse(smsAlAhly1)
        assertNotNull("Al Ahly SMS 1 should be parsed", result)
        assertEquals("4321", result?.last4)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals(150000L, result?.amountCents)
        assertEquals(1245000L, result?.balanceCents)
        assertEquals("Carrefour", result?.merchant)
    }

    @Test
    fun testAlAhly2_BqimaExpense_ParsedSuccessfully() {
        val result = parser.parse(smsAlAhly2)
        assertNotNull("Al Ahly SMS 2 with 'بقيمة' should be parsed", result)
        assertEquals("1234", result?.last4)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals(45000L, result?.amountCents)
    }

    @Test
    fun testAlAhly3_CreditAccount_ParsedSuccessfully() {
        val result = parser.parse(smsAlAhly3)
        assertNotNull("Al Ahly SMS 3 credit should be parsed", result)
        assertEquals("4321", result?.last4)
        assertEquals(TransactionType.INCOME, result?.type)
        assertEquals(1000000L, result?.amountCents)
    }

    @Test
    fun testAlAhly4_AtmWithdrawal_ParsedSuccessfully() {
        val result = parser.parse(smsAlAhly4)
        assertNotNull("Al Ahly SMS 4 ATM withdrawal should be parsed", result)
        assertEquals("5897", result?.last4)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals(100000L, result?.amountCents)
        assertEquals(400000L, result?.balanceCents)
    }
}
