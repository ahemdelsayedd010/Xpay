package com.example.xpay.data.local

import androidx.room.withTransaction
import com.example.xpay.data.local.entities.CardEntity
import com.example.xpay.data.local.entities.NotificationEntity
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
    const val VIRTUAL_CARD_ID = "card-virtual-1"

    suspend fun ensureDefaultAccount(db: AppDatabase): UserAccountEntity {
        val existing = db.userAccountDao().getUserAccountById(ACCOUNT_ID)
            ?: db.userAccountDao().getFirstAccount()
        if (existing != null) return existing

        val defaultAccount = UserAccountEntity(
            id = ACCOUNT_ID,
            name = "New User",
            balanceCents = 0L,
            maskedAccountNumber = "0012482983"
        )
        db.userAccountDao().insertUserAccount(defaultAccount)
        return defaultAccount
    }

    // Runs once: if the account already exists, nothing happens.
    suspend fun seedIfEmpty(db: AppDatabase) {
        if (db.userAccountDao().getUserAccountById(ACCOUNT_ID) != null) return

        db.withTransaction {
            val defaultName = "New User"

            // Seed main user account with realistic balance ($2,850.50)
            ensureDefaultAccount(db)

            // Seed primary physical card
            db.cardDao().insertCard(
                CardEntity(
                    id = CARD_ID,
                    accountId = ACCOUNT_ID,
                    brand = "MASTERCARD",
                    type = "Physical",
                    last4 = "5897",
                    holderName = defaultName,
                    expireMonth = 5,
                    expireYear = 2029,
                    isFrozen = false,
                    monthlyLimitCents = 300_000L
                )
            )

            // Seed secondary virtual card
            db.cardDao().insertCard(
                CardEntity(
                    id = VIRTUAL_CARD_ID,
                    accountId = ACCOUNT_ID,
                    brand = "VISA",
                    type = "Virtual",
                    last4 = "2418",
                    holderName = defaultName,
                    expireMonth = 11,
                    expireYear = 2028,
                    isFrozen = false,
                    monthlyLimitCents = 100_000L
                )
            )

            // Seed transactions
            db.transactionDao().insertAllTransactions(fakeTransactions())

            // Seed initial notifications
            db.notificationDao().insertAllNotifications(initialNotifications())
        }
    }

    private fun initialNotifications(): List<NotificationEntity> {
        val now = System.currentTimeMillis()
        val hour = TimeUnit.HOURS.toMillis(1)
        val day = TimeUnit.DAYS.toMillis(1)

        return listOf(
            NotificationEntity(
                accountId = ACCOUNT_ID,
                title = "Welcome to Xpay!",
                message = "Your account is active. Enjoy fast and secure financial tracking.",
                type = "SYSTEM",
                isRead = false,
                createdAt = now - (2 * hour)
            ),
            NotificationEntity(
                accountId = ACCOUNT_ID,
                title = "Salary Direct Deposit",
                message = "Direct Deposit of $3,500.00 received from Employer.",
                type = "TRANSACTION",
                isRead = false,
                createdAt = now - (1 * day)
            ),
            NotificationEntity(
                accountId = ACCOUNT_ID,
                title = "Monthly Card Spending Limit",
                message = "You have used 24% of your $3,000.00 monthly card limit.",
                type = "SYSTEM",
                isRead = true,
                createdAt = now - (3 * day)
            ),
            NotificationEntity(
                accountId = ACCOUNT_ID,
                title = "Security Standard",
                message = "Your account is protected with 256-bit bank-grade encryption.",
                type = "SYSTEM",
                isRead = true,
                createdAt = now - (5 * day)
            )
        )
    }

    private fun fakeTransactions(): List<TransactionEntity> {
        val list = mutableListOf<TransactionEntity>()
        val now = System.currentTimeMillis()
        val day = TimeUnit.DAYS.toMillis(1)
        val random = Random(42)

        val foodItems = listOf(
            "Starbucks" to 575L,
            "Uber Eats" to 2480L,
            "McDonald's" to 1250L,
            "Talabat" to 1890L,
            "Whole Foods Supermarket" to 6430L,
            "Kazion Market" to 3499L
        )

        val subItems = listOf(
            "Netflix" to 1599L,
            "Spotify Premium" to 1099L,
            "Amazon Prime" to 1499L,
            "Apple Music" to 1099L
        )

        val transfers = listOf(
            "To Sara Ali" to 4500L,
            "To John Chris" to 8000L,
            "From Alex Smith" to 12000L
        )

        // 1. Generate realistic daily transactions for last 14 days
        for (i in 0..13) {
            val ts = now - (i * day)
            val (foodMerchant, foodAmount) = foodItems[i % foodItems.size]
            list.add(
                TransactionEntity(
                    accountId = ACCOUNT_ID,
                    cardId = CARD_ID,
                    category = Category.FOOD,
                    type = TransactionType.EXPENSE,
                    amountCents = foodAmount + random.nextLong(-100L, 200L).coerceAtLeast(0L),
                    status = TransactionStatus.COMPLETED,
                    merchant = foodMerchant,
                    timestamp = ts
                )
            )

            if (i % 3 == 0) {
                val (subMerchant, subAmount) = subItems[(i / 3) % subItems.size]
                list.add(
                    TransactionEntity(
                        accountId = ACCOUNT_ID,
                        cardId = CARD_ID,
                        category = Category.SUBSCRIPTIONS,
                        type = TransactionType.EXPENSE,
                        amountCents = subAmount,
                        status = TransactionStatus.COMPLETED,
                        merchant = subMerchant,
                        timestamp = ts
                    )
                )
            }

            if (i % 4 == 0) {
                val (transferMerchant, transferAmount) = transfers[(i / 4) % transfers.size]
                val isIncome = transferMerchant.startsWith("From")
                list.add(
                    TransactionEntity(
                        accountId = ACCOUNT_ID,
                        cardId = if (isIncome) null else CARD_ID,
                        category = if (isIncome) Category.INCOME else Category.TRANSFERS,
                        type = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE,
                        amountCents = transferAmount,
                        status = TransactionStatus.COMPLETED,
                        merchant = transferMerchant,
                        timestamp = ts
                    )
                )
            }

            if (i == 1 || i == 12) {
                list.add(
                    TransactionEntity(
                        accountId = ACCOUNT_ID,
                        category = Category.INCOME,
                        type = TransactionType.INCOME,
                        amountCents = 350_000L,
                        status = TransactionStatus.COMPLETED,
                        merchant = "Salary / Direct Deposit",
                        timestamp = ts
                    )
                )
            }
        }

        // 2. Generate historical transactions across last 90 days for Month & Year analytics
        for (i in 14..90 step 2) {
            val ts = now - (i * day)
            val (foodMerchant, foodAmount) = foodItems[i % foodItems.size]
            list.add(
                TransactionEntity(
                    accountId = ACCOUNT_ID,
                    cardId = CARD_ID,
                    category = if (i % 2 == 0) Category.FOOD else Category.SUBSCRIPTIONS,
                    type = TransactionType.EXPENSE,
                    amountCents = foodAmount,
                    status = TransactionStatus.COMPLETED,
                    merchant = foodMerchant,
                    timestamp = ts
                )
            )
        }

        return list
    }
}
