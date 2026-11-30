package com.example.xpay.ui.mapper

import com.example.xpay.R
import com.example.xpay.data.local.entities.TransactionEntity
import com.example.xpay.data.model.Category
import com.example.xpay.data.model.TransactionType
import com.example.xpay.ui.components.Transaction

/**
 * Maps a Room database [TransactionEntity] to the [Transaction] UI model.
 *
 * Status Mapping Note:
 * - [Transaction.status] directly reflects the Room database [TransactionEntity.status]
 *   enum (COMPLETED, PENDING, or FAILED) so the UI can display real transaction status.
 */
fun TransactionEntity.toUi(): Transaction {
    return Transaction(
        id = id,
        iconId = resolveIcon(category, type),
        category = resolveCategoryLabel(category, type),
        title = merchant,
        amountCents = amountCents,
        date = formatTimestamp(timestamp),
        isIncoming = (type == TransactionType.INCOME || type == TransactionType.RECIEVED),
        status = status
    )
}

/**
 * Exhaustive category icon resolution without an else branch
 * to ensure compiler error if a new Category is added in the future.
 */
private fun resolveIcon(category: Category, type: TransactionType): Int {
    return when (category) {
        Category.FOOD -> R.drawable.fork_knife
        Category.SUBSCRIPTIONS -> R.drawable.ic_arrows_left_right
        Category.TRANSFERS -> if (type == TransactionType.RECIEVED) R.drawable.ic_arrow_down_left else R.drawable.ic_arrow_up_right
        Category.INCOME -> R.drawable.ph_cards
        Category.OTHER -> R.drawable.ic_wallet
    }
}

/**
 * Category label formatting according to UI design rules:
 * - Transfers in / Received -> "Received"
 * - Transfers out / Debit -> "Debit"
 * - All other categories use their standard label (e.g. "Food", "Subscriptions").
 */
private fun resolveCategoryLabel(category: Category, type: TransactionType): String {
    return when (category to type) {
        Category.TRANSFERS to TransactionType.RECIEVED -> "Received"
        Category.TRANSFERS to TransactionType.INCOME -> "Income"
        Category.TRANSFERS to TransactionType.EXPENSE -> "Debit"
        else -> category.label
    }
}
