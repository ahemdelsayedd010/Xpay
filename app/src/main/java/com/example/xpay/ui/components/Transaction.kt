package com.example.xpay.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.example.xpay.data.model.TransactionStatus

@Immutable
data class Transaction(
    val id: String,
    @DrawableRes val iconId: Int,
    val category: String,
    val title: String,
    val amountCents: Long,
    val date: String,
    val isIncoming: Boolean = true,
    val status: TransactionStatus = TransactionStatus.COMPLETED
)
