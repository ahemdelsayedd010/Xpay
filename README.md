# Xpay - Modern Mobile Banking & Fintech App 💳📱

A pixel-perfect, feature-rich Android mobile banking & financial tracking application built with **Jetpack Compose**, **Material 3**, **Room DB**, **Kotlin Coroutines & Flow**, **Reactive State Flow**, and **Phosphor Icons**.

---


| Home Screen | My Cards | Add Card Sheet | Set Monthly Limit |
| :---: | :---: | :---: | :---: |
| ![HomeScreen](C:\Quick Access\Xpay\0.jpeg) | ![CardsScreen](docs/screenshots/cards.png) | ![AddCardSheet](docs/screenshots/add_card.png) | ![MonthlyLimitSheet](docs/screenshots/monthly_limit.png) |


---

## Features

### 1. 📊 Interactive Analytics & Insights
- **Spending Trend Bar Chart**: Interactive daily, weekly, and monthly spending capsule charts with dashed gridlines, custom Y-axis pricing, and floating tooltip badges.
- **Spending By Category Donut Chart**: Interactive donut chart breaking down spending per category with dynamic percentage badges and interactive slice selection.
- **Automated Spending Insight Banner**: Real-time spending comparison comparing current window against previous window (e.g. *"You spent 3% more than last week. Food climbed the most — worth a closer look."*).

### 2. 💳 Smart Card Management
- **Interactive Stacked Card Deck**: Interactive stacked card deck displaying physical & virtual cards with balance, last 4 digits, cardholder name, expiry date, and brand styling.
- **Instant Card Freeze / Unfreeze**: Toggle card freeze status in real-time backed by Room DB.
- **Set Monthly Spending Limit**: Modal bottom sheet to dynamically set or adjust monthly card limits.
- **Add New Card Sheet**: Modal bottom sheet with real-time field validation to instantly issue and store virtual cards.

### 3. 📩 Automatic Bank SMS Transaction Importer
- **Pure Kotlin Regex SMS Parser**: Automatically parses incoming bank SMS notifications, converts Arabic/ASCII digits, parses amounts via `BigDecimal`, and filters out OTPs/ads.
- **Deduplication Engine**: Uses SHA-256 hashes to prevent duplicate transaction entries.
- **Background BroadcastReceiver**: Listens for `SMS_RECEIVED` in real-time, matches the card by `last4` digits, inserts the transaction into Room DB, and updates account balance automatically.
- **Historical Inbox Scanner**: Scans past SMS messages (`content://sms/inbox`) from oldest to newest to reconstruct real transaction history.

### 4. 💸 Real-time Account & Transaction History
- **Live Account Balance**: Real-time reactive account balance tracking with timestamp updates.
- **Transactions List with Dynamic Filtering**: Filter transactions by All, Income, and Expense tabs with custom icons (`ic_arrow_down_left` for received income, category-specific icons for expenses).

---

## 🏗️ Tech Stack & Architecture

- **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose) (Declarative UI) with Material 3.
- **Architecture**: Clean MVVM (Model-View-ViewModel) + Unidirectional Data Flow (UDF).
- **Database**: [Room DB](https://developer.android.com/training/data-storage/room) (SQLite) with `@Dao`, `@Entity`, and `@Database` version migrations.
- **Concurrency & Reactive Streams**: Kotlin Coroutines, `StateFlow`, `SharedFlow`, `combine`, `flatMapLatest`, `stateIn`, and `collectAsStateWithLifecycle()`.
- **Navigation**: Jetpack Navigation Compose with bottom navigation bar.
- **Design & Typography**: Custom Google Fonts (Lexend & Roboto) with custom financial theme colors.

---

## Project Structure

```text
com.example.xpay
├── XpayApp.kt                    # Application setup & lazy Database/Repository singletons
├── MainActivity.kt               # Entry activity with runtime SMS permissions
├── data
│   ├── local
│   │   ├── dao                   # Room DAOs (CardDao, UserAccountDao, TransactionDao)
│   │   ├── entities              # Entities (CardEntity, UserAccountEntity, TransactionEntity)
│   │   ├── query                 # CategoryTotal query projection
│   │   ├── AppDatabase.kt        # Room Database setup
│   │   └── DatabaseSeeder.kt     # Automatic initial data seeder
│   ├── model                     # Enums (Category, TransactionType, TransactionStatus)
│   ├── repository                # Repositories (CardRepository, AccountRepository, TransactionRepository)
│   └── sms                       # SMS Importer, Regex Parser, Receiver & Inbox Scanner
├── ui
│   ├── analytics                 # AnalyticsScreen, AnalyticsViewModel, SpendingByCategoryCard, SpendingInsightBanner
│   ├── cards                     # CardsScreen, CardViewModel, AddCardSheet, MonthlyLimitSheet
│   ├── home                      # HomeScreen, HomeViewModel
│   ├── transactions              # AllTransactionsScreen, AllTransactionsViewModel
│   ├── components                # Reusable UI widgets (AppCard, TransactionItemTile, SavingsAccountCard)
│   ├── mapper                    # Entity to UI Mappers & DateFormatting
│   └── theme                     # Material 3 Color palette & Lexend Typography
└── navigation                    # Jetpack Compose Navigation & BottomNavigation
```


