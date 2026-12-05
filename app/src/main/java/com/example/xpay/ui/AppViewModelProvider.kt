package com.example.xpay.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.xpay.XpayApp
import com.example.xpay.ui.analytics.AnalyticsViewModel
import com.example.xpay.ui.cards.CardViewModel
import com.example.xpay.ui.home.HomeViewModel
import com.example.xpay.ui.transactions.AllTransactionsViewModel

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            AllTransactionsViewModel(
                transactionRepository = xpayApp().transactionRepository
            )
        }
        initializer {
            CardViewModel(
                cardRepository = xpayApp().cardRepository
            )
        }
        initializer {
            HomeViewModel(
                accountRepository = xpayApp().accountRepository
            )
        }
        initializer {
            AnalyticsViewModel(
                transactionRepository = xpayApp().transactionRepository
            )
        }
    }
}

fun CreationExtras.xpayApp(): XpayApp =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as XpayApp)
