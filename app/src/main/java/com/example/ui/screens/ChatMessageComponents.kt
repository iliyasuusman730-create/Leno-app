package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import coil.compose.AsyncImage
import com.example.R
import com.example.data.LenoRepository
import com.example.data.entity.MessageEntity
import com.example.ui.components.LenoAvatar
import com.example.ui.components.OfficialVerifiedBadge
import com.example.ui.theme.LenoActionGreen
import com.example.ui.theme.LenoEmeraldSent
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoTextPrimary
import com.example.ui.theme.LenoTextSecondary
import com.example.ui.theme.LenoTickCyan
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.util.AudioPlayerHelper
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
internal fun MessageActionsToolbar(
    message: MessageEntity,
    isFromMe: Boolean = false,
    isStarred: Boolean = false,
    onToggleStar: (MessageEntity) -> Unit = {},
    onReact: (String) -> Unit = {},
    onReply: (MessageEntity) -> Unit,
    onEdit: ((MessageEntity) -> Unit)? = null,
    onForward: (MessageEntity) -> Unit,
    onCopy: (MessageEntity) -> Unit,
    onDelete: (MessageEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val quickEmojis = listOf("❤️", "👍", "🔥", "😂", "😮", "🙏")
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .padding(top = 4.dp, bottom = 4.dp)
            .testTag("actions_row_${message.messageId}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Quick Emoji Reaction Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                quickEmojis.forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .clickable {
                                onDismiss()
                                onReact(emoji)
                            }
                            .testTag("reaction_opt_${emoji}_${message.messageId}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 18.sp)
                    }
                }
            }

            // Subtle divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            )

            // Action Buttons
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = {
                        onDismiss()
                        onToggleStar(message)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("action_star_${message.messageId}")
                ) {
                    Icon(
                        imageVector = if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (isStarred) "Unstar" else "Star",
                        tint = if (isStarred) Color(0xFFF59E0B) else LenoEmeraldSent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        onDismiss()
                        onReply(message)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("action_reply_${message.messageId}")
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_reply),
                        contentDescription = "Reply",
                        tint = LenoEmeraldSent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        onDismiss()
                        onForward(message)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("action_forward_${message.messageId}")
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_forward),
                        contentDescription = "Forward",
                        tint = LenoEmeraldSent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        onDismiss()
                        onCopy(message)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("action_copy_${message.messageId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy",
                        tint = LenoEmeraldSent,
                        modifier = Modifier.size(19.dp)
                    )
                }

                if (isFromMe && onEdit != null && message.imageUrl.isNullOrBlank() && message.audioUrl.isNullOrBlank() && !message.isSystemMessage) {
                    IconButton(
                        onClick = {
                            onDismiss()
                            onEdit(message)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("action_edit_${message.messageId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = LenoEmeraldSent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        onDismiss()
                        onDelete(message)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("action_delete_${message.messageId}")
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_delete),
                        contentDescription = "Delete",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

internal fun formatChatDateHeader(timestamp: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
    val now = Calendar.getInstance()
    val sameYear = cal.get(Calendar.YEAR) == now.get(Calendar.YEAR)
    val dayDiff = now.get(Calendar.DAY_OF_YEAR) - cal.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> "Today"
        sameYear && dayDiff == 1 -> "Yesterday"
        sameYear -> SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(timestamp))
        else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestamp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(
    message: MessageEntity,
    isFromMe: Boolean,
    prevSameSender: Boolean = false,
    nextSameSender: Boolean = false,
    isStarred: Boolean = false,
    lowDataMode: Boolean = false,
    onToggleStar: (MessageEntity) -> Unit = {},
    reaction: String? = null,
    onReact: (String) -> Unit = {},
    onRetry: () -> Unit = {},
    onReply: (MessageEntity) -> Unit = {},
    onEdit: ((MessageEntity) -> Unit)? = null,
    onForward: (MessageEntity) -> Unit = {},
    onCopy: (MessageEntity) -> Unit = {},
    onDelete: (MessageEntity) -> Unit = {},
    onOpenPhoto: (MessageEntity) -> Unit = {}
) {
    val isOfficialMsg = !isFromMe && (message.senderId == LenoRepository.OFFICIAL_LENO_ID || message.isSystemMessage)
    val align = if (isFromMe) Alignment.End else Alignment.Start

    // Determine dark mode accurately from current theme background
    val isDark = LocalLenoDarkTheme.current

    // Grouped consecutive chat bubble radii for smooth modern message flow
    val bubbleShape = if (isFromMe) {
        RoundedCornerShape(
            topStart = 18.dp,
            topEnd = if (prevSameSender) 6.dp else 18.dp,
            bottomStart = 18.dp,
            bottomEnd = if (nextSameSender) 6.dp else 4.dp
        )
    } else {
        RoundedCornerShape(
            topStart = if (prevSameSender) 6.dp else 18.dp,
            topEnd = 18.dp,
            bottomStart = if (nextSameSender) 6.dp else 4.dp,
            bottomEnd = 18.dp
        )
    }

    // Modern vibrant emerald gradient for sent messages; crisp clean white with subtle border for received messages
    val sentBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(Color(0xFF087F5B), Color(0xFF066347))
        } else {
            listOf(Color(0xFF087F5B), Color(0xFF0B9E71))
        },
        start = Offset(0f, 0f),
        end = Offset(400f, 400f)
    )

    val receiveBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(Color(0xFF1B2822), Color(0xFF15221C))
        } else {
            listOf(Color(0xFFFFFFFF), Color(0xFFFFFFFF))
        },
        start = Offset(0f, 0f),
        end = Offset(400f, 400f)
    )

    // Clear, visible border so received messages are crisp and never blend into background
    val receiveBorder = if (isDark) Color(0xFF2C3E35) else Color(0xFFD0DCD5)

    val textColor = when {
        isFromMe -> Color.White
        isDark -> Color(0xFFECFDF5)
        else -> Color(0xFF14241F)
    }

    // Time inside bubble (clear readable contrast)
    val timeColor = if (isFromMe) {
        Color.White.copy(alpha = 0.80f)
    } else {
        if (isDark) Color(0xFFA2B5AB) else Color(0xFF5D7269)
    }

    // Status delivery ticks
    val isRead = message.isRead || message.read || message.status.equals("READ", ignoreCase = true)
    val isDelivered = message.status.equals("DELIVERED", ignoreCase = true)

    val tickMuted = Color.White.copy(alpha = 0.78f)
    val tickRead = LenoTickCyan

    val (statusIcon, statusTint, statusDesc) = when {
        isRead -> Triple(Icons.Default.DoneAll, tickRead, "Read")
        isDelivered -> Triple(Icons.Default.DoneAll, tickMuted, "Delivered")
        else -> Triple(Icons.Default.Done, tickMuted, "Sent")
    }

    val isVoiceMessage = !message.audioUrl.isNullOrBlank() ||
            message.text.contains("Voice note", ignoreCase = true) ||
            message.text.contains("Voice Note", ignoreCase = true) ||
            message.text.contains("🎤")

    var showActionsRow by remember(message.messageId) {
        mutableStateOf(false)
    }

    var revealPhotoInLowData by remember(message.messageId, message.imageUrl) {
        mutableStateOf(false)
    }

    val formattedTime = remember(message.timestamp) {
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
        sdf.format(Date(message.timestamp))
    }

    val swipeOffset = remember(message.messageId) { Animatable(0f) }
    val swipeScope = rememberCoroutineScope()
    val swipeThresholdPx = 76f

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val availableWidth = maxWidth
        val bubbleMaxWidth = (availableWidth * 0.74f).coerceAtMost(310.dp)

        if (isOfficialMsg) {
            // ========================================================
            // OFFICIAL LENO BROADCAST CARD (VIP Verified Broadcast Design)
            // High contrast, clear typography, authoritative card styling
            // ========================================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = availableWidth * 0.90f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) Color(0xFF162720) else Color.White,
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF244033) else Color(0xFFD6E6DE)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .testTag("chat_bubble_${message.messageId}")
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = {},
                                onLongClick = { showActionsRow = !showActionsRow }
                            )
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            // Vertical signature emerald accent stripe on left edge
                            Box(
                                modifier = Modifier
                                    .width(4.5.dp)
                                    .defaultMinSize(minHeight = 80.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(LenoPrimary, LenoActionGreen)
                                        )
                                    )
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp, end = 14.dp, top = 12.dp, bottom = 10.dp)
                            ) {
                                // Official Channel Header
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    LenoAvatar(
                                        avatarUrl = null,
                                        isOfficial = true,
                                        size = 28.dp,
                                        contentDescription = "Official Leno"
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Official Leno",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (isDark) Color(0xFFE8F5E9) else LenoTextPrimary
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            OfficialVerifiedBadge(size = 14.dp, isGold = true)
                                        }
                                        Text(
                                            text = "@leno • Official Channel",
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isDark) Color(0xFF1F3D2F) else Color(0xFFE8F7F0),
                                        border = BorderStroke(0.5.dp, if (isDark) Color(0xFF2C5642) else Color(0xFFBBE5D2))
                                    ) {
                                        Text(
                                            text = "ANNOUNCEMENT",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp
                                            ),
                                            color = if (isDark) Color(0xFFA7F3D0) else Color(0xFF065F46),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                if (!message.imageUrl.isNullOrBlank()) {
                                    val isRemotePhoto = message.imageUrl.startsWith("http", ignoreCase = true) ||
                                        message.imageUrl.startsWith("data:", ignoreCase = true)
                                    if (lowDataMode && isRemotePhoto && !revealPhotoInLowData) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(110.dp)
                                                .clickable { revealPhotoInLowData = true }
                                                .testTag("low_data_photo_placeholder_${message.messageId}")
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Photo,
                                                    contentDescription = "Load Photo",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = "Photo • Tap to load (Low-Data Mode)",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(180.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onOpenPhoto(message) }
                                                .testTag("chat_photo_${message.messageId}")
                                        ) {
                                            AsyncImage(
                                                model = message.imageUrl,
                                                contentDescription = "Photo Attachment",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.Black.copy(alpha = 0.55f),
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ZoomIn,
                                                    contentDescription = "View full photo",
                                                    tint = Color.White,
                                                    modifier = Modifier
                                                        .padding(6.dp)
                                                        .size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                // Announcement Body Text - High Contrast & Crystal Clear
                                if (message.text.isNotBlank()) {
                                    Text(
                                        text = message.text,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 14.5.sp,
                                            lineHeight = 21.sp,
                                            letterSpacing = 0.1.sp
                                        ),
                                        color = if (isDark) Color(0xFFF1FAF5) else LenoTextPrimary
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Official Footer: Shield tag + Formatted time
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = "Verified Broadcast",
                                            tint = LenoPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Verified Broadcast",
                                            fontSize = 10.sp,
                                            color = if (isDark) Color(0xFFA5B8AF) else LenoTextSecondary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    Text(
                                        text = formattedTime,
                                        fontSize = 10.5.sp,
                                        color = if (isDark) Color(0xFFA5B8AF) else LenoTextSecondary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    // Reaction Chip anchored to the bubble
                    if (reaction != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) Color(0xFF1E2D26) else Color.White,
                            border = BorderStroke(1.dp, if (isDark) Color(0xFF2C3E35) else Color(0xFFE2E8F0)),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .clickable { onReact(reaction) }
                                .testTag("reaction_badge_${message.messageId}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(text = reaction, fontSize = 13.sp)
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "1",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color.White.copy(alpha = 0.9f) else Color(0xFF4B5563)
                                )
                            }
                        }
                    }

                    // Message Actions Toolbar
                    AnimatedVisibility(
                        visible = showActionsRow,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        MessageActionsToolbar(
                            message = message,
                            isStarred = isStarred,
                            onToggleStar = onToggleStar,
                            onReact = onReact,
                            onReply = onReply,
                            onForward = onForward,
                            onCopy = onCopy,
                            onDelete = onDelete,
                            onDismiss = { showActionsRow = false }
                        )
                    }
                }
            }
        } else if (isVoiceMessage) {
            // ========================================================
            // VOICE NOTE BUBBLE (Compact single-flow, visible audio wave + swipe to reply)
            // ========================================================
            Box(modifier = Modifier.fillMaxWidth()) {
                val replyProgress = (swipeOffset.value / swipeThresholdPx).coerceIn(0f, 1f)
                if (replyProgress > 0.05f) {
                    Surface(
                        shape = CircleShape,
                        color = LenoPrimary.copy(alpha = 0.14f + 0.16f * replyProgress),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 6.dp)
                            .size(30.dp)
                            .alpha(replyProgress)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Reply,
                                contentDescription = null,
                                tint = LenoPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(swipeOffset.value.roundToInt(), 0) }
                        .pointerInput(message.messageId, !message.isSystemMessage) {
                            if (message.isSystemMessage) return@pointerInput
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (swipeOffset.value >= swipeThresholdPx) {
                                        onReply(message)
                                    }
                                    swipeScope.launch {
                                        swipeOffset.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 500f))
                                    }
                                },
                                onDragCancel = {
                                    swipeScope.launch {
                                        swipeOffset.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 500f))
                                    }
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    swipeScope.launch {
                                        val next = (swipeOffset.value + dragAmount).coerceIn(0f, 130f)
                                        swipeOffset.snapTo(next)
                                    }
                                }
                            )
                        }
                        .padding(vertical = 1.5.dp),
                    horizontalAlignment = align
                ) {
                    Column(
                        modifier = Modifier.widthIn(min = 185.dp, max = (availableWidth * 0.70f).coerceAtMost(250.dp)),
                        horizontalAlignment = if (isFromMe) Alignment.End else Alignment.Start
                    ) {
                    Surface(
                        shape = bubbleShape,
                        color = Color.Transparent,
                        border = if (isFromMe) BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)) else BorderStroke(1.dp, receiveBorder),
                        shadowElevation = 1.5.dp,
                        modifier = Modifier.testTag("chat_bubble_${message.messageId}")
                    ) {
                        Box(
                            modifier = Modifier
                                .background(if (isFromMe) sentBrush else receiveBrush)
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = { showActionsRow = !showActionsRow }
                                )
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Column {
                                if (!message.replyToText.isNullOrBlank()) {
                                    QuotedReplyPreviewBlock(
                                        senderName = message.replyToSenderName,
                                        replyText = message.replyToText,
                                        isFromMe = isFromMe,
                                        isDark = isDark
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                                VoiceNotePlayerView(
                                    message = message,
                                    isFromMe = isFromMe,
                                    formattedTime = formattedTime,
                                    isStarred = isStarred,
                                    statusIcon = statusIcon,
                                    statusDesc = statusDesc,
                                    statusTint = statusTint
                                )
                            }
                        }
                    }

                    // Reaction Chip anchored to the bubble
                    if (reaction != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isFromMe) Color(0xFF064E3B) else (if (isDark) Color(0xFF1E2D26) else Color.White),
                            border = BorderStroke(1.dp, if (isFromMe) LenoActionGreen.copy(alpha = 0.6f) else (if (isDark) Color(0xFF2C3E35) else Color(0xFFE2E8F0))),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .padding(top = 2.dp, start = if (isFromMe) 0.dp else 8.dp, end = if (isFromMe) 8.dp else 0.dp)
                                .clickable { onReact(reaction) }
                                .testTag("reaction_badge_${message.messageId}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(text = reaction, fontSize = 13.sp)
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "1",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFromMe) Color.White.copy(alpha = 0.9f) else (if (isDark) Color.White.copy(alpha = 0.9f) else Color(0xFF4B5563))
                                )
                            }
                        }
                    }

                    // Message actions: Reply, Forward, Copy, Delete + Emoji reactions
                    AnimatedVisibility(
                        visible = showActionsRow,
                        modifier = Modifier.align(if (isFromMe) Alignment.End else Alignment.Start)
                    ) {
                        MessageActionsToolbar(
                            message = message,
                            isFromMe = isFromMe,
                            isStarred = isStarred,
                            onToggleStar = onToggleStar,
                            onReact = onReact,
                            onReply = onReply,
                            onEdit = onEdit,
                            onForward = onForward,
                            onCopy = onCopy,
                            onDelete = onDelete,
                            onDismiss = { showActionsRow = false }
                        )
                    }
                }
            }
            }
        } else {
            // ========================================================
            // TEXT & PHOTO BUBBLE (Compact inline layout, crisp contrast + swipe to reply)
            // ========================================================
            val isShortSingleLine = remember(message.text, message.imageUrl, message.replyToText, message.editedAt) {
                message.imageUrl.isNullOrBlank() &&
                        message.replyToText.isNullOrBlank() &&
                        message.editedAt == null &&
                        message.text.length <= 26 &&
                        !message.text.contains('\n')
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                val replyProgress = (swipeOffset.value / swipeThresholdPx).coerceIn(0f, 1f)
                if (replyProgress > 0.05f) {
                    Surface(
                        shape = CircleShape,
                        color = LenoPrimary.copy(alpha = 0.14f + 0.16f * replyProgress),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 6.dp)
                            .size(30.dp)
                            .alpha(replyProgress)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Reply,
                                contentDescription = null,
                                tint = LenoPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(swipeOffset.value.roundToInt(), 0) }
                        .pointerInput(message.messageId, !message.isSystemMessage) {
                            if (message.isSystemMessage) return@pointerInput
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (swipeOffset.value >= swipeThresholdPx) {
                                        onReply(message)
                                    }
                                    swipeScope.launch {
                                        swipeOffset.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 500f))
                                    }
                                },
                                onDragCancel = {
                                    swipeScope.launch {
                                        swipeOffset.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 500f))
                                    }
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    swipeScope.launch {
                                        val next = (swipeOffset.value + dragAmount).coerceIn(0f, 130f)
                                        swipeOffset.snapTo(next)
                                    }
                                }
                            )
                        }
                        .padding(vertical = 1.dp),
                    horizontalAlignment = align
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = bubbleMaxWidth),
                        horizontalAlignment = if (isFromMe) Alignment.End else Alignment.Start
                    ) {
                    Surface(
                        shape = bubbleShape,
                        color = Color.Transparent,
                        border = if (isFromMe) BorderStroke(0.5.dp, Color.White.copy(alpha = 0.20f)) else BorderStroke(1.dp, receiveBorder),
                        shadowElevation = 1.5.dp,
                        modifier = Modifier.testTag("chat_bubble_${message.messageId}")
                    ) {
                        Box(
                            modifier = Modifier
                                .background(if (isFromMe) sentBrush else receiveBrush)
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = { showActionsRow = !showActionsRow }
                                )
                        ) {
                            if (isShortSingleLine) {
                                // Ultra-compact single-line layout: Text and Time inline with minimal padding
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp)
                                ) {
                                    Text(
                                        text = message.text,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 14.5.sp,
                                            lineHeight = 18.5.sp
                                        ),
                                        color = textColor
                                    )
                                    Spacer(modifier = Modifier.width(7.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(bottom = 0.5.dp)
                                    ) {
                                        if (isStarred) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = "Starred",
                                                tint = Color(0xFFFBBF24),
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .padding(end = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = formattedTime,
                                            fontSize = 9.5.sp,
                                            color = timeColor,
                                            fontWeight = FontWeight.Normal
                                        )
                                        if (isFromMe) {
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Icon(
                                                imageVector = statusIcon,
                                                contentDescription = statusDesc,
                                                tint = statusTint,
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .testTag("message_status_${message.messageId}")
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Multi-line or Photo layout with tight spacing
                                Column(
                                    modifier = Modifier.padding(
                                        start = 9.dp,
                                        end = 9.dp,
                                        top = if (!message.imageUrl.isNullOrBlank()) 5.dp else 5.5.dp,
                                        bottom = 4.dp
                                    )
                                ) {
                                    if (!message.replyToText.isNullOrBlank()) {
                                        QuotedReplyPreviewBlock(
                                            senderName = message.replyToSenderName,
                                            replyText = message.replyToText,
                                            isFromMe = isFromMe,
                                            isDark = isDark
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }

                                    if (!message.imageUrl.isNullOrBlank()) {
                                        val isRemotePhoto = message.imageUrl.startsWith("http", ignoreCase = true) ||
                                            message.imageUrl.startsWith("data:", ignoreCase = true)
                                        if (lowDataMode && isRemotePhoto && !revealPhotoInLowData) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isFromMe) Color.Black.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isFromMe) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(110.dp)
                                                    .clickable { revealPhotoInLowData = true }
                                                    .testTag("low_data_photo_placeholder_${message.messageId}")
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxSize().padding(12.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Photo,
                                                        contentDescription = "Load Photo",
                                                        tint = if (isFromMe) Color.White else MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(28.dp)
                                                    )
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = "Photo • Tap to load (Low-Data Mode)",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isFromMe) Color.White.copy(alpha = 0.92f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(180.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onOpenPhoto(message) }
                                                    .testTag("chat_photo_${message.messageId}")
                                            ) {
                                                AsyncImage(
                                                    model = message.imageUrl,
                                                    contentDescription = "Photo Attachment",
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(40.dp)
                                                        .align(Alignment.BottomCenter)
                                                        .background(
                                                            Brush.verticalGradient(
                                                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.40f))
                                                            )
                                                        )
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color.Black.copy(alpha = 0.55f),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.ZoomIn,
                                                        contentDescription = "View full photo",
                                                        tint = Color.White,
                                                        modifier = Modifier
                                                            .padding(6.dp)
                                                            .size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }

                                    if (message.text.isNotBlank()) {
                                        Text(
                                            text = message.text,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.5.sp,
                                                lineHeight = 19.5.sp,
                                                letterSpacing = 0.1.sp
                                            ),
                                            color = textColor
                                        )
                                    }

                                    // Bottom right time and check mark
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.End)
                                            .padding(top = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isStarred) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = "Starred",
                                                tint = Color(0xFFFBBF24),
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .padding(end = 2.dp)
                                            )
                                        }
                                        if (message.editedAt != null) {
                                            Text(
                                                text = "Edited · ",
                                                fontSize = 9.5.sp,
                                                color = timeColor,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        Text(
                                            text = formattedTime,
                                            fontSize = 9.5.sp,
                                            color = timeColor,
                                            fontWeight = FontWeight.Normal
                                        )

                                        if (isFromMe) {
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Icon(
                                                imageVector = statusIcon,
                                                contentDescription = statusDesc,
                                                tint = statusTint,
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .testTag("message_status_${message.messageId}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Reaction Chip anchored to the bubble
                    if (reaction != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isFromMe) Color(0xFF064E3B) else (if (isDark) Color(0xFF1E2D26) else Color.White),
                            border = BorderStroke(1.dp, if (isFromMe) LenoActionGreen.copy(alpha = 0.6f) else (if (isDark) Color(0xFF2C3E35) else Color(0xFFE2E8F0))),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .padding(top = 2.dp, start = if (isFromMe) 0.dp else 8.dp, end = if (isFromMe) 8.dp else 0.dp)
                                .clickable { onReact(reaction) }
                                .testTag("reaction_badge_${message.messageId}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(text = reaction, fontSize = 13.sp)
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "1",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFromMe) Color.White.copy(alpha = 0.9f) else (if (isDark) Color.White.copy(alpha = 0.9f) else Color(0xFF4B5563))
                                )
                            }
                        }
                    }

                    // Simple message actions: Reply, Forward, Copy, Delete + Quick Reactions
                    AnimatedVisibility(
                        visible = showActionsRow,
                        modifier = Modifier.align(if (isFromMe) Alignment.End else Alignment.Start)
                    ) {
                        MessageActionsToolbar(
                            message = message,
                            isFromMe = isFromMe,
                            isStarred = isStarred,
                            onToggleStar = onToggleStar,
                            onReact = onReact,
                            onReply = onReply,
                            onEdit = onEdit,
                            onForward = onForward,
                            onCopy = onCopy,
                            onDelete = onDelete,
                            onDismiss = { showActionsRow = false }
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun QuotedReplyPreviewBlock(
    senderName: String?,
    replyText: String,
    isFromMe: Boolean,
    isDark: Boolean
) {
    val containerColor = if (isFromMe) {
        Color.White.copy(alpha = 0.16f)
    } else if (isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color(0xFFF1F5F3)
    }
    val barColor = if (isFromMe) Color.White else LenoPrimary
    val titleColor = if (isFromMe) Color.White else MaterialTheme.colorScheme.onSurface
    val bodyColor = if (isFromMe) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = senderName?.ifBlank { "Message" } ?: "Message",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = replyText,
                    fontSize = 11.5.sp,
                    color = bodyColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun VoiceNotePlayerView(
    message: MessageEntity,
    isFromMe: Boolean = false,
    formattedTime: String = "",
    isStarred: Boolean = false,
    statusIcon: ImageVector? = null,
    statusDesc: String = "",
    statusTint: Color = Color.Unspecified
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosSec by remember { mutableIntStateOf(0) }
    var progressFraction by remember { mutableFloatStateOf(0f) }
    val durationSec = remember(message.audioDurationSeconds) {
        if (message.audioDurationSeconds > 0) message.audioDurationSeconds else 5
    }

    val audioPlayerHelper = remember { AudioPlayerHelper(context) }

    DisposableEffect(Unit) {
        onDispose {
            audioPlayerHelper.stop()
        }
    }

    // Playback Speed Toggle (1.0x, 1.5x, 2.0x)
    val speeds = listOf(1.0f to "1.0x", 1.5f to "1.5x", 2.0f to "2.0x")
    var speedIndex by remember { mutableIntStateOf(0) }

    // 22 sculpted frequency bars for clean compact waveform
    val waveformHeights = remember {
        listOf(
            6, 11, 16, 12, 8, 15, 18, 12,
            7, 15, 19, 14, 9, 17, 13, 8,
            14, 18, 11, 7, 12, 6
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Compact Play/Pause Circular Button (34dp)
        Surface(
            shape = CircleShape,
            color = if (isFromMe) Color.White else LenoEmeraldSent,
            shadowElevation = 2.dp,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable {
                    if (isPlaying) {
                        audioPlayerHelper.pause()
                        isPlaying = false
                    } else {
                        isPlaying = true
                        audioPlayerHelper.playAudio(
                            filePathOrUri = message.audioUrl,
                            expectedDurationSeconds = durationSec,
                            onProgress = { posMs, totalMs ->
                                currentPosSec = posMs / 1000
                                if (totalMs > 0) {
                                    progressFraction = (posMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                                }
                            },
                            onCompletion = {
                                isPlaying = false
                                currentPosSec = 0
                                progressFraction = 0f
                            },
                            onError = {
                                isPlaying = false
                            }
                        )
                        audioPlayerHelper.setPlaybackSpeed(speeds[speedIndex].first)
                    }
                }
                .testTag("voice_play_pause_btn_${message.messageId}"),
            contentColor = if (isFromMe) LenoEmeraldSent else Color.White
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = if (isFromMe) LenoEmeraldSent else Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Center & Right: Waveform and Metadata
        Column(modifier = Modifier.weight(1f)) {
            // Interactive Waveform
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width).coerceIn(0f, 1f)
                            progressFraction = frac
                            val targetMs = (frac * (durationSec * 1000)).toInt()
                            currentPosSec = targetMs / 1000
                            audioPlayerHelper.seekTo(targetMs)
                        }
                    }
            ) {
                val barWidth = 2.2.dp.toPx()
                val barCount = waveformHeights.size
                val totalWidth = size.width
                val spacing = if (barCount > 1) {
                    ((totalWidth - (barWidth * barCount)) / (barCount - 1)).coerceAtLeast(1f)
                } else 0f
                val cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())

                val playedColor = if (isFromMe) Color.White else LenoPrimary
                // Sharp, clearly visible sage green for received unplayed bars:
                val unplayedColor = if (isFromMe) Color.White.copy(alpha = 0.40f) else Color(0xFF97AEA2)

                waveformHeights.forEachIndexed { index, h ->
                    val hPx = h.dp.toPx().coerceIn(3.dp.toPx(), 15.dp.toPx())
                    val x = index * (barWidth + spacing)
                    val y = (size.height - hPx) / 2f
                    val isPlayed = (index.toFloat() / barCount.toFloat()) <= progressFraction

                    drawRoundRect(
                        color = if (isPlayed) playedColor else unplayedColor,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, hPx),
                        cornerRadius = cornerRadius
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Metadata row: [Duration] [1.0x] -------- [Time] [Checks]
            val isDarkVoice = LocalLenoDarkTheme.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val elapsedMins = currentPosSec / 60
                    val elapsedSecs = currentPosSec % 60
                    val totalMins = durationSec / 60
                    val totalSecs = durationSec % 60
                    val durationText = if (isPlaying || progressFraction > 0f) {
                        String.format(Locale.getDefault(), "%d:%02d / %d:%02d", elapsedMins, elapsedSecs, totalMins, totalSecs)
                    } else {
                        String.format(Locale.getDefault(), "%d:%02d", totalMins, totalSecs)
                    }

                    Text(
                        text = durationText,
                        fontSize = 10.sp,
                        color = when {
                            isFromMe -> Color.White.copy(alpha = 0.88f)
                            isDarkVoice -> Color(0xFFECFDF5)
                            else -> Color(0xFF14241F)
                        },
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    // Compact Speed Toggle Chip
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when {
                            isFromMe -> Color.White.copy(alpha = 0.22f)
                            isDarkVoice -> Color(0xFF263830)
                            else -> Color(0xFFE5EFE9)
                        },
                        border = when {
                            isFromMe -> null
                            isDarkVoice -> BorderStroke(0.5.dp, Color(0xFF3A5247))
                            else -> BorderStroke(0.5.dp, Color(0xFFB5CAC0))
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                speedIndex = (speedIndex + 1) % speeds.size
                                audioPlayerHelper.setPlaybackSpeed(speeds[speedIndex].first)
                            }
                            .testTag("voice_speed_toggle_${message.messageId}")
                    ) {
                        Text(
                            text = speeds[speedIndex].second,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isFromMe) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }

                // Time + Checks
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isStarred) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Starred",
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier
                                .size(9.dp)
                                .padding(end = 2.dp)
                        )
                    }
                    if (message.editedAt != null) {
                        Text(
                            text = "Edited · ",
                            fontSize = 9.5.sp,
                            color = when {
                                isFromMe -> Color.White.copy(alpha = 0.80f)
                                isDarkVoice -> Color(0xFFA2B5AB)
                                else -> Color(0xFF5D7269)
                            },
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = formattedTime,
                        fontSize = 9.5.sp,
                        color = when {
                            isFromMe -> Color.White.copy(alpha = 0.80f)
                            isDarkVoice -> Color(0xFFA2B5AB)
                            else -> Color(0xFF5D7269)
                        },
                        fontWeight = FontWeight.Normal
                    )
                    if (isFromMe && statusIcon != null) {
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = statusDesc,
                            tint = statusTint,
                            modifier = Modifier
                                .size(12.dp)
                                .testTag("voice_message_status_${message.messageId}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecordingWaveformAnimation(
    liveAmplitude: Float = 0f
) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    // Calculate dynamic bar expansion from real hardware PCM amplitude
    val ampBoost = (liveAmplitude * 18f).coerceIn(0f, 18f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Red pulsating recording status dot
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error.copy(alpha = pulseAlpha))
        )

        Spacer(modifier = Modifier.width(2.dp))

        // Dynamic audio equalizer bars reacting directly to user speech
        val barScales = listOf(0.4f, 0.75f, 1.0f, 0.6f, 0.9f, 0.5f, 0.8f, 0.65f)
        barScales.forEach { scale ->
            val dynamicH = (5f + (ampBoost * scale) + (4f * pulseAlpha * scale)).coerceIn(5f, 24f)
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(dynamicH.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.error)
            )
        }
    }
}

@Composable
fun HeaderTypingDots() {
    val transition = rememberInfiniteTransition(label = "header_typing_dots")
    val alpha1 by transition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(500, delayMillis = 0, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "hd1"
    )
    val alpha2 by transition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(500, delayMillis = 180, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "hd2"
    )
    val alpha3 by transition.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(500, delayMillis = 360, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "hd3"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = alpha1)))
        Box(modifier = Modifier.size(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = alpha2)))
        Box(modifier = Modifier.size(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = alpha3)))
    }
}

