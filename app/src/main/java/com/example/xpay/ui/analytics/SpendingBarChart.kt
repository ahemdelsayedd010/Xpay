package com.example.xpay.ui.analytics

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.xpay.data.SpendBarItem
import com.example.xpay.ui.theme.XpayTheme
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

private const val GRID_INTERVALS = 4          // 4 intervals = 5 lines: $0 ... $4,000

private val AxisWidth = 48.dp                 // space on the right for the $ labels
private val TopPadding = 24.dp                // room for the tooltip above the tallest bar
private val LabelsHeight = 26.dp              // space under the baseline for Mon, Tue...

private val dollarFormat: NumberFormat = NumberFormat.getNumberInstance(Locale.US)

private fun formatDollars(cents: Long): String = "\$" + dollarFormat.format(cents / 100)

/**
 * Picks a "nice" distance between grid lines, so the axis reads $0, $1,000, $2,000...
 * instead of $0, $725, $1,450...  Works in cents. Example: a max of 290000 gives 100000 ($1,000).
 */
internal fun niceAxisStep(maxCents: Long, intervals: Int = GRID_INTERVALS): Long {
    if (maxCents <= 0L) return 10_000L                        // empty chart: $100 steps
    val rawStep = maxCents.toDouble() / intervals
    val magnitude = 10.0.pow(floor(log10(rawStep)))
    val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0)
        .map { it * magnitude }
        .first { it >= rawStep }
    return step.toLong().coerceAtLeast(100L)                  // never smaller than $1
}

@Composable
fun SpendingBarChart(
    items: List<SpendBarItem>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    maxBarWidth: Dp = 28.dp,                                  // the card sets this per timeframe
    tooltipLabel: (SpendBarItem) -> String = { it.label },    // e.g. "Tue" for a day, "Week 1" for a week
    description: String = "Spending trend chart",             // read by screen readers
    selectedColor: Color = Color.Black,
    barColor: Color = Color(0xFFC9CBD1),
    gridColor: Color = Color(0xFFE5E7EB),
    labelColor: Color = Color(0xFF6B7280)
) {
    val textMeasurer = rememberTextMeasurer()
    val axisStyle = remember(labelColor) { TextStyle(fontSize = 11.sp, color = labelColor) }
    val selectedLabelStyle = remember(selectedColor) {
        TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = selectedColor)
    }

    val step = remember(items) { niceAxisStep(items.maxOfOrNull { it.amountCents } ?: 0L) }
    val axisMax = step * GRID_INTERVALS

    // Bars grow from the baseline whenever the data changes.
    // `progress.value` is only read inside the draw block, so the animation redraws
    // the canvas without recomposing the screen.
    val isPreview = LocalInspectionMode.current
    val progress = remember { Animatable(if (isPreview) 1f else 0f) }
    LaunchedEffect(items) {
        if (!isPreview) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 600))
        }
    }

    val currentOnSelected by rememberUpdatedState(onSelected)
    val summary = items.getOrNull(selectedIndex)
        ?.let { "${it.label}, ${formatDollars(it.amountCents)}" }
        .orEmpty()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .semantics { contentDescription = "$description. Selected: $summary" }
            .pointerInput(items.size) {
                detectTapGestures { tap ->
                    val barsWidth = size.width - AxisWidth.toPx()
                    if (items.isNotEmpty() && tap.x in 0f..barsWidth) {
                        val index = (tap.x / (barsWidth / items.size)).toInt()
                        currentOnSelected(index.coerceIn(0, items.lastIndex))
                    }
                }
            }
    ) {
        if (items.isEmpty()) return@Canvas

        val top = TopPadding.toPx()
        val bottom = size.height - LabelsHeight.toPx()
        val chartHeight = bottom - top
        val barsWidth = size.width - AxisWidth.toPx()
        val slot = barsWidth / items.size
        val barWidth = (slot * 0.55f).coerceAtMost(maxBarWidth.toPx())

        fun barHeightOf(item: SpendBarItem): Float {
            if (item.amountCents <= 0L) return 0f
            val full = chartHeight * (item.amountCents.toFloat() / axisMax)
            return (full * progress.value).coerceAtLeast(4.dp.toPx())   // small values stay visible
        }

        // 1. Dashed grid lines with the dollar labels on the right
        val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))
        for (i in 0..GRID_INTERVALS) {
            val y = bottom - chartHeight * i / GRID_INTERVALS
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(barsWidth, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = if (i == 0) null else dash        // the baseline stays solid
            )
            val label = textMeasurer.measure(formatDollars(step * i), axisStyle)
            drawText(
                textLayoutResult = label,
                topLeft = Offset(barsWidth + 8.dp.toPx(), y - label.size.height / 2f)
            )
        }

        // 2. Bars and the labels under them
        items.forEachIndexed { index, item ->
            val isSelected = index == selectedIndex
            val barHeight = barHeightOf(item)
            val left = slot * index + (slot - barWidth) / 2f

            if (barHeight > 0f) {
                drawRoundRect(
                    color = if (isSelected) selectedColor else barColor,
                    topLeft = Offset(left, bottom - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(8.dp.toPx().coerceAtMost(barWidth / 2f))
                )
            }

            val xLabel = textMeasurer.measure(
                text = item.label,
                style = if (isSelected) selectedLabelStyle else axisStyle
            )
            drawText(
                textLayoutResult = xLabel,
                topLeft = Offset(slot * index + (slot - xLabel.size.width) / 2f, bottom + 6.dp.toPx())
            )
        }

        // 3. Tooltip above the selected bar
        items.getOrNull(selectedIndex)?.let { item ->
            val text = buildAnnotatedString {
                withStyle(SpanStyle(color = Color(0xFFB0B3B8))) { append("${tooltipLabel(item)}  ·  ") }
                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                    append(formatDollars(item.amountCents))
                }
            }
            val layout = textMeasurer.measure(text, TextStyle(fontSize = 12.sp))
            val padH = 12.dp.toPx()
            val padV = 6.dp.toPx()
            val w = layout.size.width + padH * 2
            val h = layout.size.height + padV * 2

            val barCenter = slot * selectedIndex + slot / 2f
            val x = (barCenter - w / 2f).coerceIn(0f, (barsWidth - w).coerceAtLeast(0f))
            val y = (bottom - barHeightOf(item) - h - 8.dp.toPx()).coerceAtLeast(0f)

            drawRoundRect(
                color = selectedColor,
                topLeft = Offset(x, y),
                size = Size(w, h),
                cornerRadius = CornerRadius(h / 2f)
            )
            drawText(textLayoutResult = layout, topLeft = Offset(x + padH, y + padV))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SpendingBarChartPreview() {
    val items = listOf(
        SpendBarItem("Mon", "Mon", 150_000L, 0f),
        SpendBarItem("Tue", "Tue", 291_500L, 0f),
        SpendBarItem("Wed", "Wed", 210_000L, 0f),
        SpendBarItem("Thu", "Thu", 250_000L, 0f),
        SpendBarItem("Fri", "Fri", 100_000L, 0f),
        SpendBarItem("Sat", "Sat", 220_000L, 0f),
        SpendBarItem("Sun", "Sun", 400_000L, 0f)
    )
    var selected by remember { mutableIntStateOf(1) }
    XpayTheme {
        SpendingBarChart(
            items = items,
            selectedIndex = selected,
            onSelected = { selected = it },
            modifier = Modifier.padding(16.dp)
        )
    }
}