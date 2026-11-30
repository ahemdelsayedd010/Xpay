package com.example.xpay.ui.mapper

import com.example.xpay.R
import com.example.xpay.data.local.entities.CardEntity
import com.example.xpay.ui.cards.Card

fun CardEntity.toUi(): Card {
    return Card(
        id = id,
        brandId = when (brand.lowercase()) {
            "mastercard" -> R.drawable.ic_mastercard3_foreground
            "visa" -> R.drawable.ic_visa2_foreground
            "paypal" -> R.drawable.ic_paypal_foreground
            else -> R.drawable.ic_mastercard3_foreground
        },
        holderName = holderName,
        cardNumber = "**** **** **** $last4",
        availableBalance = monthlyLimitCents,
        expiryMonth = expireMonth,
        expiryYear = expireYear,
        cardType = type,
        isFrozen = isFrozen
    )
}
