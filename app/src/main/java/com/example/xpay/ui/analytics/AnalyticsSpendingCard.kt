package com.example.xpay.ui.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.xpay.data.SpendBarItem
import com.example.xpay.ui.theme.LightBg
import com.example.xpay.ui.theme.XpayTheme

private val sampleDailyBars = listOf(
    SpendBarItem("Mon", "Mon (This Week)", 32000L, 0.15f),
    SpendBarItem("Tue", "Tue (This Week)", 28000L, 0.15f),
    SpendBarItem("Wed", "Wed (This Week)", 41000L, 0.15f),
    SpendBarItem("Thu", "Thu (This Week)", 290000L, 1f),
    SpendBarItem("Fri", "Fri (This Week)", 116000L, 0.65f),
    SpendBarItem("Sat", "Sat (This Week)", 45000L, 0.15f),
    SpendBarItem("Sun", "Sun (This Week)", 15300L, 0.12f)
)

private val sampleWeeklyBars = listOf(
    SpendBarItem("W1", "Week 1", 245000L, 0.85f),
    SpendBarItem("W2", "Week 2", 158000L, 0.55f),
    SpendBarItem("W3", "Week 3", 142000L, 0.50f),
    SpendBarItem("W4", "Week 4", 289500L, 1.00f)
)

private val sampleMonthlyBars = listOf(
    SpendBarItem("J", "Jan", 32000L, 0.15f),
    SpendBarItem("F", "Feb", 28000L, 0.15f),
    SpendBarItem("M", "Mar", 41000L, 0.15f),
    SpendBarItem("A", "Apr", 290000L, 0.85f),
    SpendBarItem("M", "May", 116000L, 0.65f),
    SpendBarItem("J", "Jun", 45000L, 0.15f),
    SpendBarItem("J", "Jul", 15300L, 0.12f),
    SpendBarItem("A", "Aug", 15300L, 0.12f),
    SpendBarItem("S", "Sep", 15300L, 0.12f),
    SpendBarItem("O", "Oct", 15300L, 0.12f),
    SpendBarItem("N", "Nov", 15300L, 0.12f),
    SpendBarItem("D", "Dec", 15300L, 0.12f)
)

@Composable
fun AnalyticsSpendingCard(
    selectedTimeframe: String = "Week"
) {
    val isWeekMode = (selectedTimeframe == "Week")
    val items = when (selectedTimeframe) {
        "Week" -> sampleDailyBars
        "Month" -> sampleWeeklyBars
        "Year" -> sampleMonthlyBars
        else -> sampleDailyBars
    }

    var selectedIndex by remember(selectedTimeframe) {
        mutableIntStateOf(if (isWeekMode) 6 else 0)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Text(
                    text = "Spending Trend",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                val byTimeFrame = when (selectedTimeframe) {
                    "Week" -> "by day"
                    "Month" -> "by week"
                    "Year" -> "by month"
                    else -> "by day"
                }
                Text(
                    text = byTimeFrame,
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            // Vertical Capsule Bars Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = (index == selectedIndex)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        val barsWidth = when(selectedTimeframe) {
                            "Week" -> 24.dp
                            "Month" -> 32.dp
                            "Year" -> 18.dp
                            else -> 18.dp
                        }
                        Box(
                            modifier = Modifier
                                .width(barsWidth)
                                .height((110 * item.heightRatio).coerceAtLeast(14f).dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) Color.Black else Color(0xFFE5E7EB))
                                .clickable { selectedIndex = index }
                        )
                    }
                }
            }
            // Horizontal Bottom Baseline
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFFE5E7EB))
            )

            // Day / Week Labels Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = (index == selectedIndex)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedIndex = index },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.Black else Color.Gray
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AnalyticsSpendingCardPreview() {
    XpayTheme {
        Box(
            modifier = Modifier
                .background(LightBg)
                .padding(16.dp)
        ) {
            AnalyticsSpendingCard(selectedTimeframe = "Week")
        }
    }
}
