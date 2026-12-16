package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.entity.ClassEntity
import com.example.data.entity.LessonEntity
import com.example.data.entity.UserEntity
import com.example.data.model.School
import com.example.data.model.SchoolComment
import com.example.data.model.SchoolPost
import com.example.data.model.SchoolShareHelper
import com.example.ui.theme.LenoMonoFont
import com.example.ui.theme.LenoPostLikeActive
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryVeryLight
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.util.LessonProgressManager
import com.example.util.TimeUtils
import com.example.viewmodel.LenoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchoolDetailDialog(
    school: School,
    viewModel: LenoViewModel,
    registeredUsers: List<UserEntity>,
    onOpenProfile: (String) -> Unit,
    onOpenChat: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val isDark = LocalLenoDarkTheme.current

    val currentUser by viewModel.currentUser.collectAsState()
    val followedSchoolIds by viewModel.followedSchoolIds.collectAsState()
    val schoolPosts by viewModel.activeSchoolPosts.collectAsState()
    val likedPostIds by viewModel.likedSchoolPostIds.collectAsState()
    val activeCommentsPostId by viewModel.activeSchoolCommentsPostId.collectAsState()
    val activeComments by viewModel.activeSchoolComments.collectAsState()
    val publishedClasses by viewModel.publishedClasses.collectAsState()
    val enrolledClasses by viewModel.currentUserEnrolledClasses.collectAsState()

    val usersMap = remember(registeredUsers, currentUser) {
        (registeredUsers + listOfNotNull(currentUser))
            .distinctBy { it.userId }
            .associateBy { it.userId }
    }

    val currentUserId = currentUser?.userId ?: ""
    val isOwner = currentUserId.isNotBlank() && (school.ownerId == currentUserId || currentUser?.isAdmin == true || currentUser?.isOwner == true)
    val isStaff = school.isStaff(currentUserId) || currentUser?.isAdmin == true || currentUser?.isOwner == true
    val isFollowing = followedSchoolIds.contains(school.schoolId)
    val schoolCode = remember(school.schoolId, school.schoolCode) {
        school.schoolCode.ifBlank { SchoolShareHelper.formatSchoolCode(school.schoolId) }
    }

    val staffIds = remember(school.ownerId, school.teacherIds) {
        (listOf(school.ownerId) + school.teacherIds).filter { it.isNotBlank() }.toSet()
    }
    val schoolClasses = remember(publishedClasses, staffIds) {
        publishedClasses.filter { it.instructorUserId in staffIds }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditSchoolDialog by remember { mutableStateOf(false) }
    var showDeleteSchoolConfirm by remember { mutableStateOf(false) }
    var showAddTeacherDialog by remember { mutableStateOf(false) }
    var showPostComposer by remember { mutableStateOf(false) }
    var schoolToReport by remember { mutableStateOf(false) }
    var postToDelete by remember { mutableStateOf<SchoolPost?>(null) }
    var imageToPreview by remember { mutableStateOf<Pair<String, String>?>(null) }
    var selectedClassForDetail by remember { mutableStateOf<ClassEntity?>(null) }
    var selectedLessonForView by remember { mutableStateOf<Pair<LessonEntity, ClassEntity>?>(null) }
    var classForPaymentCheckout by remember { mutableStateOf<ClassEntity?>(null) }

    LaunchedEffect(school.schoolId) {
        viewModel.openSchoolDetail(school.schoolId)
    }

    BackHandler {
        viewModel.closeSchoolDetail()
        onDismiss()
    }

    Dialog(
        onDismissRequest = {
            viewModel.closeSchoolDetail()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            viewModel.closeSchoolDetail()
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("school_detail_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = school.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (school.isVerified) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Default.Verified, contentDescription = "Verified", tint = LenoPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = "$schoolCode • ${school.locationLabel()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { SchoolShareHelper.shareSchoolInvite(context, school) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("school_detail_share_btn")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share School Invite")
                    }
                    if (!isOwner) {
                        IconButton(
                            onClick = { schoolToReport = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("school_detail_report_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Flag,
                                contentDescription = "Report ${school.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (isOwner) {
                        IconButton(
                            onClick = { showEditSchoolDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("school_detail_edit_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit School")
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Tabs
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = LenoPrimary,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = LenoPrimary
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Updates (${schoolPosts.size})", fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                        modifier = Modifier.testTag("school_tab_updates")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Classes (${schoolClasses.size})", fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                        modifier = Modifier.testTag("school_tab_classes")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Teachers (${staffIds.size})", fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                        modifier = Modifier.testTag("school_tab_teachers")
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header Summary Banner (shown on Updates tab for compact immersion)
                    if (selectedTab == 0) {
                        item(key = "school_hero_card") {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        SchoolAvatarBadge(
                                            avatarUrl = school.avatarUrl,
                                            schoolName = school.name,
                                            size = 56.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Public,
                                                        contentDescription = null,
                                                        tint = LenoPrimary,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = "PUBLIC",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = LenoPrimary,
                                                        letterSpacing = 0.6.sp
                                                    )
                                                }
                                                if (school.category.isNotBlank()) {
                                                    Text(
                                                        text = "• ${school.category.uppercase()}",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        letterSpacing = 0.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Text(
                                                text = school.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(13.dp))
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = school.locationLabel(),
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (isFollowing) {
                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.toggleFollowSchool(school) { _, msg ->
                                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                shape = RoundedCornerShape(50),
                                                border = BorderStroke(1.dp, LenoPrimary),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("school_detail_follow_btn")
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Following", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LenoPrimary)
                                            }
                                        } else {
                                            Button(
                                                onClick = {
                                                    viewModel.toggleFollowSchool(school) { _, msg ->
                                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("school_detail_follow_btn")
                                            ) {
                                                Text("Follow", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            }
                                        }
                                    }

                                    if (school.description.isNotBlank()) {
                                        Text(
                                            text = school.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 18.sp
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SchoolStatPill(label = "Followers", value = school.followerCount.toString(), modifier = Modifier.weight(1f))
                                        SchoolStatPill(label = "Teachers", value = staffIds.size.toString(), modifier = Modifier.weight(1f))
                                        SchoolStatPill(label = "Classes", value = schoolClasses.size.toString(), modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        if (school.pinnedNotice.isNotBlank()) {
                            item(key = "school_pinned_notice") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isDark) LenoPrimary.copy(alpha = 0.18f) else LenoPrimaryVeryLight,
                                    border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Campaign,
                                            contentDescription = "Pinned Notice",
                                            tint = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "Pinned Notice",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark
                                            )
                                            Text(
                                                text = school.pinnedNotice,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isStaff) {
                            item(key = "school_staff_post_prompt") {
                                Button(
                                    onClick = { showPostComposer = true },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("school_post_update_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Post School Update", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }

                        if (schoolPosts.isEmpty()) {
                            item(key = "school_posts_empty") {
                                LenoEmptyState(
                                    icon = Icons.Default.Campaign,
                                    title = "No updates yet",
                                    subtitle = if (isStaff) {
                                        "Share announcements, exam timetables, or school news with your students and followers."
                                    } else {
                                        "Follow this school to keep up when the owner or teachers post announcements."
                                    }
                                )
                            }
                        } else {
                            items(schoolPosts, key = { it.id }) { post ->
                                val liveAuthor = usersMap[post.authorId]
                                SchoolPostCard(
                                    post = post,
                                    authorName = liveAuthor?.displayName?.ifBlank { null } ?: post.authorName,
                                    authorUsername = liveAuthor?.username?.ifBlank { null } ?: post.authorUsername,
                                    authorAvatarUrl = liveAuthor?.avatarUrl?.ifBlank { null } ?: post.authorAvatarUrl,
                                    isLiked = likedPostIds.contains(post.id),
                                    canDelete = currentUserId.isNotBlank() && (post.authorId == currentUserId || isOwner),
                                    onAuthorClick = { if (post.authorId.isNotBlank()) onOpenProfile(post.authorId) },
                                    onLikeClick = { viewModel.toggleSchoolPostLike(school.schoolId, post) },
                                    onCommentClick = { viewModel.openSchoolPostComments(school.schoolId, post.id) },
                                    onDeleteClick = { postToDelete = post },
                                    onImageClick = { img ->
                                        imageToPreview = img to (liveAuthor?.displayName?.ifBlank { null } ?: post.authorName)
                                    }
                                )
                            }
                        }
                    } else if (selectedTab == 1) {
                        if (schoolClasses.isEmpty()) {
                            item(key = "school_classes_empty") {
                                LenoEmptyState(
                                    icon = Icons.Default.School,
                                    title = "No classes published yet",
                                    subtitle = "Classes published by the school owner or assigned teachers automatically appear here."
                                )
                            }
                        } else {
                            items(schoolClasses, key = { it.classId }) { cls ->
                                val instructor = usersMap[cls.instructorUserId]
                                val isEnrolled = enrolledClasses.any { it.classId == cls.classId }
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedClassForDetail = cls }
                                        .testTag("school_class_card_${cls.classId}"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = cls.subject.uppercase(),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = LenoPrimary
                                            )
                                            val formattedPrice = cls.price.trim().let { raw ->
                                                when {
                                                    raw.isBlank() || raw.equals("Free", ignoreCase = true) -> "Paid"
                                                    raw.startsWith("₦") -> raw
                                                    raw.any { it.isDigit() } -> "₦$raw"
                                                    else -> raw
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (isEnrolled) LenoPrimary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = if (isEnrolled) "Joined ✓" else if (cls.isPaid) formattedPrice else "Free",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isEnrolled) LenoPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = cls.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Instructor: ${instructor?.displayName?.ifBlank { instructor.username } ?: cls.instructorName} • ${cls.enrolledStudentsCount} students",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Teachers & Info Tab
                        item(key = "school_code_card") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "SCHOOL INVITE CODE",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            letterSpacing = 0.6.sp
                                        )
                                        Text(
                                            text = schoolCode,
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = LenoMonoFont
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(schoolCode))
                                            Toast.makeText(context, "Copied $schoolCode", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy School Code", tint = LenoPrimary)
                                    }
                                }
                            }
                        }

                        item(key = "school_owner_header") {
                            Text(
                                text = "SCHOOL OWNER",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }

                        item(key = "school_owner_card") {
                            val ownerUser = usersMap[school.ownerId]
                            SchoolStaffMemberRow(
                                userId = school.ownerId,
                                displayName = ownerUser?.displayName?.ifBlank { null } ?: school.ownerName,
                                username = ownerUser?.username?.ifBlank { null } ?: school.ownerUsername,
                                avatarUrl = ownerUser?.avatarUrl.orEmpty(),
                                roleLabel = "Owner",
                                canRemove = false,
                                onOpenProfile = { onOpenProfile(school.ownerId) },
                                onRemove = {}
                            )
                        }

                        item(key = "school_teachers_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SCHOOL TEACHERS (${school.teacherIds.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                if (isOwner) {
                                    TextButton(
                                        onClick = { showAddTeacherDialog = true },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("school_add_teacher_btn")
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add Teacher", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LenoPrimary)
                                    }
                                }
                            }
                        }

                        if (school.teacherIds.isEmpty()) {
                            item(key = "school_teachers_empty") {
                                Text(
                                    text = if (isOwner) {
                                        "No additional teachers assigned yet. Tap \"Add Teacher\" so colleagues can post updates and share classes in your school."
                                    } else {
                                        "No additional teachers listed yet."
                                    },
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        } else {
                            items(school.teacherIds, key = { "staff_$it" }) { teacherId ->
                                val teacherUser = usersMap[teacherId]
                                SchoolStaffMemberRow(
                                    userId = teacherId,
                                    displayName = teacherUser?.displayName?.ifBlank { null } ?: teacherUser?.username ?: "Leno Teacher",
                                    username = teacherUser?.username ?: teacherId.take(10),
                                    avatarUrl = teacherUser?.avatarUrl.orEmpty(),
                                    roleLabel = "Teacher",
                                    canRemove = isOwner,
                                    onOpenProfile = { onOpenProfile(teacherId) },
                                    onRemove = {
                                        val nextTeachers = school.teacherIds.filterNot { it == teacherId }
                                        viewModel.updateSchoolTeachers(school, nextTeachers) { _, msg ->
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                        }

                        if (isOwner) {
                            item(key = "school_delete_zone") {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { showDeleteSchoolConfirm = true },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("school_delete_btn")
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Delete School", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPostComposer) {
        SchoolPostComposerDialog(
            schoolName = school.name,
            onDismiss = { showPostComposer = false },
            onPublish = { text, imageUri, shareToCommunity, onDone ->
                viewModel.createSchoolPost(school, text, imageUri, shareToCommunity, context) { ok, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    onDone(ok, msg)
                }
            }
        )
    }

    if (showEditSchoolDialog) {
        CreateOrEditSchoolDialog(
            editingSchool = school,
            onDismiss = { showEditSchoolDialog = false },
            onSave = { name, desc, cat, stateLoc, city, uri, fallback, notice, onDone ->
                viewModel.updateSchool(
                    school = school,
                    name = name,
                    description = desc,
                    category = cat,
                    stateLocation = stateLoc,
                    city = city,
                    avatarUri = uri,
                    fallbackAvatarUrl = fallback,
                    pinnedNotice = notice,
                    context = context
                ) { ok, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    onDone(ok, msg)
                }
            }
        )
    }

    if (showAddTeacherDialog) {
        AddSchoolTeacherDialog(
            candidates = registeredUsers.filter { it.userId != school.ownerId && it.userId !in school.teacherIds },
            onDismiss = { showAddTeacherDialog = false },
            onSelectUser = { chosen ->
                showAddTeacherDialog = false
                val updatedList = (school.teacherIds + chosen.userId).distinct()
                viewModel.updateSchoolTeachers(school, updatedList) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (showDeleteSchoolConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteSchoolConfirm = false },
            title = { Text("Delete ${school.name}?", fontWeight = FontWeight.Bold) },
            text = { Text("This will remove the school directory listing and updates.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteSchoolConfirm = false
                        viewModel.deleteSchool(school) { ok, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            if (ok) onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteSchoolConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (schoolToReport) {
        CommunityReportDialog(
            title = "Report Public School",
            subtitle = "Help keep Leno's public schools directory safe and accurate.",
            onDismiss = { schoolToReport = false },
            onSubmit = { reason ->
                schoolToReport = false
                viewModel.reportSchool(school, reason) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    postToDelete?.let { targetPost ->
        AlertDialog(
            onDismissRequest = { postToDelete = null },
            title = { Text("Delete Update?", fontWeight = FontWeight.Bold) },
            text = { Text("This announcement will be removed from ${school.name}.") },
            confirmButton = {
                Button(
                    onClick = {
                        val removing = targetPost
                        postToDelete = null
                        viewModel.deleteSchoolPost(school, removing) { _, msg ->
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
                    Text("Cancel")
                }
            }
        )
    }

    val activeCommentsPost = activeCommentsPostId?.let { pid -> schoolPosts.firstOrNull { it.id == pid } }
    if (activeCommentsPost != null) {
        SchoolCommentsBottomSheet(
            post = activeCommentsPost,
            comments = activeComments,
            currentUserId = currentUserId,
            isSchoolOwner = isOwner,
            usersMap = usersMap,
            onDismiss = { viewModel.closeSchoolPostComments() },
            onAuthorClick = { uid ->
                viewModel.closeSchoolPostComments()
                onOpenProfile(uid)
            },
            onSendComment = { text, onDone ->
                viewModel.addSchoolComment(school, activeCommentsPost, text) { ok, msg ->
                    if (!ok) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    onDone(ok)
                }
            },
            onDeleteComment = { comment ->
                viewModel.deleteSchoolComment(school, activeCommentsPost.id, comment) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    imageToPreview?.let { (url, authorName) ->
        FullScreenImageViewerDialog(
            imageUrl = url,
            title = authorName,
            subtitle = school.name,
            saveFilePrefix = "Leno_School",
            onDismiss = { imageToPreview = null }
        )
    }

    selectedClassForDetail?.let { detailClass ->
        val classLessons by viewModel.getLessonsForClass(detailClass.classId).collectAsState(initial = emptyList())
        val isClassOwner = detailClass.instructorUserId == currentUserId
        val isEnrolled = enrolledClasses.any { it.classId == detailClass.classId } || isClassOwner
        ClassDetailDialog(
            classItem = detailClass,
            isEnrolled = isEnrolled,
            isInstructor = isClassOwner,
            isAdmin = currentUser?.isAdmin == true || currentUser?.isOwner == true,
            isAnotherTeacher = false,
            lessons = classLessons,
            currentUserId = currentUserId,
            instructorAvatarUrl = usersMap[detailClass.instructorUserId]?.avatarUrl,
            onDismiss = { selectedClassForDetail = null },
            onJoin = {
                if (detailClass.isPaid && !detailClass.price.equals("FREE", ignoreCase = true)) {
                    selectedClassForDetail = null
                    classForPaymentCheckout = detailClass
                } else {
                    viewModel.enrollInClass(detailClass.classId, detailClass.instructorUserId) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "Joined ${detailClass.title}" else "Could not join class.",
                            Toast.LENGTH_SHORT
                        ).show()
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
            onOpenInstructorProfile = {
                selectedClassForDetail = null
                onOpenProfile(detailClass.instructorUserId)
            }
        )
    }

    selectedLessonForView?.let { (lesson, parentClass) ->
        val parentLessons by viewModel.getLessonsForClass(parentClass.classId).collectAsState(initial = emptyList())
        LessonViewerDialog(
            lesson = lesson,
            parentClass = parentClass,
            currentUserId = currentUserId,
            allLessons = parentLessons,
            onSelectLesson = { next -> selectedLessonForView = Pair(next, parentClass) },
            onMarkLessonSeen = { viewed -> viewModel.markLessonSeen(context, parentClass.classId, viewed.lessonId) },
            onDismiss = { selectedLessonForView = null },
            onAskTeacherInChat = { quote ->
                selectedLessonForView = null
                if (!quote.isNullOrBlank()) {
                    viewModel.sendMessage(receiverId = parentClass.instructorUserId, text = quote)
                }
                onOpenChat(parentClass.instructorUserId)
            }
        )
    }

    classForPaymentCheckout?.let { paidClass ->
        val instructorRole by viewModel.getTeacherRole(paidClass.instructorUserId).collectAsState(initial = null)
        PaymentCheckoutDialog(
            classItem = paidClass,
            currentUser = currentUser,
            instructorTeacherRole = instructorRole,
            onDismiss = { classForPaymentCheckout = null },
            onMessageInstructor = {
                val targetId = paidClass.instructorUserId
                classForPaymentCheckout = null
                if (targetId.isNotBlank()) {
                    if (targetId != currentUserId) {
                        val classCode = LessonProgressManager.formatClassCode(paidClass.classId)
                        val studentLinoId = currentUser?.let { it.linoId.ifBlank { it.userId } } ?: currentUserId
                        val priceLabel = paidClass.price.ifBlank { "Paid Course" }
                        val inquiryMessage = buildString {
                            append("📚 Enrollment Inquiry: ${paidClass.title} ($classCode)\n")
                            append("Fee: $priceLabel\n")
                            if (studentLinoId.isNotBlank()) {
                                append("My Leno ID: $studentLinoId\n")
                            }
                            append("Hi ${paidClass.instructorName.ifBlank { "Teacher" }}, I would like to enroll in this class. Please confirm seat availability and next steps.")
                        }
                        viewModel.sendMessage(
                            receiverId = targetId,
                            text = inquiryMessage
                        )
                        Toast.makeText(
                            context,
                            "Enrollment inquiry sent to ${paidClass.instructorName.ifBlank { "instructor" }}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    onOpenChat(targetId)
                }
            },
            onContactSupport = {
                classForPaymentCheckout = null
                val targetId = paidClass.instructorUserId
                if (targetId.isNotBlank()) {
                    onOpenChat(targetId)
                }
            }
        )
    }
}

@Composable
private fun SchoolStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SchoolStaffMemberRow(
    userId: String,
    displayName: String,
    username: String,
    avatarUrl: String,
    roleLabel: String,
    canRemove: Boolean,
    onOpenProfile: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenProfile() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LenoAvatar(
                avatarUrl = avatarUrl,
                isOfficial = false,
                size = 42.dp,
                contentDescription = displayName,
                userId = userId,
                username = username
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = displayName, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = "@$username • $roleLabel", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (canRemove) {
                TextButton(
                    onClick = onRemove,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SchoolPostCard(
    post: SchoolPost,
    authorName: String,
    authorUsername: String,
    authorAvatarUrl: String,
    isLiked: Boolean,
    canDelete: Boolean,
    onAuthorClick: () -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onImageClick: (String) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalLenoDarkTheme.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("school_post_card_${post.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onAuthorClick() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LenoAvatar(
                        avatarUrl = authorAvatarUrl,
                        isOfficial = false,
                        size = 40.dp,
                        contentDescription = authorName,
                        userId = post.authorId,
                        username = authorUsername
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(text = authorName, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isDark) LenoPrimary.copy(alpha = 0.24f) else LenoPrimaryVeryLight
                            ) {
                                Text(
                                    text = post.authorRole.ifBlank { "Teacher" },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "@$authorUsername • ${TimeUtils.formatTimeAgo(post.createdAt)}",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (canDelete) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete update",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            if (post.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = post.text,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 20.sp
                )
            }

            if (post.imageUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(post.imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = "School update photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onImageClick(post.imageUrl) }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onLikeClick() }
                        .defaultMinSize(minHeight = 48.dp)
                        .padding(horizontal = 8.dp)
                        .testTag("school_post_like_${post.id}")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like update",
                        tint = if (isLiked) LenoPostLikeActive else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = post.likeCount.toString(),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLiked) LenoPostLikeActive else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onCommentClick() }
                        .defaultMinSize(minHeight = 48.dp)
                        .padding(horizontal = 8.dp)
                        .testTag("school_post_comments_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = post.commentCount.toString(),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SchoolPostComposerDialog(
    schoolName: String,
    onDismiss: () -> Unit,
    onPublish: (text: String, imageUri: Uri?, shareToCommunity: Boolean, onDone: (Boolean, String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var shareToCommunity by remember { mutableStateOf(true) }
    var isPosting by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) imageUri = uri
    }

    AlertDialog(
        onDismissRequest = { if (!isPosting) onDismiss() },
        title = { Text("Post Update to $schoolName", fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 4000) text = it },
                    placeholder = { Text("Share an announcement, study notice, or event...") },
                    minLines = 4,
                    maxLines = 7,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LenoPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("school_post_composer_input")
                )
                if (imageUri != null) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(imageUri).build(),
                            contentDescription = "Selected photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        IconButton(
                            onClick = { imageUri = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove photo", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Attach Photo", fontSize = 12.5.sp)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { shareToCommunity = !shareToCommunity }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .testTag("school_post_share_to_community_toggle")
                ) {
                    Checkbox(
                        checked = shareToCommunity,
                        onCheckedChange = { shareToCommunity = it },
                        colors = CheckboxDefaults.colors(checkedColor = LenoPrimary),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Share to Community timeline",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Also show this update to members and followers on their feed",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    isPosting = true
                    onPublish(text, imageUri, shareToCommunity) { ok, _ ->
                        isPosting = false
                        if (ok) onDismiss()
                    }
                },
                enabled = !isPosting && (text.isNotBlank() || imageUri != null),
                colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                modifier = Modifier.testTag("school_post_publish_btn")
            ) {
                if (isPosting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Text("Post", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (!isPosting) onDismiss() }) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AddSchoolTeacherDialog(
    candidates: List<UserEntity>,
    onDismiss: () -> Unit,
    onSelectUser: (UserEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, candidates) {
        val q = query.trim().lowercase()
        val sorted = candidates.sortedByDescending { it.isApprovedTeacher }
        if (q.isBlank()) sorted.take(25)
        else sorted.filter {
            it.displayName.lowercase().contains(q) ||
                it.username.lowercase().contains(q) ||
                it.linoId.lowercase().contains(q)
        }.take(25)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Teacher to School", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search name, @username, or Leno ID...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = "No matching registered accounts available to add.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered, key = { it.userId }) { user ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectUser(user) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LenoAvatar(
                                    avatarUrl = user.avatarUrl,
                                    isOfficial = user.isOfficial,
                                    size = 38.dp,
                                    contentDescription = user.displayName,
                                    userId = user.userId,
                                    username = user.username
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.displayName.ifBlank { user.username },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${user.username}" + if (user.isApprovedTeacher) " • Teacher" else "",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Default.Add, contentDescription = "Add", tint = LenoPrimary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SchoolCommentsBottomSheet(
    post: SchoolPost,
    comments: List<SchoolComment>,
    currentUserId: String,
    isSchoolOwner: Boolean,
    usersMap: Map<String, UserEntity>,
    onDismiss: () -> Unit,
    onAuthorClick: (String) -> Unit,
    onSendComment: (String, (Boolean) -> Unit) -> Unit,
    onDeleteComment: (SchoolComment) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = "Comments (${comments.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (comments.isEmpty()) {
                Text(
                    text = "No comments yet. Start the discussion!",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        val author = usersMap[comment.authorId]
                        val canDelete = currentUserId.isNotBlank() && (comment.authorId == currentUserId || isSchoolOwner)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            LenoAvatar(
                                avatarUrl = author?.avatarUrl ?: comment.authorAvatarUrl,
                                isOfficial = false,
                                size = 34.dp,
                                contentDescription = comment.authorName,
                                userId = comment.authorId,
                                username = comment.authorUsername,
                                modifier = Modifier.clickable { onAuthorClick(comment.authorId) }
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = author?.displayName?.ifBlank { null } ?: comment.authorName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = comment.authorRole,
                                        fontSize = 11.sp,
                                        color = LenoPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = TimeUtils.formatTimeAgo(comment.createdAt),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(text = comment.text, fontSize = 13.5.sp, lineHeight = 18.sp)
                            }
                            if (canDelete) {
                                IconButton(
                                    onClick = { onDeleteComment(comment) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete comment",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { if (it.length <= 2000) commentText = it },
                    placeholder = { Text("Add a comment...") },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LenoPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("school_comment_input")
                )
                IconButton(
                    onClick = {
                        if (isSending || commentText.isBlank()) return@IconButton
                        isSending = true
                        onSendComment(commentText) { ok ->
                            isSending = false
                            if (ok) commentText = ""
                        }
                    },
                    enabled = !isSending && commentText.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (commentText.isNotBlank()) LenoPrimary else MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("school_comment_send_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send comment",
                        tint = if (commentText.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