@Composable
fun AnimatedTypingDots() {
    val transition = rememberInfiniteTransition(label = "bubble_typing_dots")
    val alpha1 by transition.animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, delayMillis = 0, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "td1"
    )
    val alpha2 by transition.animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, delayMillis = 140, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "td2"
    )
    val alpha3 by transition.animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, delayMillis = 280, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "td3"
    )
    val offset1 by transition.animateFloat(
        initialValue = 0f, targetValue = -3.5f,
        animationSpec = infiniteRepeatable(tween(420, delayMillis = 0, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "to1"
    )
    val offset2 by transition.animateFloat(
        initialValue = 0f, targetValue = -3.5f,
        animationSpec = infiniteRepeatable(tween(420, delayMillis = 140, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "to2"
    )
    val offset3 by transition.animateFloat(
        initialValue = 0f, targetValue = -3.5f,
        animationSpec = infiniteRepeatable(tween(420, delayMillis = 280, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "to3"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(0, offset1.dp.roundToPx()) }
                .size(7.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha1))
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(0, offset2.dp.roundToPx()) }
                .size(7.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha2))
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(0, offset3.dp.roundToPx()) }
                .size(7.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha3))
        )
    }
}

@Composable
fun TypingIndicatorBubble(
    partnerName: String,
    partnerAvatarUrl: String?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("typing_indicator_bubble"),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        LenoAvatar(
            avatarUrl = partnerAvatarUrl,
            size = 28.dp,
            isOfficial = false,
            username = partnerName,
            contentDescription = partnerName
        )
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedTypingDots()
                Text(
                    text = "typing...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

internal fun convertFileToBase64DataUrl(file: File): String {
    return try {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
        val maxDimension = 800
        var sampleSize = 1
        while ((boundsOptions.outWidth / (sampleSize * 2)) >= maxDimension ||
            (boundsOptions.outHeight / (sampleSize * 2)) >= maxDimension
        ) {
            sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, decodeOptions) ?: return file.absolutePath
        val width = bitmap.width
        val height = bitmap.height
        val scaledBitmap = if (width > maxDimension || height > maxDimension) {
            val ratio = width.toFloat() / height.toFloat()
            val (newWidth, newHeight) = if (width > height) {
                maxDimension to (maxDimension / ratio).toInt().coerceAtLeast(1)
            } else {
                (maxDimension * ratio).toInt().coerceAtLeast(1) to maxDimension
            }
            val scaled = Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
            if (scaled != bitmap) bitmap.recycle()
            scaled
        } else {
            bitmap
        }
        val baos = ByteArrayOutputStream()
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 75, baos)
        val byteArray = baos.toByteArray()
        scaledBitmap.recycle()
        val base64String = Base64.encodeToString(byteArray, Base64.NO_WRAP)
        "data:image/jpeg;base64,$base64String"
    } catch (e: Exception) {
        Log.e("ChatDetailScreen", "Error encoding photo to base64: ${e.message}")
        file.absolutePath
    }
}
