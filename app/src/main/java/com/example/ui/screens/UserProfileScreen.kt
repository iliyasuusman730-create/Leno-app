package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LenoRepository
import com.example.data.entity.LenoBadgeTier
import com.example.data.model.CommunityPost
import com.example.ui.components.CommunityCommentsSheet
import com.example.ui.components.CommunityComposerDialog
import com.example.ui.components.CommunityPostCard
import com.example.ui.components.CommunityReportDialog
import com.example.ui.components.FollowersFollowingBar
import com.example.ui.components.FollowersFollowingBottomSheet
import com.example.ui.components.FullScreenImageViewerDialog
import com.example.ui.components.LenoAvatar
import com.example.ui.components.ProfileLocationAndTrackChips
import com.example.ui.components.SchoolAvatarBadge
import com.example.ui.components.SchoolDetailDialog
import com.example.ui.components.shareCommunityPost
import com.example.ui.components.OfficialVerifiedBadge
import com.example.ui.theme.LenoActionGreen
import com.example.ui.theme.LenoMonoFont
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryVeryLight
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.ui.theme.OnlineGreen
import com.example.util.MaxContentWidth
import com.example.util.TimeUtils
import com.example.viewmodel.LenoViewModel
import androidx.compose.material.icons.filled.Forum

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    viewModel: LenoViewModel,
    userId: String,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenProfile: (String) -> Unit = {},
    onOpenHashtag: (String) -> Unit = {}
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val myId = currentUser?.userId ?: ""
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val targetUser by viewModel.repository.getUserById(userId).collectAsState(initial = null)
    val allUsers by viewModel.allUsers.collectAsState()
    val chatPartners by viewModel.chatPartners.collectAsState()
    val isCloudAuthenticated by viewModel.isCloudAuthenticated.collectAsState()
    val blockedUsers by viewModel.blockedUsers.collectAsState()
    val targetFollowers by viewModel.viewedUserFollowers.collectAsState()
    val targetFollowing by viewModel.viewedUserFollowing.collectAsState()
    val myFollowers by viewModel.myFollowers.collectAsState()
    val myFollowing by viewModel.myFollowing.collectAsState()
    val userProfilePosts by viewModel.userProfilePosts.collectAsState()
    val userProfileRepostedPosts by viewModel.userProfileRepostedPosts.collectAsState()
    val likedPostIds by viewModel.likedPostIds.collectAsState()
    val repostedPostIds by viewModel.repostedPostIds.collectAsState()
    val helpfulSolutionsCounts by viewModel.helpfulSolutionsCounts.collectAsState()
    val activeCommentsPostId by viewModel.activeCommentsPostId.collectAsState()
    val activePostComments by viewModel.activePostComments.collectAsState()
    val allSchools by viewModel.schools.collectAsState()
    val activeSchoolId by viewModel.activeSchoolId.collectAsState()

    val registeredUsers = remember(allUsers, chatPartners, currentUser, targetUser) {
        (allUsers + chatPartners + listOfNotNull(currentUser, targetUser))
            .distinctBy { it.userId }
            .filter { it.userId.isNotBlank() && it.username.isNotBlank() }
    }
    val usersMap = remember(allUsers, chatPartners, currentUser, targetUser) {
        (allUsers + chatPartners + listOfNotNull(currentUser, targetUser))
            .distinctBy { it.userId }
            .associateBy { it.userId }
    }
    val knownUsernames = remember(registeredUsers) {
        registeredUsers.map { it.username.trim().lowercase() }.toSet()
    }

    val myFollowerIds = remember(myFollowers) { myFollowers.map { it.followerId }.toSet() }
    val myFollowingIds = remember(myFollowing) { myFollowing.map { it.followedId }.toSet() }
    val isFollowingTarget = remember(myFollowingIds, userId) { myFollowingIds.contains(userId) }
    val followsMe = remember(myFollowerIds, userId, myId) { myId.isNotBlank() && myId != userId && myFollowerIds.contains(userId) }

    val isBlocked = remember(blockedUsers, userId) {
        blockedUsers.any { it.targetId == userId && it.isBlocked }
    }

    var hasLoaded by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showRestrictDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showFullAvatarViewer by remember { mutableStateOf(false) }
    var followSheetInitialTab by remember { mutableStateOf<Int?>(null) }
    var reportReason by remember { mutableStateOf("") }
    var postToEdit by remember { mutableStateOf<CommunityPost?>(null) }
    var postToDelete by remember { mutableStateOf<CommunityPost?>(null) }
    var postToReport by remember { mutableStateOf<CommunityPost?>(null) }
    var postImageToPreview by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(userId, isCloudAuthenticated) {
        viewModel.fetchAndSyncUserProfile(userId)
        viewModel.loadCommunityPostsForUser(userId)
        kotlinx.coroutines.delay(300)
        hasLoaded = true
    }

    DisposableEffect(userId) {
        viewModel.startObservingUserProfile(userId)
        onDispose {
            viewModel.stopObservingUserProfile()
        }
    }

    val isOfficialChannel = userId == LenoRepository.OFFICIAL_LENO_ID
    val profileBadgeTier = targetUser?.badgeTier ?: if (isOfficialChannel) LenoBadgeTier.GOLD_OFFICIAL else LenoBadgeTier.NONE
    val isVerifiedUser = profileBadgeTier != LenoBadgeTier.NONE
    val isOfficial = isOfficialChannel
    val isSelf = myId.isNotBlank() && myId == userId

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (targetUser != null) targetUser!!.displayName else "User Profile",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("user_profile_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (targetUser != null && !isSelf && !isOfficial) {

                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("user_profile_menu_btn")
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Options")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (isBlocked) "Unblock User" else "Block User") },
                                leadingIcon = { Icon(Icons.Default.Block, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    if (isBlocked) {
                                        viewModel.unblockUser(userId)
                                    } else {
                                        showBlockDialog = true
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Report User") },
                                leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    showReportDialog = true
                                }
                            )
                            if (currentUser?.isAdmin == true && targetUser != null && !targetUser!!.isOfficial && targetUser!!.userId != "usr_officialjaiby_2026") {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(if (targetUser!!.isRestricted) "Lift Restriction" else "Restrict User") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (targetUser!!.isRestricted) Icons.Default.LockOpen else Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = androidx.compose.ui.graphics.Color(0xFFD97706)
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        showRestrictDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete User Account", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        showDeleteDialog = true
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            if (targetUser == null) {
                if (!hasLoaded) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.testTag("user_profile_loading_indicator")
                        )
                    }
                } else {
                    // Profile Not Found Error State (Not a dummy profile)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = "Error",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Profile Not Found",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "The requested Leno user profile (ID: $userId) could not be loaded from the database.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = onBack,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.testTag("user_profile_error_back_btn")
                                ) {
                                    Text("Go Back")
                                }
                            }
                        }
                    }
                }
            } else {
                val user = targetUser!!
                val scrollState = rememberScrollState()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = MaxContentWidth)
                        .verticalScroll(scrollState)
                        .padding(bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Emerald Gradient Cover Banner + Overlapping Avatar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(LenoPrimaryDark, LenoPrimary, LenoActionGreen)
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(106.dp)
                                .clip(CircleShape)
                                .clickable { showFullAvatarViewer = true }
                                .testTag("user_profile_avatar_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(104.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.background)
                                    .border(3.dp, MaterialTheme.colorScheme.background, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                LenoAvatar(
                                    avatarUrl = user.avatarUrl,
                                    isOfficial = isOfficialChannel,
                                    size = 98.dp,
                                    contentDescription = user.displayName,
                                    username = user.username,
                                    userId = userId
                                )
                            }
                            if (user.isOnline && !isOfficialChannel) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(OnlineGreen)
                                        .border(3.dp, MaterialTheme.colorScheme.background, CircleShape)
                                        .align(Alignment.BottomEnd)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                    if (user.isRestricted) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Account Restricted",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = "This account has been restricted by platform administration.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }

                    // Display Name & Verified Badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = user.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (isVerifiedUser) {
                            Spacer(modifier = Modifier.width(6.dp))
                            OfficialVerifiedBadge(
                                size = 22.dp,
                                isGold = profileBadgeTier == LenoBadgeTier.GOLD_OFFICIAL
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Username & Follows You pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "@${user.username}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (followsMe) {
                            val isDarkUserHeader = LocalLenoDarkTheme.current
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isDarkUserHeader) LenoPrimary.copy(alpha = 0.22f) else LenoPrimaryVeryLight
                            ) {
                                Text(
                                    text = "Follows you",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDarkUserHeader) Color(0xFF8CE9C6) else LenoPrimaryDark,
                                    modifier = Modifier
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                        .testTag("user_profile_follows_you_badge")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Followers & Following directly below username
                    FollowersFollowingBar(
                        followersCount = targetFollowers.size,
                        followingCount = targetFollowing.size,
                        onFollowersClick = { followSheetInitialTab = 0 },
                        onFollowingClick = { followSheetInitialTab = 1 },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Online / Last Seen status or Verified Badge Title
                    if (userId == LenoRepository.OFFICIAL_LENO_ID) {
                        Text(
                            text = "Official Platform Channel • Verified",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (user.isOnline) OnlineGreen else MaterialTheme.colorScheme.outline)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (user.isOnline) "Online Now" else TimeUtils.formatLastSeen(false, user.lastSeen),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (user.isOnline) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (user.stateLocation.isNotBlank() || user.studyTrack.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        ProfileLocationAndTrackChips(
                            stateLocation = user.stateLocation,
                            studyTrack = user.studyTrack
                        )
                    }

                    val targetSolvedCount = helpfulSolutionsCounts[userId] ?: 0
                    if (targetSolvedCount > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        com.example.ui.components.ProfileHelperBadgeChip(
                            solvedCount = targetSolvedCount
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Permanent Leno ID Member Pass Card (with Copy & Share)
                    val isDarkUser = LocalLenoDarkTheme.current
                    val linoIdText = user.linoId.ifBlank { "LEN-${user.userId.replace("usr_", "").padEnd(8, '0').take(8).uppercase()}" }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                clipboardManager.setText(AnnotatedString(linoIdText))
                                Toast.makeText(context, "Leno ID ($linoIdText) copied to clipboard", Toast.LENGTH_SHORT).show()
                            }
                            .testTag("user_profile_lino_id_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDarkUser) Color(0xFF11261D) else LenoPrimaryVeryLight
                        ),
                        border = BorderStroke(1.dp, LenoPrimary.copy(alpha = if (isDarkUser) 0.4f else 0.25f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Badge,
                                contentDescription = null,
                                tint = LenoPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Leno ID",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = linoIdText,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = LenoMonoFont,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(linoIdText))
                                    Toast.makeText(context, "Leno ID copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("user_profile_copy_lino_id_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy Leno ID",
                                    tint = LenoPrimary
                                )
                            }
                            IconButton(
                                onClick = {
                                    val shareText = "Connect with ${user.displayName} (@${user.username}) on Leno! Leno ID: $linoIdText"
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Leno ID"))
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("user_profile_share_lino_id_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share Leno ID",
                                    tint = LenoPrimary
                                )
                            }
                        }
                    }

                    // Bio Card
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("user_profile_bio_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = LenoPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Bio",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = user.bio.ifBlank { "No bio added yet." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (user.bio.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Status Message Card (if present)
                    if (user.statusMessage.isNotBlank() && user.statusMessage != "Official System Account ✓") {
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AlternateEmail,
                                    contentDescription = null,
                                    tint = LenoPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Status",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = user.statusMessage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // ACTION BUTTONS: Follow & Message
                    if (!isSelf) {
                        if (isOfficialChannel) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onOpenChat(user.userId) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("user_profile_message_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Open Official Announcements",
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (isFollowingTarget) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.toggleFollowUser(user) { _, msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.2.dp, LenoPrimary.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("user_profile_follow_button")
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Following", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LenoPrimary)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.toggleFollowUser(user) { _, msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.2.dp, LenoPrimary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("user_profile_follow_button")
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (followsMe) "Follow Back" else "Follow",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = LenoPrimary
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (isFollowingTarget) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.toggleFollowUser(user) { _, msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.2.dp, LenoPrimary.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .testTag("user_profile_follow_button")
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Following", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LenoPrimary)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            viewModel.toggleFollowUser(user) { _, msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .testTag("user_profile_follow_button")
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (followsMe) "Follow Back" else "Follow",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Button(
                                    onClick = { onOpenChat(user.userId) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("user_profile_message_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isFollowingTarget) LenoPrimary else MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = if (isFollowingTarget) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Message",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    val targetPublicSchools = remember(allSchools, userId) {
                        allSchools.filter { it.isStaff(userId) }
                            .sortedWith(
                                compareByDescending<com.example.data.model.School> { it.ownerId == userId }
                                    .thenByDescending { it.followerCount }
                            )
                    }
                    if (targetPublicSchools.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = null,
                                    tint = LenoPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Public Schools (${targetPublicSchools.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_profile_schools_section"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                targetPublicSchools.forEach { school ->
                                    val roleLabel = if (school.ownerId == userId) "Owner" else "Teacher"
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.openSchoolDetail(school.schoolId) }
                                            .testTag("user_profile_school_${school.schoolId}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            SchoolAvatarBadge(
                                                avatarUrl = school.avatarUrl,
                                                schoolName = school.name,
                                                size = 42.dp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = school.name,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Default.Public,
                                                        contentDescription = "Public School",
                                                        tint = LenoPrimary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "$roleLabel • ${school.locationLabel()} • ${school.followerCount} followers",
                                                    fontSize = 11.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.ChevronRight,
                                                contentDescription = "Open ${school.name}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(22.dp))
                    }

                    // Community Posts & Reposts by this user
                    val isDarkPosts = LocalLenoDarkTheme.current
                    val userProfileFeedEntries = remember(userProfilePosts, userProfileRepostedPosts, user, isSelf) {
                        val authored = userProfilePosts.map { post ->
                            Triple("post_${post.id}", post, post.createdAt to (null as String?))
                        }
                        val repostLabel = if (isSelf) {
                            "You reposted"
                        } else {
                            "${user.displayName.ifBlank { user.username }} reposted"
                        }
                        val reposted = userProfileRepostedPosts.map { (rep, post) ->
                            Triple("repost_${rep.id}", post, rep.createdAt to (repostLabel as String?))
                        }
                        (reposted + authored)
                            .sortedByDescending { it.third.first }
                            .distinctBy { it.second.id }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Forum,
                                contentDescription = null,
                                tint = LenoPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Community Posts (${userProfileFeedEntries.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (userProfileFeedEntries.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isDarkPosts) MaterialTheme.colorScheme.surface else LenoPrimaryVeryLight.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.18f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_profile_posts_empty")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No Community posts yet",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${user.displayName.ifBlank { user.username }} hasn't shared any public posts yet.",
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDarkPosts) 0.35f else 0.5f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("user_profile_posts_list")
                            ) {
                                userProfileFeedEntries.forEachIndexed { index, (_, post, meta) ->
                                    val isPostOwner = myId.isNotBlank() && post.authorId == myId
                                    val canEditOfficial = (currentUser?.isAdmin == true || currentUser?.isOwner == true) &&
                                        post.authorId == com.example.data.LenoRepository.OFFICIAL_LENO_ID
                                    val canDeletePost = isPostOwner || currentUser?.isAdmin == true || currentUser?.isOwner == true
                                    CommunityPostCard(
                                        post = post,
                                        isLiked = likedPostIds.contains(post.id),
                                        isReposted = repostedPostIds.contains(post.id),
                                        repostedByLabel = meta.second,
                                        canDelete = canDeletePost,
                                        canEdit = isPostOwner || canEditOfficial,
                                        authorOverride = usersMap[post.authorId] ?: user,
                                        authorSolvedCount = helpfulSolutionsCounts[post.authorId] ?: 0,
                                        knownUsernames = knownUsernames,
                                        onAuthorClick = { authorUid ->
                                            if (authorUid.isNotBlank() && authorUid != userId) {
                                                onOpenProfile(authorUid)
                                            }
                                        },
                                        onPostClick = { viewModel.openCommentsForPost(post.id) },
                                        onLikeClick = { viewModel.toggleCommunityLike(post) },
                                        onRepostClick = { viewModel.toggleCommunityRepost(post) },
                                        onCommentClick = { viewModel.openCommentsForPost(post.id) },
                                        onShareClick = {
                                            val liveAuthor = usersMap[post.authorId] ?: user
                                            shareCommunityPost(
                                                context = context,
                                                post = post,
                                                authorNameOverride = liveAuthor.displayName,
                                                authorUsernameOverride = liveAuthor.username
                                            )
                                        },
                                        onHashtagClick = { tag -> onOpenHashtag(tag) },
                                        onMentionClick = { username ->
                                            viewModel.resolveUserIdForMention(
                                                username = username,
                                                mentionUids = post.mentionUids,
                                                mentionUsernames = post.mentionUsernames
                                            ) { targetUid ->
                                                if (targetUid != null && targetUid != userId) {
                                                    onOpenProfile(targetUid)
                                                }
                                            }
                                        },
                                        onImageClick = { url ->
                                            postImageToPreview = Pair(url, user.displayName.ifBlank { user.username })
                                        },
                                        onEditClick = { postToEdit = post },
                                        onDeleteClick = { postToDelete = post },
                                        onReportClick = { postToReport = post },
                                        showBottomDivider = index < userProfileFeedEntries.lastIndex
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    // Block Dialog
    if (showBlockDialog) {
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = { Text("Block User?") },
            text = { Text("Are you sure you want to block this user? They will not be able to message you or see your online status.") },
            confirmButton = {
                Button(
                    onClick = {
                        showBlockDialog = false
                        viewModel.blockUser(userId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Block")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    // Report Dialog
    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report User") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Please describe why you are reporting this account:")
                    OutlinedTextField(
                        value = reportReason,
                        onValueChange = { reportReason = it },
                        placeholder = { Text("Spam, harassment, impersonation...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (reportReason.isNotBlank()) {
                            showReportDialog = false
                            viewModel.reportUser(userId, reportReason)
                            Toast.makeText(context, "Report submitted. Thank you for keeping Leno safe.", Toast.LENGTH_SHORT).show()
                            reportReason = ""
                        }
                    },
                    enabled = reportReason.isNotBlank()
                ) {
                    Text("Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    // Restrict / Unrestrict Dialog
    if (showRestrictDialog && targetUser != null) {
        val currentlyRestricted = targetUser!!.isRestricted
        AlertDialog(
            onDismissRequest = { showRestrictDialog = false },
            title = {
                Text(if (currentlyRestricted) "Lift Account Restriction?" else "Restrict User Account?")
            },
            text = {
                Text(
                    if (currentlyRestricted)
                        "Are you sure you want to lift restrictions on @${targetUser!!.username}? Their normal platform messaging and activities will be restored."
                    else
                        "Are you sure you want to restrict @${targetUser!!.username}? The user will be restricted from messaging, calling, and posting on Leno."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestrictDialog = false
                        viewModel.setUserRestricted(userId, !currentlyRestricted) { success, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            viewModel.fetchAndSyncUserProfile(userId)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (currentlyRestricted) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color(0xFFD97706)
                    )
                ) {
                    Text(if (currentlyRestricted) "Lift Restriction" else "Restrict User")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestrictDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    // Delete User Dialog
    if (showDeleteDialog && targetUser != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = {
                Text("Delete User Account?")
            },
            text = {
                Text("Are you sure you want to permanently delete user @${targetUser!!.username} (${targetUser!!.displayName})? All user data and profile info will be permanently erased.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteUserByAdmin(userId) { success, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            if (success) {
                                onBack()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete User", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                }
            },
                dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    if (showFullAvatarViewer && targetUser != null) {
        val viewedUser = targetUser!!
        FullScreenImageViewerDialog(
            imageUrl = if (isOfficialChannel) null else viewedUser.avatarUrl,
            drawableResId = if (isOfficialChannel) com.example.R.drawable.ic_official_leno_avatar else null,
            title = viewedUser.displayName.ifBlank { viewedUser.username },
            subtitle = "@${viewedUser.username}",
            usernameFallback = viewedUser.username,
            allowSave = isOfficialChannel || !viewedUser.avatarUrl.isNullOrBlank(),
            saveFilePrefix = "Leno_Profile_${viewedUser.username.ifBlank { viewedUser.userId }}",
            onDismiss = { showFullAvatarViewer = false }
        )
    }

    followSheetInitialTab?.let { initTab ->
        targetUser?.let { viewed ->
            FollowersFollowingBottomSheet(
                titleName = viewed.displayName.ifBlank { viewed.username },
                initialTab = initTab,
                followers = targetFollowers,
                following = targetFollowing,
                currentUserId = myId,
                myFollowingIds = myFollowingIds,
                myFollowerIds = myFollowerIds,
                usersMap = usersMap,
                onDismiss = { followSheetInitialTab = null },
                onOpenProfile = { targetUid ->
                    if (targetUid != userId) {
                        onOpenProfile(targetUid)
                    }
                },
                onToggleFollow = { target ->
                    viewModel.toggleFollowUser(target) { _, msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }

    val activePost = activeCommentsPostId?.let { cid ->
        userProfilePosts.firstOrNull { it.id == cid }
            ?: userProfileRepostedPosts.firstOrNull { it.second.id == cid }?.second
    }
    if (activePost != null) {
        val activeAuthor = usersMap[activePost.authorId] ?: targetUser
        val activeIsRepostedByViewedUser = userProfileRepostedPosts.any { it.second.id == activePost.id }
        val activeRepostLabel = if (activeIsRepostedByViewedUser) {
            if (isSelf) "You reposted" else "${targetUser?.displayName?.ifBlank { null } ?: targetUser?.username ?: "User"} reposted"
        } else {
            null
        }
        CommunityCommentsSheet(
            post = activePost,
            comments = activePostComments,
            currentUser = currentUser,
            registeredUsers = registeredUsers,
            knownUsernames = knownUsernames,
            usersMap = usersMap,
            helpfulSolutionsCounts = helpfulSolutionsCounts,
            isLiked = likedPostIds.contains(activePost.id),
            isReposted = repostedPostIds.contains(activePost.id),
            repostedByLabel = activeRepostLabel,
            onLikeClick = { viewModel.toggleCommunityLike(activePost) },
            onRepostClick = { viewModel.toggleCommunityRepost(activePost) },
            onShareClick = {
                shareCommunityPost(
                    context = context,
                    post = activePost,
                    authorNameOverride = activeAuthor?.displayName,
                    authorUsernameOverride = activeAuthor?.username
                )
            },
            onImageClick = { img ->
                postImageToPreview = Pair(
                    img,
                    activeAuthor?.displayName?.ifBlank { activeAuthor.username } ?: activePost.authorName
                )
            },
            onMarkSolution = { comment ->
                viewModel.markCommentAsAcceptedSolution(activePost, comment) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onClearSolution = {
                viewModel.clearAcceptedSolution(activePost) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onMessageUser = { uid ->
                viewModel.closeCommentsSheet()
                onOpenChat(uid)
            },
            onDismiss = { viewModel.closeCommentsSheet() },
            onAuthorClick = { uid ->
                viewModel.closeCommentsSheet()
                if (uid.isNotBlank() && uid != userId) {
                    onOpenProfile(uid)
                }
            },
            onHashtagClick = { tag ->
                viewModel.closeCommentsSheet()
                onOpenHashtag(tag)
            },
            onMentionClick = { username, uUids, uNames ->
                viewModel.resolveUserIdForMention(
                    username = username,
                    mentionUids = uUids,
                    mentionUsernames = uNames
                ) { targetUid ->
                    if (targetUid != null && targetUid != userId) {
                        viewModel.closeCommentsSheet()
                        onOpenProfile(targetUid)
                    }
                }
            },
            onSendComment = { text, replyTo, onDone ->
                viewModel.addCommunityComment(activePost, text, replyTo, onDone)
            },
            onDeleteComment = { comment ->
                viewModel.deleteCommunityComment(activePost.id, comment.id) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    postToEdit?.let { editing ->
        CommunityComposerDialog(
            currentUser = currentUser,
            registeredUsers = registeredUsers,
            editingPost = editing,
            onDismiss = { postToEdit = null },
            onPublish = { text, _, postType, helpTopic, _, onDone ->
                viewModel.editCommunityPost(editing, text, postType, helpTopic) { ok, msg ->
                    if (ok) postToEdit = null
                    onDone(ok, msg)
                }
            }
        )
    }

    postToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { postToDelete = null },
            title = { Text("Delete Post?", fontWeight = FontWeight.Bold) },
            text = { Text("This post and its comments will be permanently removed from Leno Community.") },
            confirmButton = {
                Button(
                    onClick = {
                        val removing = target
                        postToDelete = null
                        viewModel.deleteCommunityPost(removing) { _, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { postToDelete = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    postToReport?.let { target ->
        CommunityReportDialog(
            onDismiss = { postToReport = null },
            onSubmit = { reason ->
                val reporting = target
                postToReport = null
                viewModel.reportCommunityPost(reporting, reason) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    postImageToPreview?.let { (url, authorName) ->
        FullScreenImageViewerDialog(
            imageUrl = url,
            title = authorName,
            subtitle = "Leno Community Photo",
            saveFilePrefix = "Leno_Community",
            onDismiss = { postImageToPreview = null }
        )
    }

    val activeSchool = remember(activeSchoolId, allSchools) {
        activeSchoolId?.let { id -> allSchools.firstOrNull { it.schoolId == id } }
    }
    if (activeSchool != null) {
        SchoolDetailDialog(
            school = activeSchool,
            viewModel = viewModel,
            registeredUsers = registeredUsers,
            onOpenProfile = { uid ->
                viewModel.closeSchoolDetail()
                if (uid.isNotBlank() && uid != userId) {
                    onOpenProfile(uid)
                }
            },
            onOpenChat = { uid ->
                viewModel.closeSchoolDetail()
                onOpenChat(uid)
            },
            onDismiss = { viewModel.closeSchoolDetail() }
        )
    }
}
