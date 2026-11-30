package com.example.xpay.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.xpay.R
import com.example.xpay.data.model.TransactionStatus
import com.example.xpay.ui.theme.LightBg
import com.example.xpay.ui.theme.XpayTheme

private val sampleHomeTransactions = listOf(
    Transaction(
        id = "1",
        iconId = R.drawable.ph_send_money,
        category = "Received",
        title = "From Luke Kamaru",
        amountCents = 50000L,
        date = "Today, 1:00 PM",
        isIncoming = true,
        status = TransactionStatus.COMPLETED
    ),
    Transaction(
        id = "2",
        iconId = R.drawable.ph_pay_bills,
        category = "Debit",
        title = "To John Chris",
        amountCents = 5000L,
        date = "Today, 1:00 PM",
        isIncoming = false,
        status = TransactionStatus.COMPLETED

    ),
    Transaction(
        id = "3",
        iconId = R.drawable.ph_cards,
        category = "Income",
        title = "X Payout",
        amountCents = 147500L,
        date = "Today, 1:00 PM",
        isIncoming = true,
        status = TransactionStatus.COMPLETED

    ),
    Transaction(
        id = "4",
        iconId = R.drawable.ph_send_money,
        category = "Received",
        title = "From Luke Kamaru",
        amountCents = 50000L,
        date = "Today, 1:00 PM",
        isIncoming = true,
        status = TransactionStatus.COMPLETED

    ),
    Transaction(
        id = "5",
        iconId = R.drawable.ph_pay_bills,
        category = "Debit",
        title = "To John Chris",
        amountCents = 5000L,
        date = "Today, 1:00 PM",
        isIncoming = false,
        status = TransactionStatus.COMPLETED

    ),
    Transaction(
        id = "6",
        iconId = R.drawable.ph_cards,
        category = "Income",
        title = "X Payout",
        amountCents = 147500L,
        date = "Today, 1:00 PM",
        isIncoming = true,
        status = TransactionStatus.COMPLETED

    )
)

@Composable
fun AllTransactionsScreen(
    transactions: List<Transaction> = sampleHomeTransactions,
    onBackClick: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            var selectedFilterTransactions by remember {
                mutableStateOf("All")
            }

            val filteredTransactions = remember(selectedFilterTransactions, transactions) {
                when (selectedFilterTransactions) {
                    "Expenses" -> transactions.filter { !it.isIncoming }
                    "Income" -> transactions.filter { it.isIncoming }
                    else -> transactions
                }
            }

            AllTransactionTopBar(
                selectedOption = selectedFilterTransactions,
                onOptionSelected = { option ->
                    selectedFilterTransactions = option
                },
                onBackClick = onBackClick
            )
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = filteredTransactions,
                    key = { it.id }
                ) { transaction ->
                    TransactionItems(transaction)
                }
            }
        }
    }
}

@Composable
fun AllTransactionTopBar(
    selectedOption: String = "All",
    onOptionSelected: (String) -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable { onBackClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_caret_left),
                contentDescription = "Back",
                tint = Color.Black,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = "Transactions History",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            color = Color.Black
        )
    }
    Spacer(modifier = Modifier.height(8.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            FilterTransactionsSegmentedToggle(
                selectedOption = selectedOption,
                onOptionSelected = onOptionSelected
            )
        }
    }
}

@Composable
fun FilterTransactionsSegmentedToggle(
    selectedOption: String = "All",
    onOptionSelected: (String) -> Unit = {}
) {
    val options = listOf("All", "Expenses", "Income")

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White)
            .padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            val isSelected = (option == selectedOption)
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isSelected) Color.Black else Color.Transparent)
                    .clickable { onOptionSelected(option) }
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) Color.White else Color(0xFF8E8E93)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AllTransactionsScreenPreview() {
    XpayTheme {
        AllTransactionsScreen()
    }
}
