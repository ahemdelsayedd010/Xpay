package com.example.xpay.ui.analytics

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.xpay.R
import com.example.xpay.data.model.Category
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
    val isLoading: Boolean = false
)

class AnalyticsViewModel(
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    private val _timeframe = MutableStateFlow("Week")

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<AnalyticsUiState> = _timeframe.flatMapLatest { timeframe ->
        val (from, to) = getTimeRange(timeframe)
        val (prevFrom, prevTo) = getPreviousTimeRange(from, to)

        combine(
            transactionRepository.categoryTotals(from, to),
            transactionRepository.categoryTotals(prevFrom, prevTo)
        ) { currentTotals, previousTotals ->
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

            AnalyticsUiState(
                timeframe = timeframe,
                topCategories = mappedCategories,
                totalSpentCents = grandTotalCents,
                insight = insight,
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
        val calendar = Calendar.getInstance()
        val to = calendar.timeInMillis
        when (timeframe) {
            "Week" -> calendar.add(Calendar.DAY_OF_YEAR, -7)
            "Month" -> calendar.add(Calendar.DAY_OF_YEAR, -30)
            "Year" -> calendar.add(Calendar.DAY_OF_YEAR, -365)
            else -> calendar.add(Calendar.DAY_OF_YEAR, -7)
        }
        val from = calendar.timeInMillis
        return Pair(from, to)
    }

    private fun getPreviousTimeRange(from: Long, to: Long): Pair<Long, Long> {
        val duration = to - from
        return Pair(from - duration, from)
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
