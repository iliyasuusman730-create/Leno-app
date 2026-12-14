package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.entity.ClassEntity
import com.example.data.entity.UserEntity
import com.example.data.model.CommunityReport
import com.example.data.model.SupportChatItem
import com.example.data.model.TeacherApplicationItem
import com.example.ui.theme.LenoOfficialBadge
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryLight
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.util.MediaSaveHelper
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun MetricCard(
    title: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun ApplicationCard(
    application: TeacherApplicationItem,
    isProcessing: Boolean,
    onViewCredentialPhoto: (String) -> Unit = {},
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isOpeningFile by remember { mutableStateOf(false) }
    var fileTextPreview by remember { mutableStateOf<Pair<String, String>?>(null) }
    val dateStr = remember(application.submittedAt) {
        if (application.submittedAt > 0) {
            SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(application.submittedAt))
        } else "Recently"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header: Applicant info & Status chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = application.applicantName.ifBlank { "Leno Applicant" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val handleOrId = remember(application.applicantUsername, application.username, application.lenoId, application.userId) {
                            val cleanUser = application.applicantUsername.ifBlank { application.username }
                                .removePrefix("@")
                                .trim()
                            val cleanId = application.lenoId.ifBlank {
                                if (application.userId.isNotBlank()) {
                                    "LEN-" + application.userId.replace("usr_", "").padEnd(8, '0').take(8).uppercase()
                                } else ""
                            }
                            when {
                                cleanUser.isNotBlank() && cleanId.isNotBlank() -> "@$cleanUser • $cleanId"
                                cleanUser.isNotBlank() -> "@$cleanUser"
                                cleanId.isNotBlank() -> cleanId
                                else -> application.userId
                            }
                        }
                        Text(
                            text = handleOrId,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Status Pill
                StatusBadge(status = application.status)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Subject and Teaching Level banner
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Subject: ${application.effectiveSubject}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Text(
                        text = application.teachingLevel,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Qualification & Experience
            if (application.educationQualification.isNotBlank()) {
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(vertical = 2.dp)) {
                    Text("🎓", fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = application.educationQualification,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (application.teachingExperience.isNotBlank()) {
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(vertical = 2.dp)) {
                    Text("⏱️", fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = application.teachingExperience,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (application.teacherIntro.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"${application.teacherIntro}\"",
                        fontSize = 11.sp,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            if (application.hasCredentialAttachments) {
                Spacer(modifier = Modifier.height(8.dp))
                val credPhoto = application.credentialPhotoUrl
                val credFileUrl = application.credentialFileUrl
                val credFileName = application.credentialFileName ?: "Submitted File"
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = LenoPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = application.credentialLabel.ifBlank {
                                    if (credFileUrl != null) credFileName else "Verification Credential"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (credPhoto != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val canRenderRemoteOrLocal = remember(credPhoto) {
                                credPhoto.startsWith("http", ignoreCase = true) ||
                                    credPhoto.startsWith("data:", ignoreCase = true) ||
                                    credPhoto.startsWith("content:", ignoreCase = true) ||
                                    File(credPhoto).exists()
                            }
                            if (canRenderRemoteOrLocal) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(124.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onViewCredentialPhoto(credPhoto) }
                                        .testTag("admin_credential_photo_${application.userId}")
                                ) {
                                    AsyncImage(
                                        model = if (credPhoto.startsWith("http", ignoreCase = true) ||
                                            credPhoto.startsWith("data:", ignoreCase = true) ||
                                            credPhoto.startsWith("content:", ignoreCase = true)
                                        ) credPhoto else File(credPhoto),
                                        contentDescription = "Teacher Credential Photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = Color.Black.copy(alpha = 0.62f),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Tap to inspect",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "Credential photo is unavailable locally on this device.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (credFileUrl != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            fun handleAttachment(forceSave: Boolean) {
                                if (isOpeningFile) return
                                isOpeningFile = true
                                scope.launch {
                                    val result = MediaSaveHelper.openOrSaveAttachment(
                                        context = context,
                                        fileName = credFileName,
                                        source = credFileUrl,
                                        forceSaveToDownloads = forceSave
                                    )
                                    isOpeningFile = false
                                    result.onSuccess { outcome ->
                                        when {
                                            outcome.imageUrl != null -> onViewCredentialPhoto(outcome.imageUrl)
                                            outcome.textPreview != null -> fileTextPreview = credFileName to outcome.textPreview
                                            outcome.message.isNotBlank() -> Toast.makeText(context, outcome.message, Toast.LENGTH_SHORT).show()
                                        }
                                    }.onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Unable to open submitted file.", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = "Submitted teacher document",
                                        tint = LenoPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = credFileName,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Teacher Credential File",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    OutlinedButton(
                                        onClick = { handleAttachment(forceSave = false) },
                                        enabled = !isOpeningFile,
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("admin_credential_open_file_${application.userId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.OpenInNew,
                                            contentDescription = "Open file",
                                            tint = LenoPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isOpeningFile) "..." else "Open",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = LenoPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { handleAttachment(forceSave = true) },
                                        enabled = !isOpeningFile,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("admin_credential_save_file_${application.userId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Download,
                                            contentDescription = "Save file to Downloads",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            fileTextPreview?.let { (docName, docText) ->
                AlertDialog(
                    onDismissRequest = { fileTextPreview = null },
                    title = {
                        Text(
                            text = docName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    },
                    text = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = docText,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val fileUrl = application.credentialFileUrl
                                fileTextPreview = null
                                if (!fileUrl.isNullOrBlank()) {
                                    scope.launch {
                                        MediaSaveHelper.openOrSaveAttachment(
                                            context = context,
                                            fileName = docName,
                                            source = fileUrl,
                                            forceSaveToDownloads = true
                                        ).onSuccess { outcome ->
                                            if (outcome.message.isNotBlank()) {
                                                Toast.makeText(context, outcome.message, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary)
                        ) {
                            Text("Save to Downloads")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { fileTextPreview = null }) {
                            Text("Close")
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Timestamp footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Submitted: $dateStr",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (application.isApproved && application.reviewedAt > 0) {
                    val approvedDate = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(application.reviewedAt))
                    Text(
                        text = "Approved: $approvedDate",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Action Buttons for PENDING application
            if (application.isPending) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                        border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reject", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onApprove,
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        modifier = Modifier.weight(2f)
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = "Approve (Role -> 'teacher')",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun StatusBadge(status: String) {
    val isDarkBadge = LocalLenoDarkTheme.current
    val (bgColor, textColor, label) = when (status.uppercase()) {
        "APPROVED" -> if (isDarkBadge) Triple(Color(0xFF064E3B), Color(0xFFA7F3D0), "APPROVED") else Triple(Color(0xFFD1FAE5), Color(0xFF065F46), "APPROVED")
        "REJECTED" -> if (isDarkBadge) Triple(Color(0xFF7F1D1D), Color(0xFFFECACA), "REJECTED") else Triple(Color(0xFFFEE2E2), Color(0xFF991B1B), "REJECTED")
        else -> if (isDarkBadge) Triple(Color(0xFF452408), Color(0xFFFDE68A), "PENDING REVIEW") else Triple(Color(0xFFFEF3C7), Color(0xFF92400E), "PENDING REVIEW")
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
internal fun UserAdminCard(
    user: UserEntity,
    isProcessing: Boolean,
    onPromoteToTeacher: () -> Unit,
    onDemoteToUser: () -> Unit,
    onToggleRestrict: () -> Unit,
    onDeleteUser: () -> Unit
) {
    val isTeacher = user.isTeacher || user.role.equals("TEACHER", ignoreCase = true)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LenoAvatar(
                    avatarUrl = user.avatarUrl,
                    size = 44.dp,
                    isOfficial = user.isOfficial,
                    username = user.username,
                    userId = user.userId
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = user.displayName.ifBlank { "User ${user.userId.take(6)}" },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (user.isOfficial) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Verified",
                                tint = LenoPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    val userHandleOrId = remember(user.username, user.linoId, user.userId) {
                        val uName = user.username.removePrefix("@").trim()
                        val uLeno = user.linoId.ifBlank {
                            if (user.userId.isNotBlank()) "LEN-" + user.userId.replace("usr_", "").padEnd(8, '0').take(8).uppercase() else ""
                        }
                        when {
                            uName.isNotBlank() && uLeno.isNotBlank() -> "@$uName • $uLeno"
                            uName.isNotBlank() -> "@$uName"
                            uLeno.isNotBlank() -> uLeno
                            else -> user.userId
                        }
                    }
                    Text(
                        text = userHandleOrId,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Current Role and Restriction Badges
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (user.isRestricted) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = "RESTRICTED",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isTeacher) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (isTeacher) "TEACHER" else "USER",
                            color = if (isTeacher) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (isTeacher && user.assignedSubject.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.School, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Assigned Subject: ${user.assignedSubject}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Row
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = LenoPrimary)
                } else {
                    if (isTeacher) {
                        OutlinedButton(
                            onClick = onPromoteToTeacher,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurface)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Subject", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        TextButton(
                            onClick = onDemoteToUser,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFDC2626)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Demote", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onPromoteToTeacher,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Make Teacher", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Restrict / Unrestrict button
                    OutlinedButton(
                        onClick = onToggleRestrict,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (user.isRestricted) MaterialTheme.colorScheme.onSurface else Color(0xFFD97706)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (user.isRestricted) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (user.isRestricted) "Unrestrict" else "Restrict",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Delete User button (for non-owner/non-system accounts)
                    if (!user.isOfficial && user.userId != "usr_officialjaiby_2026" && !user.isOwner) {
                        IconButton(
                            onClick = onDeleteUser,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete User",
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

data class ApprovedTeacherRecord(
    val userId: String,
    val name: String,
    val username: String,
    val email: String,
    val subject: String,
    val userEntity: UserEntity?
)

data class PlatformActivityEvent(
    val id: String,
    val title: String,
    val description: String,
    val timestamp: Long,
    val type: String, // "TEACHER_APPROVED", "TEACHER_PENDING", "CLASS_CREATED", "USER_REGISTERED"
    val badge: String,
    val badgeColor: Color
)

internal fun formatPlatformRelativeTime(millis: Long): String {
    if (millis <= 0) return "Recently"
    val diff = System.currentTimeMillis() - millis
    val minutes = diff / (1000 * 60)
    val hours = minutes / 60
    val days = hours / 24
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(millis))
    }
}

@Composable
internal fun OwnerActivitiesOverview(
    directoryUsers: List<UserEntity>,
    applications: List<TeacherApplicationItem>,
    allClasses: List<ClassEntity>,
    onManageUser: (UserEntity) -> Unit,
    onFilterApplications: (String) -> Unit,
    onRefreshData: () -> Unit,
    onBroadcast: (title: String, body: String, category: String, photoPath: String?, alsoPostToCommunity: Boolean, onResult: (Boolean, String) -> Unit) -> Unit
) {
    val pendingCount = applications.count { it.isPending }

    // Aggregate unique approved teachers from applications and users table
    val approvedTeachers = remember(directoryUsers, applications) {
        val seen = mutableSetOf<String>()
        val list = mutableListOf<ApprovedTeacherRecord>()
        applications.filter { it.isApproved }.forEach { app ->
            if (seen.add(app.userId)) {
                val user = directoryUsers.find { it.userId == app.userId }
                list.add(
                    ApprovedTeacherRecord(
                        userId = app.userId,
                        name = app.applicantName.ifBlank { user?.displayName ?: user?.username ?: "Teacher" },
                        username = app.applicantUsername.ifBlank { user?.username ?: "" },
                        email = app.applicantEmail.ifBlank { user?.email ?: "" },
                        subject = app.effectiveSubject,
                        userEntity = user
                    )
                )
            }
        }
        directoryUsers.filter { it.isTeacher || it.role.equals("TEACHER", true) }.forEach { u ->
            if (seen.add(u.userId)) {
                list.add(
                    ApprovedTeacherRecord(
                        userId = u.userId,
                        name = u.displayName.ifBlank { u.username },
                        username = u.username,
                        email = u.email,
                        subject = u.assignedSubject.ifBlank { "Accredited Teacher" },
                        userEntity = u
                    )
                )
            }
        }
        list
    }

    // Build timeline of platform activity events
    val activityEvents = remember(applications, allClasses, directoryUsers) {
        val events = mutableListOf<PlatformActivityEvent>()

        applications.filter { it.isApproved }.forEach { app ->
            events.add(
                PlatformActivityEvent(
                    id = "appr_${app.applicationId.ifBlank { app.userId }}",
                    title = "Teacher Approved ✓",
                    description = "${app.applicantName} accredited for ${app.effectiveSubject}",
                    timestamp = if (app.submittedAt > 0) app.submittedAt else System.currentTimeMillis() - 3600000,
                    type = "TEACHER_APPROVED",
                    badge = "Approved",
                    badgeColor = Color(0xFF059669)
                )
            )
        }

        applications.filter { it.isPending }.forEach { app ->
            events.add(
                PlatformActivityEvent(
                    id = "pend_${app.applicationId.ifBlank { app.userId }}",
                    title = "Teacher Application Submitted",
                    description = "${app.applicantName} applied for ${app.effectiveSubject}",
                    timestamp = if (app.submittedAt > 0) app.submittedAt else System.currentTimeMillis() - 1800000,
                    type = "TEACHER_PENDING",
                    badge = "Pending Review",
                    badgeColor = Color(0xFFD97706)
                )
            )
        }

        allClasses.forEach { cls ->
            events.add(
                PlatformActivityEvent(
                    id = "cls_${cls.classId}",
                    title = "Class Published",
                    description = "'${cls.title}' in ${cls.subject} by ${cls.instructorName.ifBlank { cls.instructorUsername }}",
                    timestamp = if (cls.createdAt > 0) cls.createdAt else System.currentTimeMillis() - 7200000,
                    type = "CLASS_CREATED",
                    badge = cls.level,
                    badgeColor = LenoPrimary
                )
            )
        }

        directoryUsers.take(8).forEach { u ->
            events.add(
                PlatformActivityEvent(
                    id = "usr_${u.userId}",
                    title = "User Registered",
                    description = "@${u.username} joined Leno",
                    timestamp = if (u.createdAt > 0) u.createdAt else System.currentTimeMillis() - 14400000,
                    type = "USER_REGISTERED",
                    badge = u.role,
                    badgeColor = Color(0xFF6B7280)
                )
            )
        }

        events.sortedByDescending { it.timestamp }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Platform Metrics Grid
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Platform Summary Metrics",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(
                            onClick = onRefreshData,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Refresh", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricCard(
                            title = "Total Users",
                            count = directoryUsers.size,
                            color = LenoPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            title = "Approved Teachers",
                            count = approvedTeachers.size,
                            color = Color(0xFF059669),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricCard(
                            title = "Published Classes",
                            count = allClasses.size,
                            color = Color(0xFF4F46E5),
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            title = "Pending Applications",
                            count = pendingCount,
                            color = Color(0xFFD97706),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Official Leno Studio & Broadcast Composer
        item {
            OfficialLenoBroadcastStudio(
                onBroadcast = onBroadcast
            )
        }

        // Approved Teachers Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Teacher Management (${approvedTeachers.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        fontSize = 15.sp
                    )
                }
                TextButton(
                    onClick = { onFilterApplications("APPROVED") },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                ) {
                    Text("View Applications", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (approvedTeachers.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.School, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "No approved teachers yet.",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Review and approve submissions in the Applications tab.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(approvedTeachers, key = { it.userId }) { teacher ->
                val teacherClassesCount = allClasses.count { it.instructorUserId == teacher.userId }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, LenoPrimaryLight)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = teacher.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = teacher.subject,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "@${teacher.username} • $teacherClassesCount classes created",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        val targetUser = teacher.userEntity ?: UserEntity(
                            userId = teacher.userId,
                            username = teacher.username,
                            displayName = teacher.name,
                            email = teacher.email,
                            role = "TEACHER",
                            assignedSubject = teacher.subject
                        )
                        OutlinedButton(
                            onClick = { onManageUser(targetUser) },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurface)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Manage", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        // Live Platform Activities Section
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Timeline, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Recent Platform Activities (${activityEvents.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    fontSize = 15.sp
                )
            }
        }

        items(activityEvents, key = { it.id }) { event ->
            val icon = when (event.type) {
                "TEACHER_APPROVED" -> Icons.Default.Verified
                "TEACHER_PENDING" -> Icons.Default.HourglassEmpty
                "CLASS_CREATED" -> Icons.Default.Book
                else -> Icons.Default.Person
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(event.badgeColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = event.badgeColor, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = event.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = event.badgeColor.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = event.badge,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = event.badgeColor,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = event.description,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = formatPlatformRelativeTime(event.timestamp),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
internal fun OfficialLenoBroadcastStudio(
    onBroadcast: (title: String, body: String, category: String, photoPath: String?, alsoPostToCommunity: Boolean, onResult: (Boolean, String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var postTitle by remember { mutableStateOf("") }
    var postBody by remember { mutableStateOf("") }
    val categories = listOf("Announcement", "Feature Update", "Class Notice", "Security Alert")
    var selectedCategory by remember { mutableStateOf(categories[0]) }
    var attachedPhotoPath by remember { mutableStateOf<String?>(null) }
    var alsoPostToCommunity by remember { mutableStateOf(true) }
    var isBroadcasting by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val file = File(context.filesDir, "broadcast_photo_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(file).use { output ->
                        input.copyTo(output)
                    }
                }
                attachedPhotoPath = file.absolutePath
            } catch (e: Exception) {
                attachedPhotoPath = uri.toString()
            }
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = LenoOfficialBadge.copy(alpha = 0.08f)),
        border = BorderStroke(1.5.dp, LenoOfficialBadge.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("official_leno_broadcast_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OfficialVerifiedBadge(size = 22.dp, isGold = true)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Official Leno Broadcast Studio",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Publish updates & gallery media as @leno to all members",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = postTitle,
                onValueChange = { postTitle = it },
                label = { Text("Announcement Title *", fontSize = 12.sp) },
                placeholder = { Text("e.g. New Mathematics & JAMB Classes Published") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("official_broadcast_title_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = postBody,
                onValueChange = { postBody = it },
                label = { Text("Message Body *", fontSize = 12.sp) },
                placeholder = { Text("Write official message broadcast to all users...") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("official_broadcast_body_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Category Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LenoOfficialBadge,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Attached Photo Preview or Upload Button
            val currentPhoto = attachedPhotoPath
            if (currentPhoto != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                ) {
                    AsyncImage(
                        model = currentPhoto,
                        contentDescription = "Attached Broadcast Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                    )
                    IconButton(
                        onClick = { attachedPhotoPath = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                            .size(28.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove Photo", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("broadcast_upload_gallery_btn"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = LenoOfficialBadge, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Attach Picture from Gallery", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Surface(
                onClick = { alsoPostToCommunity = !alsoPostToCommunity },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                border = BorderStroke(
                    1.dp,
                    if (alsoPostToCommunity) LenoOfficialBadge.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("official_broadcast_community_toggle")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = alsoPostToCommunity,
                        onCheckedChange = { alsoPostToCommunity = it },
                        colors = CheckboxDefaults.colors(checkedColor = LenoOfficialBadge)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Also publish to Community as Official Leno (@leno)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Appears publicly on Community feed with gold badge",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {
                    if (postTitle.isBlank() || postBody.isBlank()) {
                        Toast.makeText(context, "Please enter title and message body.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isBroadcasting = true
                    onBroadcast(postTitle.trim(), postBody.trim(), selectedCategory, attachedPhotoPath, alsoPostToCommunity) { success, msg ->
                        isBroadcasting = false
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        if (success) {
                            postTitle = ""
                            postBody = ""
                            attachedPhotoPath = null
                        }
                    }
                },
                enabled = !isBroadcasting,
                colors = ButtonDefaults.buttonColors(containerColor = LenoOfficialBadge),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_official_broadcast_btn")
            ) {
                if (isBroadcasting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Broadcasting...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Publish Broadcast to All Users", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun SupportInboxView(
    openChats: List<SupportChatItem>,
    onReplyChat: (SupportChatItem) -> Unit,
    onCloseChat: (SupportChatItem) -> Unit,
    openReports: List<CommunityReport> = emptyList(),
    onDismissReport: (CommunityReport) -> Unit = {},
    onRemoveReportedPost: (CommunityReport) -> Unit = {}
) {
    val activeReports = remember(openReports) {
        openReports.filter { it.status == "OPEN" }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        if (activeReports.isNotEmpty()) {
            Text(
                text = "Community Reports (${activeReports.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
            )
            activeReports.take(5).forEach { report ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("admin_community_report_${report.id}")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Reported by ${report.reporterName} • ${report.reason}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (report.postTextPreview.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "\"${report.postTextPreview}\"",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onRemoveReportedPost(report) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(36.dp)
                            ) {
                                Text(
                                    text = if (report.postId.startsWith("school:")) "Remove School" else "Remove Post",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = { onDismissReport(report) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("Dismiss", fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Open Support Inquiries",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${openChats.size} user conversation(s) awaiting response",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (openChats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Inbox Zero! 🎉",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "No open support tickets at this time. When users open support chats, they will appear here.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(openChats, key = { it.chatId }) { chat ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("support_chat_item_${chat.chatId}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = LenoPrimary,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = chat.userName.take(1).uppercase(),
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = chat.userName.ifBlank { "Leno User" },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "ID: ${chat.userId.take(12)}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF059669).copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "OPEN",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = chat.lastMessage.ifBlank { "Support chat session" },
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onReplyChat(chat) },
                                    colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .testTag("reply_support_chat_btn_${chat.chatId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reply to User", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = { onCloseChat(chat) },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(38.dp)
                                ) {
                                    Text("Resolve Ticket", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
