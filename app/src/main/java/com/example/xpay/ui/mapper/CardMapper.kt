package com.example.xpay.ui.mapper

import androidx.compose.ui.graphics.Color
import com.example.xpay.R
import com.example.xpay.data.local.entities.CardEntity
import com.example.xpay.ui.cards.Card

fun CardEntity.toUi(): Card {
    val (brandRes, bg) = when (brand.lowercase()) {
        "mastercard" -> Pair(R.drawable.ic_mastercard3_foreground, Color(0xFF0F0F11))
        "visa" -> Pair(R.drawable.ic_visa2_foreground, Color(0xFF334155))
        "paypal" -> Pair(R.drawable.ic_paypal_foreground, Color(0xFF1E3A8A))
        else -> Pair(R.drawable.ic_mastercard3_foreground, Color(0xFF0F0F11))
    }

    return Card(
        id = id,
        brandId = brandRes,
        holderName = holderName,
        cardNumber = "**** **** **** $last4",
        availableBalance = monthlyLimitCents,
        expiryMonth = expireMonth,
        expiryYear = expireYear,
        cardType = type,
        isFrozen = isFrozen,
        cardBg = bg
    )
}
