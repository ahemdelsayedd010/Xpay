package com.example.xpay.data.local

import androidx.room.withTransaction
import com.example.xpay.data.local.entities.CardEntity
import com.example.xpay.data.local.entities.TransactionEntity
import com.example.xpay.data.local.entities.UserAccountEntity
import com.example.xpay.data.model.Category
import com.example.xpay.data.model.TransactionStatus
import com.example.xpay.data.model.TransactionType
import java.util.concurrent.TimeUnit
import kotlin.random.Random

object DatabaseSeeder {

    const val ACCOUNT_ID = "acc-main"
    const val CARD_ID = "card-main"

    // Runs once: if the account already exists, nothing happens.
    suspend fun seedIfEmpty(db: AppDatabase) {
        if (db.userAccountDao().getUserAccountById(ACCOUNT_ID) != null) return

        db.withTransaction {
            db.userAccountDao().insertUserAccount(
                UserAccountEntity(
                    id = ACCOUNT_ID,
                    name = "Ahmed Elsayed",
                    balanceCents = 1_524_500L,
                    maskedAccountNumber = "0012482983"
                )
            )
            db.cardDao().insertCard(
                CardEntity(
                    id = CARD_ID,
                    accountId = ACCOUNT_ID,
                    brand = "MASTERCARD",
                    type = "Physical",
                    last4 = "5897",
                    holderName = "Ahmed Elsayed",
                    expireMonth = 5,
                    expireYear = 2029,
                    isFrozen = false,
                    monthlyLimitCents = 1_524_500L
                )
            )
            db.transactionDao().insertAllTransactions(fakeTransactions())
        }
    }

    private fun fakeTransactions(): List<TransactionEntity> {
        val list = mutableListOf<TransactionEntity>()
        val now = System.currentTimeMillis()
        val day = TimeUnit.DAYS.toMillis(1)
        val random = Random(42)

        val foodMerchants = listOf("Starbucks", "Uber Eats", "McDonald's", "Talabat", "Kazion")
        val subMerchants = listOf("Netflix", "Spotify", "Amazon Prime", "Apple Music")
        val transferMerchants = listOf("To John Chris", "To Sara Ali", "To Luke Kamaru")

        // 1. Generate daily transactions for last 14 days (Current week + Previous week for comparison)
        for (i in 0..13) {
            val ts = now - (i * day)
            list.add(
                TransactionEntity(
                    accountId = ACCOUNT_ID,
                    cardId = CARD_ID,
                    category = Category.FOOD,
                    type = TransactionType.EXPENSE,
                    amountCents = random.nextLong(2_500L, 12_500L),
                    status = TransactionStatus.COMPLETED,
                    merchant = foodMerchants[i % foodMerchants.size],
                    timestamp = ts
                )
            )
            if (i % 2 == 0) {
                list.add(
                    TransactionEntity(
                        accountId = ACCOUNT_ID,
                        cardId = CARD_ID,
                        category = Category.SUBSCRIPTIONS,
                        type = TransactionType.EXPENSE,
                        amountCents = random.nextLong(1_800L, 6_000L),
                        status = TransactionStatus.COMPLETED,
                        merchant = subMerchants[i % subMerchants.size],
                        timestamp = ts
                    )
                )
            }
            if (i % 3 == 0) {
                list.add(
                    TransactionEntity(
                        accountId = ACCOUNT_ID,
                        cardId = CARD_ID,
                        category = Category.TRANSFERS,
                        type = TransactionType.EXPENSE,
                        amountCents = random.nextLong(15_000L, 85_000L),
                        status = TransactionStatus.COMPLETED,
                        merchant = transferMerchants[(i / 3) % transferMerchants.size],
                        timestamp = ts
                    )
                )
            }
            if (i % 5 == 0) {
                list.add(
                    TransactionEntity(
                        accountId = ACCOUNT_ID,
                        category = Category.INCOME,
                        type = TransactionType.INCOME,
                        amountCents = random.nextLong(50_000L, 150_000L),
                        status = TransactionStatus.COMPLETED,
                        merchant = "Salary / Payout",
                        timestamp = ts
                    )
                )
            }
        }

        // 2. Generate historical transactions across last 90 days for Month & Year analytics
        for (i in 15..90 step 2) {
            val ts = now - (i * day)
            val cat = when (i % 3) {
                0 -> Category.FOOD
                1 -> Category.SUBSCRIPTIONS
                else -> Category.TRANSFERS
            }
            list.add(
                TransactionEntity(
                    accountId = ACCOUNT_ID,
                    cardId = CARD_ID,
                    category = cat,
                    type = TransactionType.EXPENSE,
                    amountCents = random.nextLong(3_000L, 45_000L),
                    status = TransactionStatus.COMPLETED,
                    merchant = foodMerchants[i % foodMerchants.size],
                    timestamp = ts
                )
            )
        }

        return list
    }
}
