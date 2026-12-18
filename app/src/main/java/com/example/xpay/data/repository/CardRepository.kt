package com.example.xpay.data.repository

import com.example.xpay.data.local.dao.CardDao
import com.example.xpay.data.local.dao.TransactionDao
import com.example.xpay.data.local.entities.CardEntity

class CardRepository(
    private val cardDao: CardDao,
    private val transactionDao: TransactionDao? = null
) {
    val allCards = cardDao.getAllCardsFlow()

    suspend fun updateCardFreezeStatus(cardId: String, isFrozen: Boolean) =
        cardDao.updateCardFreezeStatus(cardId = cardId, isFrozen = isFrozen)

    suspend fun updateMonthlyLimit(cardId: String, limitCents: Long) =
        cardDao.updateMonthlyLimit(cardId = cardId, limitCents = limitCents)

    suspend fun updateHolderName(accountId: String, holderName: String) =
        cardDao.updateHolderName(accountId = accountId, holderName = holderName)

    suspend fun insertCard(card: CardEntity) {
        cardDao.insertCard(card)
        // Auto-link any existing or past unlinked SMS transactions matching card's last4
        transactionDao?.linkUnlinkedTransactionsToCard(cardId = card.id, last4 = card.last4)
    }
}
