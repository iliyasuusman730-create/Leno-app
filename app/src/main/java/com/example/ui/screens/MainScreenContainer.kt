package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LenoNotificationBadge
import com.example.ui.theme.LenoNotificationBadgeText
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.ui.components.AdminTeacherApplicationsDialog
import com.example.ui.navigation.Screen
import com.example.viewmodel.LenoViewModel

import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Surface
import com.example.util.MaxContentWidth
import com.example.util.NetworkUtils
import com.example.util.isLargeScreen
import com.example.util.isSmallScreen
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreenContainer(
    viewModel: LenoViewModel,
    onOpenChat: (String) -> Unit,
    onOpenSupportChat: (String) -> Unit = onOpenChat,
    onOpenProfile: (String) -> Unit = {},
    onLogout: () -> Unit,
    onNavigateToProtectAccount: () -> Unit = {}
) {
    var currentTabRoute by remember { mutableStateOf(Screen.ChatsTab.route) }
    var previousTabRoute by remember { mutableStateOf(Screen.ChatsTab.route) }
    var communityRetapTrigger by remember { mutableIntStateOf(0) }
    var showAdminPortal by remember { mutableStateOf(false) }

    val navigateToSecondary: (String) -> Unit = { targetRoute ->
        if (currentTabRoute != targetRoute) {
            if (currentTabRoute != Screen.NotificationsTab.route &&
                currentTabRoute != Screen.SettingsTab.route
            ) {
                previousTabRoute = currentTabRoute
            }
            currentTabRoute = targetRoute
        }
    }

    BackHandler(enabled = currentTabRoute != Screen.ChatsTab.route) {
        if (currentTabRoute == Screen.NotificationsTab.route ||
            currentTabRoute == Screen.SettingsTab.route
        ) {
            currentTabRoute = previousTabRoute
        } else {
            currentTabRoute = Screen.ChatsTab.route
        }
    }

    val currentUser by viewModel.currentUser.collectAsState()
    val userSettings by viewModel.userSettings.collectAsState()
    val notificationMsg by viewModel.notification.collectAsState()
    val unreadNotifCount by viewModel.unreadNotificationCount.collectAsState()
    val totalUnreadChatCount by viewModel.totalUnreadChatCount.collectAsState()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val isFetchingUserData by viewModel.isFetchingUserData.collectAsState()
    val isLarge = isLargeScreen()
    val isSmall = isSmallScreen()
    val isNetworkOnline by remember(context) {
        NetworkUtils.observeNetworkAvailability(context).flowOn(Dispatchers.IO)
    }.collectAsState(initial = true)
    var wasOffline by remember { mutableStateOf(false) }

    LaunchedEffect(isNetworkOnline) {
        if (!isNetworkOnline) {
            wasOffline = true
        } else if (wasOffline) {
            wasOffline = false
            viewModel.refreshUserData()
            viewModel.refreshCommunityFeed()
        }
    }

    LaunchedEffect(currentUser, isFetchingUserData) {
        if (currentUser == null && !isFetchingUserData && !viewModel.repository.isSessionActive()) {
            onLogout()
        }
    }

    LaunchedEffect(notificationMsg) {
        notificationMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearNotification()
        }
    }

    val pendingCommunityPostId by viewModel.pendingCommunityPostId.collectAsState()
    val pendingOpenSchoolsDirectory by viewModel.pendingOpenSchoolsDirectory.collectAsState()
    val selectedCommunityHashtag by viewModel.selectedHashtag.collectAsState()
    LaunchedEffect(pendingCommunityPostId, selectedCommunityHashtag, pendingOpenSchoolsDirectory) {
        if (!pendingCommunityPostId.isNullOrBlank() || !selectedCommunityHashtag.isNullOrBlank() || pendingOpenSchoolsDirectory) {
            currentTabRoute = Screen.CommunityTab.route
        }
    }

    val unreadCommunityAlertCount = viewModel.userNotifications.collectAsState().value.count {
        !it.isRead && com.example.data.model.CommunityNotificationType.isCommunityType(it.type)
    }

    val totalAlertCount = unreadNotifCount

    val contentComposable: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = !isNetworkOnline,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_reconnecting_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = "Offline",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Offline — showing saved data. Reconnecting...",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Crossfade(targetState = currentTabRoute, label = "TabTransition") { route ->
            when (route) {
                Screen.ChatsTab.route -> ChatsListScreen(
                    viewModel = viewModel,
                    onOpenChat = onOpenChat,
                    onOpenProfile = onOpenProfile,
                    onOpenNotifications = { navigateToSecondary(Screen.NotificationsTab.route) },
                    onOpenSettings = { navigateToSecondary(Screen.SettingsTab.route) }
                )
                Screen.CommunityTab.route -> CommunityScreen(
                    viewModel = viewModel,
                    onOpenProfile = onOpenProfile,
                    onOpenNotifications = { navigateToSecondary(Screen.NotificationsTab.route) },
                    onOpenChat = onOpenChat,
                    retapTrigger = communityRetapTrigger
                )
                Screen.ClassTab.route -> ClassScreen(
                    viewModel = viewModel,
                    onOpenChat = onOpenChat,
                    onOpenSupportChat = onOpenSupportChat,
                    onOpenProfile = onOpenProfile
                )
                Screen.ProfileTab.route -> ProfileScreen(
                    viewModel = viewModel,
                    onNavigateToProtectAccount = onNavigateToProtectAccount,
                    onLogout = onLogout,
                    onOpenChat = onOpenChat,
                    onOpenSupportChat = onOpenSupportChat,
                    onOpenProfile = onOpenProfile,
                    onOpenSettings = { navigateToSecondary(Screen.SettingsTab.route) },
                    onOpenNotifications = { navigateToSecondary(Screen.NotificationsTab.route) },
                    onOpenClasses = { currentTabRoute = Screen.ClassTab.route }
                )
                Screen.NotificationsTab.route -> NotificationsScreen(
                    viewModel = viewModel,
                    onOpenChat = onOpenChat,
                    onOpenProfile = onOpenProfile,
                    onOpenClasses = { currentTabRoute = Screen.ClassTab.route },
                    onOpenMyProfile = { currentTabRoute = Screen.ProfileTab.route },
                    onOpenSettings = { navigateToSecondary(Screen.SettingsTab.route) },
                    onOpenCommunityPost = { postId ->
                        if (!postId.isNullOrBlank()) {
                            viewModel.requestOpenCommunityPost(postId)
                        }
                        currentTabRoute = Screen.CommunityTab.route
                    },
                    onOpenSupport = {
                        val user = currentUser
                        if (user != null) {
                            val displayName = user.displayName.ifBlank { user.username }.ifBlank { "Leno User" }
                            viewModel.getOrCreateSupportChat(user.userId, displayName) { chatId ->
                                onOpenSupportChat(chatId)
                            }
                        }
                    },
                    onBack = { currentTabRoute = previousTabRoute }
                )
                Screen.SettingsTab.route -> SettingsScreen(
                    viewModel = viewModel,
                    onLogoutSuccess = onLogout,
                    onNavigateToProtectAccount = onNavigateToProtectAccount,
                    onOpenChat = onOpenChat,
                    onOpenSupportChat = onOpenSupportChat,
                    onBack = { currentTabRoute = previousTabRoute }
                )
            }
        }
            }
        }
    }

    val isDarkTheme = LocalLenoDarkTheme.current
    val navSelectedColor = if (isDarkTheme) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val navIndicatorColor = LenoPrimary.copy(alpha = if (isDarkTheme) 0.24f else 0.13f)
    val navUnselectedColor = MaterialTheme.colorScheme.onSurfaceVariant

    if (isLarge) {
        // LARGE SCREENS (Tablets / Foldables / Landscape): Side NavigationRail + Centered Content
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = navSelectedColor,
                modifier = Modifier
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                header = {
                    androidx.compose.foundation.layout.Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)
                    ) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.ic_official_leno_avatar),
                            contentDescription = "Leno Logo",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Leno",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Screen.bottomNavItems.forEach { item ->
                    val selected = currentTabRoute == item.route
                    NavigationRailItem(
                        selected = selected,
                        onClick = {
                            if (currentTabRoute == Screen.CommunityTab.route && item.route == Screen.CommunityTab.route) {
                                communityRetapTrigger++
                            } else {
                                currentTabRoute = item.route
                            }
                        },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = navSelectedColor,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = navIndicatorColor,
                            unselectedIconColor = navUnselectedColor,
                            unselectedTextColor = navUnselectedColor
                        ),
                        icon = {
                            Box {
                                Icon(
                                    imageVector = (if (selected) item.selectedIcon else item.unselectedIcon)!!,
                                    contentDescription = item.title
                                )
                                if (item.route == Screen.ChatsTab.route && totalUnreadChatCount > 0) {
                                    Badge(
                                        containerColor = LenoPrimary,
                                        contentColor = androidx.compose.ui.graphics.Color.White
                                    ) { Text(if (totalUnreadChatCount > 99) "99+" else totalUnreadChatCount.toString()) }
                                }
                                if (item.route == Screen.CommunityTab.route && unreadCommunityAlertCount > 0) {
                                    Badge(
                                        containerColor = LenoNotificationBadge,
                                        contentColor = LenoNotificationBadgeText
                                    ) {
                                        Text(if (unreadCommunityAlertCount > 99) "99+" else unreadCommunityAlertCount.toString())
                                    }
                                }
                            }
                        },
                        label = {
                            Text(
                                text = item.title,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("nav_item_${item.route}")
                    )
                }

                Spacer(modifier = Modifier.weight(1f))
                val alertsSelected = currentTabRoute == Screen.NotificationsTab.route
                NavigationRailItem(
                    selected = alertsSelected,
                    onClick = { navigateToSecondary(Screen.NotificationsTab.route) },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = navSelectedColor,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        indicatorColor = navIndicatorColor,
                        unselectedIconColor = navUnselectedColor,
                        unselectedTextColor = navUnselectedColor
                    ),
                    icon = {
                        Box {
                            Icon(
                                imageVector = if (alertsSelected) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                                contentDescription = "Alerts"
                            )
                            if (totalAlertCount > 0) {
                                Badge(
                                    containerColor = LenoNotificationBadge,
                                    contentColor = LenoNotificationBadgeText
                                ) { Text(if (totalAlertCount > 99) "99+" else totalAlertCount.toString()) }
                            }
                        }
                    },
                    label = {
                        Text(
                            text = "Alerts",
                            fontWeight = if (alertsSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("rail_notifications_btn")
                )
                val settingsSelected = currentTabRoute == Screen.SettingsTab.route
                NavigationRailItem(
                    selected = settingsSelected,
                    onClick = { navigateToSecondary(Screen.SettingsTab.route) },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = navSelectedColor,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        indicatorColor = navIndicatorColor,
                        unselectedIconColor = navUnselectedColor,
                        unselectedTextColor = navUnselectedColor
                    ),
                    icon = {
                        Icon(
                            imageVector = if (settingsSelected) Icons.Filled.Settings else Icons.Outlined.Settings,
                            contentDescription = "Settings"
                        )
                    },
                    label = {
                        Text(
                            text = "Settings",
                            fontWeight = if (settingsSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("rail_settings_btn")
                )
                IconButton(
                    onClick = { viewModel.toggleLightDarkTheme(isDarkTheme) },
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .size(48.dp)
                        .testTag("rail_theme_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = if (isDarkTheme) "Switch to light mode" else "Switch to dark mode",
                        tint = navSelectedColor
                    )
                }
                if (currentUser?.isAdmin == true) {
                    IconButton(
                        onClick = { showAdminPortal = true },
                        modifier = Modifier
                            .padding(bottom = 16.dp)
                            .testTag("top_bar_admin_portal_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Admin / Owner Portal",
                            tint = navSelectedColor
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = MaxContentWidth)
                ) {
                    contentComposable()
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.inverseSurface,
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface
                    )
                }
            }
        }
    } else {
        // COMPACT / STANDARD SCREENS: TopAppBar + Content + Bottom NavigationBar
        Scaffold(
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                androidx.compose.foundation.layout.Column {
                    androidx.compose.material3.HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = navSelectedColor,
                        tonalElevation = 0.dp
                    ) {
                        Screen.bottomNavItems.forEach { item ->
                            val selected = currentTabRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (currentTabRoute == Screen.CommunityTab.route && item.route == Screen.CommunityTab.route) {
                                        communityRetapTrigger++
                                    } else {
                                        currentTabRoute = item.route
                                    }
                                },
                                alwaysShowLabel = true,
                                colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                    selectedIconColor = navSelectedColor,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = navIndicatorColor,
                                    unselectedIconColor = navUnselectedColor,
                                    unselectedTextColor = navUnselectedColor
                                ),
                                icon = {
                                    Box {
                                        Icon(
                                            imageVector = (if (selected) item.selectedIcon else item.unselectedIcon)!!,
                                            contentDescription = item.title,
                                            modifier = Modifier.size(if (isSmall) 21.dp else 23.dp)
                                        )
                                        // Show badge on Chats tab for total unread messages
                                        if (item.route == Screen.ChatsTab.route && totalUnreadChatCount > 0) {
                                            Badge(
                                                containerColor = LenoPrimary,
                                                contentColor = androidx.compose.ui.graphics.Color.White
                                            ) { Text(if (totalUnreadChatCount > 99) "99+" else totalUnreadChatCount.toString()) }
                                        }
                                        // Show badge on Community tab for unread Community alerts (likes, comments, replies, mentions)
                                        if (item.route == Screen.CommunityTab.route && unreadCommunityAlertCount > 0) {
                                            Badge(
                                                containerColor = LenoNotificationBadge,
                                                contentColor = LenoNotificationBadgeText
                                            ) {
                                                Text(if (unreadCommunityAlertCount > 99) "99+" else unreadCommunityAlertCount.toString())
                                            }
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        text = item.title,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = if (isSmall) 10.sp else 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_item_${item.route}")
                            )
                        }
                    }
                }
            },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.inverseSurface,
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = MaxContentWidth)
                ) {
                    contentComposable()
                }
            }
        }
    }

    if (showAdminPortal) {
        AdminTeacherApplicationsDialog(
            viewModel = viewModel,
            onDismiss = { showAdminPortal = false }
        )
    }
}
