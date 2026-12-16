package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.entity.ClassEntity
import com.example.data.entity.ClassQuestionEntity
import com.example.data.entity.LessonEntity
import com.example.data.entity.UserEntity
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryLight
import com.example.ui.theme.LenoPrimaryVeryLight
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.example.data.service.FirebaseStorageService
import com.example.util.AudioPlayerHelper
import com.example.util.AudioRecorderHelper
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.mutableFloatStateOf
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.util.LessonProgressManager
import com.example.util.CurriculumSectionHelper
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.viewmodel.LenoViewModel
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.collectAsState

@Composable
fun ClassRoomGroupDialog(
    classItem: ClassEntity,
    currentUser: UserEntity?,
    isInstructor: Boolean,
    isAdmin: Boolean = currentUser?.isAdmin == true,
    lessons: List<LessonEntity>,
    questions: List<ClassQuestionEntity> = emptyList(),
    enrolledStudents: List<UserEntity> = emptyList(),
    onAskQuestion: (text: String, audioUrl: String?, durationSec: Int, senderRole: String) -> Unit = { _, _, _, _ -> },
    onAnswerQuestion: (questionId: String, text: String, audioUrl: String?, durationSec: Int) -> Unit = { _, _, _, _ -> },
    onDismiss: () -> Unit,
    onChatWithInstructor: () -> Unit,
    onOpenLesson: (LessonEntity) -> Unit,
    onAddLesson: () -> Unit = {},
    onOpenCertificate: ((ClassEntity) -> Unit)? = null,
    viewModel: LenoViewModel? = null,
    onRemoveStudent: ((studentUserId: String, studentName: String) -> Unit)? = null,
    onAddStudent: ((studentUserId: String, studentLinoId: String, studentName: String) -> Unit)? = null,
    onEditClass: (() -> Unit)? = null,
    seenByMap: Map<String, Set<String>> = emptyMap(),
    onEditLesson: ((LessonEntity) -> Unit)? = null,
    onDeleteLesson: ((LessonEntity) -> Unit)? = null,
    onOpenProfile: ((String) -> Unit)? = null,
    initialTab: Int = 0
) {
    val context = LocalContext.current
    val isDark = LocalLenoDarkTheme.current
    var studentForCertificateAward by remember { mutableStateOf<Pair<String, String>?>(null) }
    var studentToRemove by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var showPinNoticeDialog by remember { mutableStateOf(false) }
    var pinNoticeInput by remember(classItem.classId, classItem.pinnedAnnouncement) {
        mutableStateOf(classItem.pinnedAnnouncement)
    }
    val allUsers by (viewModel?.allUsers?.collectAsState() ?: remember { mutableStateOf(emptyList<UserEntity>()) })
    val tabs = listOf("Lessons (${lessons.size})", "Q&A (${questions.size})", "Members", "About", "Live Lesson")
    val tabWeights = listOf(1.20f, 0.95f, 1.00f, 0.80f, 1.15f)
    val pagerScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = initialTab.coerceIn(0, tabs.lastIndex),
        pageCount = { tabs.size }
    )
    val activeTab = pagerState.currentPage

    val currentUserName = currentUser?.displayName?.ifBlank { currentUser.username } ?: "You"
    val currentUserLinoId = currentUser?.linoId?.ifBlank {
        "LEN-${(currentUser.userId).replace("usr_", "").padEnd(8, '0').take(8).uppercase()}"
    } ?: "LEN-00000000"

    val isOwnerInstructor = classItem.instructorUserId == (currentUser?.userId ?: "")

    LaunchedEffect(classItem.classId, currentUser?.userId) {
        val uid = currentUser?.userId.orEmpty()
        if (uid.isNotBlank()) {
            LessonProgressManager.recordLastOpenedClass(context, uid, classItem.classId)
        }
    }

    val effectiveInstructor = isInstructor || isAdmin

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .testTag("classroom_fullscreen_root"),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                // Slim Full-Screen Classroom Header Bar
                val headerBrush = Brush.horizontalGradient(
                    if (isDark) listOf(Color(0xFF07291E), Color(0xFF0D4432)) else listOf(LenoPrimaryDark, LenoPrimary)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBrush)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("classroom_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Classes",
                                tint = Color.White
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = classItem.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${classItem.subject} • ${classItem.enrolledStudentsCount + 1} members",
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                val roleLabel = when {
                                    isInstructor -> "Teacher"
                                    isAdmin -> "Admin"
                                    else -> "Enrolled"
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = roleLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { LessonProgressManager.shareClassInvite(context, classItem) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("classroom_share_invite_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Class Invite",
                                tint = Color.White
                            )
                        }

                        if ((isOwnerInstructor || isAdmin) && viewModel != null) {
                            IconButton(
                                onClick = {
                                    pinNoticeInput = classItem.pinnedAnnouncement
                                    showPinNoticeDialog = true
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("classroom_header_pin_notice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = "Pin Classroom Notice",
                                    tint = Color.White
                                )
                            }
                        }

                        if ((isOwnerInstructor || isAdmin) && onEditClass != null) {
                            IconButton(
                                onClick = onEditClass,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("classroom_header_edit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Class",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                // Compact Full-Width Tabs Navigation (all 5 tabs visible side-by-side)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            tabs.forEachIndexed { index, title ->
                                val isSelected = activeTab == index
                                Box(
                                    modifier = Modifier
                                        .weight(tabWeights.getOrElse(index) { 1f })
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable {
                                            pagerScope.launch {
                                                pagerState.animateScrollToPage(index)
                                            }
                                        }
                                        .testTag("classroom_tab_$index"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = title,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) LenoPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth(0.84f)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                                .background(LenoPrimary)
                                        )
                                    }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        )
                    }
                }

                // Swipeable Tab Content
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    when (page) {
                        0 -> ClassLessonsTab(
                            classItem = classItem,
                            lessons = lessons,
                            isInstructor = effectiveInstructor,
                            currentUserId = currentUser?.userId ?: "",
                            seenByMap = seenByMap,
                            onOpenLesson = onOpenLesson,
                            onAddLesson = onAddLesson,
                            onEditLesson = onEditLesson,
                            onDeleteLesson = onDeleteLesson,
                            onOpenCertificate = onOpenCertificate,
                            isOwnerOrAdmin = (isOwnerInstructor || isAdmin) && viewModel != null,
                            onEditPinnedNotice = {
                                pinNoticeInput = classItem.pinnedAnnouncement
                                showPinNoticeDialog = true
                            }
                        )

                        1 -> ClassQuestionsTab(
                            classItem = classItem,
                            questions = questions,
                            isInstructor = effectiveInstructor,
                            currentUserId = currentUser?.userId ?: "",
                            onAskQuestion = onAskQuestion,
                            onAnswerQuestion = onAnswerQuestion,
                            onAddLessonNote = onAddLesson
                        )

                        2 -> ClassMembersTab(
                            classItem = classItem,
                            currentUser = currentUser,
                            currentUserName = currentUserName,
                            currentUserLinoId = currentUserLinoId,
                            enrolledStudents = enrolledStudents,
                            allUsers = allUsers,
                            isInstructor = effectiveInstructor,
                            onChatWithInstructor = onChatWithInstructor,
                            onOpenCertificate = onOpenCertificate,
                            onAwardCertificate = { sId, sName ->
                                studentForCertificateAward = Pair(sId, sName)
                            },
                            onShowAddStudent = { showAddStudentDialog = true },
                            onPromptRemoveStudent = { sId, sName ->
                                studentToRemove = Pair(sId, sName)
                            },
                            onOpenProfile = onOpenProfile
                        )

                        3 -> ClassAboutTab(
                            classItem = classItem,
                            canEdit = isOwnerInstructor || isAdmin,
                            onEditClass = onEditClass
                        )

                        4 -> ClassLiveLessonTab()
                    }
                }
            }
        }

        studentForCertificateAward?.let { (studentId, studentName) ->
            AwardStudentCertificateDialog(
                classItem = classItem,
                studentName = studentName,
                studentUserId = studentId,
                teacherName = classItem.instructorName,
                onDismiss = { studentForCertificateAward = null },
                onAward = { awardTitle, commendation ->
                    LessonProgressManager.awardCertificate(
                        context = context,
                        classId = classItem.classId,
                        studentUserId = studentId,
                        studentName = studentName,
                        teacherUserId = currentUser?.userId ?: classItem.instructorUserId,
                        teacherName = classItem.instructorName,
                        awardTitle = awardTitle,
                        teacherCommendation = commendation
                    )
                    Toast.makeText(context, "Certificate awarded to $studentName! 🎓", Toast.LENGTH_SHORT).show()
                }
            )
        }

        studentToRemove?.let { (studentId, studentName) ->
            AlertDialog(
                onDismissRequest = { studentToRemove = null },
                title = {
                    Text(
                        text = "Remove Student",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFDC2626)
                    )
                },
                text = {
                    Text(
                        text = "Are you sure you want to remove $studentName from ${classItem.title}?\n\nThey will no longer have access to classroom lessons, Q&A, and discussions.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            studentToRemove = null
                            onRemoveStudent?.invoke(studentId, studentName)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Remove Student", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { studentToRemove = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showAddStudentDialog && viewModel != null) {
            AddStudentToClassDialog(
                classItem = classItem,
                viewModel = viewModel,
                enrolledStudentUserIds = enrolledStudents.map { it.userId }.toSet(),
                onDismiss = { showAddStudentDialog = false },
                onAddStudent = { sId, sLinoId, sName ->
                    onAddStudent?.invoke(sId, sLinoId, sName)
                }
            )
        }

        if (showPinNoticeDialog && viewModel != null) {
            AlertDialog(
                onDismissRequest = { showPinNoticeDialog = false },
                title = {
                    Text(
                        text = "Classroom Pinned Notice",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Students enrolled in ${classItem.title} will see this notice at the top of the Lessons tab.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = pinNoticeInput,
                            onValueChange = { if (it.length <= 400) pinNoticeInput = it },
                            placeholder = { Text("e.g., Live quiz on Friday at 4:00 PM!") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("classroom_pin_notice_input")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.updateClassPinnedAnnouncement(
                                classId = classItem.classId,
                                announcement = pinNoticeInput
                            ) { success, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                if (success) showPinNoticeDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                        modifier = Modifier.testTag("classroom_pin_notice_save_btn")
                    ) {
                        Text("Save Notice", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (classItem.pinnedAnnouncement.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    viewModel.updateClassPinnedAnnouncement(
                                        classId = classItem.classId,
                                        announcement = ""
                                    ) { success, msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        if (success) showPinNoticeDialog = false
                                    }
                                }
                            ) {
                                Text("Clear", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        TextButton(onClick = { showPinNoticeDialog = false }) {
                            Text("Cancel")
                        }
                    }
                }
            )
        }
    }
}

// ----------------------------------------------------
// VOICE NOTE PLAYER COMPONENT FOR CLASSROOM
// ----------------------------------------------------
@Composable
fun ClassVoiceNotePlayer(
    audioUrl: String,
    durationSec: Int,
    accentColor: Color = LenoPrimary,
    label: String = "Voice Note"
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosSec by remember { mutableIntStateOf(0) }
    var progressFraction by remember { mutableFloatStateOf(0f) }
    val effectiveDuration = remember(durationSec) { if (durationSec > 0) durationSec else 10 }
    val audioPlayerHelper = remember { AudioPlayerHelper(context) }

    DisposableEffect(audioUrl) {
        onDispose {
            audioPlayerHelper.stop()
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accentColor.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            IconButton(
                onClick = {
                    if (isPlaying) {
                        audioPlayerHelper.pause()
                        isPlaying = false
                    } else {
                        isPlaying = true
                        audioPlayerHelper.playAudio(
                            filePathOrUri = audioUrl,
                            expectedDurationSeconds = effectiveDuration,
                            onProgress = { posMs, totalMs ->
                                if (totalMs > 0) {
                                    progressFraction = (posMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                                    currentPosSec = (posMs / 1000).toInt()
                                }
                            },
                            onCompletion = {
                                isPlaying = false
                                progressFraction = 0f
                                currentPosSec = 0
                            },
                            onError = {
                                isPlaying = false
                            }
                        )
                    }
                },
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause Voice Note" else "Play Voice Note",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🎤 $label",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                    val displaySec = if (isPlaying) currentPosSec else effectiveDuration
                    val mins = displaySec / 60
                    val secs = displaySec % 60
                    Text(
                        text = String.format(Locale.getDefault(), "%d:%02d", mins, secs),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.2f)
                )
            }
        }
    }
}

// ----------------------------------------------------
// TAB 0: CLASS QUESTIONS & TEACHER ANSWERS (Q&A)
// ----------------------------------------------------
@Composable
private fun ClassQuestionsTab(
    classItem: ClassEntity,
    questions: List<ClassQuestionEntity>,
    isInstructor: Boolean,
    currentUserId: String,
    onAskQuestion: (text: String, audioUrl: String?, durationSec: Int, senderRole: String) -> Unit,
    onAnswerQuestion: (questionId: String, text: String, audioUrl: String?, durationSec: Int) -> Unit,
    onAddLessonNote: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val storageService = remember { FirebaseStorageService() }
    val timeFormat = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    var questionInput by remember { mutableStateOf("") }
    var answeringQuestionId by remember { mutableStateOf<String?>(null) }
    var answerInput by remember { mutableStateOf("") }

    // Student Voice Recording State
    val audioRecorderHelper = remember { AudioRecorderHelper(context) }
    var isRecordingStudentQuestion by remember { mutableStateOf(false) }
    var studentRecordingDurationSec by remember { mutableIntStateOf(0) }
    var isUploadingStudentAudio by remember { mutableStateOf(false) }

    // Teacher Voice Recording State (when answering existing questions)
    var isRecordingTeacherAnswer by remember { mutableStateOf(false) }
    var teacherRecordingDurationSec by remember { mutableIntStateOf(0) }
    var recordedTeacherAudioFile by remember { mutableStateOf<File?>(null) }
    var teacherAudioDurationSec by remember { mutableIntStateOf(0) }

    // Teacher Board Note & Voice Recording State (creating board announcement/message/voice note)
    var isRecordingTeacherBoardNote by remember { mutableStateOf(false) }
    var teacherBoardRecordingDurationSec by remember { mutableIntStateOf(0) }
    var recordedTeacherBoardAudioFile by remember { mutableStateOf<File?>(null) }
    var teacherBoardAudioDurationSec by remember { mutableIntStateOf(0) }
    var isUploadingTeacherBoardAudio by remember { mutableStateOf(false) }
    var teacherBoardMessageInput by remember { mutableStateOf("") }

    // Permission launcher for microphone
    var pendingMicAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingMicAction?.invoke()
        } else {
            Toast.makeText(context, "Microphone permission is required to record voice notes in class", Toast.LENGTH_SHORT).show()
        }
        pendingMicAction = null
    }

    fun checkAndRequestMic(onGranted: () -> Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            onGranted()
        } else {
            pendingMicAction = onGranted
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Timer for student recording
    LaunchedEffect(isRecordingStudentQuestion) {
        if (isRecordingStudentQuestion) {
            studentRecordingDurationSec = 0
            while (isRecordingStudentQuestion) {
                delay(1000L)
                studentRecordingDurationSec++
            }
        }
    }

    // Timer for teacher recording (answering)
    LaunchedEffect(isRecordingTeacherAnswer) {
        if (isRecordingTeacherAnswer) {
            teacherRecordingDurationSec = 0
            while (isRecordingTeacherAnswer) {
                delay(1000L)
                teacherRecordingDurationSec++
            }
        }
    }

    // Timer for teacher board voice note recording
    LaunchedEffect(isRecordingTeacherBoardNote) {
        if (isRecordingTeacherBoardNote) {
            teacherBoardRecordingDurationSec = 0
            while (isRecordingTeacherBoardNote) {
                delay(1000L)
                teacherBoardRecordingDurationSec++
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                if (isRecordingStudentQuestion || isRecordingTeacherAnswer || isRecordingTeacherBoardNote) {
                    audioRecorderHelper.stopRecording()
                }
            } catch (_: Exception) {}
        }
    }

    val isDarkQna = LocalLenoDarkTheme.current
    Column(modifier = Modifier.fillMaxSize()) {
        // Slim Notice Strip
        Surface(
            color = if (isDarkQna) {
                if (isInstructor) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else Color(0xFF103324)
            } else {
                if (isInstructor) LenoPrimaryVeryLight else Color(0xFFE8F5E9)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = if (isInstructor) 2.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = if (isDarkQna) Color(0xFF6EE7B7) else if (isInstructor) LenoPrimaryDark else Color(0xFF2E7D32),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isInstructor) {
                        "Answer questions or post updates below"
                    } else {
                        "Ask a question or send a voice note below"
                    },
                    fontSize = 11.sp,
                    color = if (isDarkQna) Color.White else com.example.ui.theme.LenoBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isInstructor) {
                    TextButton(
                        onClick = onAddLessonNote,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("teacher_add_note_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = if (isDarkQna) Color(0xFF8CE9C6) else LenoPrimaryDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Lesson Note",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            color = if (isDarkQna) Color(0xFF8CE9C6) else LenoPrimaryDark
                        )
                    }
                }
            }
        }

        // Questions List
        if (questions.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = LenoPrimaryLight,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isInstructor) "No Student Questions Yet" else "Have a Question for Your Teacher?",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isInstructor) {
                            "Questions asked by enrolled students will appear here for you to answer."
                        } else {
                            "Ask any question regarding '${classItem.title}' below. The teacher will respond with verified solutions."
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }

                items(questions, key = { it.questionId }) { q ->
                    val isMyQuestion = q.senderUserId == currentUserId
                    val isAnsweringThis = answeringQuestionId == q.questionId

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (q.isAnswered) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (q.isAnswered) Color(0xFF81C784) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            // Question Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(LenoPrimaryLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = q.senderName.take(1).uppercase(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = com.example.ui.theme.LenoBlack
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val isTeacherPost = q.senderRole.equals("TEACHER", ignoreCase = true)
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (isMyQuestion) "You (${q.senderName})" else q.senderName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = if (isTeacherPost) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant
                                                }
                                            ) {
                                                Text(
                                                    text = if (isTeacherPost) "Teacher 🎓" else "Student",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isTeacherPost) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${q.senderLinoId} • ${timeFormat.format(Date(q.timestamp))}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                val isTeacherPost = q.senderRole.equals("TEACHER", ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        isTeacherPost || q.isAnswered -> MaterialTheme.colorScheme.primaryContainer
                                        isDarkQna -> Color(0xFF452408)
                                        else -> Color(0xFFFFF3E0)
                                    }
                                ) {
                                    Text(
                                        text = if (isTeacherPost) "Board Note 📢" else if (q.isAnswered) "Answered ✓" else "Pending ⏳",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isTeacherPost || q.isAnswered -> MaterialTheme.colorScheme.onPrimaryContainer
                                            isDarkQna -> Color(0xFFFBBF24)
                                            else -> Color(0xFFE65100)
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            val isTeacherPost = q.senderRole.equals("TEACHER", ignoreCase = true)
                            val hasAudio = !q.audioUrl.isNullOrBlank()
                            val trimmedQText = q.questionText.trim()
                            val isAutoVoicePlaceholder = hasAudio && (
                                trimmedQText.equals("🎤 Voice Note", ignoreCase = true) ||
                                    trimmedQText.startsWith("🎤 Teacher Voice Note", ignoreCase = true) ||
                                    trimmedQText.startsWith("🎤 Voice Question", ignoreCase = true)
                                )

                            // Question / Announcement Content
                            if (trimmedQText.isNotBlank() && !isAutoVoicePlaceholder) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.Top) {
                                    if (!isTeacherPost) {
                                        Text(
                                            text = "Q: ",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = trimmedQText,
                                        fontSize = 13.sp,
                                        fontWeight = if (isTeacherPost) FontWeight.SemiBold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        lineHeight = 18.sp
                                    )
                                }
                            }

                            // Voice Question/Note Playback (if audio exists)
                            if (hasAudio) {
                                Spacer(modifier = Modifier.height(6.dp))
                                ClassVoiceNotePlayer(
                                    audioUrl = q.audioUrl!!,
                                    durationSec = q.audioDurationSeconds,
                                    accentColor = if (isTeacherPost) Color(0xFF2E7D32) else LenoPrimary,
                                    label = if (isTeacherPost) "Teacher Voice Note" else "Student Voice Question"
                                )
                            }

                            // Teacher's Answer (if answered)
                            if (q.isAnswered && (q.answerText.isNotBlank() || !q.answerAudioUrl.isNullOrBlank())) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isDarkQna) Color(0xFF103324) else Color(0xFFF1F8E9),
                                    border = BorderStroke(1.dp, if (isDarkQna) Color(0xFF10B981).copy(alpha = 0.5f) else Color(0xFFA5D6A7)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Verified,
                                                    contentDescription = null,
                                                    tint = if (isDarkQna) Color(0xFF6EE7B7) else Color(0xFF2E7D32),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Teacher's Verified Answer",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = if (isDarkQna) Color.White else com.example.ui.theme.LenoBlack
                                                )
                                            }
                                            if (q.answeredAt > 0) {
                                                Text(
                                                    text = timeFormat.format(Date(q.answeredAt)),
                                                    fontSize = 9.sp,
                                                    color = if (isDarkQna) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        if (q.answerText.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = q.answerText,
                                                fontSize = 12.sp,
                                                color = if (isDarkQna) Color.White else com.example.ui.theme.LenoBlack,
                                                lineHeight = 17.sp
                                            )
                                        }

                                        // Teacher Voice Answer Playback
                                        if (!q.answerAudioUrl.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            ClassVoiceNotePlayer(
                                                audioUrl = q.answerAudioUrl,
                                                durationSec = q.answerAudioDurationSeconds,
                                                accentColor = if (isDarkQna) Color(0xFF34D399) else Color(0xFF2E7D32),
                                                label = "Teacher Voice Explanation"
                                            )
                                        }
                                    }
                                }
                            } else if (!q.isAnswered && !isInstructor) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Teacher has not replied to this question yet.",
                                    fontSize = 11.sp,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Instructor Action: Answer student questions only (not Teacher Board Notes)
                            if (isInstructor && !isTeacherPost) {
                                Spacer(modifier = Modifier.height(6.dp))
                                if (!isAnsweringThis) {
                                    Button(
                                        onClick = {
                                            answeringQuestionId = q.questionId
                                            answerInput = if (q.isAnswered) q.answerText else ""
                                            recordedTeacherAudioFile = null
                                            teacherAudioDurationSec = 0
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (q.isAnswered) MaterialTheme.colorScheme.surfaceVariant else LenoPrimary
                                        ),
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Text(
                                            text = if (q.isAnswered) "Edit Answer" else "Answer Question",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (q.isAnswered) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
                                        )
                                    }
                                } else {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        OutlinedTextField(
                                            value = answerInput,
                                            onValueChange = { answerInput = it },
                                            placeholder = { Text("Write your verified answer/explanation here...", fontSize = 12.sp) },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp),
                                            maxLines = 4
                                        )

                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Voice Note recording for teacher answer
                                        if (isRecordingTeacherAnswer) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    val mins = teacherRecordingDurationSec / 60
                                                    val secs = teacherRecordingDurationSec % 60
                                                    Text(
                                                        text = "🔴 Recording explanation: ${String.format(Locale.getDefault(), "%d:%02d", mins, secs)}",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.error,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Spacer(modifier = Modifier.weight(1f))
                                                    IconButton(
                                                        onClick = {
                                                            audioRecorderHelper.stopRecording()
                                                            isRecordingTeacherAnswer = false
                                                            recordedTeacherAudioFile = null
                                                        },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(Icons.Default.Delete, contentDescription = "Cancel", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            val finalDur = if (teacherRecordingDurationSec < 1) 1 else teacherRecordingDurationSec
                                                            val res = audioRecorderHelper.stopRecording()
                                                            isRecordingTeacherAnswer = false
                                                            recordedTeacherAudioFile = res.getOrNull()
                                                            teacherAudioDurationSec = finalDur
                                                        },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(Icons.Default.Stop, contentDescription = "Done Recording", tint = LenoPrimaryDark, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                        } else if (recordedTeacherAudioFile != null) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Voice note attached (${teacherAudioDurationSec}s)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
                                                    Spacer(modifier = Modifier.weight(1f))
                                                    IconButton(
                                                        onClick = {
                                                            recordedTeacherAudioFile = null
                                                            teacherAudioDurationSec = 0
                                                        },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(Icons.Default.Close, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Mic button for teacher
                                            OutlinedButton(
                                                onClick = {
                                                    checkAndRequestMic {
                                                        audioRecorderHelper.startRecording()
                                                        isRecordingTeacherAnswer = true
                                                    }
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                enabled = !isRecordingTeacherAnswer
                                            ) {
                                                Icon(Icons.Default.Mic, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    if (recordedTeacherAudioFile != null) "Re-record Voice" else "Record Voice",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                TextButton(
                                                    onClick = {
                                                        answeringQuestionId = null
                                                        answerInput = ""
                                                        recordedTeacherAudioFile = null
                                                        teacherAudioDurationSec = 0
                                                    }
                                                ) {
                                                    Text("Cancel", fontSize = 11.sp)
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Button(
                                                    onClick = {
                                                        if (answerInput.isNotBlank() || recordedTeacherAudioFile != null) {
                                                            coroutineScope.launch {
                                                                val audioUrl = recordedTeacherAudioFile?.let { file ->
                                                                    storageService.uploadVoiceNoteFile(file, classItem.classId).getOrElse { err ->
                                                                        Toast.makeText(
                                                                            context,
                                                                            err.message ?: "Voice note exceeds the 650 KB limit. Try a shorter recording.",
                                                                            Toast.LENGTH_LONG
                                                                        ).show()
                                                                        return@launch
                                                                    }
                                                                }
                                                                val finalAnsText = if (answerInput.isNotBlank()) answerInput.trim() else "🎤 Voice Explanation"
                                                                onAnswerQuestion(q.questionId, finalAnsText, audioUrl, teacherAudioDurationSec)
                                                                answeringQuestionId = null
                                                                answerInput = ""
                                                                recordedTeacherAudioFile = null
                                                                teacherAudioDurationSec = 0
                                                            }
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary)
                                                ) {
                                                    Text("Submit Answer", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }

        // Bottom Action Area
        Surface(
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (!isInstructor) {
                // STUDENT: CAN ASK QUESTIONS VIA TEXT OR VOICE NOTE
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    if (isRecordingStudentQuestion) {
                        // LIVE VOICE RECORDING UI FOR STUDENT
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val mins = studentRecordingDurationSec / 60
                                val secs = studentRecordingDurationSec % 60
                                val timeStr = String.format(Locale.getDefault(), "%d:%02d", mins, secs)

                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Recording Voice Question: $timeStr",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )

                                Spacer(modifier = Modifier.weight(1f))

                                // Discard recording
                                IconButton(
                                    onClick = {
                                        audioRecorderHelper.stopRecording()
                                        isRecordingStudentQuestion = false
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Cancel Recording",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                // Send voice question
                                IconButton(
                                    onClick = {
                                        val finalDuration = if (studentRecordingDurationSec < 1) 1 else studentRecordingDurationSec
                                        val recResult = audioRecorderHelper.stopRecording()
                                        isRecordingStudentQuestion = false
                                        val audioFile = recResult.getOrNull()
                                        if (audioFile != null && audioFile.exists() && audioFile.length() > 44L) {
                                            isUploadingStudentAudio = true
                                            coroutineScope.launch {
                                                val uploadRes = storageService.uploadVoiceNoteFile(audioFile, classItem.classId)
                                                val audioUrl = uploadRes.getOrElse { err ->
                                                    isUploadingStudentAudio = false
                                                    Toast.makeText(
                                                        context,
                                                        err.message ?: "Voice question exceeds the 650 KB limit. Try a shorter recording.",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                    return@launch
                                                }
                                                val durMins = finalDuration / 60
                                                val durSecs = finalDuration % 60
                                                val durationStr = String.format(Locale.getDefault(), "%d:%02d", durMins, durSecs)
                                                onAskQuestion("🎤 Voice Question ($durationStr)", audioUrl, finalDuration, "STUDENT")
                                                isUploadingStudentAudio = false
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("student_send_voice_question_btn")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(LenoPrimary)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Send Voice Question",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (isUploadingStudentAudio) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = LenoPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Uploading voice question...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        // Compact input bar: text field + mic button + send button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    if (questionInput.isEmpty()) {
                                        Text(
                                            text = "Ask a question or record voice...",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = questionInput,
                                        onValueChange = { questionInput = it },
                                        textStyle = TextStyle(
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(LenoPrimary),
                                        maxLines = 3,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("student_ask_question_input")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            // Mic Button to record voice question
                            IconButton(
                                onClick = {
                                    checkAndRequestMic {
                                        audioRecorderHelper.startRecording()
                                        isRecordingStudentQuestion = true
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .testTag("student_record_voice_question_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Record Voice Question",
                                    tint = LenoPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            IconButton(
                                onClick = {
                                    if (questionInput.isNotBlank()) {
                                        onAskQuestion(questionInput.trim(), null, 0, "STUDENT")
                                        questionInput = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(LenoPrimary)
                                    .testTag("student_ask_question_submit_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Ask Question",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // TEACHER: Can post announcements, messages, or voice notes to the board + Add Lesson Note
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    if (isRecordingTeacherBoardNote) {
                        // LIVE VOICE RECORDING UI FOR TEACHER BOARD NOTE
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val mins = teacherBoardRecordingDurationSec / 60
                                val secs = teacherBoardRecordingDurationSec % 60
                                val timeStr = String.format(Locale.getDefault(), "%d:%02d", mins, secs)

                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "🔴 Recording Voice Note: $timeStr",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )

                                Spacer(modifier = Modifier.weight(1f))

                                // Discard recording
                                IconButton(
                                    onClick = {
                                        audioRecorderHelper.stopRecording()
                                        isRecordingTeacherBoardNote = false
                                        recordedTeacherBoardAudioFile = null
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Cancel Recording",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                // Stop recording & save
                                IconButton(
                                    onClick = {
                                        val finalDuration = if (teacherBoardRecordingDurationSec < 1) 1 else teacherBoardRecordingDurationSec
                                        val recResult = audioRecorderHelper.stopRecording()
                                        isRecordingTeacherBoardNote = false
                                        val audioFile = recResult.getOrNull()
                                        if (audioFile != null && audioFile.exists() && audioFile.length() > 44L) {
                                            recordedTeacherBoardAudioFile = audioFile
                                            teacherBoardAudioDurationSec = finalDuration
                                        }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF2E7D32))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Stop,
                                            contentDescription = "Done Recording",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (isUploadingTeacherBoardAudio) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = LenoPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Posting voice note to board...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        // Attached voice note chip
                        if (recordedTeacherBoardAudioFile != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Voice note attached (${teacherBoardAudioDurationSec}s)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = {
                                            recordedTeacherBoardAudioFile = null
                                            teacherBoardAudioDurationSec = 0
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        // Compact input bar: Type message + Mic button + Send button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    if (teacherBoardMessageInput.isEmpty()) {
                                        Text(
                                            text = "Message or voice note...",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = teacherBoardMessageInput,
                                        onValueChange = { teacherBoardMessageInput = it },
                                        textStyle = TextStyle(
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(LenoPrimary),
                                        maxLines = 3,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("teacher_board_message_input")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            // Mic Button for Teacher Voice Note
                            IconButton(
                                onClick = {
                                    checkAndRequestMic {
                                        audioRecorderHelper.startRecording()
                                        isRecordingTeacherBoardNote = true
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .testTag("teacher_record_board_voice_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Record Teacher Voice Note",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            // Send Button
                            IconButton(
                                onClick = {
                                    if (teacherBoardMessageInput.isNotBlank() || recordedTeacherBoardAudioFile != null) {
                                        isUploadingTeacherBoardAudio = true
                                        coroutineScope.launch {
                                            val audioUrl = recordedTeacherBoardAudioFile?.let { file ->
                                                storageService.uploadVoiceNoteFile(file, classItem.classId).getOrElse { err ->
                                                    isUploadingTeacherBoardAudio = false
                                                    Toast.makeText(
                                                        context,
                                                        err.message ?: "Voice note exceeds the 650 KB limit. Try a shorter recording.",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                    return@launch
                                                }
                                            }
                                            val finalText = if (teacherBoardMessageInput.isNotBlank()) teacherBoardMessageInput.trim() else "🎤 Voice Note"
                                            onAskQuestion(finalText, audioUrl, teacherBoardAudioDurationSec, "TEACHER")
                                            teacherBoardMessageInput = ""
                                            recordedTeacherBoardAudioFile = null
                                            teacherBoardAudioDurationSec = 0
                                            isUploadingTeacherBoardAudio = false
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(LenoPrimary)
                                    .testTag("teacher_board_send_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Post to Board",
                                    tint = Color.White,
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
