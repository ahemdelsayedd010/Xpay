package com.example.xpay.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.xpay.data.model.TransactionsFilter
import com.example.xpay.data.repository.TransactionRepository
import com.example.xpay.ui.components.Transaction
import com.example.xpay.ui.mapper.toUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AllTransactionsUiState(
    val filter: TransactionsFilter = TransactionsFilter.ALL,
    val transactions: List<Transaction> = emptyList(),
    val isLoading: Boolean = false
)

class AllTransactionsViewModel(
    transactionRepository: TransactionRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(TransactionsFilter.ALL)
    val filter: StateFlow<TransactionsFilter> = _filter

    val uiState: StateFlow<AllTransactionsUiState> = combine(
        _filter,
        transactionRepository.allTransactions
    ) { currentFilter, entities ->
        val mappedList = entities.map { it.toUi() }

        val filteredList = when (currentFilter) {
            TransactionsFilter.ALL -> mappedList
            TransactionsFilter.EXPENSE -> mappedList.filter { !it.isIncoming }
            TransactionsFilter.INCOME -> mappedList.filter { it.isIncoming }
        }

        AllTransactionsUiState(
            filter = currentFilter,
            transactions = filteredList,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AllTransactionsUiState(isLoading = true)
    )

    fun onFilterSelected(filter: TransactionsFilter) {
        _filter.value = filter
    }
}
