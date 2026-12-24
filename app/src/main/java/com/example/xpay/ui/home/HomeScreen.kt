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
import com.example.xpay.ui.cards.CardViewModel
import com.example.xpay.ui.components.Action
import com.example.xpay.ui.components.QuickAction
import com.example.xpay.ui.components.SavingsAccountCard
import com.example.xpay.ui.components.TopBar
import com.example.xpay.ui.components.TransationItemTile
import com.example.xpay.ui.theme.LightBg
import com.example.xpay.ui.theme.XpayTheme
import com.example.xpay.ui.transactions.TransactionsViewModel

//private val sampleHomeActions = listOf(
//    Action("Send Money", R.drawable.ph_send_money, "Send money to recipient"),
//    Action("Airtime/Data", R.drawable.ph_airtime, "Recharge your mobile"),
//    Action("Pay Bills", R.drawable.ph_pay_bills, "Pay bills, electricity etc."),
//    Action("Cards", R.drawable.ph_cards, "You have 3 active cards")
//)

@Composable
fun HomeScreen(
    onSeeAllClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onCardClick: () -> Unit = {},
    homeViewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory),
    transactionViewModel: TransactionsViewModel = viewModel(factory = AppViewModelProvider.Factory),
    cardViewModel: CardViewModel = viewModel(factory = AppViewModelProvider.Factory)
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
            val recentTransactions by transactionViewModel.recentTransactions.collectAsStateWithLifecycle()
            val cardUiState by cardViewModel.cards.collectAsStateWithLifecycle()
            val numberOfActiveCards = cardUiState.allCards.size


            val homeActions = listOf(
                Action("Send Money", R.drawable.ph_send_money, "Send money to recipient"),
                Action("Airtime/Data", R.drawable.ph_airtime, "Recharge your mobile"),
                Action("Pay Bills", R.drawable.ph_pay_bills, "Pay bills, electricity etc."),
                Action("Cards", R.drawable.ph_cards, "You have $numberOfActiveCards active cards")
            )

            // Top Header Bar (Fixed)
            TopBar(
                name = uiState.name,
                image = painterResource(R.drawable.ic_user_circle),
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
                QuickAction(
                    actions = homeActions,
                    modifier = Modifier,
                    onActionClick = { action ->
                        when (action.title) {
                            "Cards" -> onCardClick()
                            "Send Money" -> {}
                            "Airtime/Data" -> {}
                            "Pay Bills" -> {}
                        }

                    })

                Spacer(modifier = Modifier.height(12.dp))

                // Transaction History List
                TransationItemTile(
                    title = "Transactions History",
                    transactions = recentTransactions,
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