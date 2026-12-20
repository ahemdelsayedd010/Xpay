package com.example.xpay

import android.app.Application
import androidx.room.Room
import com.example.xpay.data.local.AppDatabase
import com.example.xpay.data.local.DatabaseSeeder
import com.example.xpay.data.repository.AccountRepository
import com.example.xpay.data.repository.BankSenderRepository
import com.example.xpay.data.repository.CardRepository
import com.example.xpay.data.repository.TransactionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class XpayApp : Application() {
    val database by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "xpay.db")
            .fallbackToDestructiveMigration(true) // development only
            .build()
    }

    val transactionRepository by lazy {
        TransactionRepository(database.transactionDao())
    }

    val cardRepository by lazy {
        CardRepository(database.cardDao(), database.transactionDao())
    }

    val accountRepository by lazy {
        AccountRepository(database.userAccountDao())
    }

    val bankSenderRepository by lazy {
        BankSenderRepository(this)
    }

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(Dispatchers.IO).launch {
            DatabaseSeeder.seedIfEmpty(database)
        }
    }
}
