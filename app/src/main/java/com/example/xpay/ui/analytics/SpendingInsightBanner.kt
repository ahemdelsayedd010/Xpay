package com.example.xpay.ui.analytics

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.xpay.R
import com.example.xpay.ui.theme.LightBg
import com.example.xpay.ui.theme.XpayTheme
import kotlin.math.abs

/**
 * "You spent 3% more than last month. Food climbed the most — worth a closer look."
 * The numbers and the category name are bold, the rest is regular.
 */
fun buildInsightText(insight: SpendingInsight, timeframe: String): AnnotatedString {
    val period = when (timeframe) {
        "Week" -> "week"
        "Year" -> "year"
        else -> "month"
    }
    val boldWhite = SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)
    val change = insight.percentChange

    return buildAnnotatedString {
        when {
            change == null -> append("There is no spending in the previous $period to compare with yet.")

            change == 0 -> append("Your spending is about the same as last $period.")

            change > 0 -> {
                append("You spent ")
                withStyle(boldWhite) { append("$change% more") }
                append(" than last $period.")
                if (insight.biggestRiserName != null) {
                    append(" ")
                    withStyle(boldWhite) { append(insight.biggestRiserName) }
                    append(" climbed the most — worth a closer look.")
                }
            }

            else -> {
                append("You spent ")
                withStyle(boldWhite) { append("${abs(change)}% less") }
                append(" than last $period. Nice work keeping it down.")
            }
        }
    }
}

@Composable
fun SpendingInsightBanner(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int = R.drawable.ic_trend_up
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(0xFF2A2A2A)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            color = Color(0xFFD1D5DB),
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SpendingInsightBannerPreview() {
    XpayTheme {
        Box(modifier = Modifier.background(LightBg).padding(16.dp)) {
            SpendingInsightBanner(
                text = buildInsightText(
                    SpendingInsight(percentChange = 3, biggestRiserName = "Food"),
                    timeframe = "Month"
                )
            )
        }
    }
}