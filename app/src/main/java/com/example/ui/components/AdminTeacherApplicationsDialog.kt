package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import com.example.data.model.SupportChatItem
import com.example.ui.screens.SupportChatScreen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.LenoOfficialBadge
import coil.compose.AsyncImage
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material3.AlertDialog
import com.example.data.LenoRepository
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.entity.ClassEntity
import com.example.data.entity.UserEntity
import com.example.data.model.TeacherApplicationItem
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryLight
import com.example.ui.theme.LenoPrimaryVeryLight
import com.example.viewmodel.LenoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminTeacherApplicationsDialog(
    viewModel: LenoViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val applications by viewModel.teacherApplications.collectAsState()
    val isMonitoring by viewModel.isMonitoringApplications.collectAsState()

    var selectedFilter by remember { mutableStateOf("PENDING") } // "PENDING", "APPROVED", "REJECTED", "ALL"
    var applicationToReject by remember { mutableStateOf<TeacherApplicationItem?>(null) }
    var processingUserId by remember { mutableStateOf<String?>(null) }
    var credentialPhotoToView by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Admin multi-tab view: 0 = Teacher Applications, 1 = All Users & Roles, 2 = Activities & Overview, 3 = Support Inbox
    var activeAdminTab by remember { mutableStateOf(0) }
    val directoryUsers by viewModel.adminDirectoryUsers.collectAsState()
    val allClasses by viewModel.allClasses.collectAsState()
    val openSupportChats by viewModel.openSupportChats.collectAsState()
    val communityReports by viewModel.communityReports.collectAsState()
    var activeSupportChatToReply by remember { mutableStateOf<SupportChatItem?>(null) }
    var userSearchQuery by remember { mutableStateOf("") }
    var selectedUserRoleFilter by remember { mutableStateOf("ALL") } // "ALL", "TEACHERS", "USERS"
    var userToManageRole by remember { mutableStateOf<UserEntity?>(null) }
    var userToConfirmDelete by remember { mutableStateOf<UserEntity?>(null) }
    var userToConfirmRestrict by remember { mutableStateOf<UserEntity?>(null) }

    DisposableEffect(Unit) {
        viewModel.startTeacherApplicationsMonitor()
        viewModel.startAdminDirectoryMonitor()
        onDispose {
            viewModel.stopAdminDirectoryMonitor()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshTeacherApplications()
        viewModel.loadAdminDirectoryUsers()
    }

    LaunchedEffect(activeAdminTab) {
        if (activeAdminTab >= 1) {
            viewModel.loadAdminDirectoryUsers()
        }
    }

    val pendingCount = applications.count { it.isPending }
    val approvedCount = applications.count { it.isApproved }
    val rejectedCount = applications.count { it.isRejected }

    val filteredList = when (selectedFilter) {
        "PENDING" -> applications.filter { it.isPending }
        "APPROVED" -> applications.filter { it.isApproved }
        "REJECTED" -> applications.filter { it.isRejected }
        else -> applications
    }

    // Pulsing live indicator for Firestore listener
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alphaAnim by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Owner & Admin Console",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Approvals, Users Directory & Activities",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                viewModel.refreshTeacherApplications()
                                viewModel.loadAdminDirectoryUsers()
                                Toast.makeText(context, "Refreshing directory users & applications...", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = LenoPrimary
                            )
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Live Firestore Connection Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981).copy(alpha = alphaAnim))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Live Firestore teacher applications sync",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = LenoPrimary.copy(alpha = 0.18f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Firestore Live",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Navigation Tabs: Applications vs Users & Roles vs Activities & Stats
                TabRow(
                    selectedTabIndex = activeAdminTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[activeAdminTab]),
                            color = LenoPrimary
                        )
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                ) {
                    Tab(
                        selected = activeAdminTab == 0,
                        onClick = { activeAdminTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Applications",
                                    fontWeight = if (activeAdminTab == 0) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                )
                                if (pendingCount > 0) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFD97706)
                                    ) {
                                        Text(
                                            text = "$pendingCount",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                    Tab(
                        selected = activeAdminTab == 1,
                        onClick = {
                            activeAdminTab = 1
                            viewModel.loadAdminDirectoryUsers()
                        },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Users & Roles",
                                    fontWeight = if (activeAdminTab == 1) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    )
                    Tab(
                        selected = activeAdminTab == 2,
                        onClick = {
                            activeAdminTab = 2
                            viewModel.loadAdminDirectoryUsers()
                        },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Insights, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Activities",
                                    fontWeight = if (activeAdminTab == 2) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    )
                    Tab(
                        selected = activeAdminTab == 3,
                        onClick = { activeAdminTab = 3 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.HeadsetMic, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Support Inbox",
                                    fontWeight = if (activeAdminTab == 3) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                )
                                if (openSupportChats.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = LenoPrimary
                                    ) {
                                        Text(
                                            text = "${openSupportChats.size}",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                }

                when (activeAdminTab) {
                    0 -> {
                        // TAB 0: Teacher Applications Monitoring View
                    // Metrics Dashboard Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricCard(
                            title = "Pending",
                            count = pendingCount,
                            color = Color(0xFFD97706),
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            title = "Approved",
                            count = approvedCount,
                            color = Color(0xFF059669),
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            title = "Rejected",
                            count = rejectedCount,
                            color = Color(0xFFDC2626),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Action Bar: Filter Chips & Seed Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedFilter == "PENDING",
                                    onClick = { selectedFilter = "PENDING" },
                                    label = { Text("Pending ($pendingCount)", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LenoPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = selectedFilter == "APPROVED",
                                    onClick = { selectedFilter = "APPROVED" },
                                    label = { Text("Approved ($approvedCount)", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LenoPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = selectedFilter == "REJECTED",
                                    onClick = { selectedFilter = "REJECTED" },
                                    label = { Text("Rejected ($rejectedCount)", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LenoPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = selectedFilter == "ALL",
                                    onClick = { selectedFilter = "ALL" },
                                    label = { Text("All (${applications.size})", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LenoPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Applications List
                    if (filteredList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.HourglassEmpty,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = if (selectedFilter == "PENDING") "No pending applications" else "No applications in this category",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "New teacher applications submitted from any device will automatically appear here in real time.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredList, key = { it.applicationId.ifBlank { it.userId } }) { item ->
                                val isProcessing = processingUserId == item.userId
                                ApplicationCard(
                                    application = item,
                                    isProcessing = isProcessing,
                                    onViewCredentialPhoto = { url ->
                                        credentialPhotoToView = item.applicantName.ifBlank { "Leno Applicant" } to url
                                    },
                                    onApprove = {
                                        processingUserId = item.userId
                                        viewModel.approveTeacherApplicationByAdmin(item.userId, item.effectiveSubject) { success, message ->
                                            processingUserId = null
                                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    onReject = {
                                        applicationToReject = item
                                    }
                                )
                            }
                        }
                    }
                }
                1 -> {
                    // TAB 1: All Users & Role Management (Not only teachers, every user)
                    val teachersCount = directoryUsers.count { it.isTeacher || it.role.equals("TEACHER", ignoreCase = true) }
                    val membersCount = directoryUsers.count { !it.isTeacher && !it.role.equals("TEACHER", ignoreCase = true) }

                    OutlinedTextField(
                        value = userSearchQuery,
                        onValueChange = { userSearchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        placeholder = { Text("Search any user by name, @username, or email...", fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = LenoPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (userSearchQuery.isNotBlank()) {
                                IconButton(onClick = { userSearchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )

                    // Role filter chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedUserRoleFilter == "ALL",
                                onClick = { selectedUserRoleFilter = "ALL" },
                                label = { Text("All Users (${directoryUsers.size})", fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LenoPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedUserRoleFilter == "TEACHERS",
                                onClick = { selectedUserRoleFilter = "TEACHERS" },
                                label = { Text("Teachers ($teachersCount)", fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LenoPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedUserRoleFilter == "USERS",
                                onClick = { selectedUserRoleFilter = "USERS" },
                                label = { Text("Members ($membersCount)", fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LenoPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    val filteredUsers = remember(directoryUsers, userSearchQuery, selectedUserRoleFilter) {
                        val q = userSearchQuery.trim().lowercase()
                        directoryUsers.filter { u ->
                            val isT = u.isTeacher || u.role.equals("TEACHER", ignoreCase = true)
                            val roleMatch = when (selectedUserRoleFilter) {
                                "TEACHERS" -> isT
                                "USERS" -> !isT
                                else -> true
                            }
                            val queryMatch = q.isEmpty() ||
                                u.displayName.lowercase().contains(q) ||
                                u.username.lowercase().contains(q) ||
                                u.linoId.lowercase().contains(q) ||
                                u.linoId.replace("-", "").lowercase().contains(q.replace("-", "")) ||
                                u.email.lowercase().contains(q) ||
                                u.userId.lowercase().contains(q) ||
                                u.assignedSubject.lowercase().contains(q)
                            roleMatch && queryMatch
                        }
                    }

                    if (filteredUsers.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Group,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No users found",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Try adjusting your search query or role filter.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredUsers, key = { it.userId }) { u ->
                                val isProcessing = processingUserId == u.userId
                                UserAdminCard(
                                    user = u,
                                    isProcessing = isProcessing,
                                    onPromoteToTeacher = { userToManageRole = u },
                                    onDemoteToUser = {
                                        processingUserId = u.userId
                                        viewModel.updateUserRoleByAdmin(u.userId, "user") { success, msg ->
                                            processingUserId = null
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onToggleRestrict = {
                                        userToConfirmRestrict = u
                                    },
                                    onDeleteUser = {
                                        userToConfirmDelete = u
                                    }
                                )
                            }
                        }
                    }
                }
                2 -> {
                    // TAB 2: Owner Activities, Approved Teachers & Platform Metrics
                    OwnerActivitiesOverview(
                        directoryUsers = directoryUsers,
                        applications = applications,
                        allClasses = allClasses,
                        onManageUser = { u -> userToManageRole = u },
                        onFilterApplications = { filter ->
                            activeAdminTab = 0
                            selectedFilter = filter
                        },
                        onRefreshData = {
                            viewModel.refreshTeacherApplications()
                            viewModel.loadAdminDirectoryUsers()
                            Toast.makeText(context, "Refreshed platform data", Toast.LENGTH_SHORT).show()
                        },
                        onBroadcast = { title, body, cat, photo, alsoPostToCommunity, onResult ->
                            viewModel.broadcastOfficialAnnouncement(title, body, cat, photo, alsoPostToCommunity, onResult)
                        }
                    )
                }
                else -> {
                    // TAB 3: Support Inbox & Community Moderation
                    SupportInboxView(
                        openChats = openSupportChats,
                        onReplyChat = { chat ->
                            activeSupportChatToReply = chat
                        },
                        onCloseChat = { chat ->
                            viewModel.updateSupportChatStatus(chat.chatId, "closed")
                            Toast.makeText(context, "Support ticket #${chat.chatId.takeLast(6)} marked as resolved.", Toast.LENGTH_SHORT).show()
                        },
                        openReports = communityReports,
                        onDismissReport = { report ->
                            viewModel.resolveCommunityReport(report, dismissOnly = true) { _, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onRemoveReportedPost = { report ->
                            viewModel.resolveCommunityReport(report, dismissOnly = false) { _, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }
    }
}

    if (activeSupportChatToReply != null) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { activeSupportChatToReply = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                SupportChatScreen(
                    viewModel = viewModel,
                    chatId = activeSupportChatToReply!!.chatId,
                    onBack = { activeSupportChatToReply = null },
                    isOwnerMode = true
                )
            }
        }
    }



    // Dialog for rejection reason
    if (applicationToReject != null) {
        val target = applicationToReject!!
        var rejectionReason by remember { mutableStateOf("Academic credentials could not be verified") }

        AlertDialog(
            onDismissRequest = { applicationToReject = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Cancel, contentDescription = null, tint = Color(0xFFDC2626))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reject Application", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Reject teacher application for ${target.applicantName} (${target.effectiveSubject}). Status in 'teacher_applications' will be marked as REJECTED.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = rejectionReason,
                        onValueChange = { rejectionReason = it },
                        label = { Text("Reason for Rejection") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.rejectTeacherApplicationByAdmin(target.userId, rejectionReason) { success, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            applicationToReject = null
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Confirm Rejection", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { applicationToReject = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Dialog for Admin to assign or modify user roles and subjects (Rule: One Teacher = One Subject)
    val targetRoleUser = userToManageRole
    if (targetRoleUser != null) {
        val target = targetRoleUser
        val isCurrentlyTeacher = target.isTeacher || target.role.equals("TEACHER", ignoreCase = true)
        val standardSubjects = listOf(
            "Maths",
            "Physics",
            "Chemistry",
            "English",
            "Biology",
            "Quran",
            "JAMB",
            "Computer Science",
            "Economics",
            "Skills",
            "Online Skills",
            "Content Creator"
        )
        var selectedSubject by remember(target.userId) {
            mutableStateOf(target.assignedSubject.ifBlank { "Maths" })
        }
        var customSubject by remember(target.userId) { mutableStateOf("") }
        var isCustomSubject by remember(target.userId) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { userToManageRole = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.School, contentDescription = null, tint = LenoPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isCurrentlyTeacher) "Edit Teacher Subject" else "Assign Teacher Role",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "User: ${target.displayName.ifBlank { target.userId }} (@${target.username.ifBlank { "user" }})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Update this user's profile document role to 'teacher' in Firestore. Rule: 'One Teacher = One Subject' is strictly enforced.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Select Assigned Subject:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(standardSubjects) { subj ->
                            FilterChip(
                                selected = !isCustomSubject && selectedSubject == subj,
                                onClick = {
                                    isCustomSubject = false
                                    selectedSubject = subj
                                },
                                label = { Text(subj, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LenoPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = isCustomSubject,
                            onClick = { isCustomSubject = true },
                            label = { Text("Custom Subject", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LenoPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }

                    if (isCustomSubject) {
                        OutlinedTextField(
                            value = customSubject,
                            onValueChange = { customSubject = it },
                            label = { Text("Custom Subject Name") },
                            placeholder = { Text("e.g. Further Mathematics") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalSubject = if (isCustomSubject && customSubject.isNotBlank()) customSubject.trim() else selectedSubject
                        processingUserId = target.userId
                        viewModel.updateUserRoleByAdmin(target.userId, "teacher", finalSubject) { success, msg ->
                            processingUserId = null
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            userToManageRole = null
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary)
                ) {
                    Text("Confirm & Update Role", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { userToManageRole = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (userToConfirmRestrict != null) {
        val target = userToConfirmRestrict!!
        val isRestricting = !target.isRestricted
        AlertDialog(
            onDismissRequest = { userToConfirmRestrict = null },
            title = {
                Text(if (isRestricting) "Restrict User Account?" else "Lift Account Restriction?")
            },
            text = {
                Text(
                    if (isRestricting)
                        "Are you sure you want to restrict @${target.username}? The user will be barred from messaging, posting, and broadcasting on Leno."
                    else
                        "Lift restriction on @${target.username}? Their account privileges will be fully restored."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uid = target.userId
                        userToConfirmRestrict = null
                        processingUserId = uid
                        viewModel.setUserRestricted(uid, isRestricting) { success, msg ->
                            processingUserId = null
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRestricting) Color(0xFFD97706) else LenoPrimary
                    )
                ) {
                    Text(if (isRestricting) "Restrict User" else "Lift Restriction")
                }
            },
            dismissButton = {
                TextButton(onClick = { userToConfirmRestrict = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (userToConfirmDelete != null) {
        val target = userToConfirmDelete!!
        AlertDialog(
            onDismissRequest = { userToConfirmDelete = null },
            title = {
                Text("Delete User Account?")
            },
            text = {
                Text(
                    "Are you sure you want to permanently delete user @${target.username} (${target.displayName})? All user data, permissions, and profile records will be permanently erased."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uid = target.userId
                        userToConfirmDelete = null
                        processingUserId = uid
                        viewModel.deleteUserByAdmin(uid) { success, msg ->
                            processingUserId = null
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete User", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { userToConfirmDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    credentialPhotoToView?.let { (applicantTitle, photoUrl) ->
        FullScreenImageViewerDialog(
            imageUrl = photoUrl,
            title = "$applicantTitle — Credential",
            subtitle = "Verification Document Photo",
            allowSave = true,
            saveFilePrefix = "Leno_Credential",
            onDismiss = { credentialPhotoToView = null }
        )
    }
}

