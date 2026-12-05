package com.example.xpay.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.xpay.R
import com.example.xpay.ui.theme.CardSurfaceLight
import com.example.xpay.ui.theme.DebitRed
import com.example.xpay.ui.theme.IncomeGreen

@Composable
fun TransationItemTile(
    transactions: List<Transaction>,
    modifier: Modifier = Modifier,
    title: String = "",
    maxItemsToShow: Int = 3,
    onSeeAllClick: () -> Unit = {}
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Gray
            )
            Text(
                text = "See all",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier.clickable { onSeeAllClick() }
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            transactions.take(maxItemsToShow).forEach { item ->
                key(item.id) {
                    TransactionItems(transaction = item)
                }
            }
        }
    }
}

@Composable
fun TransactionItems(
    transaction: Transaction,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val (bgColor, iconColor) = remember(transaction.category, transaction.isIncoming) {
        getCategoryColors(transaction.category, transaction.isIncoming)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardSurfaceLight)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circle Icon + Title & Date
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(bgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(transaction.iconId),
                        contentDescription = transaction.title,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = transaction.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = transaction.date,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            // Amount & Category Tag on Right
            Column(horizontalAlignment = Alignment.End) {
                val prefix = if (transaction.isIncoming) "+" else "-"
                val amountColor = if (transaction.isIncoming) IncomeGreen else DebitRed

                AmountText(
                    amountCents = transaction.amountCents,
                    prefix = prefix,
                    fontSize = 15.sp,
                    color = amountColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = transaction.category,
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }
    }
}

private fun getCategoryColors(category: String, isIncoming: Boolean): Pair<Color, Color> {
    return when (category.lowercase()) {
        "food", "food & dining" -> Pair(Color(0xFFFFF7E6), Color(0xFFD97706))       // Soft Light Yellow / Amber
        "subscriptions" -> Pair(Color(0xFFF3F4F6), Color(0xFF4B5563))               // Soft Pink / Red
        "received", "income" -> Pair(Color(0xFFE6F4EA), Color(0xFF16A34A))           // Soft Green / Green
        "debit" -> Pair(Color(0xFFFADCD9), Color(0xFFF51F0F))                        // Soft Blue / Blue
        "transfers" -> if (isIncoming) {
            Pair(Color(0xFFE6F4EA), Color(0xFF16A34A))
        } else {
            Pair(Color(0xFFFADCD9), Color(0xFFF51F0F))
        }
        else -> if (isIncoming) {
            Pair(Color(0xFFE6F4EA), Color(0xFF16A34A))
        } else {
            Pair(Color(0xFFFADCD9), Color(0xFFF51F0F))
        }
    }
}
