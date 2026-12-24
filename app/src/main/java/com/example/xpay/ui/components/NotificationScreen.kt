package com.example.xpay.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.xpay.R
import com.example.xpay.data.model.NotificationsFilter
import com.example.xpay.ui.theme.LightBg

@Composable
fun NotificationScreen(
    onBackClick: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf(NotificationsFilter.ALL) }
    Box(modifier = Modifier
        .fillMaxSize()
        .background(LightBg)
    ) {
        Column(modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
        ) {
            TopSection(
                onBackClick = onBackClick
            )
            NotificationsFilter(
                selectedFilter = selectedFilter,
                onFilterSelected = { newFilter ->
                    selectedFilter = newFilter
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth()
            ) {
                // should build a repository then call by viewModel
            }
        }

    }

}

@Composable
fun TopSection(
    onReadClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable { onBackClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_caret_left),
                contentDescription = "back arrow",
                tint = Color.Black,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = "Notifications",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            color = Color.Black,
        )
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable { onReadClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_broom),
                contentDescription = "make read all",
                tint = Color.Black,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun NotificationsFilter(
    selectedFilter: NotificationsFilter = NotificationsFilter.ALL,
    onFilterSelected: (NotificationsFilter) -> Unit = {}
) {
    val filters = listOf(
        NotificationsFilter.ALL to "All",
        NotificationsFilter.TRANSACTION to "Transaction",
        NotificationsFilter.SYSTEM to "System"
    )

    Row(
        modifier = Modifier
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        filters.forEach { (filter, label) ->
            val isSelected = (filter == selectedFilter)

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) Color.Black else Color.White)
                    .clickable {
                        onFilterSelected(filter)
                    }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    color = if (isSelected) Color.White else Color(0xFF8E8E93)
                )
            }
        }

    }
}