package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TimeUtils {
    fun formatLastSeen(isOnline: Boolean, lastSeenTimestamp: Long): String {
        if (isOnline) return "Online"
        if (lastSeenTimestamp <= 0) return "Offline"

        val now = System.currentTimeMillis()
        val diffMs = now - lastSeenTimestamp

        if (diffMs < 60_000) {
            return "Last seen just now"
        }
        val diffMins = diffMs / 60_000
        if (diffMins < 60) {
            return "Last seen ${diffMins}m ago"
        }
        val diffHours = diffMins / 60
        if (diffHours < 24) {
            return "Last seen ${diffHours}h ago"
        }

        val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        return "Last seen " + sdf.format(Date(lastSeenTimestamp))
    }

    fun formatMessageTime(timestamp: Long): String {
        if (timestamp <= 0) return ""
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatConversationTime(timestamp: Long): String {
        if (timestamp <= 0) return ""
        val msgCal = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
        val nowCal = java.util.Calendar.getInstance()
        val sameYear = msgCal.get(java.util.Calendar.YEAR) == nowCal.get(java.util.Calendar.YEAR)
        val dayDiff = nowCal.get(java.util.Calendar.DAY_OF_YEAR) - msgCal.get(java.util.Calendar.DAY_OF_YEAR)
        return when {
            sameYear && dayDiff == 0 -> SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
            sameYear && dayDiff == 1 -> "Yesterday"
            sameYear && dayDiff in 2..6 -> SimpleDateFormat("EEE", Locale.getDefault()).format(Date(timestamp))
            sameYear -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
            else -> SimpleDateFormat("MMM d, yy", Locale.getDefault()).format(Date(timestamp))
        }
    }

    fun formatTimeAgo(timestamp: Long): String {
        if (timestamp <= 0L) return "Just now"
        val now = System.currentTimeMillis()
        val diffMs = (now - timestamp).coerceAtLeast(0L)
        val mins = diffMs / 60_000L
        if (mins < 1L) return "Just now"
        if (mins < 60L) return "${mins}m ago"
        val hours = mins / 60L
        if (hours < 24L) return "${hours}h ago"
        val days = hours / 24L
        if (days < 7L) return "${days}d ago"
        return SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}
