package com.example.xpay.ui.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import java.util.Calendar

private val sampleDailyBars = listOf(
    SpendBarItem("Mon", "Mon (This Week)", 32000L, 0f),
    SpendBarItem("Tue", "Tue (This Week)", 28000L, 0f),
    SpendBarItem("Wed", "Wed (This Week)", 41000L, 0f),
    SpendBarItem("Thu", "Thu (This Week)", 290000L, 0f),
    SpendBarItem("Fri", "Fri (This Week)", 116000L, 0f),
    SpendBarItem("Sat", "Sat (This Week)", 45000L, 0f),
    SpendBarItem("Sun", "Sun (This Week)", 15300L, 0f)
)

private val sampleWeeklyBars = listOf(
    SpendBarItem("W1", "Week 1", 245000L, 0f),
    SpendBarItem("W2", "Week 2", 158000L, 0f),
    SpendBarItem("W3", "Week 3", 142000L, 0f),
    SpendBarItem("W4", "Week 4", 289500L, 0f)
)

private val sampleMonthlyBars = listOf(
    SpendBarItem("J", "Jan", 32000L, 0f),
    SpendBarItem("F", "Feb", 28000L, 0f),
    SpendBarItem("M", "Mar", 410000L, 0f),
    SpendBarItem("A", "Apr", 290000L, 0f),
    SpendBarItem("M", "May", 116000L, 0f),
    SpendBarItem("J", "Jun", 45000L, 0f),
    SpendBarItem("J", "Jul", 15300L, 0f),
    SpendBarItem("A", "Aug", 115300L, 0f),
    SpendBarItem("S", "Sep", 15300L, 0f),
    SpendBarItem("O", "Oct", 555300L, 0f),
    SpendBarItem("N", "Nov", 15300L, 0f),
    SpendBarItem("D", "Dec", 15300L, 0f)
)

/** Sample data until the ViewModel supplies real bars. The lists are top-level, so each one is a stable instance. */
private fun sampleBarsFor(timeframe: String): List<SpendBarItem> = when (timeframe) {
    "Month" -> sampleWeeklyBars
    "Year" -> sampleMonthlyBars
    else -> sampleDailyBars
}

/** Which bar starts selected: today for Week, the current week for Month, the current month for Year. */
private fun defaultSelectedIndex(timeframe: String, size: Int): Int {
    val calendar = Calendar.getInstance()
    val index = when (timeframe) {
        "Week" -> (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7   // Mon = 0 ... Sun = 6
        "Year" -> calendar.get(Calendar.MONTH)                    // Jan = 0 ... Dec = 11
        else -> size - 1                                          // Month: the latest week
    }
    return index.coerceIn(0, (size - 1).coerceAtLeast(0))
}

@Composable
fun AnalyticsSpendingCard(
    selectedTimeframe: String = "Week",
    bars: List<SpendBarItem> = sampleBarsFor(selectedTimeframe)
) {
    val isWeekMode = selectedTimeframe == "Week"

    // Only the timeframe resets the selection. A data refresh (for example a new
    // transaction arriving) keeps the bar the user is looking at.
    var selectedIndex by remember(selectedTimeframe) {
        mutableIntStateOf(defaultSelectedIndex(selectedTimeframe, bars.size))
    }

    val byTimeFrame = when (selectedTimeframe) {
        "Month" -> "by week"
        "Year" -> "by month"
        else -> "by day"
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
                Text(
                    text = byTimeFrame,
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            SpendingBarChart(
                items = bars,
                selectedIndex = selectedIndex,
                onSelected = { selectedIndex = it },
                maxBarWidth = when (selectedTimeframe) {
                    "Month" -> 32.dp
                    "Year" -> 18.dp
                    else -> 24.dp
                },
                // "Tue" fits for days; weeks and months need the longer title ("Week 1", "Jan")
                tooltipLabel = { if (isWeekMode) it.label else it.title },
                description = "Spending trend $byTimeFrame"
            )
        }
    }
}