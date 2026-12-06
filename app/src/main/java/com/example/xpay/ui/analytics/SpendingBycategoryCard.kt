package com.example.xpay.ui.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.xpay.R
import com.example.xpay.ui.theme.LightBg
import com.example.xpay.ui.theme.XpayTheme
import java.text.NumberFormat
import java.util.Locale

private val wholeDollarFormat: NumberFormat = NumberFormat.getNumberInstance(Locale.US)

/** 1524000 cents -> "$15,240". Whole dollars only, like the design. */
internal fun formatWholeDollars(cents: Long): String = "\$" + wholeDollarFormat.format(cents / 100)

private val ChartPalette = listOf(
    Color(0xFF3B82F6),   // blue
    Color(0xFF22C55E),   // green
    Color(0xFFF59E0B),   // orange
    Color(0xFF8B5CF6),   // purple
    Color(0xFFEC4899),   // pink
    Color(0xFF14B8A6)    // teal
)

/**
 * A stable color per category, so Food keeps its color even when the ranking changes.
 * It matches on the label text for now. When you add a `chartColor` field to
 * CategoryExpense (set in the ViewModel, next to the icon colors), delete this function.
 */
private fun categoryChartColor(name: String, index: Int): Color = when (name) {
    "Food" -> ChartPalette[1]
    "Subscriptions" -> ChartPalette[3]
    "Transfers" -> ChartPalette[2]
    "Other" -> ChartPalette[0]
    else -> ChartPalette[index % ChartPalette.size]
}

@Composable
fun SpendingByCategoryCard(
    categories: List<CategoryExpense>,
    totalSpentCents: Long,
    modifier: Modifier = Modifier
) {
    val slices = remember(categories) {
        categories.mapIndexed { index, category ->
            DonutSlice(
                label = category.categoryName,
                valueCents = category.amountCents,
                color = categoryChartColor(category.categoryName, index)
            )
        }
    }

    // One selection shared by the donut and the legend. It resets when the categories change.
    val categoryNames = remember(categories) { categories.map { it.categoryName } }
    var selectedIndex by remember(categoryNames) { mutableStateOf<Int?>(null) }
    val selectedSlice = selectedIndex?.let { slices.getOrNull(it) }

    fun toggle(index: Int?) {
        selectedIndex = if (index == null || index == selectedIndex) null else index
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Spending by category",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = if (categories.size == 1) "1 category" else "${categories.size} categories",
                fontSize = 12.sp,
                color = Color.Gray
            )
        }

        Spacer(modifier = Modifier.size(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryDonutChart(
                slices = slices,
                selectedIndex = selectedIndex,
                onSelected = ::toggle,
                modifier = Modifier.size(150.dp),
                centerContent = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatWholeDollars(selectedSlice?.valueCents ?: totalSpentCents),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = selectedSlice?.label ?: "Total spent",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.width(20.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (slices.isEmpty()) {
                    Text(text = "No spending in this period", fontSize = 13.sp, color = Color.Gray)
                }
                slices.forEachIndexed { index, slice ->
                    val dimmed = selectedIndex != null && selectedIndex != index
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { toggle(index) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (dimmed) slice.color.copy(alpha = 0.35f) else slice.color)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = slice.label,
                            modifier = Modifier.weight(1f),
                            fontSize = 13.sp,
                            color = if (dimmed) Color.Gray else Color.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatWholeDollars(slice.valueCents),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (dimmed) Color.Gray else Color.Black,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SpendingByCategoryCardPreview() {
    fun sample(name: String, cents: Long) = CategoryExpense(
        categoryName = name,
        transactionCount = 3,
        amountCents = cents,
        percentage = 0,
        iconId = R.drawable.ic_wallet,
        iconBgColor = Color.LightGray,
        iconTintColor = Color.DarkGray
    )
    XpayTheme {
        Box(modifier = Modifier.background(LightBg).padding(16.dp)) {
            SpendingByCategoryCard(
                categories = listOf(
                    sample("Other", 1_524_000L),
                    sample("Food", 1_138_000L),
                    sample("Transfers", 962_000L),
                    sample("Subscriptions", 531_000L)
                ),
                totalSpentCents = 4_155_000L
            )
        }
    }
}