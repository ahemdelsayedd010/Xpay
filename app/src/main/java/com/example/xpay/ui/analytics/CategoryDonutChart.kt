package com.example.xpay.ui.analytics

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.xpay.ui.theme.XpayTheme
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

/** One piece of the donut. Only what the chart needs, so it knows nothing about your database. */
data class DonutSlice(
    val label: String,
    val valueCents: Long,
    val color: Color
)

private val SelectionGrow = 6.dp      // the selected slice becomes this much thicker
private const val SLICE_GAP_DEGREES = 5f

/**
 * A donut drawn with Canvas.
 *  - Slices unroll clockwise from the top when the data changes.
 *  - Tap a slice to select it. The other slices fade, and the caller decides what
 *    to show in the middle (`centerContent`). Tap in the hole or outside to clear.
 *
 * Give it a size from the outside, for example Modifier.size(150.dp).
 */
@Composable
fun CategoryDonutChart(
    slices: List<DonutSlice>,
    selectedIndex: Int?,
    onSelected: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 22.dp,
    trackColor: Color = Color(0xFFE5E7EB),
    centerContent: @Composable () -> Unit = {}
) {
    val total = remember(slices) { slices.sumOf { it.valueCents } }

    // The reveal animation. `progress.value` is read only inside the draw block,
    // so the canvas redraws without recomposing the screen.
    val progress = remember { Animatable(0f) }
    LaunchedEffect(slices) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 800))
    }

    val currentOnSelected by rememberUpdatedState(onSelected)
    val description = remember(slices) {
        "Spending by category: " + slices.joinToString { "${it.label} ${formatWholeDollars(it.valueCents)}" }
    }

    Box(
        modifier = modifier.semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(slices) {
                    detectTapGestures { tap ->
                        val maxStroke = strokeWidth.toPx() + SelectionGrow.toPx()
                        currentOnSelected(sliceIndexAt(tap, size, maxStroke, slices))
                    }
                }
        ) {
            val stroke = strokeWidth.toPx()
            val grow = SelectionGrow.toPx()
            val diameter = min(this.size.width, this.size.height) - (stroke + grow)
            if (diameter <= 0f) return@Canvas

            val radius = diameter / 2f
            val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            // No spending: draw an empty ring instead of nothing.
            if (total <= 0L) {
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke)
                )
                return@Canvas
            }

            // A round cap sticks out half a stroke past the end of its arc. Convert that to
            // degrees so each slice can be trimmed and the caps never touch their neighbours.
            val capDegrees = Math.toDegrees((stroke / 2f / radius).toDouble()).toFloat()
            val singleSlice = slices.size == 1
            val revealed = 360f * progress.value
            var offset = 0f

            slices.forEachIndexed { index, slice ->
                val sweep = 360f * slice.valueCents / total
                val visible = (revealed - offset).coerceIn(0f, sweep)

                if (visible > 0f) {
                    val isSelected = index == selectedIndex
                    val trim = if (singleSlice) 0f else (SLICE_GAP_DEGREES + 2 * capDegrees) * (visible / sweep)
                    val drawn = (visible - trim).coerceAtLeast(0.1f)
                    val alpha = if (selectedIndex == null || isSelected) 1f else 0.35f

                    drawArc(
                        color = slice.color.copy(alpha = alpha),
                        startAngle = -90f + offset + trim / 2f,    // 0 degrees = 12 o'clock
                        sweepAngle = drawn,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(
                            width = if (isSelected) stroke + grow else stroke,
                            cap = if (singleSlice) StrokeCap.Butt else StrokeCap.Round
                        )
                    )
                }
                offset += sweep
            }
        }

        centerContent()
    }
}

/**
 * Which slice was tapped? Returns null for a tap in the hole or outside the ring.
 * The angle is measured clockwise from 12 o'clock, the same way the slices are drawn.
 */
private fun sliceIndexAt(tap: Offset, size: IntSize, maxStrokePx: Float, slices: List<DonutSlice>): Int? {
    val total = slices.sumOf { it.valueCents }
    if (total <= 0L) return null

    val dx = tap.x - size.width / 2f
    val dy = tap.y - size.height / 2f
    val outer = min(size.width, size.height) / 2f
    val distance = hypot(dx, dy)
    if (distance > outer || distance < outer - maxStrokePx) return null

    val angle = (Math.toDegrees(atan2(dy, dx).toDouble()).toFloat() + 90f + 360f) % 360f
    var start = 0f
    slices.forEachIndexed { index, slice ->
        val sweep = 360f * slice.valueCents / total
        if (angle < start + sweep) return index
        start += sweep
    }
    return slices.lastIndex
}

@Preview(showBackground = true)
@Composable
fun CategoryDonutChartPreview() {
    XpayTheme {
        CategoryDonutChart(
            slices = listOf(
                DonutSlice("Shopping", 1_524_000L, Color(0xFF3B82F6)),
                DonutSlice("Food", 1_138_000L, Color(0xFF22C55E)),
                DonutSlice("Transportation", 962_000L, Color(0xFFF59E0B)),
                DonutSlice("Grocery", 531_000L, Color(0xFF8B5CF6))
            ),
            selectedIndex = null,
            onSelected = {},
            modifier = Modifier.size(150.dp)
        )
    }
}