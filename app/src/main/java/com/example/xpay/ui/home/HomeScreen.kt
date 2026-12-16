package com.example.xpay.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.xpay.R
import com.example.xpay.ui.AppViewModelProvider
import com.example.xpay.ui.components.Action
import com.example.xpay.ui.components.QuickAction
import com.example.xpay.ui.components.SavingsAccountCard
import com.example.xpay.ui.components.TopBar
import com.example.xpay.ui.components.Transaction
import com.example.xpay.ui.components.TransationItemTile
import com.example.xpay.ui.theme.LightBg
import com.example.xpay.ui.theme.XpayTheme
import com.example.xpay.ui.transactions.AllTransactionsViewModel

private val sampleHomeActions = listOf(
    Action("Send Money", R.drawable.ph_send_money, "Send money to recipient"),
    Action("Airtime/Data", R.drawable.ph_airtime, "Recharge your mobile"),
    Action("Pay Bills", R.drawable.ph_pay_bills, "Pay bills, electricity etc."),
    Action("Cards", R.drawable.ph_cards, "You have 3 active cards")
)

private val sampleHomeTransactions = listOf(
    Transaction(
        id = "1",
        iconId = R.drawable.ph_send_money,
        category = "Received",
        title = "From Luke Kamaru",
        amountCents = 50000L,
        date = "Today, 1:00 PM",
        isIncoming = true
    ),
    Transaction(
        id = "2",
        iconId = R.drawable.ph_pay_bills,
        category = "Debit",
        title = "To John Chris",
        amountCents = 5000L,
        date = "Today, 1:00 PM",
        isIncoming = false
    ),
    Transaction(
        id = "3",
        iconId = R.drawable.ph_cards,
        category = "Income",
        title = "X Payout",
        amountCents = 147500L,
        date = "Today, 1:00 PM",
        isIncoming = true
    )
)

@Composable
fun HomeScreen(
    onSeeAllClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    homeViewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory),
    transactionViewModel: AllTransactionsViewModel = viewModel(factory = AppViewModelProvider.Factory)
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBg)
    ) {
        // Main Screen Layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            val uiState by homeViewModel.account.collectAsStateWithLifecycle()
            // Top Header Bar (Fixed)
            TopBar(
                name = uiState.name,
                image = painterResource(R.drawable.ic_launcher_foreground),
                onNotificationClick = onNotificationClick
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Savings Account Balance Card
                SavingsAccountCard(
                    accountNumber = uiState.accountNumber,
                    balanceCents = uiState.balanceCents,
                    lastUpdated = uiState.lastUpdated
                    )

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Actions Grid
                QuickAction(actions = sampleHomeActions, modifier = Modifier, onActionClick = {})

                Spacer(modifier = Modifier.height(12.dp))

                val uiState by transactionViewModel.uiState.collectAsStateWithLifecycle()
                // Transaction History List
                TransationItemTile(
                    title = "Transactions History",
                    transactions = uiState.transactions,
                    onSeeAllClick = onSeeAllClick)

                Spacer(modifier = Modifier.height(100.dp))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    XpayTheme {
        HomeScreen()
    }
}