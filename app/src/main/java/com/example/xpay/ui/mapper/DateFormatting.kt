package com.example.xpay.ui.mapper

import android.text.format.DateUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatTimestamp(ts: Long): String {
    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    val fullFormat = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

    return when {
        DateUtils.isToday(ts) -> "Today, ${timeFormat.format(Date(ts))}"
        DateUtils.isToday(ts + DateUtils.DAY_IN_MILLIS) -> "Yesterday, ${timeFormat.format(Date(ts))}"
        else -> fullFormat.format(Date(ts))
    }
}
