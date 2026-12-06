package com.example.xpay.ui.analytics

import com.example.xpay.data.local.query.CategoryTotal
import kotlin.math.roundToInt

/**
 * The result of comparing this period with the previous one.
 * One object feeds both the "3% vs last month" chip and the black message banner.
 */
data class SpendingInsight(
    /** +3 = spent 3% more, -8 = spent 8% less, null = nothing to compare with. */
    val percentChange: Int?,
    /** The category whose spending grew the most, or null when nothing grew. */
    val biggestRiserName: String?
)

/**
 * Pure Kotlin with no Compose and no Android, so it is easy to unit test.
 * Both lists come from the same query (categoryTotals), one for each period.
 */
fun calculateSpendingInsight(
    current: List<CategoryTotal>,
    previous: List<CategoryTotal>
): SpendingInsight {
    val currentTotal = current.sumOf { it.totalCents }
    val previousTotal = previous.sumOf { it.totalCents }

    // Dividing by a previous total of 0 would crash or give infinity, so there is no percentage then.
    val percentChange = if (previousTotal > 0L) {
        (((currentTotal - previousTotal) * 100.0) / previousTotal).roundToInt()
    } else {
        null
    }

    val previousByCategory = previous.associate { it.category to it.totalCents }
    val biggestRiser = current
        .map { it to (it.totalCents - (previousByCategory[it.category] ?: 0L)) }
        .filter { (_, increase) -> increase > 0L }
        .maxByOrNull { (_, increase) -> increase }
        ?.first
        ?.category
        ?.label

    return SpendingInsight(percentChange = percentChange, biggestRiserName = biggestRiser)
}