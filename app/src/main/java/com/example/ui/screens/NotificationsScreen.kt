package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.graphics.Color
import com.example.data.model.CommunityNotificationType
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryVeryLight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LenoAvatar
import com.example.ui.components.LenoBackHeader
import com.example.ui.components.LenoEmptyState
import com.example.ui.components.LenoHeaderActionButton
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.data.entity.NotificationEntity
import com.example.util.MaxContentWidth
import com.example.viewmodel.LenoViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationsScreen(
    viewModel: LenoViewModel,
    onOpenChat: (String) -> Unit,
    onOpenProfile: (String) -> Unit = {},
    onOpenClasses: () -> Unit = {},
    onOpenMyProfile: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenCommunityPost: (String?) -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler { onBack() }
    }

    val notifications by viewModel.userNotifications.collectAsState()
    var showClearAllConfirm by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") } // "All", "Community", "Class & System"

    val communityNotifs = remember(notifications) {
        notifications.filter { CommunityNotificationType.isCommunityType(it.type) }
    }
    val nonCommunityNotifs = remember(notifications) {
        notifications.filter { !CommunityNotificationType.isCommunityType(it.type) }
    }
    val visibleNotifications = remember(selectedCategory, notifications, communityNotifs, nonCommunityNotifs) {
        when (selectedCategory) {
            "Community" -> communityNotifs
            "Class & System" -> nonCommunityNotifs
            else -> notifications
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = MaxContentWidth),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        item {
            LenoBackHeader(
                title = "Notifications",
                subtitle = "Community, class, and system alerts",
                onBack = onBack,
                backTestTag = "notifications_back_button",
                actions = {
                    if (notifications.any { !it.isRead }) {
                        LenoHeaderActionButton(
                            icon = Icons.Default.DoneAll,
                            contentDescription = "Mark all as read",
                            isActive = true,
                            onClick = { viewModel.markAllNotificationsAsRead() },
                            modifier = Modifier.testTag("notif_mark_all_read")
                        )
                    }
                    if (notifications.isNotEmpty()) {
                        LenoHeaderActionButton(
                            icon = Icons.Default.DeleteSweep,
                            contentDescription = "Clear all notifications",
                            onClick = { showClearAllConfirm = true },
                            modifier = Modifier.testTag("notif_clear_all")
                        )
                    }
                }
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val categories = listOf(
                    "All",
                    "Community (${communityNotifs.size})",
                    "Class & System"
                )
                items(categories) { label ->
                    val key = when {
                        label.startsWith("Community") -> "Community"
                        else -> label
                    }
                    val selected = selectedCategory == key
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = key },
                        label = {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LenoPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("notif_category_$key")
                    )
                }
            }
        }

        // General Alerts & Community Notifications
        item {
            Text(
                text = when (selectedCategory) {
                    "Community" -> "Community Activity (${visibleNotifications.size})"
                    "Class & System" -> "Class & System Alerts"
                    else -> "Community & System Alerts"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (visibleNotifications.isEmpty()) {
            item {
                LenoEmptyState(
                    icon = Icons.Default.Notifications,
                    title = if (selectedCategory == "Community") "No Community alerts yet" else "No notifications yet",
                    subtitle = if (selectedCategory == "Community") {
                        "Likes, comments, replies, new followers, and @mentions from Leno Community will appear here."
                    } else {
                        "Community activity, class updates, support replies, and security alerts will appear here."
                    },
                    modifier = Modifier.fillParentMaxWidth()
                )
            }
        } else {
            items(visibleNotifications, key = { it.id }) { notif ->
                NotificationItemCard(
                    notif = notif,
                    onItemClick = {
                        viewModel.markNotificationAsRead(notif.id)
                        val titleLower = notif.title.lowercase()
                        val bodyLower = notif.body.lowercase()
                        val senderId = notif.senderId?.trim().orEmpty()
                        when {
                            notif.type == CommunityNotificationType.FOLLOW -> {
                                val profileUid = notif.targetId?.takeIf { it.isNotBlank() } ?: senderId
                                if (profileUid.isNotBlank()) onOpenProfile(profileUid)
                            }
                            CommunityNotificationType.isCommunityType(notif.type) -> {
                                onOpenCommunityPost(notif.targetId)
                            }
                            notif.type.equals("FRIEND_REQUEST", ignoreCase = true) -> {
                                if (senderId.isNotBlank()) onOpenProfile(senderId)
                            }
                            notif.type.equals("REQUEST_ACCEPTED", ignoreCase = true) -> {
                                if (senderId.isNotBlank()) onOpenChat(senderId)
                            }
                            titleLower.contains("teacher application") ||
                                bodyLower.contains("teacher application") ||
                                titleLower.contains("approved teacher") -> onOpenMyProfile()
                            titleLower.contains("class") ||
                                titleLower.contains("lesson") ||
                                titleLower.contains("certificate") ||
                                titleLower.contains("q&a") ||
                                bodyLower.contains("enrolled") -> onOpenClasses()
                            titleLower.contains("support") ||
                                titleLower.contains("ticket") ||
                                bodyLower.contains("help center") -> onOpenSupport()
                            titleLower.contains("password") ||
                                titleLower.contains("recovery") ||
                                titleLower.contains("account protected") ||
                                titleLower.contains("security") -> onOpenSettings()
                            senderId.isNotBlank() -> onOpenChat(senderId)
                        }
                    },
                    onDelete = {
                        viewModel.deleteNotification(notif.id)
                    }
                )
            }
        }
    }
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            title = { Text("Clear all notifications?") },
            text = { Text("This will remove all activity and system alerts from your notifications inbox.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAllConfirm = false
                        viewModel.clearAllNotifications()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear All", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun NotificationItemCard(
    notif: NotificationEntity,
    onItemClick: () -> Unit,
    onDelete: () -> Unit = {}
) {
    val formatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    val timeStr = remember(notif.timestamp) { formatter.format(Date(notif.timestamp)) }
    val titleLower = remember(notif.title) { notif.title.lowercase() }

    val isDark = LocalLenoDarkTheme.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onItemClick() }
            .testTag("notification_item_${notif.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (!notif.isRead) {
                if (isDark) androidx.compose.ui.graphics.Color(0xFF13261D) else androidx.compose.ui.graphics.Color(0xFFF3FAF7)
            } else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (!notif.isRead) LenoPrimary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (notif.type) {
                        CommunityNotificationType.LIKE -> Icons.Default.Favorite
                        CommunityNotificationType.COMMENT -> Icons.Default.ChatBubble
                        CommunityNotificationType.REPLY -> Icons.AutoMirrored.Filled.Reply
                        CommunityNotificationType.MENTION -> Icons.Default.AlternateEmail
                        CommunityNotificationType.FOLLOW -> Icons.Default.PersonAdd
                        CommunityNotificationType.REPOST -> Icons.Rounded.Repeat
                        CommunityNotificationType.SOLUTION -> Icons.Default.CheckCircle
                        "FRIEND_REQUEST" -> Icons.Default.PersonAdd
                        "REQUEST_ACCEPTED" -> Icons.Default.Check
                        else -> when {
                            titleLower.contains("teacher") || titleLower.contains("class") || titleLower.contains("certificate") -> Icons.Default.School
                            titleLower.contains("support") || titleLower.contains("ticket") -> Icons.Default.SupportAgent
                            titleLower.contains("password") || titleLower.contains("recovery") || titleLower.contains("protected") -> Icons.Default.Security
                            else -> Icons.Default.Notifications
                        }
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                if (CommunityNotificationType.isCommunityType(notif.type)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isDark) LenoPrimary.copy(alpha = 0.2f) else LenoPrimaryVeryLight,
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Text(
                            text = when (notif.type) {
                                CommunityNotificationType.LIKE -> "Community • Like"
                                CommunityNotificationType.COMMENT -> "Community • Comment"
                                CommunityNotificationType.REPLY -> "Community • Reply"
                                CommunityNotificationType.MENTION -> "Community • Mention"
                                CommunityNotificationType.FOLLOW -> "Community • Follower"
                                CommunityNotificationType.REPOST -> "Community • Repost"
                                CommunityNotificationType.SOLUTION -> "Community • Helpful Solution"
                                else -> "Community"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notif.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (!notif.isRead) FontWeight.Bold else FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = notif.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("notif_delete_${notif.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete notification",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
