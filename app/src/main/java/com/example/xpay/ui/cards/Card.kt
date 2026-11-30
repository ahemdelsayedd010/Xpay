package com.example.xpay.ui.cards

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class Card(
    val id: String = "",
    val brandId: Int,
    val holderName: String,
    val cardNumber: String,
    val availableBalance: Long,
    val expiryMonth: Int,
    val expiryYear: Int,
    val cardType: String,
    val isFrozen: Boolean = false,
    val cardBg: Color? = Color.Black
)
