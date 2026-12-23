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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AllTransactionsUiState(
    val filter: TransactionsFilter = TransactionsFilter.ALL,
    val transactions: List<Transaction> = emptyList(),
    val isLoading: Boolean = false
)

class TransactionsViewModel(
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(TransactionsFilter.ALL)
    val filter: StateFlow<TransactionsFilter> = _filter

    private val _recentTransactions = MutableStateFlow<List<Transaction>> (emptyList())
    val recentTransactions: StateFlow<List<Transaction>> = _recentTransactions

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

    init {
        loadRecentTransactions()
    }
    fun loadRecentTransactions(limits: Int = 5) {
        viewModelScope.launch {
            transactionRepository.recent(limits).collect { entities ->
                _recentTransactions.value = entities.map { it.toUi() }
            }
        }
    }

    fun onFilterSelected(filter: TransactionsFilter) {
        _filter.value = filter
    }
}
