package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.widget.Toast
import com.example.data.LenoRepository
import com.example.ui.components.OfficialVerifiedBadge
import com.example.ui.theme.LenoOfficialBadge
import androidx.compose.material.icons.filled.Campaign
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import com.example.data.model.NigeriaProfileOptions
import com.example.ui.components.NigerianStatePickerDialog
import com.example.ui.components.ProfileLocationAndTrackChips
import com.example.data.entity.ClassEntity
import com.example.data.entity.ClassQuestionEntity
import com.example.data.entity.LessonEntity
import com.example.data.entity.UserEntity
import com.example.ui.components.AddLessonDialog
import com.example.ui.components.AdminTeacherApplicationsDialog
import com.example.ui.components.ClassDetailDialog
import com.example.ui.components.ClassRoomGroupDialog
import com.example.ui.components.ContactSupportDialog
import com.example.ui.components.CourseCertificateDialog
import com.example.ui.components.CreateClassDialog
import com.example.ui.components.CreateOrEditSchoolDialog
import com.example.ui.components.EditClassDialog
import com.example.ui.components.FollowersFollowingBar
import com.example.ui.components.FollowersFollowingBottomSheet
import com.example.ui.components.FullScreenImageViewerDialog
import com.example.ui.components.LenoAvatar
import com.example.ui.components.LenoSectionCard
import com.example.ui.components.LessonViewerDialog
import com.example.ui.components.ProfileMyLearningSection
import com.example.ui.components.ProfileMySchoolsSection
import com.example.ui.components.ProfileSavedItemsSection
import com.example.ui.components.SchoolDetailDialog
import com.example.ui.components.TeacherApplicationDialog
import com.example.ui.components.lenoAvatarPresets
import com.example.ui.theme.LenoActionGreen
import com.example.ui.theme.LenoMonoFont
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryVeryLight
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.ui.theme.OnlineGreen
import com.example.util.CurriculumSectionHelper
import com.example.util.LessonProgressManager
import com.example.viewmodel.LenoViewModel
import java.io.File
import java.io.FileOutputStream

