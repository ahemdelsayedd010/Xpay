package com.example.xpay.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.xpay.data.local.entities.UserAccountEntity
import com.example.xpay.data.repository.AccountRepository
import com.example.xpay.ui.mapper.formatTimestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SavingsAccountUiState(
    val accountNumber: String = "",
    val name: String = "",
    val balanceCents: Long = 0L,
    val lastUpdated: String = "",
    val isLoading: Boolean = false
)

class HomeViewModel(private val accountRepository: AccountRepository): ViewModel(){

    private val _account = MutableStateFlow(SavingsAccountUiState(isLoading = true))
    val account: StateFlow<SavingsAccountUiState> = _account.asStateFlow()

    init {
        loadAccount()
    }
    private fun loadAccount(){
        viewModelScope.launch {
            accountRepository.account.collect { entity ->
                if (entity != null){
                    _account.update {
                        SavingsAccountUiState(
                            accountNumber = entity.maskedAccountNumber,
                            name = entity.name,
                            balanceCents = entity.balanceCents,
                            lastUpdated = formatTimestamp(entity.lastUpdateAt),
                            isLoading = false
                        )
                    }
                }
            }
        }
    }

    fun getAccountById(id: String) {
        viewModelScope.launch {
            accountRepository.getAccountById(id)
        }
    }

    fun insertAccount(account: UserAccountEntity) {
        viewModelScope.launch {
            accountRepository.insertAccount(account)
        }
    }

    fun updateBalance(accountId: String, newBalanceCents: Long, timestamp: Long) {
        viewModelScope.launch {
            accountRepository.updateBalance(
                accountId = accountId,
                newBalanceCents = newBalanceCents,
                timestamp = timestamp
                )
        }
    }

}