package com.example.xpay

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
}
