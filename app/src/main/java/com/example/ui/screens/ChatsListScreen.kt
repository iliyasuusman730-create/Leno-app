package com.example.ui.screens

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.LenoRepository
import com.example.data.entity.UserEntity
import com.example.ui.components.LenoAvatar
import com.example.ui.components.LenoChatSkeletonList
import com.example.ui.components.OfficialProfileDialog
import com.example.ui.components.OfficialVerifiedBadge
import com.example.ui.theme.LenoBadgeNotificationBg
import com.example.ui.theme.LenoBadgeNotificationText
import com.example.ui.theme.LenoButtonPrimaryBg
import com.example.ui.theme.LenoButtonPrimaryText
import com.example.ui.theme.LenoMessageStatusSeen
import com.example.ui.theme.LenoMessageStatusSent
import com.example.ui.theme.LenoPrimaryLight
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoActionGreen
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.viewmodel.LenoViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Badge
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton

import com.example.ui.components.LenoEmptyState
import com.example.ui.components.LenoHeaderActionButton
import com.example.ui.components.LenoSearchPill
import com.example.ui.components.LenoTabHeader
import com.example.util.isSmallScreen
import com.example.util.responsiveHorizontalPadding
import com.example.util.responsiveTitleSize
import com.example.util.MaxContentWidth
import com.example.util.TimeUtils
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextAlign

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsListScreen(
    viewModel: LenoViewModel,
    onOpenChat: (String) -> Unit,
    onOpenProfile: (String) -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val chatPartnersList by viewModel.chatPartners.collectAsState()
    val allUsersList by viewModel.allUsers.collectAsState()
    val unreadSenderIds by viewModel.unreadSenderIds.collectAsState()
    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsState()
    val isFetchingUsers by viewModel.isFetchingUserData.collectAsState()
    val isCloudAuthenticated by viewModel.isCloudAuthenticated.collectAsState()
    val isRestoringCloudSession by viewModel.isRestoringCloudSession.collectAsState()
    val pinnedChatIds by viewModel.pinnedChatIds.collectAsState()
    val lastMessageTimestamps by viewModel.lastMessageTimestamps.collectAsState()
    val totalAlertBadgeCount = unreadNotificationCount
    var chatFilterQuery by remember { mutableStateOf("") }
    var isSearchOpen by remember { mutableStateOf(false) }
    var selectedChatFilter by remember { mutableStateOf("All") }
    var dismissCloudSyncBanner by remember { mutableStateOf(false) }
    var isLinkingGoogleFromChats by remember { mutableStateOf(false) }
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val isSmall = isSmallScreen()
    val context = LocalContext.current

    val myId = currentUser?.userId ?: ""
    val chatPartners = remember(
        chatPartnersList,
        chatFilterQuery,
        myId,
        pinnedChatIds,
        selectedChatFilter,
        unreadSenderIds,
        lastMessageTimestamps
    ) {
        val base = chatPartnersList
            .distinctBy { it.userId }
            .filter { it.userId != myId && it.userId.isNotBlank() }

        val byCategory = when (selectedChatFilter) {
            "Unread" -> base.filter { partner ->
                partner.userId in unreadSenderIds ||
                    (partner.username.isNotBlank() && partner.username in unreadSenderIds) ||
                    (partner.linoId.isNotBlank() && partner.linoId in unreadSenderIds) ||
                    viewModel.repository.getCachedUnreadCount(partner.userId) > 0
            }
            "Teachers" -> base.filter { it.isTeacher || it.teacherStatus.equals("APPROVED", ignoreCase = true) || it.role.equals("TEACHER", ignoreCase = true) }
            "Pinned" -> base.filter { pinnedChatIds.contains(it.userId) }
            else -> base
        }

        val matches = if (chatFilterQuery.isBlank()) {
            byCategory
        } else {
            byCategory.filter {
                it.displayName.contains(chatFilterQuery, ignoreCase = true) ||
                it.username.contains(chatFilterQuery, ignoreCase = true) ||
                it.linoId.contains(chatFilterQuery, ignoreCase = true)
            }
        }
        matches.sortedWith(
            compareByDescending<UserEntity> { pinnedChatIds.contains(it.userId) }
                .thenByDescending { partner ->
                    lastMessageTimestamps[partner.userId]
                        ?: (if (partner.username.isNotBlank()) lastMessageTimestamps[partner.username] else null)
                        ?: (if (partner.linoId.isNotBlank()) lastMessageTimestamps[partner.linoId] else null)
                        ?: partner.lastSeen
                }
        )
    }

    androidx.compose.runtime.LaunchedEffect(currentUser?.userId) {
        if (!currentUser?.userId.isNullOrBlank()) {
            viewModel.syncChatsAndMessages()
        }
    }

    var fetchTimeout by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1500)
        fetchTimeout = true
    }

    var showNewChatDialog by remember { mutableStateOf(false) }
    var userSearchInitialQuery by remember { mutableStateOf("") }

    var showChatsMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = MaxContentWidth)
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            val isDark = LocalLenoDarkTheme.current
            LenoTabHeader(
                title = "Chats",
                subtitle = if (chatPartners.isNotEmpty()) "${chatPartners.size} conversation${if (chatPartners.size == 1) "" else "s"}" else null,
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                LenoHeaderActionButton(
                    icon = if (isSearchOpen) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = if (isSearchOpen) "Close search" else "Search chats",
                    isActive = isSearchOpen,
                    onClick = {
                        isSearchOpen = !isSearchOpen
                        if (!isSearchOpen) chatFilterQuery = ""
                    },
                    modifier = Modifier.testTag("chats_search_toggle_btn")
                )

                Box(contentAlignment = Alignment.Center) {
                    LenoHeaderActionButton(
                        icon = if (totalAlertBadgeCount > 0) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                        contentDescription = "Notifications & Alerts",
                        isActive = totalAlertBadgeCount > 0,
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("chats_notifications_btn")
                    )
                    if (totalAlertBadgeCount > 0) {
                        Badge(
                            containerColor = LenoBadgeNotificationBg,
                            contentColor = LenoBadgeNotificationText,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 4.dp, end = 4.dp)
                        ) {
                            Text(
                                text = if (totalAlertBadgeCount > 99) "99+" else totalAlertBadgeCount.toString(),
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Box {
                    LenoHeaderActionButton(
                        icon = Icons.Default.MoreVert,
                        contentDescription = "More Options",
                        onClick = { showChatsMenu = true },
                        modifier = Modifier.testTag("chats_more_menu_btn")
                    )

                    DropdownMenu(
                        expanded = showChatsMenu,
                        onDismissRequest = { showChatsMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Search people & chat") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            onClick = {
                                showChatsMenu = false
                                userSearchInitialQuery = ""
                                showNewChatDialog = true
                            },
                            modifier = Modifier.testTag("chats_menu_search_people_item")
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (totalAlertBadgeCount > 0) "Notifications & Alerts ($totalAlertBadgeCount)"
                                    else "Notifications & Alerts"
                                )
                            },
                            leadingIcon = { Icon(Icons.Outlined.Notifications, contentDescription = null) },
                            onClick = {
                                showChatsMenu = false
                                onOpenNotifications()
                            },
                            modifier = Modifier.testTag("chats_menu_notifications_item")
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                            onClick = {
                                showChatsMenu = false
                                onOpenSettings()
                            },
                            modifier = Modifier.testTag("chats_menu_settings_item")
                        )
                        DropdownMenuItem(
                            text = { Text(if (isDark) "Switch to Light Mode" else "Switch to Dark Mode") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                showChatsMenu = false
                                viewModel.toggleLightDarkTheme(isDark)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Refresh") },
                            leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                            onClick = {
                                showChatsMenu = false
                                viewModel.refreshUserData()
                            }
                        )
                    }
                }
            }

            LenoSearchPill(
                visible = isSearchOpen || chatFilterQuery.isNotEmpty(),
                query = chatFilterQuery,
                onQueryChange = { chatFilterQuery = it },
                placeholder = "Search conversations...",
                onCloseOrClear = {
                    if (chatFilterQuery.isNotEmpty()) chatFilterQuery = "" else isSearchOpen = false
                },
                inputTestTag = "chats_search_input"
            )

            if (isFetchingUsers && chatPartners.isEmpty() && !fetchTimeout && selectedChatFilter == "All") {
                LenoChatSkeletonList(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 88.dp)
                ) {
                    // Scrolling Telegram/WhatsApp-style quick filter strip
                    item(key = "chats_filter_strip") {
                        val filters = listOf("All", "Unread", "Teachers", "Pinned")
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            items(filters) { f ->
                                val selected = selectedChatFilter == f
                                val chipLabel = if (f == "Unread") {
                                    val unreadChatsCount = chatPartnersList.count { p ->
                                        p.userId != myId && (
                                            p.userId in unreadSenderIds ||
                                            (p.username.isNotBlank() && p.username in unreadSenderIds) ||
                                            (p.linoId.isNotBlank() && p.linoId in unreadSenderIds) ||
                                            viewModel.repository.getCachedUnreadCount(p.userId) > 0
                                        )
                                    }
                                    if (unreadChatsCount > 0) "Unread ($unreadChatsCount)" else "Unread"
                                } else f
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedChatFilter = f },
                                    label = {
                                        Text(
                                            text = chipLabel,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                        selectedBorderColor = LenoPrimary
                                    ),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LenoPrimary,
                                        selectedLabelColor = Color.White,
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }

                    if (currentUser != null && !isCloudAuthenticated && !isRestoringCloudSession && !dismissCloudSyncBanner) {
                        item(key = "chats_cloud_sync_banner") {
                            val hasLinkedEmail = !currentUser?.googleEmail.isNullOrBlank()
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .testTag("chats_cloud_sync_banner"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(LenoPrimaryLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (hasLinkedEmail) Icons.Default.CloudSync else Icons.Default.CloudOff,
                                            contentDescription = null,
                                            tint = LenoPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (hasLinkedEmail) "Google Connected • Sync Paused" else "Enable Cloud Messaging",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (hasLinkedEmail) {
                                                "Google (${currentUser?.googleEmail}) is still connected. Verify your session to sync live messages."
                                            } else {
                                                "Your account is saved on this device. Connect Google anytime to chat across devices."
                                            },
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 15.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Button(
                                            onClick = {
                                                if (isLinkingGoogleFromChats) return@Button
                                                if (!com.example.util.NetworkUtils.isNetworkAvailable(context)) {
                                                    Toast.makeText(context, "Connect to the internet first.", Toast.LENGTH_SHORT).show()
                                                    return@Button
                                                }
                                                isLinkingGoogleFromChats = true
                                                viewModel.setInteractiveGoogleAuthActive(active = true, inAuthTransition = false)
                                                com.example.util.GoogleAuthHelper.launchGoogleSignIn(
                                                    context = context,
                                                    scope = coroutineScope,
                                                    onBeforeFirebaseSignIn = {
                                                        viewModel.setInteractiveGoogleAuthActive(active = true, inAuthTransition = true)
                                                    },
                                                    onSignInAborted = {
                                                        viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
                                                    },
                                                    onAuthSuccess = { firebaseUser ->
                                                        if (hasLinkedEmail) {
                                                            viewModel.resumeGoogleSessionForCurrentUser(firebaseUser) { res ->
                                                                viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
                                                                isLinkingGoogleFromChats = false
                                                                if (res.isFailure) {
                                                                    Toast.makeText(
                                                                        context,
                                                                        res.exceptionOrNull()?.message ?: "Could not sync Google account.",
                                                                        Toast.LENGTH_LONG
                                                                    ).show()
                                                                }
                                                            }
                                                        } else {
                                                            viewModel.linkVerifiedGoogleAccount(firebaseUser) { res ->
                                                                viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
                                                                isLinkingGoogleFromChats = false
                                                                if (res.isFailure) {
                                                                    Toast.makeText(
                                                                        context,
                                                                        res.exceptionOrNull()?.message ?: "Could not connect Google account.",
                                                                        Toast.LENGTH_LONG
                                                                    ).show()
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onAuthError = { err ->
                                                        viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
                                                        isLinkingGoogleFromChats = false
                                                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                                    },
                                                    onAuthCancelled = {
                                                        viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
                                                        isLinkingGoogleFromChats = false
                                                    },
                                                    onAuthCancelledWithReason = { reason ->
                                                        val msg = if (reason.isBlank()) {
                                                            "Google Sign-In was cancelled before completion. Please try again."
                                                        } else {
                                                            "Google Sign-In cancelled: $reason"
                                                        }
                                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                                    }
                                                )
                                            },
                                            enabled = !isLinkingGoogleFromChats,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = LenoPrimary,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("chats_cloud_sync_btn")
                                        ) {
                                            Text(
                                                text = if (isLinkingGoogleFromChats) "Verifying..." else if (hasLinkedEmail) "Resume Sync" else "Connect Google",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { dismissCloudSyncBanner = true },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Dismiss cloud sync reminder",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (chatPartners.isEmpty()) {
                        item(key = "chats_empty_state") {
                            LenoEmptyState(
                                icon = if (chatFilterQuery.isNotBlank()) Icons.Default.Search else Icons.AutoMirrored.Filled.Chat,
                                title = when {
                                    chatFilterQuery.isNotBlank() -> "No conversation matching \"$chatFilterQuery\""
                                    selectedChatFilter != "All" -> "No $selectedChatFilter conversations"
                                    else -> "No chats yet"
                                },
                                subtitle = when {
                                    chatFilterQuery.isNotBlank() -> "Search registered Leno members directly by Leno ID, @username, or name."
                                    selectedChatFilter != "All" -> "Switch back to All above to view every conversation."
                                    else -> "Tap the button below to search any Leno member by Leno ID, @username, or name."
                                },
                                actionLabel = when {
                                    chatFilterQuery.isNotBlank() -> "Search People on Leno"
                                    selectedChatFilter != "All" -> "Show All"
                                    else -> "Search People"
                                },
                                onAction = {
                                    if (chatFilterQuery.isNotBlank()) {
                                        userSearchInitialQuery = chatFilterQuery
                                        showNewChatDialog = true
                                    } else if (selectedChatFilter != "All") {
                                        selectedChatFilter = "All"
                                    } else {
                                        userSearchInitialQuery = ""
                                        showNewChatDialog = true
                                    }
                                }
                            )
                        }
                    } else {
                        items(chatPartners, key = { it.userId }) { partner ->
                            SwipeableChatRow(
                                viewModel = viewModel,
                                partner = partner,
                                onTogglePin = {
                                    val msg = when (viewModel.togglePinChatOutcome(partner.userId)) {
                                        com.example.data.PinChatOutcome.PINNED -> "Chat pinned"
                                        com.example.data.PinChatOutcome.UNPINNED -> "Chat unpinned"
                                        com.example.data.PinChatOutcome.LIMIT_REACHED -> "Pin limit reached (max 3). Unpin a chat first."
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                },
                                onMarkRead = {
                                    viewModel.markChatRead(partner.userId)
                                    Toast.makeText(context, "Marked as read", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                ChatItemRow(
                                    viewModel = viewModel,
                                    myId = myId,
                                    partner = partner,
                                    onOpenChat = onOpenChat,
                                    onOpenProfile = onOpenProfile
                                )
                            }
                            androidx.compose.material3.HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(start = 74.dp)
                            )
                        }
                    }
                }
            }
        }

        // Clean Floating Action Button -> Opens Direct User Search Sheet
        FloatingActionButton(
            onClick = {
                userSearchInitialQuery = ""
                showNewChatDialog = true
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = LenoPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 16.dp, end = 16.dp)
                .size(56.dp)
                .testTag("new_chat_fab")
        ) {
            Icon(Icons.Default.Search, contentDescription = "Search users to chat", tint = Color.White)
        }
    }

    if (showNewChatDialog) {
        var pickerQuery by remember(userSearchInitialQuery) { mutableStateOf(userSearchInitialQuery) }
        var isSearchingRemote by remember { mutableStateOf(false) }
        val searchResults by viewModel.repository.searchUsers(pickerQuery, myId).collectAsState(initial = emptyList())
        val currentUsernameLower = currentUser?.username?.trim()?.lowercase().orEmpty()
        val currentLenoUpper = currentUser?.linoId?.trim()?.uppercase().orEmpty()
        val allKnownUsers = remember(chatPartnersList, allUsersList, myId, currentUsernameLower, currentLenoUpper) {
            viewModel.repository.deduplicateCanonicalUsersList(allUsersList + chatPartnersList)
                .filter { u ->
                    u.userId.isNotBlank() &&
                        u.userId != myId &&
                        (currentUsernameLower.isBlank() || u.username.trim().lowercase() != currentUsernameLower) &&
                        (currentLenoUpper.isBlank() || u.linoId.trim().uppercase() != currentLenoUpper)
                }
        }
        val displayUsers = remember(pickerQuery, allKnownUsers, searchResults, myId, currentUsernameLower, currentLenoUpper) {
            val base = if (pickerQuery.isBlank()) allKnownUsers else searchResults
            viewModel.repository.deduplicateCanonicalUsersList(base)
                .filter { u ->
                    u.userId.isNotBlank() &&
                        u.userId != myId &&
                        (currentUsernameLower.isBlank() || u.username.trim().lowercase() != currentUsernameLower) &&
                        (currentLenoUpper.isBlank() || u.linoId.trim().uppercase() != currentLenoUpper)
                }
        }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        androidx.compose.runtime.LaunchedEffect(showNewChatDialog) {
            if (showNewChatDialog && viewModel.repository.isCloudAuthenticated()) {
                isSearchingRemote = true
                try {
                    viewModel.repository.syncAllRemoteUsersIntoRoom()
                } catch (_: Exception) {
                } finally {
                    isSearchingRemote = false
                }
            }
        }

        androidx.compose.runtime.LaunchedEffect(pickerQuery) {
            val q = pickerQuery.trim()
            if (q.length >= 2) {
                isSearchingRemote = true
                kotlinx.coroutines.delay(250)
                try {
                    viewModel.repository.searchUserByLinoOrUsername(q)
                } catch (_: Exception) {
                } finally {
                    isSearchingRemote = false
                }
            } else {
                isSearchingRemote = false
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showNewChatDialog = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Search People on Leno",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Find anyone by Leno ID, @username, or name",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showNewChatDialog = false },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                OutlinedTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    placeholder = { Text("Enter Leno ID (e.g. LEN-...), @username, or name...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = LenoPrimary) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSearchingRemote) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .padding(end = 4.dp),
                                    strokeWidth = 2.dp,
                                    color = LenoPrimary
                                )
                            }
                            if (pickerQuery.isNotEmpty()) {
                                IconButton(onClick = { pickerQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        focusedBorderColor = LenoPrimary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chats_user_search_input")
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                ) {
                    if (displayUsers.isEmpty()) {
                        LenoEmptyState(
                            icon = Icons.Default.Search,
                            title = if (pickerQuery.isBlank()) "Search by Leno ID or name" else if (isSearchingRemote) "Searching Leno..." else "No matching user found",
                            subtitle = if (pickerQuery.isBlank()) {
                                "Type someone's Leno ID (e.g. LEN-50638964), @username, or name above to message them or view their profile."
                            } else {
                                "Check the exact Leno ID, @username, or name for \"$pickerQuery\"."
                            }
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(displayUsers, key = { it.userId }) { u ->
                                val isOfficial = u.isOfficial || u.userId == LenoRepository.OFFICIAL_LENO_ID
                                Surface(
                                    onClick = {
                                        showNewChatDialog = false
                                        onOpenProfile(u.userId)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("user_search_result_${u.username}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        LenoAvatar(
                                            avatarUrl = u.avatarUrl,
                                            isOfficial = isOfficial,
                                            size = 44.dp,
                                            contentDescription = u.displayName,
                                            userId = u.userId,
                                            username = u.username
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = u.displayName.ifBlank { u.username },
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (u.hasVerifiedBadge || isOfficial) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    OfficialVerifiedBadge(
                                                        size = 14.dp,
                                                        isGold = isOfficial || u.hasGoldBadge
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (u.linoId.isNotBlank()) "@${u.username} • ${u.linoId}" else "@${u.username}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                showNewChatDialog = false
                                                viewModel.markChatRead(u.userId)
                                                onOpenChat(u.userId)
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("user_search_chat_${u.username}")
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = LenoPrimary.copy(alpha = 0.14f),
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.AutoMirrored.Filled.Chat,
                                                        contentDescription = "Message ${u.displayName}",
                                                        tint = LenoPrimary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ChatItemRow(
    viewModel: LenoViewModel,
    myId: String,
    partner: UserEntity,
    onOpenChat: (String) -> Unit,
    onOpenProfile: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val lastMsgFlow = remember(myId, partner.userId) {
        viewModel.repository.getLastMessageBetween(myId, partner.userId)
    }
    val lastMessage by lastMsgFlow.collectAsState(initial = null)

    val unreadFlow = remember(myId, partner.userId) {
        viewModel.repository.getUnreadCount(myId, partner.userId)
    }
    val unreadCount by unreadFlow.collectAsState(initial = 0)

    val pinnedChatIds by viewModel.pinnedChatIds.collectAsState()
    val isPinned = remember(pinnedChatIds, partner.userId) {
        pinnedChatIds.contains(partner.userId)
    }
    val mutedChatIds by viewModel.mutedChatIds.collectAsState()
    val isMuted = remember(mutedChatIds, partner.userId) {
        mutedChatIds.contains(partner.userId)
    }

    var showContextMenu by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val timeFormatted = remember(lastMessage?.timestamp) {
        if (lastMessage == null) ""
        else TimeUtils.formatConversationTime(lastMessage!!.timestamp)
    }

    val isDarkRow = LocalLenoDarkTheme.current
    val isOfficialChannel = partner.userId == LenoRepository.OFFICIAL_LENO_ID
    val isVerifiedPartner = isOfficialChannel || partner.hasVerifiedBadge
    val isGoldPartner = isOfficialChannel || partner.hasGoldBadge
    val isVoiceMessage = !lastMessage?.audioUrl.isNullOrBlank() ||
        lastMessage?.text?.contains("Voice Note", ignoreCase = true) == true

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isPinned) LenoPrimary.copy(alpha = if (isDarkRow) 0.11f else 0.055f)
                else Color.Transparent
            )
            .combinedClickable(
                onClick = {
                    viewModel.markChatRead(partner.userId)
                    onOpenChat(partner.userId)
                },
                onLongClick = {
                    showContextMenu = true
                }
            )
            .padding(horizontal = 6.dp, vertical = 10.dp)
            .testTag("chat_row_${partner.username}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar - clicking opens profile
            Box(
                modifier = Modifier.clickable { onOpenProfile(partner.userId) }
            ) {
                LenoAvatar(
                    avatarUrl = partner.avatarUrl,
                    isOfficial = isOfficialChannel,
                    size = 52.dp,
                    contentDescription = partner.displayName,
                    userId = partner.userId,
                    username = partner.username
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = partner.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isVerifiedPartner) {
                            Spacer(modifier = Modifier.width(4.dp))
                            OfficialVerifiedBadge(size = 16.dp, isGold = isGoldPartner)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isMuted) {
                            Icon(
                                imageVector = Icons.Default.NotificationsOff,
                                contentDescription = "Muted chat",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(14.dp)
                                    .padding(end = 3.dp)
                            )
                        }
                        if (isPinned) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = "Pinned",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier
                                    .size(14.dp)
                                    .padding(end = 3.dp)
                            )
                        }
                        if (timeFormatted.isNotBlank()) {
                            Text(
                                text = timeFormatted,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (unreadCount > 0) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (unreadCount > 0) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val msg = lastMessage
                    if (msg != null && msg.senderId == myId) {
                        val isLastMsgRead = msg.isRead || msg.read || msg.status.equals("READ", ignoreCase = true)
                        val statusUpper = msg.status.uppercase()
                        val isLastMsgDelivered = statusUpper == "DELIVERED"
                        val icon = when {
                            isLastMsgRead || isLastMsgDelivered -> Icons.Default.DoneAll
                            else -> Icons.Default.Done
                        }
                        val tint = when {
                            isLastMsgRead -> Color(0xFF34B7F1)
                            else -> Color(0xFF8696A0)
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = if (isLastMsgRead) "Read" else statusUpper,
                            tint = tint,
                            modifier = Modifier
                                .size(16.dp)
                                .padding(end = 4.dp)
                        )
                    }

                    if (isVoiceMessage) {
                        val durSec = msg?.audioDurationSeconds ?: 0
                        val voiceLabel = if (durSec > 0) {
                            String.format(Locale.getDefault(), "Voice Note (%d:%02d)", durSec / 60, durSec % 60)
                        } else {
                            "Voice Note"
                        }
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice Note",
                            tint = LenoPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = voiceLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        val messageSnippet = when {
                            msg == null -> partner.statusMessage.ifBlank {
                                if (isOfficialChannel) "Official Leno Announcements" else "Tap to start chatting"
                            }
                            !msg.imageUrl.isNullOrBlank() -> "📷 Photo message"
                            else -> msg.text.replace("\n", " ")
                        }

                        Text(
                            text = messageSnippet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (unreadCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (unreadCount > 0) FontWeight.Medium else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Capsule unread badge & official channel read-only lock indicator
                    if (unreadCount > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                                .clip(RoundedCornerShape(50))
                                .background(LenoActionGreen)
                                .padding(horizontal = 6.dp)
                                .testTag("unread_badge_${partner.userId}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    } else if (isOfficialChannel) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(50))
                                .background(LenoActionGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Protected Official Channel",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showContextMenu) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showContextMenu = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LenoAvatar(
                        avatarUrl = partner.avatarUrl,
                        isOfficial = partner.isOfficial || partner.userId == LenoRepository.OFFICIAL_LENO_ID,
                        size = 40.dp,
                        contentDescription = partner.displayName,
                        userId = partner.userId,
                        username = partner.username
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = partner.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "@${partner.username}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                ListItem(
                    headlineContent = {
                        Text(
                            text = if (isPinned) "Unpin Chat" else "Pin Chat to Top (Max 3)",
                            fontWeight = FontWeight.Medium
                        )
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B)
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable {
                            showContextMenu = false
                            val msg = when (viewModel.togglePinChatOutcome(partner.userId)) {
                                com.example.data.PinChatOutcome.PINNED -> "Chat pinned to top"
                                com.example.data.PinChatOutcome.UNPINNED -> "Chat unpinned"
                                com.example.data.PinChatOutcome.LIMIT_REACHED -> "Pin limit reached (max 3). Unpin a chat first."
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                        .testTag("ctx_pin_${partner.userId}")
                )

                ListItem(
                    headlineContent = {
                        Text(
                            text = if (isMuted) "Unmute Notifications" else "Mute Notifications",
                            fontWeight = FontWeight.Medium
                        )
                    },
                    leadingContent = {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.Notifications else Icons.Default.NotificationsOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable {
                            showContextMenu = false
                            val mutedNow = viewModel.toggleMuteChat(partner.userId)
                            Toast.makeText(
                                context,
                                if (mutedNow) "Chat notifications muted" else "Chat notifications unmuted",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        .testTag("ctx_mute_${partner.userId}")
                )

                ListItem(
                    headlineContent = {
                        Text(
                            text = "Mark as Read",
                            fontWeight = FontWeight.Medium
                        )
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = null,
                            tint = Color(0xFF34B7F1)
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable {
                            showContextMenu = false
                            viewModel.markChatRead(partner.userId)
                            Toast.makeText(context, "Marked as read", Toast.LENGTH_SHORT).show()
                        }
                        .testTag("ctx_read_${partner.userId}")
                )

                ListItem(
                    headlineContent = {
                        Text(
                            text = "View Profile",
                            fontWeight = FontWeight.Medium
                        )
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable {
                            showContextMenu = false
                            onOpenProfile(partner.userId)
                        }
                        .testTag("ctx_profile_${partner.userId}")
                )

                if (!isOfficialChannel) {
                    ListItem(
                        headlineContent = {
                            Text(
                                text = "Clear Chat History",
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable {
                                showContextMenu = false
                                showClearConfirm = true
                            }
                            .testTag("ctx_clear_${partner.userId}")
                    )

                    ListItem(
                        headlineContent = {
                            Text(
                                text = "Delete Conversation",
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable {
                                showContextMenu = false
                                showDeleteConfirm = true
                            }
                            .testTag("ctx_delete_${partner.userId}")
                    )
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Chat History?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This clears all messages with ${partner.displayName} from your view.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        viewModel.clearChatHistory(partner.userId) { _, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Conversation?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This clears your history and removes ${partner.displayName} from your Chats list. You can message them again via Search.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteConversation(partner.userId) { _, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableChatRow(
    viewModel: LenoViewModel,
    partner: UserEntity,
    onTogglePin: () -> Unit,
    onMarkRead: () -> Unit,
    content: @Composable () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onTogglePin()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onMarkRead()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val bgColor = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> Color(0xFFF59E0B)
                SwipeToDismissBoxValue.EndToStart -> LenoPrimary
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val alignment = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                SwipeToDismissBoxValue.Settled -> Alignment.CenterStart
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = alignment
            ) {
                if (dir == SwipeToDismissBoxValue.StartToEnd) {
                    Icon(Icons.Default.PushPin, contentDescription = "Pin Chat", tint = Color.White)
                } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                    Icon(Icons.Default.DoneAll, contentDescription = "Mark Read", tint = Color.White)
                }
            }
        },
        content = {
            Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
                content()
            }
        }
    )
}
