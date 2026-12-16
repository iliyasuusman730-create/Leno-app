package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.ClassEntity
import com.example.data.entity.LessonEntity
import com.example.data.entity.UserEntity
import com.example.ui.theme.LenoBlack
import com.example.ui.theme.LenoMonoFont
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryLight
import com.example.ui.theme.LenoPrimaryVeryLight
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.util.CurriculumSectionHelper
import com.example.util.LessonProgressManager

// ----------------------------------------------------
// TAB 0: CURRICULUM SECTIONS & LESSONS
// ----------------------------------------------------
@Composable
internal fun ClassLessonsTab(
    classItem: ClassEntity,
    lessons: List<LessonEntity>,
    isInstructor: Boolean,
    currentUserId: String = "",
    seenByMap: Map<String, Set<String>> = emptyMap(),
    onOpenLesson: (LessonEntity) -> Unit,
    onAddLesson: () -> Unit,
    onEditLesson: ((LessonEntity) -> Unit)? = null,
    onDeleteLesson: ((LessonEntity) -> Unit)? = null,
    onOpenCertificate: ((ClassEntity) -> Unit)? = null,
    isOwnerOrAdmin: Boolean = false,
    onEditPinnedNotice: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isDark = LocalLenoDarkTheme.current
    val updateTick by LessonProgressManager.updateTick.collectAsState()
    var lessonFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Unfinished, 2 = Quizzes

    val sortedLessons = remember(lessons) {
        lessons.sortedWith(compareBy<LessonEntity> { it.orderIndex }.thenBy { it.createdAt })
    }
    val seenLessonIds = remember(seenByMap, currentUserId, sortedLessons, updateTick) {
        sortedLessons.filter { lesson ->
            seenByMap[lesson.lessonId]?.contains(currentUserId) == true ||
                (currentUserId.isNotBlank() && LessonProgressManager.isLessonSeen(context, currentUserId, classItem.classId, lesson.lessonId))
        }.map { it.lessonId }.toSet()
    }
    val filteredLessons = remember(sortedLessons, lessonFilter, currentUserId, updateTick) {
        when (lessonFilter) {
            1 -> sortedLessons.filter { lesson ->
                currentUserId.isBlank() ||
                    (!LessonProgressManager.isLessonSeen(context, currentUserId, classItem.classId, lesson.lessonId) &&
                        !LessonProgressManager.isLessonCompleted(context, currentUserId, classItem.classId, lesson.lessonId))
            }
            2 -> sortedLessons.filter { lesson ->
                lesson.content.contains("[quiz:", ignoreCase = true)
            }
            else -> sortedLessons
        }
    }
    val curriculumSections = remember(filteredLessons) {
        CurriculumSectionHelper.groupLessonsIntoSections(filteredLessons)
    }

    val nextLesson = remember(sortedLessons, currentUserId, updateTick) {
        if (sortedLessons.isEmpty()) null
        else sortedLessons.firstOrNull { lesson ->
            currentUserId.isBlank() ||
                !LessonProgressManager.isLessonCompleted(context, currentUserId, classItem.classId, lesson.lessonId)
        } ?: sortedLessons.firstOrNull()
    }

    val doneBg = if (isDark) Color(0xFF103324) else Color(0xFFF0FDF4)
    val doneBorder = if (isDark) Color(0xFF10B981).copy(alpha = 0.5f) else Color(0xFF86EFAC)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (classItem.pinnedAnnouncement.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) Color(0xFF2B2110) else Color(0xFFFFFBEB),
                border = BorderStroke(
                    1.dp,
                    if (isDark) Color(0xFFF59E0B).copy(alpha = 0.45f) else Color(0xFFFDE68A)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .testTag("classroom_pinned_notice_banner")
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = "Pinned notice",
                                tint = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PINNED NOTICE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                letterSpacing = 0.8.sp
                            )
                        }
                        if (isOwnerOrAdmin && onEditPinnedNotice != null) {
                            Text(
                                text = "Edit",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = LenoPrimary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onEditPinnedNotice() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .testTag("classroom_edit_pinned_notice_inline")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = classItem.pinnedAnnouncement,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (isInstructor) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onAddLesson,
                    colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("add_lesson_btn")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Lesson", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                if (isOwnerOrAdmin && onEditPinnedNotice != null) {
                    OutlinedButton(
                        onClick = onEditPinnedNotice,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("classroom_pin_notice_action")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pin notice",
                            tint = LenoPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (classItem.pinnedAnnouncement.isBlank()) "Pin Notice" else "Notice",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LenoPrimary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        } else if (nextLesson != null && currentUserId.isNotBlank()) {
            // Up Next / Resume Card for students
            val hasSeenNext = seenLessonIds.contains(nextLesson.lessonId)
            val completedCount = remember(sortedLessons, currentUserId, updateTick) {
                sortedLessons.count {
                    LessonProgressManager.isLessonCompleted(context, currentUserId, classItem.classId, it.lessonId)
                }
            }
            val progressFraction = (completedCount.toFloat() / sortedLessons.size.toFloat()).coerceIn(0f, 1f)
            val isCertAwarded = remember(classItem.classId, currentUserId, updateTick) {
                LessonProgressManager.isCertificateAwarded(context, classItem.classId, currentUserId)
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = doneBg,
                border = BorderStroke(1.dp, doneBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clickable { onOpenLesson(nextLesson) }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (completedCount >= sortedLessons.size || seenLessonIds.size >= sortedLessons.size) {
                                "ALL LESSONS READ"
                            } else if (hasSeenNext) {
                                "CONTINUE LESSON"
                            } else {
                                "UP NEXT"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            letterSpacing = 0.8.sp
                        )
                        val readCount = maxOf(completedCount, seenLessonIds.size)
                        Text(
                            text = "$readCount/${sortedLessons.size} read",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = nextLesson.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "~${CurriculumSectionHelper.estimateReadingMinutes(nextLesson)} min read",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { onOpenLesson(nextLesson) },
                            colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (hasSeenNext) "Resume" else "Start",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = LenoPrimary,
                        trackColor = if (isDark) Color(0xFF1B3B2B) else Color(0xFFDCFCE7)
                    )

                    if (isCertAwarded && onOpenCertificate != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onOpenCertificate(classItem) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 44.dp)
                                .testTag("classroom_view_cert_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "View Teacher-Awarded Certificate",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Filter Pills Row when class has lessons
        if (sortedLessons.isNotEmpty()) {
            val filterItems = listOf(
                0 to "All (${sortedLessons.size})",
                1 to "Unread",
                2 to "Quizzes"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                filterItems.forEach { (idx, label) ->
                    val selected = lessonFilter == idx
                    Surface(
                        onClick = { lessonFilter = idx },
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) {
                            if (isDark) MaterialTheme.colorScheme.primaryContainer else LenoPrimaryVeryLight
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) LenoPrimary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (curriculumSections.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (lessonFilter == 2) Icons.Default.Quiz else Icons.Default.Book,
                        contentDescription = null,
                        tint = LenoPrimaryLight,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = when {
                            lessons.isEmpty() -> "Lessons are being prepared by teacher."
                            lessonFilter == 1 -> "All caught up! Every lesson is finished."
                            lessonFilter == 2 -> "No quiz lessons in this class yet."
                            else -> "No lessons found."
                        },
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val firstIncompleteSectionIdx = remember(curriculumSections, currentUserId, updateTick) {
                if (currentUserId.isBlank()) 0
                else curriculumSections.indexOfFirst { sec ->
                    sec.lessons.any { !LessonProgressManager.isLessonCompleted(context, currentUserId, classItem.classId, it.lessonId) }
                }.takeIf { it >= 0 } ?: 0
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("classroom_curriculum_list")
            ) {
                items(curriculumSections.size) { index ->
                    val section = curriculumSections[index]
                    CollapsibleCurriculumSectionCard(
                        section = section,
                        classId = classItem.classId,
                        currentUserId = currentUserId,
                        isLocked = false,
                        initiallyExpanded = index == firstIncompleteSectionIdx || curriculumSections.size <= 2 || lessonFilter != 0,
                        seenLessonIds = seenLessonIds,
                        seenByMap = seenByMap,
                        isInstructor = isInstructor,
                        onOpenLesson = onOpenLesson,
                        onEditLesson = onEditLesson,
                        onDeleteLesson = onDeleteLesson
                    )
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

// ----------------------------------------------------
// TAB 2: CLASS MEMBERS / ROSTER (SEE YOURSELF IN THE CLASS)
// ----------------------------------------------------
@Composable
internal fun ClassMembersTab(
    classItem: ClassEntity,
    currentUser: UserEntity?,
    currentUserName: String,
    currentUserLinoId: String,
    enrolledStudents: List<UserEntity> = emptyList(),
    allUsers: List<UserEntity> = emptyList(),
    isInstructor: Boolean,
    onChatWithInstructor: () -> Unit,
    onOpenCertificate: ((ClassEntity) -> Unit)? = null,
    onAwardCertificate: (studentId: String, studentName: String) -> Unit = { _, _ -> },
    onShowAddStudent: () -> Unit = {},
    onPromptRemoveStudent: (studentId: String, studentName: String) -> Unit = { _, _ -> },
    onOpenProfile: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val progressUpdateTick by LessonProgressManager.updateTick.collectAsState()
    val usersMap = remember(allUsers, enrolledStudents) {
        (allUsers + enrolledStudents).associateBy { it.userId }
    }
    val instructorUser = usersMap[classItem.instructorUserId]
    val otherEnrolled = enrolledStudents.filter { it.userId != currentUser?.userId && it.userId != classItem.instructorUserId }
    val displayedClassmates: List<Triple<String, String, String>> = otherEnrolled.map { student ->
        val name = student.displayName.ifBlank { student.username }
        val linoId = student.linoId.ifBlank { "LEN-${student.userId.replace("usr_", "").padEnd(8, '0').take(8).uppercase()}" }
        Triple(student.userId, name, linoId)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "CLASS INSTRUCTOR",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = 1.sp
            )
        }

        // Instructor Card
        item {
            val isDarkMembers = LocalLenoDarkTheme.current
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDarkMembers) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else LenoPrimaryVeryLight
                ),
                border = BorderStroke(1.dp, if (isDarkMembers) LenoPrimary.copy(alpha = 0.4f) else LenoPrimaryLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (onOpenProfile != null && classItem.instructorUserId.isNotBlank()) {
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenProfile(classItem.instructorUserId) }
                                } else Modifier
                            )
                    ) {
                        LenoAvatar(
                            avatarUrl = instructorUser?.avatarUrl,
                            size = 42.dp,
                            contentDescription = classItem.instructorName,
                            userId = classItem.instructorUserId,
                            username = instructorUser?.username ?: classItem.instructorUsername.ifBlank { classItem.instructorName }
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = classItem.instructorName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = LenoPrimary
                                ) {
                                    Text(
                                        text = "Teacher ✓",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Leno ID: ${classItem.instructorLinoId}",
                                fontSize = 11.sp,
                                fontFamily = LenoMonoFont,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onChatWithInstructor,
                        colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = "Chat",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Chat", fontSize = 11.sp)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(6.dp)) }

        // Enrolled Students Header with Add Student button for teachers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ENROLLED STUDENTS (${displayedClassmates.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.sp
                )

                if (isInstructor) {
                    Button(
                        onClick = onShowAddStudent,
                        colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = "Add Student",
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+ Add Student", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // YOU (Current User) Member Card
        item {
            val isDarkYou = LocalLenoDarkTheme.current
            val myCertAwarded = remember(classItem.classId, currentUser?.userId, progressUpdateTick) {
                if (currentUser?.userId.isNullOrBlank()) false
                else LessonProgressManager.isCertificateAwarded(context, classItem.classId, currentUser?.userId!!)
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDarkYou) Color(0xFF103324) else Color(0xFFE8F5E9)),
                border = BorderStroke(1.5.dp, if (isDarkYou) Color(0xFF10B981).copy(alpha = 0.5f) else Color(0xFF81C784)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        LenoAvatar(
                            avatarUrl = currentUser?.avatarUrl,
                            size = 40.dp,
                            contentDescription = currentUserName,
                            userId = currentUser?.userId,
                            username = currentUser?.username ?: currentUserName
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = currentUserName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (isDarkYou) Color.White else LenoBlack,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF2E7D32)
                                ) {
                                    Text(
                                        text = "YOU (Enrolled) ✓",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Leno ID: $currentUserLinoId",
                                fontSize = 11.sp,
                                fontFamily = LenoMonoFont,
                                color = if (isDarkYou) Color.White.copy(alpha = 0.8f) else LenoBlack
                            )
                        }
                    }

                    if (myCertAwarded && onOpenCertificate != null) {
                        Button(
                            onClick = { onOpenCertificate(classItem) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Cert 🎓", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Active Member",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (displayedClassmates.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isInstructor) "No students enrolled yet. Tap + Add Student or share the class code."
                        else "No other students enrolled yet.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Fellow Enrolled Classmates
        items(displayedClassmates) { classmate ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val classmateUser = usersMap[classmate.first]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (onOpenProfile != null) {
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenProfile(classmate.first) }
                                } else Modifier
                            )
                    ) {
                        LenoAvatar(
                            avatarUrl = classmateUser?.avatarUrl,
                            size = 36.dp,
                            contentDescription = classmate.second,
                            userId = classmate.first,
                            username = classmateUser?.username ?: classmate.second
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = classmate.second,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "Student",
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Leno ID: ${classmate.third}",
                                fontSize = 10.sp,
                                fontFamily = LenoMonoFont,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (isInstructor) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val isCertAwarded = remember(classItem.classId, classmate.first, progressUpdateTick) {
                                LessonProgressManager.isCertificateAwarded(context, classItem.classId, classmate.first)
                            }
                            if (isCertAwarded) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFEF3C7),
                                    border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                                    modifier = Modifier.clickable { onOpenCertificate?.invoke(classItem) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("Awarded 🎓", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E))
                                    }
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onAwardCertificate(classmate.first, classmate.second) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Award Cert", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }

                            // Teacher Remove Student Button
                            IconButton(
                                onClick = { onPromptRemoveStudent(classmate.first, classmate.second) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(MaterialTheme.colorScheme.errorContainer, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Remove student",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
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

// ----------------------------------------------------
// TAB 3: ABOUT / CLASS INFO & SCHOOL SHARING
// ----------------------------------------------------
@Composable
internal fun ClassAboutTab(
    classItem: ClassEntity,
    canEdit: Boolean = false,
    onEditClass: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isDarkAbout = LocalLenoDarkTheme.current
    val classCode = remember(classItem.classId) {
        LessonProgressManager.formatClassCode(classItem.classId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        // School & Private Class Share Card
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isDarkAbout) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else LenoPrimaryVeryLight
            ),
            border = BorderStroke(1.dp, if (isDarkAbout) LenoPrimary.copy(alpha = 0.4f) else LenoPrimaryLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "School & Class Access Code",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkAbout) Color.White else LenoBlack
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (classItem.status.equals("PRIVATE", ignoreCase = true)) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else if (isDarkAbout) {
                            LenoPrimary
                        } else {
                            LenoPrimaryLight
                        }
                    ) {
                        Text(
                            text = if (classItem.status.equals("PRIVATE", ignoreCase = true)) "🔒 Private Class" else "🌐 Public Class",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (classItem.status.equals("PRIVATE", ignoreCase = true)) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else if (isDarkAbout) {
                                Color.White
                            } else {
                                LenoPrimaryDark
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Students can find this class easily by searching the Class Code or your Teacher ID in the Class Search Bar.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 15.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clip = ClipData.newPlainText("Class Code", classCode)
                                clipboard?.setPrimaryClip(clip)
                                Toast.makeText(context, "Class Code $classCode copied! 📋", Toast.LENGTH_SHORT).show()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Class Code", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    classCode,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = LenoMonoFont,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = LenoPrimary, modifier = Modifier.size(14.dp))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clip = ClipData.newPlainText("Teacher ID", classItem.instructorLinoId)
                                clipboard?.setPrimaryClip(clip)
                                Toast.makeText(context, "Teacher ID ${classItem.instructorLinoId} copied! 📋", Toast.LENGTH_SHORT).show()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Teacher ID", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    classItem.instructorLinoId,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = LenoMonoFont,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = LenoPrimary, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { LessonProgressManager.shareClassInvite(context, classItem) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 42.dp)
                        .testTag("about_share_class_invite_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = LenoPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Share Class Invite",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = LenoPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Description",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = classItem.shortDescription,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Class Schedule & Details",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• Level: ${classItem.level}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "• Format: Low-Data Chat + Image Lessons",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "• Schedule: ${classItem.schedule.ifBlank { "Flexible self-paced + active group discussions" }}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "• Access: ${if (classItem.isPaid) classItem.price else "Free"}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (canEdit && onEditClass != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onEditClass,
                colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("classroom_edit_class_btn")
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Edit Class Details", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

// ----------------------------------------------------
// TAB 4: LIVE LESSON (COMING SOON)
// ----------------------------------------------------
@Composable
internal fun ClassLiveLessonTab() {
    val isDark = LocalLenoDarkTheme.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("classroom_live_lesson_tab_content"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = if (isDark) LenoPrimary.copy(alpha = 0.2f) else LenoPrimaryVeryLight,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "Live Lesson",
                        tint = if (isDark) Color(0xFF8CE9C6) else LenoPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = LenoPrimary
            ) {
                Text(
                    text = "COMING SOON",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Live Lesson is Coming Soon",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Interactive live lessons for this class will arrive in an upcoming update.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

