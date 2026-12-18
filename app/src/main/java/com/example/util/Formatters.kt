package com.example.util

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatPkr(amount: Long?): String {
    if (amount == null || amount <= 0L) return "Ask on WhatsApp"
    val formatted = NumberFormat.getNumberInstance(Locale.US).format(amount)
    return "PKR $formatted"
}

fun formatNumber(value: Long): String =
    NumberFormat.getNumberInstance(Locale.US).format(value)

fun formatTimestamp(ts: Timestamp?): String {
    val date = ts?.toDate() ?: Date()
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(date)
}

fun todayDateKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