@Composable
fun ProfileScreen(
    viewModel: LenoViewModel,
    onNavigateToProtectAccount: () -> Unit = {},
    onLogout: () -> Unit = {},
    onOpenChat: (String) -> Unit = {},
    onOpenSupportChat: (String) -> Unit = onOpenChat,
    onOpenSettings: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenProfile: (String) -> Unit = {},
    onOpenClasses: () -> Unit = {}
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val isFetchingUsers by viewModel.isFetchingUserData.collectAsState()
    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsState()
    val totalAlertBadgeCount = unreadNotificationCount
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(currentUser, isFetchingUsers) {
        if (currentUser == null && !isFetchingUsers && !viewModel.repository.isSessionActive()) {
            onLogout()
        }
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var showAvatarOptionsDialog by remember { mutableStateOf(false) }
    var showFullAvatarViewer by remember { mutableStateOf(false) }
    var showCreateSchoolDialog by remember { mutableStateOf(false) }

    val allUsers by viewModel.allUsers.collectAsState()
    val chatPartners by viewModel.chatPartners.collectAsState()
    val isCloudAuthenticated by viewModel.isCloudAuthenticated.collectAsState()
    val registeredUsers = remember(allUsers, chatPartners, currentUser) {
        (allUsers + chatPartners + listOfNotNull(currentUser))
            .distinctBy { it.userId }
            .filter { it.userId.isNotBlank() && it.username.isNotBlank() }
    }
    val usersMap = remember(allUsers, chatPartners, currentUser) {
        (allUsers + chatPartners + listOfNotNull(currentUser))
            .distinctBy { it.userId }
            .associateBy { it.userId }
    }
    val knownUsernames = remember(registeredUsers) {
        registeredUsers.map { it.username.trim().lowercase() }.toSet()
    }
    val userTeacherRole by viewModel.currentUserTeacherRole.collectAsState()
    val createdClasses by viewModel.currentUserCreatedClasses.collectAsState()
    val enrolledClasses by viewModel.currentUserEnrolledClasses.collectAsState()
    val pendingTeacherApplications by viewModel.pendingTeacherApplications.collectAsState()
    val teacherApplications by viewModel.teacherApplications.collectAsState()
    val lessonSeenByMap by viewModel.lessonSeenByMap.collectAsState()
    val updateTick by LessonProgressManager.updateTick.collectAsState()
    val myFollowers by viewModel.myFollowers.collectAsState()
    val myFollowing by viewModel.myFollowing.collectAsState()
    val userProfilePosts by viewModel.userProfilePosts.collectAsState()
    val allCommunityPosts by viewModel.communityPosts.collectAsState()
    val userProfileRepostedPosts by viewModel.userProfileRepostedPosts.collectAsState()
    val likedPostIds by viewModel.likedPostIds.collectAsState()
    val repostedPostIds by viewModel.repostedPostIds.collectAsState()
    val savedPostIds by viewModel.savedPostIds.collectAsState()
    val helpfulSolutionsCounts by viewModel.helpfulSolutionsCounts.collectAsState()
    val activeCommentsPostId by viewModel.activeCommentsPostId.collectAsState()
    val activePostComments by viewModel.activePostComments.collectAsState()
    val schools by viewModel.schools.collectAsState()
    val followedSchoolIds by viewModel.followedSchoolIds.collectAsState()
    val activeSchoolId by viewModel.activeSchoolId.collectAsState()

    LaunchedEffect(currentUser?.userId, isCloudAuthenticated) {
        if (currentUser != null && isCloudAuthenticated) {
            viewModel.startSchoolListeners(currentUser)
        }
    }

    val enrolledClassIds = remember(enrolledClasses) {
        enrolledClasses.map { it.classId }.toSet()
    }
    val learningLessonsByClassId = remember { mutableStateMapOf<String, List<LessonEntity>>() }
    LaunchedEffect(enrolledClassIds) {
        val staleClassIds = learningLessonsByClassId.keys.filter { it !in enrolledClassIds }
        staleClassIds.forEach { learningLessonsByClassId.remove(it) }
        enrolledClassIds.forEach { cId ->
            launch {
                viewModel.getLessonsForClass(cId).collect { list ->
                    learningLessonsByClassId[cId] = list
                }
            }
        }
    }

    val currentLearningUserId = currentUser?.userId ?: ""
    val learningStudyStreak = remember(currentLearningUserId, updateTick) {
        if (currentLearningUserId.isNotBlank()) LessonProgressManager.getStudyStreak(context, currentLearningUserId) else 1
    }
    val continueLearningTarget = remember(
        enrolledClasses,
        learningLessonsByClassId.toMap(),
        currentLearningUserId,
        updateTick
    ) {
        val lastClassId = if (currentLearningUserId.isNotBlank()) {
            LessonProgressManager.getLastOpenedClassId(context, currentLearningUserId)
        } else null
        val completedMap = enrolledClasses.associate { cls ->
            cls.classId to if (currentLearningUserId.isNotBlank()) {
                LessonProgressManager.getCompletedLessonIds(context, currentLearningUserId, cls.classId)
            } else emptySet()
        }
        val lastLessonMap = enrolledClasses.associate { cls ->
            cls.classId to if (currentLearningUserId.isNotBlank()) {
                LessonProgressManager.getLastOpenedLessonId(context, currentLearningUserId, cls.classId)
            } else null
        }
        CurriculumSectionHelper.selectContinueLearningTarget(
            enrolledClasses = enrolledClasses,
            lastOpenedClassId = lastClassId,
            lessonsByClassId = learningLessonsByClassId,
            completedIdsByClassId = completedMap,
            lastOpenedLessonByClassId = lastLessonMap
        )
    }

    LaunchedEffect(currentUser?.userId, isCloudAuthenticated) {
        val uid = currentUser?.userId
        if (!uid.isNullOrBlank() && isCloudAuthenticated) {
            viewModel.loadCommunityPostsForUser(uid)
        }
    }

    var showTeacherAppDialog by remember { mutableStateOf(false) }
    var showAdminApplicationsDialog by remember { mutableStateOf(false) }
    var showCreateClassDialog by remember { mutableStateOf(false) }
    var showContactSupportDialog by remember { mutableStateOf(false) }
    var manageClassesExpanded by remember { mutableStateOf(false) }
    var showAllMyPosts by remember { mutableStateOf(false) }
    var followSheetInitialTab by remember { mutableStateOf<Int?>(null) }
    var communityPostToEdit by remember { mutableStateOf<com.example.data.model.CommunityPost?>(null) }
    var communityPostToDelete by remember { mutableStateOf<com.example.data.model.CommunityPost?>(null) }
    var communityPostToReport by remember { mutableStateOf<com.example.data.model.CommunityPost?>(null) }
    var communityImageToPreview by remember { mutableStateOf<Pair<String, String>?>(null) }
    var selectedClassForDetail by remember { mutableStateOf<ClassEntity?>(null) }
    var selectedClassForGroupRoom by remember { mutableStateOf<ClassEntity?>(null) }
    var selectedClassForCertificate by remember { mutableStateOf<ClassEntity?>(null) }
    var selectedLessonForView by remember { mutableStateOf<Pair<LessonEntity, ClassEntity>?>(null) }
    var classForAddingLesson by remember { mutableStateOf<ClassEntity?>(null) }
    var lessonForEditing by remember { mutableStateOf<Pair<ClassEntity, LessonEntity>?>(null) }
    var lessonToDelete by remember { mutableStateOf<Pair<ClassEntity, LessonEntity>?>(null) }
    var classForEditing by remember { mutableStateOf<ClassEntity?>(null) }
    var classForPaymentCheckout by remember { mutableStateOf<ClassEntity?>(null) }
    var joinedClassConfirmation by remember { mutableStateOf<ClassEntity?>(null) }

    val user = currentUser
    val existingUserApp = teacherApplications.firstOrNull { it.userId == currentUser?.userId }
    val isExplicitStudent = user?.role.equals("STUDENT", ignoreCase = true) ||
        (user?.role.equals("USER", ignoreCase = true) && !user?.teacherStatus.equals("APPROVED", ignoreCase = true) && existingUserApp?.isApproved != true)
    val isTeacherProfile = !isExplicitStudent &&
        (user?.role.equals("TEACHER", ignoreCase = true) || user?.teacherStatus.equals("APPROVED", ignoreCase = true) || existingUserApp?.isApproved == true || (userTeacherRole?.isApprovedTeacher == true && userTeacherRole?.isPending == false && userTeacherRole?.isRejected == false)) &&
        !user?.teacherStatus.equals("PENDING", ignoreCase = true) &&
        !user?.teacherStatus.equals("REJECTED", ignoreCase = true) &&
        existingUserApp?.isPending != true &&
        existingUserApp?.isRejected != true

    val linoIdValue = user?.linoId?.ifBlank { "LEN-${user.userId.replace("usr_", "").padEnd(8, '0').take(8).uppercase()}" } ?: ""
    var isUploadingAvatar by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && user != null) {
            isUploadingAvatar = true
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val photoFile = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
                photoFile.outputStream().use { out ->
                    inputStream?.copyTo(out)
                }
                val newAvatarUrl = photoFile.absolutePath
                viewModel.updateProfile(
                    displayName = user.displayName,
                    username = user.username,
                    bio = user.bio,
                    avatarUrl = newAvatarUrl,
                    statusMessage = user.statusMessage
                ) { result ->
                    isUploadingAvatar = false
                    if (result.isSuccess) {
                        Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, result.exceptionOrNull()?.message ?: "Failed to save profile picture.", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                Log.e("ProfileScreen", "Error saving gallery photo: ${e.message}")
                viewModel.updateProfile(
                    displayName = user.displayName,
                    username = user.username,
                    bio = user.bio,
                    avatarUrl = uri.toString(),
                    statusMessage = user.statusMessage
                ) { result ->
                    isUploadingAvatar = false
                    if (result.isSuccess) {
                        Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, result.exceptionOrNull()?.message ?: "Failed to save profile picture.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        user?.let { currUser ->
            val newAvatarUrl = if (bitmap != null) {
                try {
                    val photoFile = File(context.filesDir, "profile_photo_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(photoFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                    }
                    photoFile.absolutePath
                } catch (e: Exception) {
                    Log.e("ProfileScreen", "Error saving profile photo: ${e.message}")
                    currUser.avatarUrl
                }
            } else {
                currUser.avatarUrl
            }

            isUploadingAvatar = true
            viewModel.updateProfile(
                displayName = currUser.displayName,
                username = currUser.username,
                bio = currUser.bio,
                avatarUrl = newAvatarUrl,
                statusMessage = currUser.statusMessage
            ) { result ->
                isUploadingAvatar = false
                if (result.isSuccess) {
                    Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, result.exceptionOrNull()?.message ?: "Failed to save photo.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                cameraLauncher.launch(null)
            } catch (e: Exception) {
                Log.e("ProfileScreen", "Error launching camera activity: ${e.message}")
            }
        } else {
            Toast.makeText(context, "Camera permission needed to take photos", Toast.LENGTH_SHORT).show()
        }
    }

    val isSmallScreenProfile = com.example.util.isSmallScreen()
    val isDark = LocalLenoDarkTheme.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = com.example.util.MaxContentWidth)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Full-bleed Emerald Cover Banner + Overlapping Circular Avatar
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    LenoPrimaryDark,
                                    LenoPrimary,
                                    LenoActionGreen
                                )
                            )
                        )
                ) {
                    // Subtle decorative ambient circles on cover banner
                    Box(
                        modifier = Modifier
                            .size(140.dp)
                            .align(Alignment.TopStart)
                            .padding(top = 8.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f))
                    )
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                    )

                    // Floating translucent top-right Refresh & Edit buttons
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isFetchingUsers) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.28f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .testTag("profile_fetching_indicator"),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        } else {
                            IconButton(
                                onClick = { viewModel.refreshUserData() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("profile_refresh_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.28f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = "Refresh Profile",
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (user?.userId != LenoRepository.OFFICIAL_LENO_ID) {
                            IconButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("profile_edit_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.28f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Edit Profile",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("profile_top_settings_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.28f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Settings,
                                        contentDescription = "App Settings",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Overlapping Avatar with crisp background cutout ring
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 78.dp)
                        .clickable {
                            if (user?.userId == LenoRepository.OFFICIAL_LENO_ID) {
                                showFullAvatarViewer = true
                            } else {
                                showAvatarOptionsDialog = true
                            }
                        }
                        .testTag("profile_avatar_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.background)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LenoAvatar(
                            avatarUrl = user?.avatarUrl,
                            isOfficial = user?.isOfficial == true,
                            size = 96.dp,
                            contentDescription = "Profile Avatar",
                            userId = user?.userId,
                            username = user?.username
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (user?.isOnline == true) OnlineGreen else MaterialTheme.colorScheme.outline)
                            .border(2.5.dp, MaterialTheme.colorScheme.background, CircleShape)
                            .align(Alignment.BottomStart)
                    )
                    if (user != null && user.userId != LenoRepository.OFFICIAL_LENO_ID) {
                        FilledIconButton(
                            onClick = { showAvatarOptionsDialog = true },
                            modifier = Modifier
                                .size(34.dp)
                                .align(Alignment.BottomEnd)
                                .testTag("profile_camera_button"),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                Icons.Default.CameraAlt,
                                contentDescription = "Change Profile Photo",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Inner padded profile column for clean edge alignment across all lower cards
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = com.example.util.responsiveHorizontalPadding(), vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (user == null && isFetchingUsers) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("profile_loading_progress"),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Fetching profile data...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = user?.displayName ?: "User",
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 23.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (user?.hasVerifiedBadge == true) {
                            Spacer(modifier = Modifier.width(6.dp))
                            OfficialVerifiedBadge(size = 20.dp, isGold = user.hasGoldBadge)
                        }
                    }

                    Text(
                        text = "@${user?.username ?: "username"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Modern Followers & Following strip directly below @username
                    FollowersFollowingBar(
                        followersCount = myFollowers.size,
                        followingCount = myFollowing.size,
                        onFollowersClick = { followSheetInitialTab = 0 },
                        onFollowingClick = { followSheetInitialTab = 1 },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Show verified role badges only for teachers/trusted/creators (no clutter pill for regular learners)
                    val existingAppForHeader = teacherApplications.firstOrNull { it.userId == currentUser?.userId }
                    val isExplicitStudentHeader = user?.role.equals("STUDENT", ignoreCase = true) || (user?.role.equals("USER", ignoreCase = true) && !user?.teacherStatus.equals("APPROVED", ignoreCase = true) && existingAppForHeader?.isApproved != true)
                    val isTeacher = !isExplicitStudentHeader && (user?.isTeacher == true || userTeacherRole?.isTeacher == true || userTeacherRole?.isApprovedTeacher == true || userTeacherRole?.status == "Teacher" || userTeacherRole?.status == "Trusted Teacher" || userTeacherRole?.status == "APPROVED" || existingAppForHeader?.isApproved == true)
                    val isTrusted = !isExplicitStudentHeader && userTeacherRole?.isTrustedTeacher == true
                    val isCreator = userTeacherRole?.isContentCreator == true
                    val approvedSubject = user?.effectiveSubject?.ifBlank { userTeacherRole?.effectiveApprovedSubject ?: "" } ?: (userTeacherRole?.effectiveApprovedSubject ?: "")

                    if (isTeacher || isTrusted || isCreator) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isTeacher) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = LenoPrimary,
                                    contentColor = Color.White
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.School,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp),
                                            tint = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (approvedSubject.isNotBlank()) "Teacher • $approvedSubject ✓" else "Teacher ✓",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (isTrusted) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF1976D2),
                                    contentColor = Color.White
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = "Trusted",
                                            modifier = Modifier.size(13.dp),
                                            tint = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Trusted ✓",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (isCreator) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF7B1FA2),
                                    contentColor = Color.White
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = "Content Creator",
                                            modifier = Modifier.size(13.dp),
                                            tint = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Content Creator",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val displayBio = user?.bio?.takeIf { it.isNotBlank() && it != "No bio added yet." }
                        ?: user?.statusMessage?.takeIf { it.isNotBlank() }
                    if (displayBio != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = displayBio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }

                    if (!user?.stateLocation.isNullOrBlank() || !user?.studyTrack.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        ProfileLocationAndTrackChips(
                            stateLocation = user?.stateLocation.orEmpty(),
                            studyTrack = user?.studyTrack.orEmpty()
                        )
                    }

                    val mySolvedHelpCount = helpfulSolutionsCounts[user?.userId ?: ""] ?: 0
                    if (mySolvedHelpCount > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        com.example.ui.components.ProfileHelperBadgeChip(
                            solvedCount = mySolvedHelpCount
                        )
                    }
                }

        // Leno Member Pass (Identity Card + Copy & Share)
        if (linoIdValue.isNotBlank()) {
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = BorderStroke(1.2.dp, LenoPrimary.copy(alpha = if (isDark) 0.42f else 0.28f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = if (isDark) {
                                    listOf(Color(0xFF0E291F), Color(0xFF143528))
                                } else {
                                    listOf(LenoPrimaryVeryLight, Color.White)
                                }
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = com.example.ui.theme.LenoIdBadgeBg,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "LENO MEMBER PASS",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = com.example.ui.theme.LenoIdBadgeText,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Badge,
                                contentDescription = null,
                                tint = LenoPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = linoIdValue,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = com.example.ui.theme.LenoMonoFont,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Share with friends or classmates so they can connect with you",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(linoIdValue))
                                    Toast.makeText(context, "Leno ID copied: $linoIdValue", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("profile_copy_lino_id_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Leno ID", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy ID", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            Button(
                                onClick = {
                                    val shareText = "Join me on Leno! Search my Leno ID: $linoIdValue (@${user?.username ?: "leno"})"
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Leno ID"))
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("profile_share_lino_id_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share Leno ID", modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Owner & Admin Console Card: strictly verified via authenticated Firebase Auth UID or authoritative role in database
        // Never granted based on displayName, username, or public Leno ID alone
        val isOwnerOrAdmin = user?.isAdmin == true || user?.isOwner == true

        if (isOwnerOrAdmin) {
            val pendingAppsCount = teacherApplications.count { it.isPending }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAdminApplicationsDialog = true }
                    .testTag("profile_admin_portal_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, com.example.ui.theme.LenoPrimary)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = "Admin Portal",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Owner & Admin Console",
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "App Owner",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Teacher approvals, user directory & live activities",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (pendingAppsCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFD97706)
                            ) {
                                Text(
                                    text = "$pendingAppsCount Pending",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "All Clear",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { showAdminApplicationsDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_admin_portal_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.LenoPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Open Owner Console (Approvals & Activities)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        Text(
            text = "ACCOUNT & VISIBILITY",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, bottom = 8.dp)
        )

        LenoSectionCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Online Visibility",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (user?.isOnline == true) "Friends can see you're active" else "You appear offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = user?.isOnline == true,
                    onCheckedChange = { viewModel.toggleOnlineStatus(it) },
                    modifier = Modifier.testTag("profile_online_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = OnlineGreen
                    )
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                thickness = 0.5.dp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF3B1D5E) else Color(0xFFEDE7F6)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Content Creator",
                            tint = if (isDark) Color(0xFFD8B4FE) else Color(0xFF7B1FA2),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Content Creator Role",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (userTeacherRole?.isContentCreator == true) "Creator badge active on your profile" else "Publish specialized tutorials and media",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = userTeacherRole?.isContentCreator == true,
                    onCheckedChange = { viewModel.toggleContentCreator(it) },
                    modifier = Modifier.testTag("profile_creator_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF7B1FA2)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "TEACHING & LEARNING",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, bottom = 8.dp)
        )

        // Teacher Role & Dashboard Card - STRICTLY ISOLATED
        // Normal users and students are NEVER allowed to access Teacher Dashboard
        val teacherStatus = if (userTeacherRole?.isTrustedTeacher == true) "Trusted Teacher"
            else if (isTeacherProfile) "Approved Teacher"
            else if (existingUserApp?.isPending == true || userTeacherRole?.isPending == true || userTeacherRole?.status.equals("PENDING", ignoreCase = true) || user?.teacherStatus.equals("PENDING", ignoreCase = true)) "Pending"
            else if (existingUserApp?.isRejected == true || userTeacherRole?.isRejected == true || userTeacherRole?.status.equals("REJECTED", ignoreCase = true) || user?.teacherStatus.equals("REJECTED", ignoreCase = true)) "REJECTED"
            else (userTeacherRole?.status ?: "Normal User")
        if (isTeacherProfile) {
            // Full Teacher Dashboard
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.LenoPrimaryLight)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = "Teacher",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Teacher Dashboard",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Manage your Leno classes & students",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Status badge
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (teacherStatus == "Trusted Teacher") Color(0xFF1976D2) else com.example.ui.theme.LenoPrimary,
                            contentColor = Color.White
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (teacherStatus == "Trusted Teacher") {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                }
                                Text(
                                    text = "$teacherStatus ✓",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Subjects and About
                    val teacherSingleSubject = user?.effectiveSubject?.ifBlank { userTeacherRole?.effectiveApprovedSubject ?: "" } ?: (userTeacherRole?.effectiveApprovedSubject ?: "")
                    if (teacherSingleSubject.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Assigned Subject: ",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$teacherSingleSubject (1 Subject Assigned)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else if (!userTeacherRole?.subjects.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Assigned Subject: ${userTeacherRole?.subjects}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (!userTeacherRole?.teacherIntro.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "About: ${userTeacherRole?.teacherIntro}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Basic Class Statistics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = createdClasses.size.toString(),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Classes",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val totalStudents = createdClasses.sumOf { it.enrolledStudentsCount }
                                Text(
                                    text = totalStudents.toString(),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Students",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Active",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Status",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Dashboard Action Buttons: Create Class & Manage Classes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showCreateClassDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.LenoPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("teacher_create_class_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Class", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { manageClassesExpanded = !manageClassesExpanded },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("teacher_manage_classes_btn")
                        ) {
                            Text(
                                text = if (manageClassesExpanded) "Hide Classes" else "Manage Classes",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // My Classes List (when expanded or if classes exist)
                    if (manageClassesExpanded) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "My Classes (${createdClasses.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (createdClasses.isEmpty()) {
                            Text(
                                text = "You haven't created any classes yet. Tap \"Create Class\" above to get started!",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                createdClasses.forEach { cls ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedClassForDetail = cls }
                                            .testTag("profile_created_class_${cls.classId}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = cls.title,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${cls.subject} • ${cls.level} • ${cls.enrolledStudentsCount} students",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            IconButton(
                                                onClick = { classForEditing = cls },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("profile_edit_class_${cls.classId}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Edit Class",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }

                                            IconButton(
                                                onClick = {
                                                    viewModel.deleteClass(cls.classId) {
                                                        Toast.makeText(context, "Class deleted", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete Class",
                                                    tint = MaterialTheme.colorScheme.error,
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
        } else if (teacherStatus.equals("Pending", ignoreCase = true) || teacherStatus.equals("PENDING", ignoreCase = true) || userTeacherRole?.isPending == true || userTeacherRole?.status.equals("PENDING", ignoreCase = true) || user?.teacherStatus.equals("PENDING", ignoreCase = true) || existingUserApp?.isPending == true) {
            // Pending application card with real-time verification and approval
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFB74D))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF452408) else Color(0xFFFFF3E0)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = "Pending",
                                tint = if (isDark) Color(0xFFFBBF24) else Color(0xFFE65100),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Teacher Application: Under Review ⏳",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val appliedSubj = userTeacherRole?.effectiveApprovedSubject?.ifBlank { userTeacherRole?.subjects ?: "" } ?: (existingUserApp?.effectiveSubject ?: "Maths")
                            Text(
                                text = "Your application to teach $appliedSubj is under review by administrator. Only one application is permitted (1 subject per teacher). Teacher roles are never automatically granted.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { showTeacherAppDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("View Application Details", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        } else if (teacherStatus.equals("REJECTED", ignoreCase = true) || userTeacherRole?.status.equals("REJECTED", ignoreCase = true) || existingUserApp?.isRejected == true) {
            // Rejected application card - no re-apply
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Declined",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            val rejectedSubj = userTeacherRole?.effectiveApprovedSubject?.ifBlank { userTeacherRole?.subjects ?: "" } ?: (existingUserApp?.effectiveSubject ?: "")
                            Text(
                                text = "Teacher Application: Not Approved",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Your application to become a teacher${if (rejectedSubj.isNotBlank()) " for $rejectedSubj" else ""} was reviewed and was not approved. Teacher applications can only be submitted once for one subject per teacher.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        } else {
            // Become a Teacher Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.theme.LenoPrimaryLight)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = "Become a Teacher",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Apply to Become Teacher",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "One-time application • 1 subject per teacher",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = { showTeacherAppDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.LenoPrimary),
                        modifier = Modifier.testTag("profile_become_teacher_btn")
                    ) {
                        Text("Apply", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        // My Learning Section (shows all joined classes, Continue Learning resume card, streaks & certificates)
        Spacer(modifier = Modifier.height(20.dp))
        ProfileMyLearningSection(
            enrolledClasses = enrolledClasses,
            currentUserId = currentLearningUserId,
            continueLearningTarget = continueLearningTarget,
            studyStreak = learningStudyStreak,
            onResumeTarget = { target ->
                val targetCls = target.classItem
                val nextLes = target.nextLesson
                if (currentLearningUserId.isNotBlank()) {
                    LessonProgressManager.recordLastOpenedClass(
                        context = context,
                        userId = currentLearningUserId,
                        classId = targetCls.classId,
                        lessonId = nextLes?.lessonId.orEmpty()
                    )
                }
                if (nextLes != null) {
                    selectedLessonForView = Pair(nextLes, targetCls)
                } else {
                    selectedClassForGroupRoom = targetCls
                }
            },
            onOpenClassroom = { cls ->
                selectedClassForGroupRoom = cls
            },
            onOpenClassDetails = { cls ->
                selectedClassForDetail = cls
            },
            onOpenCertificate = { cls ->
                selectedClassForCertificate = cls
            },
            onBrowseClasses = onOpenClasses
        )

        Spacer(modifier = Modifier.height(20.dp))

        val bookmarkedLessonIds = remember(currentLearningUserId, updateTick) {
            if (currentLearningUserId.isNotBlank()) {
                LessonProgressManager.getBookmarkedLessonIds(context, currentLearningUserId)
            } else emptySet()
        }
        val bookmarkedLessons = remember(bookmarkedLessonIds, enrolledClasses, learningLessonsByClassId.toMap()) {
            val enrolledMap = enrolledClasses.associateBy { it.classId }
            learningLessonsByClassId.entries.flatMap { (cId, list) ->
                val cls = enrolledMap[cId] ?: return@flatMap emptyList()
                list.filter { it.lessonId in bookmarkedLessonIds }.map { it to cls }
            }
        }
        val savedCommunityPosts = remember(savedPostIds, allCommunityPosts, userProfilePosts) {
            (allCommunityPosts + userProfilePosts)
                .distinctBy { it.id }
                .filter { it.id in savedPostIds }
                .sortedByDescending { it.createdAt }
        }
        ProfileSavedItemsSection(
            bookmarkedLessons = bookmarkedLessons,
            savedPosts = savedCommunityPosts,
            onOpenLesson = { lesson, cls ->
                selectedLessonForView = Pair(lesson, cls)
            },
            onRemoveLessonBookmark = { lessonId ->
                if (currentLearningUserId.isNotBlank()) {
                    LessonProgressManager.toggleLessonBookmark(context, currentLearningUserId, lessonId)
                    Toast.makeText(context, "Removed from Saved", Toast.LENGTH_SHORT).show()
                }
            },
            onOpenSavedPost = { post ->
                viewModel.requestOpenCommunityPost(post.id)
            },
            onRemovePostBookmark = { postId ->
                viewModel.toggleSaveCommunityPost(postId)
                Toast.makeText(context, "Removed from Saved", Toast.LENGTH_SHORT).show()
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        ProfileMySchoolsSection(
            schools = schools,
            followedSchoolIds = followedSchoolIds,
            currentUserId = currentLearningUserId,
            onCreateSchool = { showCreateSchoolDialog = true },
            onOpenSchool = { school -> viewModel.openSchoolDetail(school.schoolId) },
            onBrowseSchools = { viewModel.requestOpenSchoolsDirectory() }
        )

        Spacer(modifier = Modifier.height(20.dp))

        // My Community Posts & Reposts Section
        val myProfileFeedEntries = remember(userProfilePosts, userProfileRepostedPosts) {
            val authored = userProfilePosts.map { post ->
                Triple("post_${post.id}", post, post.createdAt to (null as String?))
            }
            val reposted = userProfileRepostedPosts.map { (rep, post) ->
                Triple("repost_${rep.id}", post, rep.createdAt to ("You reposted" as String?))
            }
            (reposted + authored)
                .sortedByDescending { it.third.first }
                .distinctBy { it.second.id }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "COMMUNITY POSTS (${myProfileFeedEntries.size})",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (myProfileFeedEntries.size > 2) {
                TextButton(
                    onClick = { showAllMyPosts = !showAllMyPosts },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("profile_toggle_all_posts_btn")
                ) {
                    Text(
                        text = if (showAllMyPosts) "Show less" else "See all (${myProfileFeedEntries.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = LenoPrimary
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        if (myProfileFeedEntries.isEmpty()) {
            LenoSectionCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                        .testTag("profile_posts_empty"),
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
                        text = "Share updates, questions, and study notes in the Community tab.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val visibleEntries = if (showAllMyPosts) myProfileFeedEntries else myProfileFeedEntries.take(2)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_posts_list")
                ) {
                    visibleEntries.forEachIndexed { index, (_, post, meta) ->
                        val myUid = user?.userId ?: ""
                        val isPostOwner = myUid.isNotBlank() && post.authorId == myUid
                        com.example.ui.components.CommunityPostCard(
                            post = post,
                            isLiked = likedPostIds.contains(post.id),
                            isReposted = repostedPostIds.contains(post.id),
                            isSaved = savedPostIds.contains(post.id),
                            repostedByLabel = meta.second,
                            canDelete = isPostOwner || user?.isAdmin == true || user?.isOwner == true,
                            canEdit = isPostOwner,
                            authorOverride = usersMap[post.authorId] ?: user,
                            authorSolvedCount = helpfulSolutionsCounts[post.authorId] ?: 0,
                            knownUsernames = knownUsernames,
                            onAuthorClick = {},
                            onPostClick = { viewModel.openCommentsForPost(post.id) },
                            onLikeClick = { viewModel.toggleCommunityLike(post) },
                            onRepostClick = { viewModel.toggleCommunityRepost(post) },
                            onCommentClick = { viewModel.openCommentsForPost(post.id) },
                            onBookmarkClick = {
                                val savedNow = viewModel.toggleSaveCommunityPost(post.id)
                                Toast.makeText(
                                    context,
                                    if (savedNow) "Post saved to Profile" else "Removed from Saved",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onShareClick = {
                                val liveAuthor = usersMap[post.authorId] ?: user
                                com.example.ui.components.shareCommunityPost(
                                    context = context,
                                    post = post,
                                    authorNameOverride = liveAuthor?.displayName,
                                    authorUsernameOverride = liveAuthor?.username
                                )
                            },
                            onHashtagClick = { tag -> viewModel.openHashtagFeed(tag) },
                            onMentionClick = { username ->
                                viewModel.resolveUserIdForMention(
                                    username = username,
                                    mentionUids = post.mentionUids,
                                    mentionUsernames = post.mentionUsernames
                                ) { targetUid ->
                                    if (targetUid != null && targetUid != myUid) {
                                        onOpenProfile(targetUid)
                                    }
                                }
                            },
                            onImageClick = { url ->
                                communityImageToPreview = Pair(
                                    url,
                                    user?.displayName?.ifBlank { user.username } ?: post.authorName
                                )
                            },
                            onEditClick = { communityPostToEdit = post },
                            onDeleteClick = { communityPostToDelete = post },
                            onReportClick = { communityPostToReport = post },
                            showBottomDivider = index < visibleEntries.lastIndex
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "PROFILE DETAILS",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, bottom = 8.dp)
        )

        // Info details card - NO phone number
        LenoSectionCard {
            Column(modifier = Modifier.padding(16.dp)) {
                ProfileInfoRow(
                    icon = Icons.Default.Badge,
                    label = "Leno ID",
                    value = linoIdValue.ifBlank { "Not generated" },
                    onCopy = {
                        clipboardManager.setText(AnnotatedString(linoIdValue))
                        Toast.makeText(context, "Leno ID copied: $linoIdValue", Toast.LENGTH_SHORT).show()
                    }
                )
                Spacer(modifier = Modifier.height(14.dp))
                ProfileInfoRow(icon = Icons.Default.AlternateEmail, label = "Username", value = "@${user?.username ?: ""}")
                Spacer(modifier = Modifier.height(14.dp))
                ProfileInfoRow(icon = Icons.Default.Person, label = "Full Name", value = user?.displayName ?: "")
                Spacer(modifier = Modifier.height(14.dp))
                ProfileInfoRow(icon = Icons.Default.Info, label = "Status Message", value = user?.statusMessage ?: "Hey there! I am using Leno.")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "PREFERENCES & ALERTS",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, bottom = 8.dp)
        )

        LenoSectionCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenNotifications() }
                    .padding(16.dp)
                    .testTag("profile_notifications_card"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Notifications & Alerts",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Notifications & Alerts",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (totalAlertBadgeCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = com.example.ui.theme.LenoPrimary
                            ) {
                                Text(
                                    text = "$totalAlertBadgeCount new",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "View Community likes, comments, mentions, followers, and class alerts.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                thickness = 0.5.dp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSettings() }
                    .padding(16.dp)
                    .testTag("profile_settings_card"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "App Settings",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "App Settings & Preferences",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Theme mode, low-data saver, app security PIN, blocked users, and switch account.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "SECURITY & SUPPORT",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, bottom = 8.dp)
        )

        // Grouped Security & Support Section Card
        LenoSectionCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToProtectAccount() }
                    .padding(16.dp)
                    .testTag("profile_protect_account_card"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isProtected = user?.isAccountProtected == true
                val statusColor = if (isProtected) com.example.ui.theme.LenoSuccess else MaterialTheme.colorScheme.onPrimaryContainer
                val statusBgColor = if (isProtected) {
                    if (isDark) Color(0xFF064E3B) else com.example.ui.theme.LenoSuccessBg
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(statusBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isProtected) Icons.Default.CheckCircle else Icons.Default.Lock,
                        contentDescription = "Protect Your Account",
                        tint = statusColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Protect Your Account",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (isProtected) {
                            Text(
                                text = "Protected ✓",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Text(
                                text = "Recommended",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Add a recovery method so you can regain access to your Leno account if you forget your password.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                thickness = 0.5.dp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showContactSupportDialog = true }
                    .padding(16.dp)
                    .testTag("profile_contact_support_card"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.HeadsetMic,
                        contentDescription = "Contact Support",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Help & Contact Support",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "24/7 Desk",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Submit tickets, get help with teacher applications, classes, FAQs, or chat with official Leno support.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Account & Logout Card
        var showLogoutConfirmDialog by remember { mutableStateOf(false) }

        LenoSectionCard(
            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLogoutConfirmDialog = true }
                    .padding(16.dp)
                    .testTag("profile_logout_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Log Out",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = "Log Out",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "Sign out of your Leno account on this device",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (showLogoutConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showLogoutConfirmDialog = false },
                title = { Text("Log Out?") },
                text = { Text("Are you sure you want to log out of your Leno account?") },
                confirmButton = {
                    Button(
                        onClick = {
                            showLogoutConfirmDialog = false
                            viewModel.logout {
                                onLogout()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("confirm_logout_button")
                    ) {
                        Text("Log Out", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLogoutConfirmDialog = false }) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    } // end padded lower column
    }
}

    // Avatar Selection Options Dialog
    if (showAvatarOptionsDialog && user != null && user.userId != LenoRepository.OFFICIAL_LENO_ID) {
        AlertDialog(
            onDismissRequest = { showAvatarOptionsDialog = false },
            title = { Text("Profile Picture", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "View or update your Leno profile photo:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showAvatarOptionsDialog = false
                                showFullAvatarViewer = true
                            }
                            .testTag("view_full_avatar_option"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("View Full Photo", fontWeight = FontWeight.Bold)
                                Text("Zoom in or save to gallery", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showAvatarOptionsDialog = false
                                galleryLauncher.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            }
                            .testTag("upload_gallery_option"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Upload from Gallery", fontWeight = FontWeight.Bold)
                                Text("Pick any photo from your device", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showAvatarOptionsDialog = false
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                            .testTag("take_photo_option"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Take Photo", fontWeight = FontWeight.Bold)
                                Text("Use camera to snap a new photo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showAvatarOptionsDialog = false
                                showEditDialog = true
                            }
                            .testTag("edit_profile_dialog_option"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Edit Profile & Presets", fontWeight = FontWeight.Bold)
                                Text("Choose avatar presets or change bio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAvatarOptionsDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    // Edit Profile Modal Dialog
    if (showEditDialog && user != null && user.userId != LenoRepository.OFFICIAL_LENO_ID) {
        var editName by remember(user.userId, showEditDialog) { mutableStateOf(user.displayName) }
        var editUsername by remember(user.userId, showEditDialog) { mutableStateOf(user.username) }
        var editBio by remember(user.userId, showEditDialog) { mutableStateOf(user.bio) }
        var editStatus by remember(user.userId, showEditDialog) { mutableStateOf(user.statusMessage) }
        var editAvatarUrl by remember(user.userId, showEditDialog) { mutableStateOf(user.avatarUrl) }
        var editStateLocation by remember(user.userId, showEditDialog) { mutableStateOf(user.stateLocation) }
        var editStudyTrack by remember(user.userId, showEditDialog) { mutableStateOf(user.studyTrack) }
        var showStatePicker by remember { mutableStateOf(false) }
        var isSavingProfile by remember { mutableStateOf(false) }

        val dialogGalleryLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->
            if (uri != null) {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val photoFile = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
                    photoFile.outputStream().use { out ->
                        inputStream?.copyTo(out)
                    }
                    editAvatarUrl = photoFile.absolutePath
                } catch (e: Exception) {
                    editAvatarUrl = uri.toString()
                }
            }
        }

        val dialogCameraLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.TakePicturePreview()
        ) { bitmap: Bitmap? ->
            val photoPath = if (bitmap != null) {
                try {
                    val photoFile = File(context.filesDir, "profile_photo_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(photoFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                    }
                    photoFile.absolutePath
                } catch (e: Exception) {
                    editAvatarUrl
                }
            } else {
                editAvatarUrl
            }
            editAvatarUrl = photoPath
        }

        val dialogCameraPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                try {
                    dialogCameraLauncher.launch(null)
                } catch (_: Exception) {}
            }
        }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Profile Photo section with Gallery and Camera options
                    Text("Profile Photo", fontWeight = FontWeight.SemiBold)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                dialogGalleryLauncher.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("dialog_gallery_button")
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Gallery", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                        }

                        OutlinedButton(
                            onClick = { dialogCameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier.weight(1f).testTag("dialog_camera_button")
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Camera", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LenoAvatar(
                            avatarUrl = editAvatarUrl,
                            size = 56.dp,
                            isOfficial = false,
                            contentDescription = "Selected Avatar",
                            username = editUsername
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    editAvatarUrl.startsWith("preset:") -> "Preset style selected"
                                    editAvatarUrl.isNotBlank() -> "Photo selected"
                                    else -> "No custom photo set"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (editAvatarUrl.isNotBlank()) {
                                TextButton(
                                    onClick = { editAvatarUrl = "" },
                                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFDC2626))
                                ) {
                                    Text("Remove Photo", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Cross-device color avatar presets
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Or pick an avatar style",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(lenoAvatarPresets) { preset ->
                                val isSelected = editAvatarUrl == preset.id
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { editAvatarUrl = preset.id }
                                        .padding(3.dp)
                                        .testTag("avatar_preset_${preset.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    LenoAvatar(
                                        avatarUrl = preset.id,
                                        size = 42.dp,
                                        isOfficial = false,
                                        username = editUsername,
                                        contentDescription = "${preset.label} Avatar"
                                    )
                                }
                            }
                        }
                    }

                    // Display Name
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Display Name") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("edit_display_name_input")
                    )

                    // Username
                    OutlinedTextField(
                        value = editUsername,
                        onValueChange = { editUsername = it },
                        label = { Text("Username") },
                        leadingIcon = { Icon(Icons.Default.AlternateEmail, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("edit_username_input")
                    )

                    // Leno ID (Read-only with Copy button)
                    OutlinedTextField(
                        value = linoIdValue,
                        onValueChange = { /* Read only */ },
                        readOnly = true,
                        label = { Text("Leno ID") },
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(linoIdValue))
                                    Toast.makeText(context, "Leno ID copied: $linoIdValue", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.testTag("edit_profile_copy_lino_id")
                            ) {
                                Icon(
                                    Icons.Default.ContentCopy,
                                    contentDescription = "Copy Leno ID",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        supportingText = {
                            Text("Permanent & unique identity for Leno (Read-only)")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("edit_lino_id_field")
                    )

                    // Status Message
                    OutlinedTextField(
                        value = editStatus,
                        onValueChange = { editStatus = it },
                        label = { Text("Status Message") },
                        leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("edit_status_input")
                    )

                    // Bio
                    OutlinedTextField(
                        value = editBio,
                        onValueChange = { editBio = it },
                        label = { Text("Bio") },
                        modifier = Modifier.fillMaxWidth().testTag("edit_bio_input")
                    )

                    // Optional Nigerian State Picker
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showStatePicker = true }
                            .testTag("edit_state_picker_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "State (Optional)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = editStateLocation.ifBlank { "Select your Nigerian state" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (editStateLocation.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Choose State",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Optional Study Track / Focus Chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Study Track / Focus (Optional)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(NigeriaProfileOptions.STUDY_TRACKS) { track ->
                                val selected = editStudyTrack.equals(track, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        editStudyTrack = if (selected) "" else track
                                    },
                                    label = { Text(track, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LenoPrimary,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("study_track_chip_$track")
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSavingProfile = true
                        viewModel.updateProfile(
                            displayName = editName,
                            username = editUsername.trim().replace("@", ""),
                            bio = editBio,
                            avatarUrl = editAvatarUrl,
                            statusMessage = editStatus,
                            stateLocation = editStateLocation,
                            studyTrack = editStudyTrack
                        ) { result ->
                            isSavingProfile = false
                            if (result.isSuccess) {
                                Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                                showEditDialog = false
                            } else {
                                Toast.makeText(
                                    context,
                                    result.exceptionOrNull()?.message ?: "Failed to save profile changes.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    enabled = !isSavingProfile,
                    modifier = Modifier.testTag("save_profile_button")
                ) {
                    if (isSavingProfile) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Saving...")
                    } else {
                        Text("Save Changes")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditDialog = false },
                    enabled = !isSavingProfile
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )

        if (showStatePicker) {
            NigerianStatePickerDialog(
                selectedState = editStateLocation,
                onSelectState = { editStateLocation = it },
                onDismiss = { showStatePicker = false }
            )
        }
    }

    if (showAdminApplicationsDialog) {
        AdminTeacherApplicationsDialog(
            viewModel = viewModel,
            onDismiss = { showAdminApplicationsDialog = false }
        )
    }

    if (showTeacherAppDialog) {
        val existingApp = teacherApplications.firstOrNull { it.userId == currentUser?.userId }
        TeacherApplicationDialog(
            currentUser = currentUser,
            teacherRole = userTeacherRole,
            existingApplication = existingApp,
            onDismiss = { showTeacherAppDialog = false },
            onSubmit = { subject, level, qual, exp, intro, cert, sampleTeaching, agreed, onResult ->
                viewModel.submitTeacherApplication(
                    subject = subject,
                    teachingLevel = level,
                    educationQualification = qual,
                    teachingExperience = exp,
                    teacherIntro = intro,
                    certificateDocumentName = cert,
                    sampleTeachingInfo = sampleTeaching,
                    agreedToGuidelines = agreed
                ) { success, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    onResult(success, msg)
                    if (success) {
                        showTeacherAppDialog = false
                    }
                }
            }
        )
    }

    if (showCreateClassDialog && isTeacherProfile) {
        val approvedSubject = user?.effectiveSubject?.takeIf { it.isNotBlank() }
            ?: userTeacherRole?.effectiveApprovedSubject?.takeIf { it.isNotBlank() }
            ?: "Mathematics"
        CreateClassDialog(
            approvedSubject = approvedSubject,
            onDismiss = { showCreateClassDialog = false },
            onCreateClass = { title, subject, level, shortDesc, content, img, optImgs, vid, isPaid, price, sched, lType, status ->
                viewModel.createClass(
                    title = title,
                    subject = subject,
                    level = level,
                    shortDescription = shortDesc,
                    lessonContent = content,
                    imageUrl = img,
                    optionalImages = optImgs,
                    videoUrl = vid,
                    isPaid = isPaid,
                    price = price,
                    schedule = sched,
                    lessonType = lType,
                    status = status
                ) { success, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (showContactSupportDialog) {
        ContactSupportDialog(
            viewModel = viewModel,
            currentUser = currentUser,
            onDismiss = { showContactSupportDialog = false },
            onOpenSupportChat = { chatId ->
                showContactSupportDialog = false
                onOpenSupportChat(chatId)
            }
        )
    }

    selectedClassForDetail?.let { rawDetailClass ->
        val detailClass = createdClasses.find { it.classId == rawDetailClass.classId }
            ?: enrolledClasses.find { it.classId == rawDetailClass.classId }
            ?: rawDetailClass
        val isOwner = currentUser?.userId == detailClass.instructorUserId
        val isAdmin = currentUser?.isAdmin == true
        DisposableEffect(detailClass.classId) {
            viewModel.startClassroomListeners(detailClass.classId)
            onDispose {
                if (selectedClassForGroupRoom?.classId != detailClass.classId &&
                    selectedLessonForView?.second?.classId != detailClass.classId
                ) {
                    viewModel.stopClassroomListeners()
                }
            }
        }
        val classLessons by viewModel.getLessonsForClass(detailClass.classId).collectAsState(initial = emptyList<LessonEntity>())
        ClassDetailDialog(
            classItem = detailClass,
            isEnrolled = enrolledClasses.any { it.classId == detailClass.classId } || isOwner,
            isInstructor = isOwner,
            isAdmin = isAdmin,
            isAnotherTeacher = false,
            lessons = classLessons,
            currentUserId = currentUser?.userId ?: "",
            instructorAvatarUrl = usersMap[detailClass.instructorUserId]?.avatarUrl,
            onDismiss = { selectedClassForDetail = null },
            onEnterClassroom = {
                val targetClass = detailClass
                selectedClassForDetail = null
                selectedClassForGroupRoom = targetClass
            },
            onJoin = {
                val targetClass = detailClass
                selectedClassForDetail = null
                if (targetClass.isPaid && !targetClass.price.equals("FREE", ignoreCase = true)) {
                    classForPaymentCheckout = targetClass
                } else {
                    viewModel.enrollInClass(targetClass.classId, targetClass.instructorUserId) { success ->
                        if (success) {
                            joinedClassConfirmation = targetClass
                            Toast.makeText(context, "Successfully joined ${targetClass.title}! 🎉", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Could not join class. Please try again.", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            },
            onChatWithInstructor = {
                selectedClassForDetail = null
                onOpenChat(detailClass.instructorUserId)
            },
            onOpenLesson = { lesson ->
                selectedLessonForView = Pair(lesson, detailClass)
            },
            onAddLesson = {
                if (isOwner || isAdmin) {
                    classForAddingLesson = detailClass
                } else {
                    Toast.makeText(context, "Unauthorized: Only the creator of this class can add lessons.", Toast.LENGTH_SHORT).show()
                }
            },
            onOpenCertificate = { certClass ->
                selectedClassForCertificate = certClass
            },
            onEditClass = {
                val target = detailClass
                selectedClassForDetail = null
                classForEditing = target
            },
            onOpenInstructorProfile = {
                val targetUid = detailClass.instructorUserId
                if (targetUid.isNotBlank()) {
                    selectedClassForDetail = null
                    onOpenProfile(targetUid)
                }
            }
        )
    }

    classForPaymentCheckout?.let { payClass ->
        com.example.ui.components.PaymentCheckoutDialog(
            classItem = payClass,
            currentUser = currentUser,
            onDismiss = { classForPaymentCheckout = null },
            onMessageInstructor = {
                val instructorId = payClass.instructorUserId
                classForPaymentCheckout = null
                if (instructorId.isNotBlank()) {
                    onOpenChat(instructorId)
                }
            },
            onContactSupport = {
                classForPaymentCheckout = null
                showContactSupportDialog = true
            }
        )
    }

    joinedClassConfirmation?.let { joinedCls ->
        com.example.ui.components.JoinConfirmationDialog(
            classTitle = joinedCls.title,
            instructorName = joinedCls.instructorName,
            instructorLinoId = joinedCls.instructorLinoId,
            onDismiss = { joinedClassConfirmation = null },
            onGoToClass = {
                joinedClassConfirmation = null
                selectedClassForGroupRoom = joinedCls
            },
            onChatWithInstructor = {
                joinedClassConfirmation = null
                if (joinedCls.instructorUserId.isNotBlank()) {
                    onOpenChat(joinedCls.instructorUserId)
                }
            }
        )
    }

    selectedClassForGroupRoom?.let { rawGroupClass ->
        val groupClass = createdClasses.find { it.classId == rawGroupClass.classId }
            ?: enrolledClasses.find { it.classId == rawGroupClass.classId }
            ?: rawGroupClass
        val isInstructor = currentUser?.userId == groupClass.instructorUserId
        val isAdmin = currentUser?.isAdmin == true
        DisposableEffect(groupClass.classId) {
            viewModel.startClassroomListeners(groupClass.classId)
            onDispose {
                if (selectedClassForDetail?.classId != groupClass.classId &&
                    selectedLessonForView?.second?.classId != groupClass.classId
                ) {
                    viewModel.stopClassroomListeners()
                }
            }
        }
        val groupLessons by viewModel.getLessonsForClass(groupClass.classId).collectAsState(initial = emptyList<LessonEntity>())
        val groupQuestions by viewModel.getQuestionsForClass(groupClass.classId).collectAsState(initial = emptyList<ClassQuestionEntity>())
        val enrolledStudents by viewModel.getEnrolledStudentsForClass(groupClass.classId).collectAsState(initial = emptyList<UserEntity>())

        ClassRoomGroupDialog(
            classItem = groupClass,
            currentUser = currentUser,
            isInstructor = isInstructor,
            isAdmin = isAdmin,
            lessons = groupLessons,
            questions = groupQuestions,
            enrolledStudents = enrolledStudents,
            onAskQuestion = { qText, audioUrl, durationSec, sRole ->
                viewModel.askQuestionInClass(
                    classId = groupClass.classId,
                    questionText = qText,
                    audioUrl = audioUrl,
                    audioDurationSeconds = durationSec,
                    senderRole = sRole
                ) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onAnswerQuestion = { qId, ansText, audioUrl, durationSec ->
                viewModel.answerQuestionInClass(
                    classId = groupClass.classId,
                    questionId = qId,
                    answerText = ansText,
                    audioUrl = audioUrl,
                    audioDurationSeconds = durationSec
                ) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { selectedClassForGroupRoom = null },
            onChatWithInstructor = {
                selectedClassForGroupRoom = null
                onOpenChat(groupClass.instructorUserId)
            },
            onOpenLesson = { lesson ->
                selectedLessonForView = Pair(lesson, groupClass)
            },
            onAddLesson = {
                if (isInstructor || isAdmin) {
                    classForAddingLesson = groupClass
                } else {
                    Toast.makeText(context, "Unauthorized: Only the creator of this class can add lessons.", Toast.LENGTH_SHORT).show()
                }
            },
            onOpenCertificate = { certClass ->
                selectedClassForCertificate = certClass
            },
            viewModel = viewModel,
            onRemoveStudent = { sId, sName ->
                viewModel.removeStudentFromClass(groupClass.classId, sId, sName) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onAddStudent = { sId, sLinoId, sName ->
                viewModel.enrollStudentByTeacher(groupClass.classId, sId, sLinoId, sName) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onEditClass = {
                val target = groupClass
                selectedClassForGroupRoom = null
                classForEditing = target
            },
            seenByMap = lessonSeenByMap,
            onEditLesson = { targetLesson ->
                if (isInstructor || isAdmin) {
                    lessonForEditing = Pair(groupClass, targetLesson)
                }
            },
            onDeleteLesson = { targetLesson ->
                if (isInstructor || isAdmin) {
                    lessonToDelete = Pair(groupClass, targetLesson)
                }
            },
            onOpenProfile = { uid ->
                if (uid.isNotBlank()) {
                    selectedClassForGroupRoom = null
                    onOpenProfile(uid)
                }
            }
        )
    }

    classForAddingLesson?.let { cls ->
        val isOwner = cls.instructorUserId == (currentUser?.userId ?: "")
        val isAdmin = currentUser?.isAdmin == true
        if (!isOwner && !isAdmin) {
            classForAddingLesson = null
            Toast.makeText(context, "Unauthorized: Teachers cannot add lessons to another teacher's class.", Toast.LENGTH_SHORT).show()
        } else {
            val clsLessons by viewModel.getLessonsForClass(cls.classId).collectAsState(initial = emptyList<LessonEntity>())
            val existingModules = remember(clsLessons) {
                val bracketRegex = Regex("""^\[([^\]]+)]\s*""")
                clsLessons.mapNotNull { bracketRegex.find(it.summary.trim())?.groupValues?.getOrNull(1)?.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
            }
            AddLessonDialog(
                classId = cls.classId,
                classTitle = cls.title,
                existingModules = existingModules,
                onDismiss = { classForAddingLesson = null },
                onSubmitLesson = { title, content, summary, onResult ->
                    viewModel.addLessonToClass(cls.classId, title, content, summary) { success, msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        onResult(success, msg)
                    }
                }
            )
        }
    }

    lessonForEditing?.let { (cls, targetLesson) ->
        val isOwner = cls.instructorUserId == (currentUser?.userId ?: "")
        val isAdmin = currentUser?.isAdmin == true
        if (!isOwner && !isAdmin) {
            lessonForEditing = null
            Toast.makeText(context, "Unauthorized: Only the creator of this class can edit lessons.", Toast.LENGTH_SHORT).show()
        } else {
            val clsLessons by viewModel.getLessonsForClass(cls.classId).collectAsState(initial = emptyList<LessonEntity>())
            val existingModules = remember(clsLessons) {
                val bracketRegex = Regex("""^\[([^\]]+)]\s*""")
                clsLessons.mapNotNull { bracketRegex.find(it.summary.trim())?.groupValues?.getOrNull(1)?.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
            }
            AddLessonDialog(
                classId = cls.classId,
                classTitle = cls.title,
                initialLesson = targetLesson,
                existingModules = existingModules,
                onDismiss = { lessonForEditing = null },
                onSubmitLesson = { title, content, summary, onResult ->
                    viewModel.updateLessonInClass(cls.classId, targetLesson.lessonId, title, content, summary) { success, msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        onResult(success, msg)
                    }
                }
            )
        }
    }

    lessonToDelete?.let { (cls, targetLesson) ->
        AlertDialog(
            onDismissRequest = { lessonToDelete = null },
            title = { Text("Delete Lesson?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Remove \"${targetLesson.title}\" from ${cls.title}? Students will no longer see it.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        lessonToDelete = null
                        viewModel.deleteLessonFromClass(cls.classId, targetLesson.lessonId) { _, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { lessonToDelete = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    classForEditing?.let { editClass ->
        val isOwner = editClass.instructorUserId == (currentUser?.userId ?: "")
        val isAdmin = currentUser?.isAdmin == true
        if (!isOwner && !isAdmin) {
            classForEditing = null
            Toast.makeText(context, "Unauthorized: Only the teacher who published this class can edit it.", Toast.LENGTH_SHORT).show()
        } else {
            EditClassDialog(
                classItem = editClass,
                onDismiss = { classForEditing = null },
                onUpdateClass = { title, desc, level, isPaid, price, sched, type, status, img, vid ->
                    viewModel.updateClass(
                        classId = editClass.classId,
                        title = title,
                        shortDescription = desc,
                        level = level,
                        isPaid = isPaid,
                        price = price,
                        schedule = sched,
                        lessonType = type,
                        status = status,
                        imageUrl = img,
                        videoUrl = vid
                    ) { success, msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        if (success) {
                            classForEditing = null
                        }
                    }
                }
            )
        }
    }

    selectedLessonForView?.let { (lesson, rawParentClass) ->
        val parentClass = createdClasses.find { it.classId == rawParentClass.classId }
            ?: enrolledClasses.find { it.classId == rawParentClass.classId }
            ?: rawParentClass
        DisposableEffect(parentClass.classId) {
            viewModel.startClassroomListeners(parentClass.classId)
            onDispose {
                if (selectedClassForDetail?.classId != parentClass.classId &&
                    selectedClassForGroupRoom?.classId != parentClass.classId
                ) {
                    viewModel.stopClassroomListeners()
                }
            }
        }
        val parentLessons by viewModel.getLessonsForClass(parentClass.classId).collectAsState(initial = emptyList<LessonEntity>())
        LessonViewerDialog(
            lesson = lesson,
            parentClass = parentClass,
            currentUserId = currentUser?.userId ?: "",
            allLessons = parentLessons,
            onSelectLesson = { targetLesson ->
                selectedLessonForView = Pair(targetLesson, parentClass)
            },
            onMarkLessonSeen = { viewedLesson ->
                viewModel.markLessonSeen(context, parentClass.classId, viewedLesson.lessonId)
            },
            onDismiss = { selectedLessonForView = null },
            onAskTeacherInChat = { formulaQuote ->
                selectedLessonForView = null
                if (!formulaQuote.isNullOrBlank()) {
                    viewModel.sendMessage(
                        receiverId = parentClass.instructorUserId,
                        text = formulaQuote
                    )
                }
                onOpenChat(parentClass.instructorUserId)
            }
        )
    }

    selectedClassForCertificate?.let { certClass ->
        val studentName = user?.displayName?.ifBlank { user.username } ?: "Leno Student"
        CourseCertificateDialog(
            classItem = certClass,
            studentName = studentName,
            studentUserId = user?.userId ?: "",
            onDismiss = { selectedClassForCertificate = null }
        )
    }

    if (showFullAvatarViewer && user != null) {
        val isOfficialAccount = user.userId == LenoRepository.OFFICIAL_LENO_ID || user.username.equals("leno", ignoreCase = true)
        FullScreenImageViewerDialog(
            imageUrl = if (isOfficialAccount) null else user.avatarUrl,
            drawableResId = if (isOfficialAccount) com.example.R.drawable.ic_official_leno_avatar else null,
            title = user.displayName.ifBlank { user.username },
            subtitle = "@${user.username}",
            usernameFallback = user.username,
            allowSave = isOfficialAccount || !user.avatarUrl.isNullOrBlank(),
            saveFilePrefix = "Leno_Profile_${user.username.ifBlank { user.userId }}",
            onDismiss = { showFullAvatarViewer = false }
        )
    }

    followSheetInitialTab?.let { initTab ->
        user?.let { curr ->
            val myFollowingIds = remember(myFollowing) { myFollowing.map { it.followedId }.toSet() }
            val myFollowerIds = remember(myFollowers) { myFollowers.map { it.followerId }.toSet() }
            FollowersFollowingBottomSheet(
                titleName = curr.displayName.ifBlank { curr.username },
                initialTab = initTab,
                followers = myFollowers,
                following = myFollowing,
                currentUserId = curr.userId,
                myFollowingIds = myFollowingIds,
                myFollowerIds = myFollowerIds,
                usersMap = usersMap,
                onDismiss = { followSheetInitialTab = null },
                onOpenProfile = onOpenProfile,
                onToggleFollow = { target ->
                    viewModel.toggleFollowUser(target) { _, msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }

    val activeProfilePost = activeCommentsPostId?.let { cid ->
        userProfilePosts.firstOrNull { it.id == cid }
            ?: userProfileRepostedPosts.firstOrNull { it.second.id == cid }?.second
    }
    if (activeProfilePost != null) {
        val activeAuthor = usersMap[activeProfilePost.authorId] ?: currentUser
        val activeRepostLabel = if (userProfileRepostedPosts.any { it.second.id == activeProfilePost.id }) {
            "You reposted"
        } else {
            null
        }
        com.example.ui.components.CommunityCommentsSheet(
            post = activeProfilePost,
            comments = activePostComments,
            currentUser = currentUser,
            registeredUsers = registeredUsers,
            knownUsernames = knownUsernames,
            usersMap = usersMap,
            helpfulSolutionsCounts = helpfulSolutionsCounts,
            isLiked = likedPostIds.contains(activeProfilePost.id),
            isReposted = repostedPostIds.contains(activeProfilePost.id),
            repostedByLabel = activeRepostLabel,
            onLikeClick = { viewModel.toggleCommunityLike(activeProfilePost) },
            onRepostClick = { viewModel.toggleCommunityRepost(activeProfilePost) },
            onShareClick = {
                com.example.ui.components.shareCommunityPost(
                    context = context,
                    post = activeProfilePost,
                    authorNameOverride = activeAuthor?.displayName,
                    authorUsernameOverride = activeAuthor?.username
                )
            },
            onImageClick = { img ->
                communityImageToPreview = Pair(
                    img,
                    activeAuthor?.displayName?.ifBlank { activeAuthor.username } ?: activeProfilePost.authorName
                )
            },
            onMarkSolution = { comment ->
                viewModel.markCommentAsAcceptedSolution(activeProfilePost, comment) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onClearSolution = {
                viewModel.clearAcceptedSolution(activeProfilePost) { _, msg ->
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
                if (uid.isNotBlank() && uid != currentUser?.userId) {
                    onOpenProfile(uid)
                }
            },
            onHashtagClick = { tag ->
                viewModel.closeCommentsSheet()
                viewModel.openHashtagFeed(tag)
            },
            onMentionClick = { username, uUids, uNames ->
                viewModel.resolveUserIdForMention(
                    username = username,
                    mentionUids = uUids,
                    mentionUsernames = uNames
                ) { targetUid ->
                    if (targetUid != null && targetUid != currentUser?.userId) {
                        viewModel.closeCommentsSheet()
                        onOpenProfile(targetUid)
                    }
                }
            },
            onSendComment = { text, replyTo, onDone ->
                viewModel.addCommunityComment(activeProfilePost, text, replyTo, onDone)
            },
            onDeleteComment = { comment ->
                viewModel.deleteCommunityComment(activeProfilePost.id, comment.id) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    communityPostToEdit?.let { editing ->
        com.example.ui.components.CommunityComposerDialog(
            currentUser = currentUser,
            registeredUsers = registeredUsers,
            editingPost = editing,
            onDismiss = { communityPostToEdit = null },
            onPublish = { text, _, postType, helpTopic, _, onDone ->
                viewModel.editCommunityPost(editing, text, postType, helpTopic) { ok, msg ->
                    if (ok) communityPostToEdit = null
                    onDone(ok, msg)
                }
            }
        )
    }

    communityPostToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { communityPostToDelete = null },
            title = { Text("Delete Post?", fontWeight = FontWeight.Bold) },
            text = { Text("This post and its comments will be permanently removed from Leno Community.") },
            confirmButton = {
                Button(
                    onClick = {
                        val removing = target
                        communityPostToDelete = null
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
                TextButton(onClick = { communityPostToDelete = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    communityPostToReport?.let { target ->
        com.example.ui.components.CommunityReportDialog(
            onDismiss = { communityPostToReport = null },
            onSubmit = { reason ->
                val reporting = target
                communityPostToReport = null
                viewModel.reportCommunityPost(reporting, reason) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    communityImageToPreview?.let { (url, authorName) ->
        FullScreenImageViewerDialog(
            imageUrl = url,
            title = authorName,
            subtitle = "Leno Community Photo",
            saveFilePrefix = "Leno_Community",
            onDismiss = { communityImageToPreview = null }
        )
    }

    if (showCreateSchoolDialog) {
        CreateOrEditSchoolDialog(
            onDismiss = { showCreateSchoolDialog = false },
            onSave = { name, desc, cat, stateLoc, city, uri, fallback, notice, onDone ->
                viewModel.createSchool(
                    name = name,
                    description = desc,
                    category = cat,
                    stateLocation = stateLoc,
                    city = city,
                    avatarUri = uri,
                    fallbackAvatarUrl = fallback,
                    pinnedNotice = notice,
                    context = context
                ) { ok, msg, created ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    onDone(ok, msg)
                    if (ok && created != null) {
                        viewModel.openSchoolDetail(created.schoolId)
                    }
                }
            }
        )
    }

    val activeSchool = remember(activeSchoolId, schools) {
        activeSchoolId?.let { id -> schools.firstOrNull { it.schoolId == id } }
    }
    if (activeSchool != null) {
        SchoolDetailDialog(
            school = activeSchool,
            viewModel = viewModel,
            registeredUsers = registeredUsers,
            onOpenProfile = { uid ->
                viewModel.closeSchoolDetail()
                onOpenProfile(uid)
            },
            onOpenChat = { uid ->
                viewModel.closeSchoolDetail()
                onOpenChat(uid)
            },
            onDismiss = { viewModel.closeSchoolDetail() }
        )
    }
}

@Composable
fun ProfileInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onCopy: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
        }
        if (onCopy != null) {
            IconButton(
                onClick = onCopy,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Default.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
