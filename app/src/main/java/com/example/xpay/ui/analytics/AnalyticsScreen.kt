package com.example.xpay.ui.analytics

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.xpay.ui.AppViewModelProvider
import com.example.xpay.ui.components.AmountText
import com.example.xpay.ui.theme.LightBg
import com.example.xpay.ui.theme.XpayTheme
import kotlin.math.abs

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
            AnalyticsTopSection(
                selectedOption = uiState.timeframe,
                onOptionSelected = { newOption ->
                    viewModel.setTimeframe(newOption)
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp)
                    .verticalScroll(rememberScrollState())
            ) {

                val percentChange = uiState.insight?.percentChange ?: 0
                val isNegative = percentChange > 0 // Spent more = negative trend (red)

                // Total spent and spending rate
                TotalSpentSection(
                    totalSpent = uiState.totalSpentCents,
                    rateSpent = abs(percentChange),
                    selectedTimer = uiState.timeframe,
                    negativeRate = isNegative
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Spending Bar Chart Card
                AnalyticsSpendingCard(
                    selectedTimeframe = uiState.timeframe,
                    bars = if (uiState.spendBars.any { it.amountCents > 0L }) uiState.spendBars else emptyList()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Spending By Category Card
                SpendingByCategoryCard(
                    categories = uiState.topCategories,
                    totalSpentCents = uiState.totalSpentCents
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Spending Insight Banner
                uiState.insight?.let { insight ->
                    SpendingInsightBanner(
                        text = buildInsightText(insight, uiState.timeframe),
                        iconRes = if (isNegative) R.drawable.ic_trend_up else R.drawable.ic_trend_down
                    )
                }

                Spacer(modifier = Modifier.height(100.dp)) // Extra space for floating bottom bar
            }
        }
    }
}

@Composable
fun AnalyticsTopSection(
    onAddCategory: () -> Unit = {},
    selectedOption: String = "Week",
    onOptionSelected: (String) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { /* back action */ },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_caret_left),
                    contentDescription = "back arrow",
                    tint = Color.Black,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "Analytics",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = Color.Black
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { onAddCategory() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = "add new category",
                    tint = Color.Black,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        TimeframeSegmentedToggle(
            selectedOption = selectedOption,
            onOptionSelected = onOptionSelected
        )
    }
}

@Composable
fun TotalSpentSection(
    totalSpent: Long,
    rateSpent: Int,
    selectedTimer: String = "Month",
    negativeRate: Boolean = false
) {
    val iconRate = if (negativeRate) R.drawable.ic_trend_up else R.drawable.ic_trend_down

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Total Spent",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(6.dp))
        AmountText(
            amountCents = totalSpent,
            fontSize = 32.sp
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (negativeRate) Color(0xFFFDEAE8) else Color(0xFFE8F8F0))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val textColor = if (negativeRate) Color(0xFFE74C3C) else Color(0xFF2ECC71)
                Icon(
                    painter = painterResource(iconRate),
                    contentDescription = "rating icon",
                    tint = textColor,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "$rateSpent% vs Last $selectedTimer",
                    fontSize = 11.sp,
                    color = textColor
                )
            }
        }
    }
}

@Composable
fun TimeframeSegmentedToggle(
    selectedOption: String = "Week",
    onOptionSelected: (String) -> Unit = {}
) {
    val options = listOf("Week", "Month", "Year")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            val isSelected = (option == selectedOption)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) Color.Black else Color.Transparent)
                    .clickable { onOptionSelected(option) }
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) Color.White else Color(0xFF8E8E93)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AnalyticsScreenPreview() {
    XpayTheme {
        AnalyticsScreen()
    }
}
