<div align="center">
  <img src="docs/screenshots/Xpay.png" alt="Xpay Banner" fill="true" />
</div>

<br>

# Xpay

An Android mobile banking and financial tracking application built with Jetpack Compose, Material 3, Room Database, and Kotlin Coroutines/Flows.

---

## Screenshots

<div align="center">
  <table>
    <tr>
      <td align="center" width="25%"><b>Home Screen</b></td>
      <td align="center" width="25%"><b>My Cards</b></td>
      <td align="center" width="25%"><b>Analytics</b></td>
      <td align="center" width="25%"><b>Settings</b></td>
    </tr>
    <tr>
      <td align="center"><img src="docs/screenshots/home.png" alt="Home Screen" width="220" style="border-radius: 12px;" /></td>
      <td align="center"><img src="docs/screenshots/cards.png" alt="My Cards Screen" width="220" style="border-radius: 12px;" /></td>
      <td align="center"><img src="docs/screenshots/analytics.png" alt="Analytics Screen" width="220" style="border-radius: 12px;" /></td>
      <td align="center"><img src="docs/screenshots/settings.png" alt="Settings Screen" width="220" style="border-radius: 12px;" /></td>
    </tr>
  </table>
</div>

<br>

<div align="center">
  <h3>Analytics Screen Demo</h3>
  <br>
  <img src="docs/screenshots/analytics_demo.gif" alt="Analytics Screen Demo" width="280" style="border-radius: 12px;" />
</div>

---

## Key Features

- **Interactive Analytics**: Timeframe toggle (Week/Month/Year), spending trend capsule chart, category donut chart, and automated period-over-period spending comparison insights.
- **Card Management**: Stacked card deck UI, real-time card freeze/unfreeze toggle, monthly spending limit configuration, and virtual card issuance.
- **Automatic Bank SMS Importer**: Parses incoming bank SMS messages using regex, deduplicates via SHA-256 hashes, links transactions to cards by last 4 digits, and updates account balance in real-time.
- **Real-Time Account & History**: Reactive balance tracking and transaction history filtered by All, Income, and Expense.

---

## Tech Stack & Architecture

- **UI**: Jetpack Compose, Material 3, Custom Typography, Canvas Charts
- **Architecture**: MVVM with Unidirectional Data Flow (UDF)
- **Database**: Room DB (SQLite) with DAO projections
- **Reactive Streams**: Kotlin Coroutines, StateFlow, Flow operators (`combine`, `flatMapLatest`, `stateIn`)
- **Navigation**: Jetpack Navigation Compose

---

## Project Structure

```text
com.example.xpay
├── XpayApp.kt                    # Application setup and database/repository singletons
├── MainActivity.kt               # Main Activity with runtime SMS permissions
├── data
│   ├── local                     # Room Database, DAOs, Entities, and Seeder
│   ├── model                     # Enums for Category, TransactionType, TransactionStatus
│   ├── repository                # Repositories for Cards, Accounts, and Transactions
│   └── sms                       # SMS Importer, Parser, Receiver, and Inbox Scanner
├── ui
│   ├── analytics                 # AnalyticsScreen, ViewModel, Donut Chart, and Insight Banner
│   ├── cards                     # CardsScreen, ViewModel, AddCardSheet, MonthlyLimitSheet
│   ├── home                      # HomeScreen and HomeViewModel
│   ├── transactions              # AllTransactionsScreen and ViewModel
│   ├── components                # Reusable Compose UI widgets
│   ├── mapper                    # Data Entity to UI Mappers and Date Formatting
│   └── theme                     # Material 3 Color palette and Typography
└── navigation                    # Compose Navigation and Bottom Navigation Bar
```
