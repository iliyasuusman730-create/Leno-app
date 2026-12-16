package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Badge
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import coil.compose.AsyncImage
import com.example.data.LenoRepository
import com.example.data.entity.MessageEntity
import com.example.data.service.FirebaseStorageService
import com.example.ui.components.FullScreenImageViewerDialog
import com.example.ui.components.LenoAvatar
import com.example.ui.components.LenoSearchPill
import com.example.ui.components.OfficialProfileDialog
import com.example.ui.components.OfficialVerifiedBadge
import com.example.ui.theme.LenoChatAttachmentBtn
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryLight
import com.example.ui.theme.LenoEmeraldSent
import com.example.ui.theme.LenoEmeraldSentText
import com.example.ui.theme.LenoEmeraldSentTime
import com.example.ui.theme.LenoSoftMintReceived
import com.example.ui.theme.LenoSoftMintReceivedBorder
import com.example.ui.theme.LenoDarkGreenText
import com.example.ui.theme.LenoDarkGreenTime
import com.example.ui.theme.LenoActionGreen
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.ui.theme.LenoTextPrimary
import com.example.ui.theme.LenoTextSecondary
import com.example.ui.theme.LenoTickCyan
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.example.ui.theme.LenoChatBackground
import com.example.ui.theme.LenoChatInputBg
import com.example.ui.theme.LenoChatReceivedBubble
import com.example.ui.theme.LenoChatReceivedText
import com.example.ui.theme.LenoChatReceivedTime
import com.example.ui.theme.LenoChatSendBtn
import com.example.ui.theme.LenoChatSentBubble
import com.example.ui.theme.LenoChatSentText
import com.example.ui.theme.LenoChatSentTime
import com.example.ui.theme.LenoMessageStatusSeen
import com.example.ui.theme.LenoMessageStatusSent
import com.example.ui.theme.LenoOfficialBadge
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryLight
import com.example.ui.theme.LenoPrimaryVeryLight
import com.example.ui.theme.LenoStatusErrorText
import com.example.ui.theme.OnlineGreen
import com.example.util.AudioPlayerHelper
import com.example.util.AudioRecorderHelper
import com.example.util.TimeUtils
import com.example.viewmodel.LenoViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun LenoChatDoodleBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDark = LocalLenoDarkTheme.current
    val canvasColor = if (isDark) Color(0xFF111A16) else LenoChatBackground
    val doodleColor = if (isDark) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.05f)
    } else {
        LenoPrimary.copy(alpha = 0.035f)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvasColor)
            .drawBehind {
                val bubbleColor = doodleColor
                val stepX = 64.dp.toPx()
                val stepY = 64.dp.toPx()
                val bubbleWidth = 24.dp.toPx()
                val bubbleHeight = 16.dp.toPx()
                val corner = 5.dp.toPx()

                var y = 16.dp.toPx()
                var rowIndex = 0
                while (y < size.height) {
                    val offsetX = if (rowIndex % 2 == 1) stepX / 2f else 0f
                    var x = 16.dp.toPx() + offsetX
                    var colIndex = 0
                    while (x < size.width) {
                        drawRoundRect(
                            color = bubbleColor,
                            topLeft = Offset(x, y),
                            size = Size(bubbleWidth, bubbleHeight),
                            cornerRadius = CornerRadius(corner, corner)
                        )
                        val tailPath = Path().apply {
                            if ((rowIndex + colIndex) % 2 == 0) {
                                moveTo(x + 4.dp.toPx(), y + bubbleHeight)
                                lineTo(x - 2.dp.toPx(), y + bubbleHeight + 4.dp.toPx())
                                lineTo(x + 8.dp.toPx(), y + bubbleHeight)
                            } else {
                                moveTo(x + bubbleWidth - 8.dp.toPx(), y + bubbleHeight)
                                lineTo(x + bubbleWidth + 2.dp.toPx(), y + bubbleHeight + 4.dp.toPx())
                                lineTo(x + bubbleWidth - 4.dp.toPx(), y + bubbleHeight)
                            }
                            close()
                        }
                        drawPath(tailPath, bubbleColor)

                        x += stepX
                        colIndex++
                    }
                    y += stepY
                    rowIndex++
                }
            }
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatDetailScreen(
    viewModel: LenoViewModel,
    partnerId: String,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    androidx.activity.compose.BackHandler {
        onBack()
    }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val storageService = remember { FirebaseStorageService() }

    DisposableEffect(partnerId) {
        viewModel.openChat(partnerId)
        viewModel.markChatRead(partnerId)
        onDispose {
            viewModel.closeChat()
        }
    }

    val currentUser by viewModel.currentUser.collectAsState()
    val partner by viewModel.activeChatPartner.collectAsState()
    val messages by viewModel.activeChatMessages.collectAsState()
    val blockedUsers by viewModel.blockedUsers.collectAsState()
    val typingStatusMap by viewModel.typingStatusMap.collectAsState()
    val isFetchingMessages by viewModel.isFetchingChatMessages.collectAsState()
    val userSettings by viewModel.userSettings.collectAsState()
    val lowDataMode = userSettings?.lowDataMode == true

    // Ensure that when the recipient opens the chat screen or new messages arrive,
    // all unread messages from partner are updated with 'read' = true in Firestore
    LaunchedEffect(messages, partnerId) {
        val myId = currentUser?.userId ?: viewModel.repository.getCurrentUserIdSync()
        val hasUnreadFromPartner = messages.any { it.status != "READ" && (myId == null || it.senderId != myId) }
        if (hasUnreadFromPartner) {
            viewModel.markChatRead(partnerId)
        }
    }

    val isPartnerTyping = typingStatusMap[partnerId] == true

    val isBlocked = remember(blockedUsers, partnerId) {
        blockedUsers.any { it.targetId == partnerId && it.isBlocked }
    }
    val mutedChatIds by viewModel.mutedChatIds.collectAsState()
    val isChatMuted = remember(mutedChatIds, partnerId) {
        mutedChatIds.contains(partnerId)
    }

    var textInput by remember { mutableStateOf("") }
    var inChatSearchOpen by remember { mutableStateOf(false) }
    var inChatSearchQuery by remember { mutableStateOf("") }
    var replyingToMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var editingMessage by remember { mutableStateOf<MessageEntity?>(null) }

    // Notify ViewModel when user is typing in textInput
    LaunchedEffect(textInput, partnerId) {
        if (currentUser?.userId == null) return@LaunchedEffect
        if (textInput.isNotBlank()) {
            viewModel.setUserTyping(partnerId, true)
            delay(2500)
            viewModel.setUserTyping(partnerId, false)
        } else {
            viewModel.setUserTyping(partnerId, false)
        }
    }
    var menuExpanded by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showDeleteConversationDialog by remember { mutableStateOf(false) }
    var showPhotoPickerModal by remember { mutableStateOf(false) }
    var showOfficialProfileDialog by remember { mutableStateOf(false) }
    var showStarredMessagesDialog by remember { mutableStateOf(false) }
    var fullScreenPhotoMessage by remember { mutableStateOf<MessageEntity?>(null) }
    val starredMessageIds by viewModel.starredMessageIds.collectAsState()
    var reportReasonInput by remember { mutableStateOf("") }

    // Voice Recording State
    val audioRecorderHelper = remember { AudioRecorderHelper(context) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingDurationSec by remember { mutableIntStateOf(0) }
    var recordedAudioFile by remember { mutableStateOf<File?>(null) }
    var showMicPermissionDeniedDialog by remember { mutableStateOf(false) }
    var recordingErrorMessage by remember { mutableStateOf<String?>(null) }
    val liveAmplitude by audioRecorderHelper.liveAmplitude.collectAsState()

    DisposableEffect(Unit) {
        onDispose {
            audioRecorderHelper.cancelRecording()
        }
    }

    val listState = rememberLazyListState()

    // Recording coroutine timer
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingDurationSec = 0
            while (isRecording) {
                delay(1000)
                recordingDurationSec++
            }
        }
    }

    // Permission launcher for microphone
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val result = audioRecorderHelper.startRecording()
            if (result.isSuccess) {
                recordedAudioFile = result.getOrNull()
                isRecording = true
                recordingErrorMessage = null
            } else {
                val err = result.exceptionOrNull()?.message ?: "Failed to initialize microphone"
                Log.e("ChatDetailScreen", "Failed to start audio recording: $err")
                recordingErrorMessage = err
            }
        } else {
            showMicPermissionDeniedDialog = true
        }
    }

    // Photo attachment state & launchers
    var selectedPhotoFile by remember { mutableStateOf<File?>(null) }
    var showImagePreviewDialog by remember { mutableStateOf(false) }
    var photoCaption by remember { mutableStateOf("Attached photo 📷") }
    var photoErrorMessage by remember { mutableStateOf<String?>(null) }
    var isUploadingPhoto by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val file = File(context.cacheDir, "gallery_photo_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(file).use { output ->
                            input.copyTo(output)
                        }
                    }
                    withContext(Dispatchers.Main) {
                        selectedPhotoFile = file
                        photoErrorMessage = null
                        showPhotoPickerModal = false
                        showImagePreviewDialog = true
                    }
                } catch (e: Exception) {
                    Log.e("ChatDetailScreen", "Error reading gallery image: ${e.message}")
                    withContext(Dispatchers.Main) {
                        photoErrorMessage = "Unable to read selected gallery image."
                    }
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val photoFile = File(context.cacheDir, "camera_photo_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(photoFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                    }
                    withContext(Dispatchers.Main) {
                        selectedPhotoFile = photoFile
                        photoErrorMessage = null
                        showPhotoPickerModal = false
                        showImagePreviewDialog = true
                    }
                } catch (e: Exception) {
                    Log.e("ChatDetailScreen", "Error saving camera photo: ${e.message}")
                    val msg = "Failed to save camera photo."
                    withContext(Dispatchers.Main) {
                        photoErrorMessage = msg
                        if (!showPhotoPickerModal) {
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        } else {
            val msg = "No photo captured."
            photoErrorMessage = msg
            if (!showPhotoPickerModal) {
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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
                Log.e("ChatDetailScreen", "Error launching camera: ${e.message}")
                val msg = "Camera launch error."
                photoErrorMessage = msg
                if (!showPhotoPickerModal) {
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            val msg = "Camera permission is required to capture photos."
            photoErrorMessage = msg
            if (!showPhotoPickerModal) {
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(messages.size, isPartnerTyping) {
        val totalItems = messages.size + (if (isPartnerTyping) 1 else 0)
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    val isImeVisible = WindowInsets.isImeVisible
    LaunchedEffect(isImeVisible) {
        if (isImeVisible) {
            val totalItems = messages.size + (if (isPartnerTyping) 1 else 0)
            if (totalItems > 0) {
                delay(80)
                listState.animateScrollToItem(totalItems - 1)
            }
        }
    }

    val isOfficialAccount = partnerId == LenoRepository.OFFICIAL_LENO_ID
    val isAuthorizedOfficialPoster = currentUser?.userId == LenoRepository.OFFICIAL_LENO_ID

    val displayMessages = remember(messages, inChatSearchQuery) {
        if (inChatSearchQuery.isBlank()) messages
        else messages.filter { msg ->
            msg.text.contains(inChatSearchQuery, ignoreCase = true) ||
                (msg.replyToText?.contains(inChatSearchQuery, ignoreCase = true) == true)
        }
    }

    val isDarkChat = LocalLenoDarkTheme.current

    Scaffold(
        containerColor = if (isDarkChat) Color(0xFF111A16) else Color(0xFFE8ECE9),
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            if (partnerId == LenoRepository.OFFICIAL_LENO_ID) {
                                showOfficialProfileDialog = true
                            } else {
                                onOpenProfile(partnerId)
                            }
                        }
                    ) {
                        Box {
                            LenoAvatar(
                                avatarUrl = partner?.avatarUrl,
                                isOfficial = isOfficialAccount,
                                size = 40.dp,
                                contentDescription = partner?.displayName ?: "Official Leno",
                                userId = partnerId,
                                username = partner?.username
                            )
                            if (partner?.isOnline == true && !isOfficialAccount) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(OnlineGreen)
                                        .align(Alignment.BottomEnd)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isOfficialAccount) "Official Leno" else (
                                        partner?.displayName?.takeIf { it.isNotBlank() }
                                            ?: partner?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
                                            ?: "Chat"
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isOfficialAccount || partner?.hasVerifiedBadge == true || partnerId == LenoRepository.OFFICIAL_LENO_ID) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    OfficialVerifiedBadge(
                                        size = 16.dp,
                                        isGold = isOfficialAccount || partnerId == LenoRepository.OFFICIAL_LENO_ID || partner?.hasGoldBadge == true
                                    )
                                }
                            }
                            if (partnerId == LenoRepository.OFFICIAL_LENO_ID) {
                                Text(
                                    text = "Official Announcements • Verified",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            } else if (isPartnerTyping) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.testTag("chat_header_typing_indicator")
                                ) {
                                    Text(
                                        text = "typing",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    HeaderTypingDots()
                                }
                            } else {
                                Text(
                                    text = TimeUtils.formatLastSeen(partner?.isOnline == true, partner?.lastSeen ?: 0L),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (partner?.isOnline == true) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            onBack()
                        },
                        modifier = Modifier.testTag("chat_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (inChatSearchOpen) {
                                inChatSearchOpen = false
                                inChatSearchQuery = ""
                            } else {
                                inChatSearchOpen = true
                            }
                        },
                        modifier = Modifier.testTag("chat_search_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (inChatSearchOpen) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = if (inChatSearchOpen) "Close Search" else "Search Messages"
                        )
                    }

                    IconButton(
                        onClick = { viewModel.refreshChatMessages() },
                        modifier = Modifier.testTag("chat_refresh_messages_button")
                    ) {
                        if (isFetchingMessages) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .size(20.dp)
                                    .testTag("chat_messages_fetching_indicator"),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Sync Messages")
                        }
                    }

                    if (isOfficialAccount) {
                        IconButton(
                            onClick = { showOfficialProfileDialog = true },
                            modifier = Modifier.testTag("official_profile_info_button")
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = "Official Information", tint = MaterialTheme.colorScheme.primary)
                        }
                    } else {

                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("chat_menu_button")
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More Options")
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Starred Messages") },
                                leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFF59E0B)) },
                                onClick = {
                                    menuExpanded = false
                                    showStarredMessagesDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isChatMuted) "Unmute Notifications" else "Mute Notifications") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isChatMuted) Icons.Default.Notifications else Icons.Default.NotificationsOff,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    val mutedNow = viewModel.toggleMuteChat(partnerId)
                                    Toast.makeText(
                                        context,
                                        if (mutedNow) "Notifications muted for this chat" else "Notifications unmuted",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.testTag("chat_menu_mute_toggle")
                            )
                            DropdownMenuItem(
                                text = { Text("View Profile") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenProfile(partnerId)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isBlocked) "Unblock User" else "Block User") },
                                leadingIcon = { Icon(Icons.Default.Block, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    if (isBlocked) {
                                        viewModel.unblockUser(partnerId)
                                    } else {
                                        showBlockDialog = true
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Report User") },
                                leadingIcon = { Icon(Icons.Default.Report, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    showReportDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Clear Chat History") },
                                leadingIcon = { Icon(Icons.Default.DeleteSweep, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    showClearHistoryDialog = true
                                },
                                modifier = Modifier.testTag("chat_menu_clear_history")
                            )
                            DropdownMenuItem(
                                text = { Text("Delete Conversation", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    showDeleteConversationDialog = true
                                },
                                modifier = Modifier.testTag("chat_menu_delete_conversation")
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LenoChatDoodleBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
            LenoSearchPill(
                visible = inChatSearchOpen,
                query = inChatSearchQuery,
                onQueryChange = { inChatSearchQuery = it },
                placeholder = "Search messages in this chat...",
                onCloseOrClear = {
                    if (inChatSearchQuery.isNotEmpty()) {
                        inChatSearchQuery = ""
                    } else {
                        inChatSearchOpen = false
                    }
                },
                inputTestTag = "chat_in_chat_search_input",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
            if (isBlocked) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = "Blocked", tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "You have blocked this user. Unblock to send and receive messages.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = { viewModel.unblockUser(partnerId) }) {
                            Text("Unblock", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            // Non-blocking sync indicator (visible only during manual sync)
            if (isFetchingMessages) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .testTag("chat_messages_loading_progress"),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            // Messages Feed with Floating Scroll-Down & New Message Pill
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    item(key = "chat_security_header") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isDarkChat) Color(0xFF192720).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.78f),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Secure cloud sync",
                                        tint = LenoPrimary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Messages are synced securely via cloud",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                    if (displayMessages.isEmpty()) {
                        item(key = "empty_chat_state_greeting") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp, horizontal = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                        modifier = Modifier.size(64.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Email,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = if (isOfficialAccount) "Official Leno Channel" else "No messages yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (isOfficialAccount) "Official announcements and platform updates will be posted here." else "Send a message or voice note to start the conversation! 👋",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(displayMessages, key = { _, it -> it.messageId }) { index, msg ->
                            val isFromMe = msg.senderId == (currentUser?.userId ?: "me") || msg.senderId == "me"
                            val prevMsg = if (index > 0) displayMessages[index - 1] else null
                            val nextMsg = if (index < displayMessages.lastIndex) displayMessages[index + 1] else null
                            val prevSameSender = prevMsg != null && prevMsg.senderId == msg.senderId && (msg.timestamp - prevMsg.timestamp) < 120_000L
                            val nextSameSender = nextMsg != null && nextMsg.senderId == msg.senderId && (nextMsg.timestamp - msg.timestamp) < 120_000L
                            val currentDateLabel = formatChatDateHeader(msg.timestamp)
                            val prevDateLabel = prevMsg?.let { formatChatDateHeader(it.timestamp) }

                            if (prevDateLabel != currentDateLabel) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isDarkChat) Color(0xFF1B2B23).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f),
                                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                        shadowElevation = 0.5.dp
                                    ) {
                                        Text(
                                            text = currentDateLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            val isMsgStarred = starredMessageIds.contains(msg.messageId)
                            Spacer(modifier = Modifier.height(if (prevSameSender) 3.dp else 10.dp))
                            MessageBubble(
                                message = msg,
                                isFromMe = isFromMe,
                                prevSameSender = prevSameSender && prevDateLabel == currentDateLabel,
                                nextSameSender = nextSameSender,
                                isStarred = isMsgStarred,
                                lowDataMode = lowDataMode,
                                onToggleStar = { viewModel.toggleStarMessage(it.messageId) },
                                reaction = msg.reaction,
                                onReact = { emoji -> viewModel.reactToMessage(msg.messageId, emoji) },
                                onRetry = { viewModel.retrySendMessage(msg.messageId) },
                                onReply = { replyMsg ->
                                    editingMessage = null
                                    replyingToMessage = replyMsg
                                },
                                onEdit = { editMsg ->
                                    replyingToMessage = null
                                    editingMessage = editMsg
                                    textInput = editMsg.text
                                },
                                onForward = { fwdMsg ->
                                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Forwarded Message", fwdMsg.text))
                                    Toast.makeText(context, "Message copied to forward", Toast.LENGTH_SHORT).show()
                                },
                                onCopy = { copyMsg ->
                                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    val contentToCopy = if (copyMsg.text.isNotBlank()) copyMsg.text else if (!copyMsg.audioUrl.isNullOrBlank()) "Voice note" else "Photo attachment"
                                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Leno Message", contentToCopy))
                                    Toast.makeText(context, "Message copied to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                onDelete = { delMsg ->
                                    viewModel.deleteMessage(delMsg.messageId)
                                    Toast.makeText(context, "Message deleted", Toast.LENGTH_SHORT).show()
                                },
                                onOpenPhoto = { photoMsg ->
                                    fullScreenPhotoMessage = photoMsg
                                }
                            )
                        }
                    }

                    if (isPartnerTyping) {
                        item(key = "typing_indicator_bubble") {
                            Spacer(modifier = Modifier.height(10.dp))
                            TypingIndicatorBubble(
                                partnerName = partner?.displayName ?: "Partner",
                                partnerAvatarUrl = partner?.avatarUrl
                            )
                        }
                    }

                    item(key = "chat_bottom_spacer") {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                // In-Chat Floating Scroll Down & New Messages Pill
                val showScrollDown by remember {
                    derivedStateOf { listState.canScrollForward }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = showScrollDown,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 12.dp, end = 16.dp)
                ) {
                    val unreadBelowCount = remember(displayMessages, currentUser?.userId) {
                        val myId = currentUser?.userId
                        displayMessages.count { it.senderId != myId && it.status != "READ" && !it.read }
                    }
                    Surface(
                        onClick = {
                            coroutineScope.launch {
                                val targetIndex = (displayMessages.size + 1).coerceAtLeast(0)
                                listState.animateScrollToItem(targetIndex)
                            }
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("scroll_down_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Scroll to bottom",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            if (unreadBelowCount > 0) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                        .clip(CircleShape)
                                        .background(LenoPrimary)
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = unreadBelowCount.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Input Bar or Official Announcement Banner
            if (currentUser?.isRestricted == true) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("restricted_account_banner"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Your account has been restricted by platform administration. Messaging is disabled.",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 13.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                        )
                    }
                }
            } else if (isBlocked) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("blocked_chat_input_guard"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Block,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Blocked user — unblock to send messages.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        TextButton(onClick = { viewModel.unblockUser(partnerId) }) {
                            Text("Unblock", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else if (isOfficialAccount && !isAuthorizedOfficialPoster) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("official_channel_read_only_banner"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(LenoPrimaryLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = "Official Announcements",
                                tint = LenoOfficialBadge,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Official Leno Announcements",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                OfficialVerifiedBadge(size = 14.dp, isGold = true)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "This is a one-way announcement channel from Leno. Member replies are disabled.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (!isBlocked) {
                // Theme-aware edge-to-edge Input Bar
                val composerBorderColor = MaterialTheme.colorScheme.outlineVariant
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawLine(
                                color = composerBorderColor,
                                start = Offset(0f, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = 1.dp.toPx()
                            )
                        },
                    color = MaterialTheme.colorScheme.surface
                ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Quoted Reply or Edit Mode Banner above composer
                    val activeEdit = editingMessage
                    val activeReply = replyingToMessage
                    if (activeEdit != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_editing_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Editing",
                                    tint = LenoPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Editing message",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = activeEdit.text,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingMessage = null
                                        textInput = ""
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Cancel Edit",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    } else if (activeReply != null) {
                        val replySenderLabel = if (activeReply.senderId == (currentUser?.userId ?: "me") || activeReply.senderId == "me") {
                            "You"
                        } else {
                            partner?.displayName?.ifBlank { partner?.username } ?: "User"
                        }
                        val replySnippet = activeReply.text.ifBlank {
                            if (!activeReply.audioUrl.isNullOrBlank()) "🎤 Voice Note" else "📷 Photo"
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_replying_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(LenoPrimary)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Replying to $replySenderLabel",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = replySnippet,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { replyingToMessage = null },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Cancel Reply",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isRecording) {
                        // RECORDING BAR MODE
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    audioRecorderHelper.cancelRecording()
                                    isRecording = false
                                    recordedAudioFile = null
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_cancel_recording_btn")
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Cancel Recording",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))
                            RecordingWaveformAnimation(liveAmplitude = liveAmplitude)
                            Spacer(modifier = Modifier.width(8.dp))

                            val mins = recordingDurationSec / 60
                            val secs = recordingDurationSec % 60
                            val timeStr = String.format(Locale.getDefault(), "%d:%02d", mins, secs)

                            Text(
                                text = timeStr,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )

                            Spacer(modifier = Modifier.weight(1f))

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val finalDuration = if (recordingDurationSec < 1) 1 else recordingDurationSec
                                        val result = audioRecorderHelper.stopRecording()
                                        isRecording = false

                                        val replyRef = replyingToMessage
                                        val replySender = if (replyRef?.senderId == (currentUser?.userId ?: "me")) "You" else (partner?.displayName?.ifBlank { partner?.username } ?: "User")
                                        val replyPreview = replyRef?.text?.ifBlank { if (!replyRef.audioUrl.isNullOrBlank()) "🎤 Voice Note" else "📷 Photo" }?.take(140)
                                        replyingToMessage = null

                                        val audioFile = result.getOrNull()
                                        if (audioFile != null && audioFile.exists() && audioFile.length() > 44L) {
                                            coroutineScope.launch {
                                                val storageResult = storageService.uploadVoiceNoteFile(audioFile, partnerId)
                                                val audioUrl = storageResult.getOrElse { err ->
                                                    android.widget.Toast.makeText(
                                                        context,
                                                        err.message ?: "Voice note exceeds the 650 KB limit. Try a shorter recording.",
                                                        android.widget.Toast.LENGTH_LONG
                                                    ).show()
                                                    return@launch
                                                }
                                                viewModel.sendMessage(
                                                    receiverId = partnerId,
                                                    text = "🎤 Voice Note ($timeStr)",
                                                    audioUrl = audioUrl,
                                                    audioDurationSeconds = finalDuration,
                                                    replyToMessageId = replyRef?.messageId,
                                                    replyToText = replyPreview,
                                                    replyToSenderName = if (replyRef != null) replySender else null
                                                )
                                            }
                                        }
                                        recordedAudioFile = null
                                    }
                                    .testTag("chat_send_recording_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(LenoPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send Voice Note",
                                        tint = Color(0xFFFFFFFF),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        // STANDARD INPUT BAR MODE (Sleek floating capsule + morphing action pill)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = if (isDarkChat) Color(0xFF182620) else Color.White,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDarkChat) 0.45f else 0.65f)
                                ),
                                shadowElevation = 1.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 2.dp, end = 6.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("chat_camera_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PhotoCamera,
                                            contentDescription = "Take Photo with Camera",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("chat_attach_photo_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddPhotoAlternate,
                                            contentDescription = "Attach Photo from Gallery",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }

                                    OutlinedTextField(
                                        value = textInput,
                                        onValueChange = { textInput = it },
                                        placeholder = {
                                            Text(
                                                text = when {
                                                    editingMessage != null -> "Edit message..."
                                                    isOfficialAccount -> "Broadcast..."
                                                    else -> "Message..."
                                                },
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                fontSize = 15.5.sp,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("chat_text_input"),
                                        shape = RoundedCornerShape(22.dp),
                                        maxLines = 4,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                            cursorColor = LenoPrimary
                                        ),
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (textInput.isBlank()) {
                                            if (editingMessage != null) return@clickable
                                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                                val result = audioRecorderHelper.startRecording()
                                                if (result.isSuccess) {
                                                    recordedAudioFile = result.getOrNull()
                                                    isRecording = true
                                                    recordingErrorMessage = null
                                                } else {
                                                    val err = result.exceptionOrNull()?.message ?: "Microphone initialization failed"
                                                    Log.e("ChatDetailScreen", "Failed to start audio recording: $err")
                                                    recordingErrorMessage = err
                                                }
                                            } else {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        } else {
                                            val editTarget = editingMessage
                                            if (editTarget != null) {
                                                viewModel.editMessage(editTarget.messageId, textInput.trim())
                                                editingMessage = null
                                                textInput = ""
                                            } else if (isOfficialAccount && isAuthorizedOfficialPoster) {
                                                viewModel.broadcastOfficialAnnouncement(
                                                    title = "Official Announcement",
                                                    body = textInput.trim(),
                                                    category = "Announcement"
                                                ) { success, msg ->
                                                    Toast.makeText(context, if (success) "Broadcast posted as Official Leno ✓" else msg, Toast.LENGTH_SHORT).show()
                                                }
                                                textInput = ""
                                            } else {
                                                val replyRef = replyingToMessage
                                                val replySender = if (replyRef?.senderId == (currentUser?.userId ?: "me")) "You" else (partner?.displayName?.ifBlank { partner?.username } ?: "User")
                                                val replyPreview = replyRef?.text?.ifBlank { if (!replyRef.audioUrl.isNullOrBlank()) "🎤 Voice Note" else "📷 Photo" }?.take(140)
                                                viewModel.sendMessage(
                                                    receiverId = partnerId,
                                                    text = textInput,
                                                    replyToMessageId = replyRef?.messageId,
                                                    replyToText = replyPreview,
                                                    replyToSenderName = if (replyRef != null) replySender else null
                                                )
                                                replyingToMessage = null
                                                textInput = ""
                                            }
                                        }
                                    }
                                    .testTag(if (textInput.isBlank()) "chat_voice_button" else "chat_send_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = LenoPrimary,
                                    shadowElevation = 3.dp,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    val actionMode = when {
                                        editingMessage != null -> 2
                                        textInput.isBlank() -> 0
                                        else -> 1
                                    }
                                    Box(contentAlignment = Alignment.Center) {
                                        AnimatedContent(
                                            targetState = actionMode,
                                            transitionSpec = {
                                                (fadeIn(tween(150)) + scaleIn(initialScale = 0.8f, animationSpec = tween(150)))
                                                    .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.8f, animationSpec = tween(120)))
                                            },
                                            label = "composerActionIcon"
                                        ) { mode ->
                                            Icon(
                                                imageVector = when (mode) {
                                                    2 -> Icons.Default.Done
                                                    0 -> Icons.Default.Mic
                                                    else -> Icons.AutoMirrored.Filled.Send
                                                },
                                                contentDescription = when (mode) {
                                                    2 -> "Save Edit"
                                                    0 -> "Record Voice Note"
                                                    else -> "Send"
                                                },
                                                tint = Color.White,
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
        }
    }
}

    // Real Photo Attachment Picker Modal
    if (showPhotoPickerModal) {
        AlertDialog(
            onDismissRequest = {
                showPhotoPickerModal = false
                photoErrorMessage = null
            },
            title = { Text("Send Photo Attachment", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Choose an image source to attach:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Card(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("attachment_choose_gallery"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "Choose from Gallery",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = "Select a photo stored on your device",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Card(
                        onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("attachment_take_photo"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "Take Photo",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = "Capture a new picture using camera",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    photoErrorMessage?.let { err ->
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = {
                        showPhotoPickerModal = false
                        photoErrorMessage = null
                    }
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    // Selected Photo Preview Dialog
    if (showImagePreviewDialog && selectedPhotoFile != null) {
        AlertDialog(
            onDismissRequest = {
                showImagePreviewDialog = false
                selectedPhotoFile = null
            },
            title = { Text("Photo Preview", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AsyncImage(
                        model = selectedPhotoFile,
                        contentDescription = "Selected Photo Preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = photoCaption,
                        onValueChange = { photoCaption = it },
                        label = { Text("Caption (Optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photo_preview_caption_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val file = selectedPhotoFile
                        if (file != null && !isUploadingPhoto) {
                            isUploadingPhoto = true
                            coroutineScope.launch {
                                val storageUrl = withContext(Dispatchers.IO) {
                                    viewModel.uploadChatImageFile(file, chatId = partnerId)
                                        ?: convertFileToBase64DataUrl(file)
                                }
                                if (isOfficialAccount && isAuthorizedOfficialPoster) {
                                    viewModel.broadcastOfficialAnnouncement(
                                        title = "Official Announcement",
                                        body = photoCaption.trim().ifBlank { "Attached photo 📷" },
                                        category = "Announcement",
                                        imageUrl = storageUrl
                                    ) { success, msg ->
                                        Toast.makeText(context, if (success) "Photo broadcast posted as Official Leno ✓" else msg, Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    val replyRef = replyingToMessage
                                    val replySender = if (replyRef?.senderId == (currentUser?.userId ?: "me")) "You" else (partner?.displayName?.ifBlank { partner?.username } ?: "User")
                                    val replyPreview = replyRef?.text?.ifBlank { if (!replyRef.audioUrl.isNullOrBlank()) "🎤 Voice Note" else "📷 Photo" }?.take(140)
                                    replyingToMessage = null
                                    viewModel.sendMessage(
                                        receiverId = partnerId,
                                        text = photoCaption.trim().ifBlank { "Attached photo 📷" },
                                        imageUrl = storageUrl,
                                        replyToMessageId = replyRef?.messageId,
                                        replyToText = replyPreview,
                                        replyToSenderName = if (replyRef != null) replySender else null
                                    )
                                }
                                isUploadingPhoto = false
                                showImagePreviewDialog = false
                                selectedPhotoFile = null
                                photoCaption = "Attached photo 📷"
                            }
                        }
                    },
                    enabled = !isUploadingPhoto,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("photo_preview_send_button")
                ) {
                    if (isUploadingPhoto) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Uploading...")
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send Photo")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showImagePreviewDialog = false
                        selectedPhotoFile = null
                    }
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    // Block Confirmation Dialog
    if (showBlockDialog) {
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = { Text("Block ${partner?.displayName}?") },
            text = { Text("They will no longer be able to message or see your online status.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.blockUser(partnerId)
                        showBlockDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Block User")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Clear Chat History?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This removes messages with ${partner?.displayName ?: "this user"} from your view. Messages you already sent are also removed from cloud sync.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearHistoryDialog = false
                        viewModel.clearChatHistory(partnerId) { ok, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_clear_history_btn")
                ) {
                    Text("Clear History")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    if (showDeleteConversationDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConversationDialog = false },
            title = { Text("Delete Conversation?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This clears your chat history and removes ${partner?.displayName ?: "this conversation"} from your Chats list. You can message them again anytime via Search.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConversationDialog = false
                        viewModel.deleteConversation(partnerId) { ok, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            if (ok) {
                                onBack()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_conversation_btn")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConversationDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    // Report Confirmation Dialog
    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report ${partner?.displayName}") },
            text = {
                Column {
                    Text("Help keep Leno safe. Provide a reason:")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = reportReasonInput,
                        onValueChange = { reportReasonInput = it },
                        placeholder = { Text("e.g., Spam or harassment") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.reportUser(partnerId, reportReasonInput.ifBlank { "Unspecified violation" })
                        showReportDialog = false
                        reportReasonInput = ""
                    }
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

    if (showOfficialProfileDialog && partner != null) {
        OfficialProfileDialog(
            officialUser = partner!!,
            viewModel = viewModel,
            onDismiss = { showOfficialProfileDialog = false }
        )
    }

    // Microphone Permission Denied Dialog
    if (showMicPermissionDeniedDialog) {
        AlertDialog(
            onDismissRequest = { showMicPermissionDeniedDialog = false },
            icon = {
                Icon(
                    Icons.Default.MicOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = { Text("Microphone Access Required", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Leno requires microphone access to record and send your real voice notes. Please grant the permission to continue.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMicPermissionDeniedDialog = false
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                ) {
                    Text("Grant Permission")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMicPermissionDeniedDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    // Recording Error Alert
    recordingErrorMessage?.let { err ->
        AlertDialog(
            onDismissRequest = { recordingErrorMessage = null },
            icon = {
                Icon(
                    Icons.Default.MicOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = { Text("Recording Error", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Unable to start microphone recording: $err\n\nPlease ensure your device microphone is not in use by another app.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(onClick = { recordingErrorMessage = null }) {
                    Text("OK")
                }
            }
        )
    }

    if (showStarredMessagesDialog) {
        val starredMsgs = remember(displayMessages, starredMessageIds) {
            displayMessages.filter { starredMessageIds.contains(it.messageId) }
        }
        AlertDialog(
            onDismissRequest = { showStarredMessagesDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFF59E0B))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Starred Messages (${starredMsgs.size})", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                if (starredMsgs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.StarBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No starred messages yet.\nLong-press any message to star it!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(starredMsgs, key = { it.messageId }) { sm ->
                            val isSmFromMe = sm.senderId == currentUser?.userId
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showStarredMessagesDialog = false
                                        val targetIdx = displayMessages.indexOfFirst { it.messageId == sm.messageId }
                                        if (targetIdx >= 0) {
                                            coroutineScope.launch {
                                                listState.animateScrollToItem(targetIdx + 1)
                                            }
                                        }
                                    }
                                    .testTag("starred_item_${sm.messageId}"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isSmFromMe) "You" else partner?.displayName ?: "Partner",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val smTime = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(sm.timestamp))
                                        Text(
                                            text = smTime,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val textPreview = sm.text.ifBlank {
                                        if (!sm.audioUrl.isNullOrBlank()) "🎤 Voice Note" else "📷 Photo"
                                    }
                                    Text(
                                        text = textPreview,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 3,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStarredMessagesDialog = false }) {
                    Text("Close", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    fullScreenPhotoMessage?.let { photoMsg ->
        val isFromMe = photoMsg.senderId == (currentUser?.userId ?: "me") || photoMsg.senderId == "me"
        val senderLabel = when {
            isFromMe -> "You"
            photoMsg.senderId == LenoRepository.OFFICIAL_LENO_ID || photoMsg.isSystemMessage -> "Official Leno"
            else -> partner?.displayName?.ifBlank { partner?.username } ?: "Partner"
        }
        val sentAtLabel = remember(photoMsg.timestamp) {
            SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(photoMsg.timestamp))
        }
        FullScreenImageViewerDialog(
            imageUrl = photoMsg.imageUrl,
            title = senderLabel,
            subtitle = sentAtLabel,
            allowSave = true,
            saveFilePrefix = "Leno_Chat",
            onDismiss = { fullScreenPhotoMessage = null }
        )
    }
}
