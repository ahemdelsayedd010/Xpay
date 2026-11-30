package com.example.xpay.ui.mapper

import com.example.xpay.R
import com.example.xpay.data.local.entities.TransactionEntity
import com.example.xpay.ui.components.Transaction

fun TransactionEntity.toUi(): Transaction {
    return Transaction(
        id = id,
        iconId = R.drawable.ic_cards,
        category = "",
        title = merchant,
        amountCents = amountCents,
        date = "",
        isIncoming = category.label == "Income",
        status = status
    )
}