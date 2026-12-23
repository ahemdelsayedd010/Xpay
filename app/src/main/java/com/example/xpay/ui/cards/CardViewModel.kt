package com.example.xpay.ui.cards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.xpay.R
import com.example.xpay.data.local.DatabaseSeeder
import com.example.xpay.data.local.entities.CardEntity
import com.example.xpay.data.repository.CardRepository
import com.example.xpay.data.repository.TransactionRepository
import com.example.xpay.ui.mapper.toUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class AllCardUiState(
    val allCards: List<Card> = emptyList(),
    val isLoading: Boolean = false
)

class CardViewModel(
    private val cardRepository: CardRepository,
    private val transactionsRepository: TransactionRepository
    ): ViewModel() {

    private val _cards = MutableStateFlow(AllCardUiState(isLoading = true))
    val cards: StateFlow<AllCardUiState> = _cards.asStateFlow()

    private val _spentByMonth = MutableStateFlow(0L)
    val spentByMonth: StateFlow<Long> = _spentByMonth.asStateFlow()

    init {
        loadCards()
        loadMonthlySpending()
    }

    fun loadMonthlySpending() {
        viewModelScope.launch {
            val (from, to) = currentMonthRange()
            transactionsRepository.spentBetween(from, to).collect { totalCents ->
                _spentByMonth.value = totalCents
            }
        }
    }

    private fun currentMonthRange(): Pair<Long, Long> {
        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfMonth = calendar.timeInMillis
        return Pair(startOfMonth, now)
    }

    private fun loadCards() {
        viewModelScope.launch {
            cardRepository.allCards.collect { entities ->
               val uiCards =  entities.map { it.toUi() }
                _cards.update { currentState ->
                    currentState.copy(
                        allCards = uiCards,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun addCard(card: Card) {
        viewModelScope.launch {
            val entity = CardEntity(
                accountId = DatabaseSeeder.ACCOUNT_ID, // "acc-main"
                brand = when (card.brandId) {
                    R.drawable.ic_mastercard3_foreground -> "mastercard"
                    R.drawable.ic_visa2_foreground -> "visa"
                    R.drawable.ic_paypal_foreground -> "paypal"
                    else -> "mastercard"
                },
                type = card.cardType,
                last4 = card.cardNumber.filter { it.isDigit() }.takeLast(4),
                holderName = card.holderName,
                expireMonth = card.expiryMonth,
                expireYear = card.expiryYear,
                isFrozen = false,
                monthlyLimitCents = card.availableBalance
            )
            cardRepository.insertCard(entity)
        }
    }
    fun updateMonthlyLimit(cardId: String, limitCents: Long) {
        viewModelScope.launch {
            cardRepository.updateMonthlyLimit(cardId = cardId, limitCents)
        }
    }

    fun toggleFreezeCard(cardId: String, currentFreezeStatus: Boolean) {
        viewModelScope.launch {
            cardRepository.updateCardFreezeStatus(cardId = cardId, isFrozen = !currentFreezeStatus)
        }
    }
}
