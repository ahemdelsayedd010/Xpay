package com.example.xpay.ui.analytics

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.xpay.R
import com.example.xpay.data.SpendBarItem
import com.example.xpay.data.local.entities.TransactionEntity
import com.example.xpay.data.model.Category
import com.example.xpay.data.model.TransactionType
import com.example.xpay.data.repository.TransactionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

data class AnalyticsUiState(
    val timeframe: String = "Week",
    val topCategories: List<CategoryExpense> = emptyList(),
    val totalSpentCents: Long = 0L,
    val insight: SpendingInsight? = null,
    val spendBars: List<SpendBarItem> = emptyList(),
    val isLoading: Boolean = false
)

class AnalyticsViewModel(
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    private val _timeframe = MutableStateFlow("Week")

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<AnalyticsUiState> = _timeframe.flatMapLatest { timeframe ->
        val (from, to) = getTimeRange(timeframe)
        val (prevFrom, prevTo) = getPreviousTimeRange(timeframe, from, to)

        combine(
            transactionRepository.categoryTotals(from, to),
            transactionRepository.categoryTotals(prevFrom, prevTo),
            transactionRepository.allTransactions
        ) { currentTotals, previousTotals, allTx ->
            val grandTotalCents = currentTotals.sumOf { it.totalCents }

            val mappedCategories = currentTotals.map { item ->
                val percentage = if (grandTotalCents > 0) {
                    ((item.totalCents.toDouble() / grandTotalCents.toDouble()) * 100).toInt()
                } else 0

                val (iconId, bgCol, tintCol) = getCategoryVisuals(item.category)

                CategoryExpense(
                    categoryName = item.category.label,
                    transactionCount = item.transactionCount,
                    amountCents = item.totalCents,
                    percentage = percentage,
                    iconId = iconId,
                    iconBgColor = bgCol,
                    iconTintColor = tintCol
                )
            }

            val insight = calculateSpendingInsight(currentTotals, previousTotals)
            val spendBars = calculateRealSpendBars(allTx, timeframe, from, to)

            AnalyticsUiState(
                timeframe = timeframe,
                topCategories = mappedCategories,
                totalSpentCents = grandTotalCents,
                insight = insight,
                spendBars = spendBars,
                isLoading = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AnalyticsUiState(isLoading = true)
    )

    fun setTimeframe(timeframe: String) {
        _timeframe.value = timeframe
    }

    private fun getTimeRange(timeframe: String): Pair<Long, Long> {
        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance()

        return when (timeframe) {
            "Week" -> {
                calendar.add(Calendar.DAY_OF_YEAR, -7)
                Pair(calendar.timeInMillis, now)
            }
            "Month" -> {
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                Pair(calendar.timeInMillis, now)
            }
            "Year" -> {
                calendar.set(Calendar.DAY_OF_YEAR, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                Pair(calendar.timeInMillis, now)
            }
            else -> {
                calendar.add(Calendar.DAY_OF_YEAR, -7)
                Pair(calendar.timeInMillis, now)
            }
        }
    }

    private fun getPreviousTimeRange(timeframe: String, from: Long, to: Long): Pair<Long, Long> {
        val calendar = Calendar.getInstance()
        return when (timeframe) {
            "Month" -> {
                calendar.timeInMillis = from
                calendar.add(Calendar.MONTH, -1)
                val prevFrom = calendar.timeInMillis
                calendar.add(Calendar.MONTH, 1)
                calendar.add(Calendar.MILLISECOND, -1)
                Pair(prevFrom, calendar.timeInMillis)
            }
            "Year" -> {
                calendar.timeInMillis = from
                calendar.add(Calendar.YEAR, -1)
                val prevFrom = calendar.timeInMillis
                calendar.add(Calendar.YEAR, 1)
                calendar.add(Calendar.MILLISECOND, -1)
                Pair(prevFrom, calendar.timeInMillis)
            }
            else -> {
                val duration = to - from
                Pair(from - duration, from)
            }
        }
    }

    private fun calculateRealSpendBars(
        transactions: List<TransactionEntity>,
        timeframe: String,
        from: Long,
        to: Long
    ): List<SpendBarItem> {
        val expenses = transactions.filter {
            it.type == TransactionType.EXPENSE && it.timestamp in from..to
        }

        return when (timeframe) {
            "Week" -> {
                val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                val dayTotals = LongArray(7)
                val cal = Calendar.getInstance()

                for (t in expenses) {
                    cal.timeInMillis = t.timestamp
                    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
                    val idx = (dayOfWeek + 5) % 7
                    dayTotals[idx] += t.amountCents
                }

                val maxVal = dayTotals.maxOrNull() ?: 0L
                days.mapIndexed { idx, label ->
                    val amt = dayTotals[idx]
                    val ratio = if (maxVal > 0L) (amt.toFloat() / maxVal.toFloat()) else 0f
                    SpendBarItem(label = label, title = "$label (This Week)", amountCents = amt, heightRatio = ratio)
                }
            }
            "Month" -> {
                val weekTotals = LongArray(4)
                val weekLen = ((to - from) / 4).coerceAtLeast(1L)

                for (t in expenses) {
                    val offset = (t.timestamp - from).coerceAtLeast(0L)
                    val wIdx = ((offset / weekLen).toInt()).coerceIn(0, 3)
                    weekTotals[wIdx] += t.amountCents
                }

                val maxVal = weekTotals.maxOrNull() ?: 0L
                listOf("W1", "W2", "W3", "W4").mapIndexed { idx, label ->
                    val amt = weekTotals[idx]
                    val ratio = if (maxVal > 0L) (amt.toFloat() / maxVal.toFloat()) else 0f
                    SpendBarItem(label = label, title = "Week ${idx + 1}", amountCents = amt, heightRatio = ratio)
                }
            }
            "Year" -> {
                val monthLabels = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
                val monthTitles = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                val monthTotals = LongArray(12)
                val cal = Calendar.getInstance()

                for (t in expenses) {
                    cal.timeInMillis = t.timestamp
                    val mIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
                    monthTotals[mIdx] += t.amountCents
                }

                val maxVal = monthTotals.maxOrNull() ?: 0L
                monthLabels.mapIndexed { idx, label ->
                    val amt = monthTotals[idx]
                    val ratio = if (maxVal > 0L) (amt.toFloat() / maxVal.toFloat()) else 0f
                    SpendBarItem(label = label, title = monthTitles[idx], amountCents = amt, heightRatio = ratio)
                }
            }
            else -> emptyList()
        }
    }

    private fun getCategoryVisuals(category: Category): Triple<Int, Color, Color> {
        return when (category) {
            Category.FOOD -> Triple(R.drawable.fork_knife, Color(0xFFFFF7E6), Color(0xFFD97706))
            Category.SUBSCRIPTIONS -> Triple(R.drawable.ic_repeat, Color(0xFFF3F4F6), Color(0xFF4B5563))
            Category.TRANSFERS -> Triple(R.drawable.ic_arrow_up_right, Color(0xFFFADCD9), Color(0xFFF51F0F))
            Category.INCOME -> Triple(R.drawable.ic_arrow_down_left, Color(0xFFE6F4EA), Color(0xFF137333))
            Category.OTHER -> Triple(R.drawable.ic_wallet, Color(0xFFF3F4F6), Color(0xFF4B5563))
        }
    }
}
