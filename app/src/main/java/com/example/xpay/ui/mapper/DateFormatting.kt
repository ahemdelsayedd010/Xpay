package com.example.xpay.ui.mapper

import android.text.format.DateUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val timeFormatThreadLocal = ThreadLocal.withInitial {
    SimpleDateFormat("h:mm a", Locale.getDefault())
}

private val fullFormatThreadLocal = ThreadLocal.withInitial {
    SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
}

fun formatTimestamp(ts: Long): String {
    val timeFormat = timeFormatThreadLocal.get() ?: SimpleDateFormat("h:mm a", Locale.getDefault())
    val fullFormat = fullFormatThreadLocal.get() ?: SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

    return when {
        DateUtils.isToday(ts) -> "Today, ${timeFormat.format(Date(ts))}"
        DateUtils.isToday(ts + DateUtils.DAY_IN_MILLIS) -> "Yesterday, ${timeFormat.format(Date(ts))}"
        else -> fullFormat.format(Date(ts))
    }
}
