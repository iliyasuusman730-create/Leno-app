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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.LenoRepository
import com.example.data.entity.LenoBadgeTier
import com.example.data.entity.UserEntity
import com.example.data.model.CommunityComment
import com.example.data.model.CommunityParser
import com.example.data.model.CommunityPost
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.example.ui.theme.LenoOfficialBadge
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryVeryLight
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.util.TimeUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunityComposerDialog(
    currentUser: UserEntity?,
    registeredUsers: List<UserEntity>,
    initialText: String = "",
    initialPostType: String = CommunityPost.POST_TYPE_STANDARD,
    initialHelpTopic: String = "General",
    editingPost: CommunityPost? = null,
    allowPostAsOfficial: Boolean = currentUser != null &&
        (currentUser.isAdmin || currentUser.isOwner ||
            currentUser.role.equals("ADMIN", ignoreCase = true) ||
            currentUser.role.equals("OWNER", ignoreCase = true)),
    onDismiss: () -> Unit,
    onPublish: (text: String, imageUri: Uri?, postType: String, helpTopic: String, postAsOfficial: Boolean, videoUri: Uri?, videoDurationSec: Int, onDone: (Boolean, String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalLenoDarkTheme.current
    val isEditMode = editingPost != null
    val startingText = editingPost?.text ?: initialText
    var textValue by remember(editingPost?.id, startingText) {
        mutableStateOf(TextFieldValue(startingText, TextRange(startingText.length)))
    }
    var selectedPostType by remember(editingPost?.id, initialPostType) {
        mutableStateOf(CommunityParser.normalizePostType(editingPost?.postType ?: initialPostType))
    }
    var selectedHelpTopic by remember(editingPost?.id, initialHelpTopic) {
        val raw = editingPost?.helpTopic?.takeIf { it.isNotBlank() } ?: initialHelpTopic
        mutableStateOf(CommunityParser.normalizeHelpTopic(raw))
    }
    var postAsOfficial by remember(editingPost?.id) {
        mutableStateOf(editingPost?.authorId == LenoRepository.OFFICIAL_LENO_ID)
    }
    val isHelpMode = selectedPostType == CommunityPost.POST_TYPE_HELP
    var selectedImageUri by remember(editingPost?.id) { mutableStateOf<Uri?>(null) }
    var selectedVideoUri by remember(editingPost?.id) { mutableStateOf<Uri?>(null) }
    var selectedVideoDurationSec by remember(editingPost?.id) { mutableStateOf(0) }
    var showVideoGuideDialog by remember { mutableStateOf(false) }
    var isPublishing by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val maxVideoBytes = 25L * 1024L * 1024L
            val mime = context.contentResolver.getType(uri)?.lowercase()?.trim().orEmpty()
            if (mime.isNotBlank() && !mime.startsWith("video/")) {
                Toast.makeText(context, "Please select an MP4, MOV, or WebM video file.", Toast.LENGTH_LONG).show()
                return@rememberLauncherForActivityResult
            }
            val fileSize = try {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            } catch (_: Exception) {
                -1L
            }
            if (fileSize > maxVideoBytes) {
                val mb = String.format(java.util.Locale.US, "%.1f", fileSize / (1024.0 * 1024.0))
                Toast.makeText(context, "Video is $mb MB. Maximum size is 25 MB.", Toast.LENGTH_LONG).show()
                return@rememberLauncherForActivityResult
            }

            val retriever = android.media.MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val durationStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                val durationMs = durationStr?.toLongOrNull() ?: 0L
                if (durationMs <= 0L) {
                    Toast.makeText(context, "Could not determine video length. Please select a valid MP4 or MOV video.", Toast.LENGTH_LONG).show()
                } else if (durationMs < 30000L) {
                    val sec = durationMs / 1000
                    Toast.makeText(context, "Video is too short (${sec}s). Short videos must be at least 30 seconds.", Toast.LENGTH_LONG).show()
                } else if (durationMs > 60999L) {
                    val sec = durationMs / 1000
                    Toast.makeText(context, "Video is too long (${sec}s). Short videos are 1 minute max.", Toast.LENGTH_LONG).show()
                } else {
                    val durationSec = ((durationMs + 500) / 1000).toInt().coerceIn(30, 60)
                    selectedVideoUri = uri
                    selectedVideoDurationSec = durationSec
                    Toast.makeText(context, "Short video attached (${durationSec}s)!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Could not inspect video: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {}
            }
        }
    }

    val activeMention = remember(textValue) {
        CommunityParser.findActiveMentionQuery(textValue.text, textValue.selection.end)
    }
    val mentionCandidates = remember(activeMention, registeredUsers, currentUser?.userId) {
        if (activeMention != null) {
            CommunityParser.searchMentionCandidates(
                query = activeMention.query,
                registeredUsers = registeredUsers,
                excludeUserId = currentUser?.userId
            )
        } else emptyList()
    }
    val detectedHashtags = remember(textValue.text) {
        CommunityParser.extractHashtagPairs(textValue.text, 15)
    }

    Dialog(
        onDismissRequest = { if (!isPublishing) onDismiss() },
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
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (!isPublishing) onDismiss() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("community_composer_close_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close composer")
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = when {
                                    isEditMode && isHelpMode -> "Edit Question"
                                    isEditMode -> "Edit Post"
                                    isHelpMode -> "Ask & Solve"
                                    else -> "New Community Post"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = when {
                                    isHelpMode -> "Get verified answers & message helpers"
                                    isEditMode -> "Update text, #tags, and @mentions"
                                    else -> "Public feed • Use #tags and @mentions"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val hasExistingImage = editingPost?.imageUrl?.isNotBlank() == true
                    val hasExistingVideo = editingPost?.videoUrl?.isNotBlank() == true
                    val canPublish = !isPublishing && (textValue.text.isNotBlank() || selectedImageUri != null || selectedVideoUri != null || hasExistingImage || hasExistingVideo)
                    Button(
                        onClick = {
                            if (canPublish) {
                                isPublishing = true
                                val topicArg = if (isHelpMode) selectedHelpTopic else ""
                                onPublish(
                                    textValue.text,
                                    selectedImageUri,
                                    selectedPostType,
                                    topicArg,
                                    postAsOfficial && allowPostAsOfficial,
                                    selectedVideoUri,
                                    selectedVideoDurationSec
                                ) { ok, msg ->
                                    isPublishing = false
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    if (ok) onDismiss()
                                }
                            }
                        },
                        enabled = canPublish,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("community_publish_btn")
                    ) {
                        if (isPublishing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = when {
                                isPublishing && isEditMode -> "Saving..."
                                isPublishing -> "Posting..."
                                isEditMode -> "Save"
                                isHelpMode -> "Ask Now"
                                else -> "Publish"
                            },
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Author preview row (shows Official Leno when toggle is active)
                    val previewOfficial = postAsOfficial && allowPostAsOfficial
                    if (currentUser != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LenoAvatar(
                                avatarUrl = if (previewOfficial) {
                                    "android.resource://com.example/drawable/ic_official_leno_avatar"
                                } else {
                                    currentUser.avatarUrl
                                },
                                isOfficial = previewOfficial || currentUser.isOfficial || currentUser.userId == LenoRepository.OFFICIAL_LENO_ID,
                                size = 40.dp,
                                contentDescription = if (previewOfficial) "Official Leno" else currentUser.displayName,
                                userId = if (previewOfficial) LenoRepository.OFFICIAL_LENO_ID else currentUser.userId,
                                username = if (previewOfficial) "leno" else currentUser.username
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (previewOfficial) "Official Leno" else currentUser.displayName.ifBlank { currentUser.username },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp
                                    )
                                    if (previewOfficial || currentUser.badgeTier != LenoBadgeTier.NONE) {
                                        Spacer(modifier = Modifier.width(5.dp))
                                        OfficialVerifiedBadge(
                                            size = 15.dp,
                                            isGold = previewOfficial || currentUser.hasGoldBadge
                                        )
                                    }
                                }
                                Text(
                                    text = if (previewOfficial) "@leno • Official Announcement Channel" else "@${currentUser.username}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (previewOfficial) LenoOfficialBadge else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (allowPostAsOfficial && !isEditMode) {
                        Surface(
                            onClick = { postAsOfficial = !postAsOfficial },
                            shape = RoundedCornerShape(14.dp),
                            color = if (postAsOfficial) {
                                LenoOfficialBadge.copy(alpha = if (isDark) 0.22f else 0.12f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                width = if (postAsOfficial) 1.5.dp else 0.75.dp,
                                color = if (postAsOfficial) LenoOfficialBadge else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("community_post_as_official_toggle")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    OfficialVerifiedBadge(size = 18.dp, isGold = true)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Publish as Official Leno (@leno)",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Appears in Community from the official Leno channel",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = postAsOfficial,
                                    onCheckedChange = { postAsOfficial = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = LenoOfficialBadge
                                    )
                                )
                            }
                        }
                    }

                    // Post Mode Switcher: Standard Post vs Ask & Solve
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple(CommunityPost.POST_TYPE_STANDARD, "Standard Post", Icons.Default.Forum),
                            Triple(CommunityPost.POST_TYPE_HELP, "Ask & Solve", Icons.Default.HelpOutline)
                        ).forEach { (modeKey, modeLabel, modeIcon) ->
                            val selected = selectedPostType == modeKey
                            Surface(
                                onClick = { selectedPostType = modeKey },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    if (isDark) LenoPrimary.copy(alpha = 0.22f) else LenoPrimaryVeryLight
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 0.75.dp,
                                    color = if (selected) LenoPrimary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag(
                                        if (modeKey == CommunityPost.POST_TYPE_HELP) "composer_mode_help"
                                        else "composer_mode_standard"
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = modeIcon,
                                        contentDescription = null,
                                        tint = if (selected) {
                                            if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = modeLabel,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) {
                                            if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (isHelpMode) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Subject / Topic",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CommunityPost.HELP_TOPICS.forEach { topic ->
                                    val selected = selectedHelpTopic.equals(topic, ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = { selectedHelpTopic = topic },
                                        label = {
                                            Text(
                                                text = topic,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = LenoPrimary,
                                            selectedLabelColor = Color.White,
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(
                                            "composer_topic_${topic.lowercase().replace(" ", "_")}"
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Text Editor
                    OutlinedTextField(
                        value = textValue,
                        onValueChange = { if (it.text.length <= 4000) textValue = it },
                        placeholder = {
                            Text(
                                if (isHelpMode) {
                                    "What do you need help with in $selectedHelpTopic?\nExplain clearly so teachers or peers can solve it & message you!"
                                } else {
                                    "Share an update, lesson tip, question, or announcement...\nAdd #hashtags and @mention students or teachers!"
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        minLines = 5,
                        maxLines = 12,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LenoPrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("community_composer_input")
                    )

                    // Live @mention autocomplete popup
                    if (activeMention != null) {
                        CommunityMentionSuggestionPopup(
                            candidates = mentionCandidates,
                            query = activeMention.query,
                            onSelectUser = { user ->
                                val (updated, nextCursor) = CommunityParser.insertMention(
                                    text = textValue.text,
                                    queryState = activeMention,
                                    username = user.username
                                )
                                textValue = TextFieldValue(updated, TextRange(nextCursor))
                            }
                        )
                    }

                    // Live #hashtag chips preview
                    if (detectedHashtags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            detectedHashtags.forEach { (_, displayTag) ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isDark) LenoPrimary.copy(alpha = 0.2f) else LenoPrimaryVeryLight,
                                    border = BorderStroke(0.5.dp, LenoPrimary.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = "#$displayTag",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Existing post image preview during Edit Mode or Selected Image Preview
                    if (isEditMode && editingPost?.imageUrl?.isNotBlank() == true) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            AsyncImage(
                                model = editingPost.imageUrl,
                                contentDescription = "Existing post image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 140.dp, max = 220.dp)
                            )
                        }
                    } else {
                        selectedImageUri?.let { uri ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                            ) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Selected photo preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 160.dp, max = 260.dp)
                                    )
                                IconButton(
                                    onClick = { selectedImageUri = null },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.6f))
                                        .testTag("community_remove_photo_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        selectedVideoUri?.let { uri ->
                            val durationText = remember(selectedVideoDurationSec) {
                                val mins = selectedVideoDurationSec / 60
                                val secs = selectedVideoDurationSec % 60
                                "$mins:${if (secs < 10) "0$secs" else "$secs"}"
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("community_selected_video_preview")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(LenoPrimary.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Videocam,
                                                contentDescription = null,
                                                tint = LenoPrimary,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "Short Video",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = LenoPrimary.copy(alpha = 0.15f)
                                                ) {
                                                    Text(
                                                        text = durationText,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = LenoPrimaryDark,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "30s – 1m • MP4/MOV ready to publish",
                                                fontSize = 11.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            selectedVideoUri = null
                                            selectedVideoDurationSec = 0
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("community_remove_video_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove video",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Toolbar: Add Photo, Add Video, Insert #, Insert @, Character Counter
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!isEditMode) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("community_add_photo_btn")
                            ) {
                                Icon(
                                    Icons.Default.AddPhotoAlternate,
                                    contentDescription = "Add Photo",
                                    tint = LenoPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Photo", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }

                            OutlinedButton(
                                onClick = { showVideoGuideDialog = true },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("community_add_video_btn")
                            ) {
                                Icon(
                                    Icons.Default.Videocam,
                                    contentDescription = "Add Video",
                                    tint = LenoPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Video", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        IconButton(
                            onClick = {
                                val pos = textValue.selection.end.coerceIn(0, textValue.text.length)
                                val prefix = if (pos > 0 && !textValue.text[pos - 1].isWhitespace()) " #" else "#"
                                val updated = textValue.text.substring(0, pos) + prefix + textValue.text.substring(pos)
                                textValue = TextFieldValue(updated, TextRange(pos + prefix.length))
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Tag, contentDescription = "Insert hashtag", tint = LenoPrimary)
                        }

                        IconButton(
                            onClick = {
                                val pos = textValue.selection.end.coerceIn(0, textValue.text.length)
                                val prefix = if (pos > 0 && !textValue.text[pos - 1].isWhitespace()) " @" else "@"
                                val updated = textValue.text.substring(0, pos) + prefix + textValue.text.substring(pos)
                                textValue = TextFieldValue(updated, TextRange(pos + prefix.length))
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.AlternateEmail, contentDescription = "Mention user", tint = LenoPrimary)
                        }
                    }

                    Text(
                        text = "${textValue.text.length}/4000",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (showVideoGuideDialog) {
                AlertDialog(
                    onDismissRequest = { showVideoGuideDialog = false },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = null,
                                tint = LenoPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Short Video Upload Guide",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Share clear, helpful educational videos with the Leno community:",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "• Content: Quick lesson explanations, solved problems, study tips, or learning demonstrations.",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "• Duration: 30 seconds to 1 minute (60s max).",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "• Format & Quality: MP4, MOV, or WebM with clear audio and good lighting.",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "• File Size: Up to 25 MB for fast upload and smooth playback.",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showVideoGuideDialog = false
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                            modifier = Modifier.testTag("video_guide_continue_btn")
                        ) {
                            Text("Choose Video", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showVideoGuideDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CommunityCommentsSheet(
    post: CommunityPost,
    comments: List<CommunityComment>,
    currentUser: UserEntity?,
    registeredUsers: List<UserEntity>,
    knownUsernames: Set<String>,
    usersMap: Map<String, UserEntity> = emptyMap(),
    helpfulSolutionsCounts: Map<String, Int> = emptyMap(),
    myFollowerIds: Set<String> = emptySet(),
    isLiked: Boolean = false,
    isReposted: Boolean = false,
    repostedByLabel: String? = null,
    onLikeClick: (() -> Unit)? = null,
    onRepostClick: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null,
    onImageClick: ((String) -> Unit)? = null,
    onMarkSolution: ((CommunityComment) -> Unit)? = null,
    onClearSolution: (() -> Unit)? = null,
    onMessageUser: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    onAuthorClick: (String) -> Unit,
    onHashtagClick: (String) -> Unit,
    onMentionClick: (String, List<String>, List<String>) -> Unit,
    onSendComment: (text: String, replyTo: CommunityComment?, onDone: (Boolean, String) -> Unit) -> Unit,
    onDeleteComment: (CommunityComment) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalLenoDarkTheme.current
    var commentText by remember { mutableStateOf(TextFieldValue("")) }
    var replyingTo by remember { mutableStateOf<CommunityComment?>(null) }
    var isSending by remember { mutableStateOf(false) }
    var showVideoPlayer by remember { mutableStateOf(false) }

    val postAuthor = usersMap[post.authorId]
    val postAuthorName = postAuthor?.displayName?.ifBlank { null } ?: post.authorName.ifBlank { "Leno Member" }
    val postAuthorUsername = postAuthor?.username?.ifBlank { null } ?: post.authorUsername
    val postAuthorAvatar = postAuthor?.avatarUrl?.ifBlank { null } ?: post.authorAvatarUrl
    val postBadgeTier = CommunityParser.resolveBadgeTier(
        authorOverride = postAuthor,
        storedRole = post.authorRole,
        storedIsOfficial = post.authorIsOfficial,
        authorId = post.authorId,
        authorUsername = postAuthorUsername
    )
    val isOfficialPostChannel = post.authorId == LenoRepository.OFFICIAL_LENO_ID ||
        postAuthorUsername.equals("leno", ignoreCase = true)
    val postVerifiedMentions = remember(post.mentionUsernames, knownUsernames) {
        (post.mentionUsernames.map { it.lowercase() } + knownUsernames).toSet()
    }
    val formattedPostTimestamp = remember(post.createdAt) {
        if (post.createdAt > 0L) {
            java.text.SimpleDateFormat("h:mm a · MMM d, yyyy", java.util.Locale.getDefault())
                .format(java.util.Date(post.createdAt))
        } else {
            "Just now"
        }
    }

    val activeMention = remember(commentText) {
        CommunityParser.findActiveMentionQuery(commentText.text, commentText.selection.end)
    }
    val mentionCandidates = remember(activeMention, registeredUsers, currentUser?.userId) {
        if (activeMention != null) {
            CommunityParser.searchMentionCandidates(
                query = activeMention.query,
                registeredUsers = registeredUsers,
                excludeUserId = currentUser?.userId
            )
        } else emptyList()
    }

    // Group threaded replies directly under their parent comment, pinning any accepted solution thread first
    val orderedEntries = remember(comments, post.acceptedCommentId, post.isSolvedHelp) {
        val topLevel = comments.filter { it.replyToCommentId.isNullOrBlank() }
        val repliesByParent = comments
            .filter { !it.replyToCommentId.isNullOrBlank() }
            .groupBy { it.replyToCommentId!! }
        val acceptedId = if (post.isSolvedHelp) post.acceptedCommentId else ""
        val prioritizedTopLevel = if (acceptedId.isNotBlank()) {
            val (acceptedThreads, regularThreads) = topLevel.partition { parent ->
                parent.id == acceptedId ||
                    repliesByParent[parent.id].orEmpty().any { it.id == acceptedId }
            }
            acceptedThreads + regularThreads
        } else {
            topLevel
        }
        val flattened = mutableListOf<Pair<CommunityComment, Boolean>>()
        val visited = mutableSetOf<String>()
        prioritizedTopLevel.forEach { parent ->
            flattened.add(parent to false)
            visited.add(parent.id)
            repliesByParent[parent.id].orEmpty().forEach { reply ->
                flattened.add(reply to true)
                visited.add(reply.id)
            }
        }
        comments.filter { it.id !in visited }.forEach { orphan ->
            flattened.add(orphan to !orphan.replyToCommentId.isNullOrBlank())
        }
        flattened
    }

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
                .testTag("community_post_detail_dialog"),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding()
            ) {
                // X-style Top Bar: Back + "Post" + Share
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LenoHeaderActionButton(
                            icon = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            onClick = onDismiss,
                            modifier = Modifier.testTag("post_detail_back_btn")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (post.isHelpRequest) "Ask & Solve" else "Post",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            if (onShareClick != null) {
                                onShareClick()
                            } else {
                                shareCommunityPost(
                                    context = context,
                                    post = post,
                                    authorNameOverride = postAuthorName,
                                    authorUsernameOverride = postAuthorUsername
                                )
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("post_detail_top_share_btn")
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Outlined.Share,
                            contentDescription = "Share post",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.55f)
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    // Full Post Hero Section
                    item(key = "post_detail_hero_${post.id}") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            if (!repostedByLabel.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Repeat,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = repostedByLabel,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onAuthorClick(post.authorId) }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LenoAvatar(
                                    avatarUrl = postAuthorAvatar,
                                    isOfficial = isOfficialPostChannel,
                                    size = 46.dp,
                                    contentDescription = postAuthorName,
                                    userId = post.authorId,
                                    username = postAuthorUsername
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = postAuthorName,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (postBadgeTier != LenoBadgeTier.NONE) {
                                            Spacer(modifier = Modifier.width(5.dp))
                                            OfficialVerifiedBadge(
                                                size = 16.dp,
                                                isGold = postBadgeTier == LenoBadgeTier.GOLD_OFFICIAL
                                            )
                                        }
                                    }
                                    Text(
                                        text = "@$postAuthorUsername",
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (post.isHelpRequest) {
                                Spacer(modifier = Modifier.height(10.dp))
                                val topicLabel = CommunityParser.normalizeHelpTopic(post.helpTopic)
                                val isSolved = post.isSolvedHelp
                                val solverLabel = post.acceptedSolverUsername.ifBlank { post.acceptedSolverName }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSolved) {
                                        if (isDark) LenoPrimary.copy(alpha = 0.2f) else LenoPrimaryVeryLight
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.45f else 0.7f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSolved) LenoPrimary.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("post_detail_help_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (isSolved) Icons.Default.CheckCircle else Icons.Default.HelpOutline,
                                                contentDescription = null,
                                                tint = if (isSolved) {
                                                    if (isDark) Color(0xFF6EE7B7) else LenoPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = if (isSolved) {
                                                        if (solverLabel.isNotBlank()) "Solved ✓ · Helped by @$solverLabel"
                                                        else "Solved ✓"
                                                    } else {
                                                        "Open Question · Needs Help"
                                                    },
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSolved) {
                                                        if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark
                                                    } else {
                                                        MaterialTheme.colorScheme.onSecondaryContainer
                                                    }
                                                )
                                                Text(
                                                    text = "Topic: $topicLabel",
                                                    fontSize = 11.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (isSolved && currentUser?.userId == post.authorId && onClearSolution != null) {
                                            TextButton(
                                                onClick = onClearSolution,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("post_detail_reopen_help_btn")
                                            ) {
                                                Text(
                                                    text = "Reopen",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (post.isHelpRequest) {
                                Spacer(modifier = Modifier.height(10.dp))
                                val topicLabel = CommunityParser.normalizeHelpTopic(post.helpTopic)
                                val isSolved = post.isSolvedHelp
                                val solverLabel = post.acceptedSolverUsername.ifBlank { post.acceptedSolverName }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSolved) {
                                        if (isDark) LenoPrimary.copy(alpha = 0.2f) else LenoPrimaryVeryLight
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.45f else 0.7f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSolved) LenoPrimary.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("post_detail_help_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (isSolved) Icons.Default.CheckCircle else Icons.Default.HelpOutline,
                                                contentDescription = null,
                                                tint = if (isSolved) {
                                                    if (isDark) Color(0xFF6EE7B7) else LenoPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = if (isSolved) {
                                                        if (solverLabel.isNotBlank()) "Solved ✓ · Helped by @$solverLabel"
                                                        else "Solved ✓"
                                                    } else {
                                                        "Open Question · Needs Help"
                                                    },
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSolved) {
                                                        if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark
                                                    } else {
                                                        MaterialTheme.colorScheme.onSecondaryContainer
                                                    }
                                                )
                                                Text(
                                                    text = "Topic: $topicLabel",
                                                    fontSize = 11.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (isSolved && currentUser?.userId == post.authorId && onClearSolution != null) {
                                            TextButton(
                                                onClick = onClearSolution,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("post_detail_reopen_help_btn")
                                            ) {
                                                Text(
                                                    text = "Reopen",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (post.text.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                CommunityRichText(
                                    text = post.text,
                                    verifiedMentionUsernames = postVerifiedMentions,
                                    onHashtagClick = onHashtagClick,
                                    onMentionClick = { uname ->
                                        onMentionClick(uname, post.mentionUids, post.mentionUsernames)
                                    },
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 16.5.sp,
                                        lineHeight = 23.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (post.imageUrl.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(
                                        0.5.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .then(
                                            if (onImageClick != null) {
                                                Modifier.clickable { onImageClick(post.imageUrl) }
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    AsyncImage(
                                        model = post.imageUrl,
                                        contentDescription = "Post photo by $postAuthorName",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 180.dp, max = 340.dp)
                                    )
                                }
                            }

                            if (post.videoUrl.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(
                                        0.5.dp,
                                        LenoPrimary.copy(alpha = 0.45f)
                                    ),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { showVideoPlayer = true }
                                        .testTag("post_detail_video_${post.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 160.dp, max = 240.dp)
                                            .background(if (isDark) Color(0xFF0F172A) else Color(0xFF1E293B)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = LenoPrimary,
                                                modifier = Modifier.size(54.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = "Play Short Video",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(34.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Videocam,
                                                    contentDescription = null,
                                                    tint = Color(0xFF6EE7B7),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Short Video",
                                                    color = Color.White,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (post.videoDurationSec > 0) {
                                                    Text(
                                                        text = "• %d:%02d".format(post.videoDurationSec / 60, post.videoDurationSec % 60),
                                                        color = Color(0xFF6EE7B7),
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (showVideoPlayer) {
                                CommunityVideoPlayerDialog(
                                    videoUrl = post.videoUrl,
                                    videoDurationSec = post.videoDurationSec,
                                    authorName = postAuthorName,
                                    onDismiss = { showVideoPlayer = false }
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formattedPostTimestamp,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = " · ",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = CommunityParser.formatCompactCount(post.viewCount),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (post.viewCount == 1L) " View" else " Views",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.55f)
                            )

                            // Post Detail Action Row: Replies, Repost, Likes, Views
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Outlined.ChatBubbleOutline,
                                        contentDescription = "Replies",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    if (comments.isNotEmpty() || post.commentCount > 0L) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = CommunityParser.formatCompactCount(maxOf(post.commentCount, comments.size.toLong())),
                                            fontSize = 13.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                val detailRepostTint = if (isReposted) {
                                    if (isDark) Color(0xFF6EE7B7) else LenoPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .then(
                                            if (onRepostClick != null) {
                                                Modifier.clickable { onRepostClick() }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(horizontal = 10.dp)
                                        .testTag("post_detail_repost_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Repeat,
                                        contentDescription = if (isReposted) "Undo repost" else "Repost",
                                        tint = detailRepostTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    if (post.repostCount > 0L) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = CommunityParser.formatCompactCount(post.repostCount),
                                            fontSize = 13.5.sp,
                                            fontWeight = if (isReposted) FontWeight.Bold else FontWeight.Normal,
                                            color = detailRepostTint
                                        )
                                    }
                                }

                                val detailLikeTint = if (isLiked) {
                                    if (isDark) Color(0xFF6EE7B7) else LenoPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .then(
                                            if (onLikeClick != null) {
                                                Modifier.clickable { onLikeClick() }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(horizontal = 10.dp)
                                        .testTag("post_detail_like_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isLiked) {
                                            androidx.compose.material.icons.Icons.Filled.Favorite
                                        } else {
                                            androidx.compose.material.icons.Icons.Outlined.FavoriteBorder
                                        },
                                        contentDescription = if (isLiked) "Unlike post" else "Like post",
                                        tint = detailLikeTint,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    if (post.likeCount > 0L) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = CommunityParser.formatCompactCount(post.likeCount),
                                            fontSize = 13.5.sp,
                                            fontWeight = if (isLiked) FontWeight.Bold else FontWeight.Normal,
                                            color = detailLikeTint
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Outlined.BarChart,
                                        contentDescription = "Views",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = CommunityParser.formatCompactCount(post.viewCount),
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.55f)
                        )
                    }

                    if (orderedEntries.isEmpty()) {
                        item(key = "post_detail_no_replies") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (post.isHelpRequest) "No solutions yet" else "No replies yet",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (post.isHelpRequest) {
                                        "Share a clear answer below or message the author directly to help."
                                    } else {
                                        "Start the conversation with a reply, #hashtag, or @mention."
                                    },
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(orderedEntries, key = { it.first.id }) { (comment, isReply) ->
                            val canDelete = currentUser != null &&
                                (comment.authorId == currentUser.userId ||
                                    post.authorId == currentUser.userId ||
                                    currentUser.isAdmin || currentUser.isOwner)
                            val verifiedSet = (comment.mentionUsernames.map { it.lowercase() } + knownUsernames).toSet()

                            val liveAuthor = usersMap[comment.authorId]
                            val commentAuthorName = liveAuthor?.displayName?.ifBlank { null } ?: comment.authorName
                            val commentAuthorAvatar = liveAuthor?.avatarUrl?.ifBlank { null } ?: comment.authorAvatarUrl
                            val commentAuthorUsername = liveAuthor?.username?.ifBlank { null } ?: comment.authorUsername
                            val commentBadgeTier = CommunityParser.resolveBadgeTier(
                                authorOverride = liveAuthor,
                                storedRole = comment.authorRole,
                                storedIsOfficial = comment.authorIsOfficial,
                                authorId = comment.authorId,
                                authorUsername = commentAuthorUsername
                            )
                            val isOfficialChannelCommenter = comment.authorId == LenoRepository.OFFICIAL_LENO_ID ||
                                commentAuthorUsername.equals("leno", ignoreCase = true)
                            val isAcceptedSolution = post.isSolvedHelp && comment.id == post.acceptedCommentId
                            val commenterSolvedCount = helpfulSolutionsCounts[comment.authorId] ?: 0
                            val commenterHelperBadge = CommunityParser.resolveHelperBadge(commenterSolvedCount)
                            val canMarkThisAsSolution = onMarkSolution != null &&
                                currentUser?.userId == post.authorId &&
                                comment.authorId.isNotBlank() &&
                                comment.authorId != post.authorId
                            val canMessageCommenter = onMessageUser != null &&
                                comment.authorId.isNotBlank() &&
                                currentUser?.userId != null &&
                                comment.authorId != currentUser.userId

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isAcceptedSolution) {
                                            Modifier.background(
                                                if (isDark) LenoPrimary.copy(alpha = 0.14f)
                                                else LenoPrimaryVeryLight.copy(alpha = 0.72f)
                                            )
                                        } else Modifier
                                    )
                            ) {
                                if (isAcceptedSolution) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                                            .testTag("accepted_solution_badge_${comment.id}")
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = LenoPrimary
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Helpful Solution",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "Helpful Solution ✓",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = if (isReply) 48.dp else 16.dp,
                                            end = 16.dp,
                                            top = if (isAcceptedSolution) 8.dp else 12.dp,
                                            bottom = 6.dp
                                        )
                                        .testTag("community_comment_item_${comment.id}")
                                ) {
                                    LenoAvatar(
                                        avatarUrl = commentAuthorAvatar,
                                        isOfficial = isOfficialChannelCommenter,
                                        size = if (isReply) 32.dp else 38.dp,
                                        contentDescription = commentAuthorName,
                                        userId = comment.authorId,
                                        username = commentAuthorUsername,
                                        modifier = Modifier.clickable { onAuthorClick(comment.authorId) }
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { onAuthorClick(comment.authorId) }
                                            ) {
                                                Text(
                                                    text = commentAuthorName,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (commentBadgeTier != LenoBadgeTier.NONE) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    OfficialVerifiedBadge(
                                                        size = 13.dp,
                                                        isGold = commentBadgeTier == LenoBadgeTier.GOLD_OFFICIAL
                                                    )
                                                }
                                                if (commenterHelperBadge != CommunityParser.HelperRankBadge.NONE) {
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = if (isDark) LenoPrimary.copy(alpha = 0.22f) else LenoPrimaryVeryLight
                                                    ) {
                                                        Text(
                                                            text = commenterHelperBadge.label,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "@$commentAuthorUsername",
                                                    fontSize = 12.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(0.75f, fill = false)
                                                )
                                                Text(
                                                    text = " · ${TimeUtils.formatTimeAgo(comment.createdAt)}",
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                                if (myFollowerIds.contains(comment.authorId) && comment.authorId != currentUser?.userId) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = if (isDark) LenoPrimary.copy(alpha = 0.2f) else LenoPrimaryVeryLight
                                                    ) {
                                                        Text(
                                                            text = "Follows you",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
                                                            maxLines = 1,
                                                            modifier = Modifier
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                                .testTag("comment_follows_you_${comment.id}")
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (!comment.replyToAuthorName.isNullOrBlank()) {
                                            Text(
                                                text = "Replying to @${comment.replyToAuthorName}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (isDark) Color(0xFF6EE7B7) else LenoPrimary,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))
                                        CommunityRichText(
                                            text = comment.text,
                                            verifiedMentionUsernames = verifiedSet,
                                            onHashtagClick = onHashtagClick,
                                            onMentionClick = { uname ->
                                                onMentionClick(uname, comment.mentionUids, comment.mentionUsernames)
                                            },
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.5.sp,
                                                lineHeight = 20.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        )

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        replyingTo = comment
                                                        val prefix = "@${comment.authorUsername} "
                                                        if (!commentText.text.startsWith(prefix)) {
                                                            val next = prefix + commentText.text
                                                            commentText = TextFieldValue(next, TextRange(next.length))
                                                        }
                                                    }
                                                    .padding(horizontal = 4.dp)
                                                    .testTag("community_reply_btn_${comment.id}")
                                            ) {
                                                Text(
                                                    text = "Reply",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isDark) Color(0xFF6EE7B7) else LenoPrimary
                                                )
                                            }
                                            if (canMarkThisAsSolution) {
                                                if (isAcceptedSolution && onClearSolution != null) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable { onClearSolution() }
                                                            .padding(horizontal = 4.dp)
                                                            .testTag("community_unmark_solution_btn_${comment.id}")
                                                    ) {
                                                        Text(
                                                            text = "Selected ✓ · Unmark",
                                                            fontSize = 12.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark
                                                        )
                                                    }
                                                } else {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable { onMarkSolution?.invoke(comment) }
                                                            .padding(horizontal = 4.dp)
                                                            .testTag("community_mark_solution_btn_${comment.id}")
                                                    ) {
                                                        Text(
                                                            text = "Mark Helpful ✓",
                                                            fontSize = 12.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isDark) Color(0xFF6EE7B7) else LenoPrimary
                                                        )
                                                    }
                                                }
                                            }
                                            if (canMessageCommenter) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { onMessageUser?.invoke(comment.authorId) }
                                                        .padding(horizontal = 4.dp)
                                                        .testTag("community_message_helper_btn_${comment.id}")
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.ChatBubbleOutline,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "Message",
                                                            fontSize = 12.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                            if (canDelete) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { onDeleteComment(comment) }
                                                        .padding(horizontal = 4.dp)
                                                        .testTag("community_delete_comment_btn_${comment.id}")
                                                ) {
                                                    Text(
                                                        text = "Delete",
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f)
                                )
                            }
                        }
                    }
                }

                // Bottom Reply Input Area
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.55f)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    if (activeMention != null) {
                        CommunityMentionSuggestionPopup(
                            candidates = mentionCandidates,
                            query = activeMention.query,
                            onSelectUser = { user ->
                                val (updated, nextCursor) = CommunityParser.insertMention(
                                    text = commentText.text,
                                    queryState = activeMention,
                                    username = user.username
                                )
                                commentText = TextFieldValue(updated, TextRange(nextCursor))
                            },
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    replyingTo?.let { target ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) LenoPrimary.copy(alpha = 0.18f) else LenoPrimaryVeryLight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Replying to ${target.authorName} (@${target.authorUsername})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { replyingTo = null },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Cancel reply",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = commentText,
                            onValueChange = { if (it.text.length <= 2000) commentText = it },
                            placeholder = {
                                Text(
                                    if (post.isHelpRequest && replyingTo == null) {
                                        "Share a solution or tip... (@mention or #tag)"
                                    } else {
                                        "Post your reply... (@mention or #tag)"
                                    },
                                    fontSize = 13.5.sp
                                )
                            },
                            maxLines = 4,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LenoPrimary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("community_comment_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val canSend = !isSending && commentText.text.isNotBlank()
                        Surface(
                            onClick = {
                                if (canSend) {
                                    isSending = true
                                    val parentComment = replyingTo
                                    onSendComment(commentText.text, parentComment) { ok, msg ->
                                        isSending = false
                                        if (ok) {
                                            commentText = TextFieldValue("")
                                            replyingTo = null
                                        } else {
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            enabled = canSend,
                            shape = CircleShape,
                            color = if (canSend) LenoPrimary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("community_send_comment_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isSending) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send reply",
                                        tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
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
