package com.example.xpay.ui.transactions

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.xpay.R
import com.example.xpay.data.model.TransactionsFilter
import com.example.xpay.ui.AppViewModelProvider
import com.example.xpay.ui.components.Transaction
import com.example.xpay.ui.components.TransactionItems
import com.example.xpay.ui.theme.LightBg
import com.example.xpay.ui.theme.XpayTheme


@Composable
fun AllTransactionsScreen(
    onBackClick: () -> Unit = {},
    viewModel: AllTransactionsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AllTransactionsScreenContent(
        transactions = uiState.transactions,
        selectedFilter = uiState.filter,
        onFilterSelected = { filter ->
            viewModel.onFilterSelected(filter)
        },
        onBackClick = onBackClick
    )
}

@Composable
fun AllTransactionsScreenContent(
    transactions: List<Transaction>,
    selectedFilter: TransactionsFilter = TransactionsFilter.ALL,
    onFilterSelected: (TransactionsFilter) -> Unit = {},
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
            AllTransactionTopBar(
                selectedFilter = selectedFilter,
                onFilterSelected = onFilterSelected,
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
                    items = transactions,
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
    selectedFilter: TransactionsFilter = TransactionsFilter.ALL,
    onFilterSelected: (TransactionsFilter) -> Unit = {},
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
                selectedFilter = selectedFilter,
                onFilterSelected = onFilterSelected
            )
        }
    }
}

@Composable
fun FilterTransactionsSegmentedToggle(
    selectedFilter: TransactionsFilter = TransactionsFilter.ALL,
    onFilterSelected: (TransactionsFilter) -> Unit = {}
) {
    val filters = listOf(
        TransactionsFilter.ALL to "All",
        TransactionsFilter.EXPENSE to "Expenses",
        TransactionsFilter.INCOME to "Income"
    )

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White)
            .padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        filters.forEach { (filter, label) ->
            val isSelected = (filter == selectedFilter)
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isSelected) Color.Black else Color.Transparent)
                    .clickable { onFilterSelected(filter) }
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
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
