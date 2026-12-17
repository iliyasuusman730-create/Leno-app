package com.example.ui.components.lesson

import android.graphics.Bitmap
import android.graphics.drawable.ColorDrawable
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.ui.theme.LenoMonoFont
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryVeryLight
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.util.AudioPlayerHelper
import com.example.util.AudioRecorderHelper
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoInsertModal(
    initialUrl: String = "",
    initialTitle: String = "",
    onDismiss: () -> Unit,
    onInsertVideo: (url: String, title: String) -> Unit
) {
    val isDark = LocalLenoDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var videoUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var videoTitle by remember(initialTitle) { mutableStateOf(initialTitle) }
    var urlError by remember { mutableStateOf<String?>(null) }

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) LenoPrimary.copy(alpha = 0.22f) else LenoPrimaryVeryLight,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            tint = LenoPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (initialUrl.isNotBlank()) "Edit Video Link" else "Add Video Lesson",
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "YouTube, Vimeo, or direct MP4 HTTPS link",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tip: Share clear topic explanations or worked examples. Links should begin with https:// (YouTube, Vimeo, or direct .mp4 video).",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }

            OutlinedTextField(
                value = videoTitle,
                onValueChange = { videoTitle = it },
                label = { Text("Video Title") },
                placeholder = { Text("e.g. Quadratic Formula Walkthrough") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LenoPrimary),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = videoUrl,
                onValueChange = {
                    videoUrl = it
                    urlError = null
                },
                label = { Text("Video URL") },
                placeholder = { Text("https://youtu.be/...") },
                isError = urlError != null,
                supportingText = urlError?.let { msg -> { Text(msg) } },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LenoPrimary),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 46.dp)
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        val trimmed = videoUrl.trim()
                        val valid = trimmed.startsWith("https://", ignoreCase = true) ||
                            trimmed.startsWith("http://", ignoreCase = true)
                        if (!valid) {
                            urlError = "Enter a valid video link starting with https:// or http://"
                        } else {
                            onInsertVideo(trimmed, videoTitle.trim().ifBlank { "Video Lesson" })
                        }
                    },
                    enabled = videoUrl.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                    modifier = Modifier
                        .weight(1.4f)
                        .defaultMinSize(minHeight = 46.dp)
                ) {
                    Text(
                        text = if (initialUrl.isNotBlank()) "Update Video" else "Insert Video",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VoiceNoteRecorderModal(
    onDismiss: () -> Unit,
    onSaveVoiceNote: (filePath: String, durationSec: Int) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalLenoDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val audioRecorder = remember { AudioRecorderHelper(context) }
    val audioPlayer = remember { AudioPlayerHelper(context) }

    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var recordedFile by remember { mutableStateOf<File?>(null) }
    var isPlayingPreview by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecording) audioRecorder.stopRecording()
            audioPlayer.stop()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (isRecording) {
                delay(1000)
                recordingSeconds++
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isRecording) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) LenoPrimary.copy(alpha = 0.22f) else LenoPrimaryVeryLight,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Mic, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Record Voice Explanation", fontSize = 16.5.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = when {
                            isRecording -> "Recording live — tap stop when finished"
                            recordedFile != null -> "Recording ready to preview or attach"
                            else -> "Tap the mic below to start speaking"
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val min = recordingSeconds / 60
            val sec = recordingSeconds % 60
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isRecording) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = String.format("%02d:%02d", min, sec),
                        fontSize = 28.sp,
                        fontFamily = LenoMonoFont,
                        fontWeight = FontWeight.Bold,
                        color = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (isRecording) MaterialTheme.colorScheme.error else LenoPrimary)
                            .clickable {
                                if (isRecording) {
                                    val res = audioRecorder.stopRecording()
                                    isRecording = false
                                    recordedFile = res.getOrNull()
                                } else {
                                    val res = audioRecorder.startRecording()
                                    if (res.isSuccess) {
                                        isRecording = true
                                        recordedFile = null
                                    } else {
                                        Toast.makeText(context, "Recording failed to start", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (isRecording) "Stop recording" else "Start recording",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            if (recordedFile != null && !isRecording) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) LenoPrimary.copy(alpha = 0.14f) else LenoPrimaryVeryLight,
                    border = BorderStroke(0.75.dp, LenoPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (isPlayingPreview) {
                                    audioPlayer.stop()
                                    isPlayingPreview = false
                                } else {
                                    isPlayingPreview = true
                                    audioPlayer.playAudio(
                                        filePathOrUri = recordedFile?.absolutePath,
                                        expectedDurationSeconds = recordingSeconds,
                                        onProgress = { _, _ -> },
                                        onCompletion = { isPlayingPreview = false },
                                        onError = { isPlayingPreview = false }
                                    )
                                }
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlayingPreview) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Preview recording",
                                tint = LenoPrimary
                            )
                        }
                        Text(
                            text = if (isPlayingPreview) "Playing preview..." else "Listen to recorded voice note",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isRecording,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 46.dp)
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        val file = recordedFile
                        if (file != null && file.exists()) {
                            onSaveVoiceNote(file.absolutePath, recordingSeconds.coerceAtLeast(1))
                        } else {
                            Toast.makeText(context, "No audio recorded", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = recordedFile != null && !isRecording,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                    modifier = Modifier
                        .weight(1.4f)
                        .defaultMinSize(minHeight = 46.dp)
                ) {
                    Text("Attach Voice Note", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuizCreatorModal(
    initialQuiz: ComposerMediaAttachment.QuizAttachment? = null,
    onDismiss: () -> Unit,
    onInsertQuiz: (question: String, options: List<String>, correctIndex: Int) -> Unit
) {
    val isDark = LocalLenoDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var questionText by remember(initialQuiz?.id) { mutableStateOf(initialQuiz?.question ?: "") }
    val optionsState = remember(initialQuiz?.id) {
        mutableStateListOf<String>().apply {
            val initial = initialQuiz?.options.orEmpty()
            if (initial.size >= 2) {
                addAll(initial.take(4))
            } else {
                add("")
                add("")
            }
        }
    }
    var correctIndex by remember(initialQuiz?.id) {
        mutableIntStateOf((initialQuiz?.correctIndex ?: 0).coerceIn(0, (optionsState.size - 1).coerceAtLeast(0)))
    }

    val validFilledCount = optionsState.count { it.isNotBlank() }
    val canSubmit = questionText.isNotBlank() && validFilledCount >= 2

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) LenoPrimary.copy(alpha = 0.22f) else LenoPrimaryVeryLight,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Poll, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (initialQuiz != null) "Edit Quiz Question" else "Quick Check / Quiz",
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Add 2 to 4 choices and mark the correct answer",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = questionText,
                onValueChange = { questionText = it },
                label = { Text("Question") },
                placeholder = { Text("e.g. What is the chemical formula for water?") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LenoPrimary),
                modifier = Modifier.fillMaxWidth()
            )

            optionsState.forEachIndexed { index, optVal ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = correctIndex == index,
                        onClick = { correctIndex = index },
                        colors = RadioButtonDefaults.colors(selectedColor = LenoPrimary)
                    )
                    OutlinedTextField(
                        value = optVal,
                        onValueChange = { optionsState[index] = it },
                        label = { Text("Option ${('A'.code + index).toChar()}") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = LenoPrimary),
                        modifier = Modifier.weight(1f)
                    )
                    if (optionsState.size > 2) {
                        IconButton(
                            onClick = {
                                optionsState.removeAt(index)
                                if (correctIndex >= optionsState.size) {
                                    correctIndex = (optionsState.size - 1).coerceAtLeast(0)
                                } else if (correctIndex > index) {
                                    correctIndex--
                                }
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove option",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (optionsState.size < 4) {
                OutlinedButton(
                    onClick = { optionsState.add("") },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Option ${('A'.code + optionsState.size).toChar()}", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 46.dp)
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        if (!canSubmit) return@Button
                        val cleaned = optionsState.mapIndexedNotNull { idx, raw ->
                            val trimmed = raw.trim()
                            if (trimmed.isNotEmpty()) idx to trimmed else null
                        }
                        if (cleaned.size < 2) return@Button
                        val mappedCorrectIdx = cleaned.indexOfFirst { it.first == correctIndex }.let {
                            if (it >= 0) it else 0
                        }
                        onInsertQuiz(questionText.trim(), cleaned.map { it.second }, mappedCorrectIdx)
                    },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                    modifier = Modifier
                        .weight(1.4f)
                        .defaultMinSize(minHeight = 46.dp)
                ) {
                    Text(
                        text = if (initialQuiz != null) "Update Quiz" else "Attach Quiz",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

data class DrawingLine(
    val path: List<Offset>,
    val color: Color,
    val strokeWidth: Float
)

@Composable
internal fun WhiteboardCanvasModal(
    onDismiss: () -> Unit,
    onSaveFile: (file: File) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lines = remember { mutableStateListOf<DrawingLine>() }
    var currentLine by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedPenColor by remember { mutableStateOf(Color.Black) }
    var selectedPenSize by remember { mutableStateOf(WhiteboardPenSize.BIG) }
    var isEraserMode by remember { mutableStateOf(false) }
    var selectedEraserSize by remember { mutableStateOf(WhiteboardEraserSize.SMALL) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val activeColor = if (isEraserMode) Color.White else selectedPenColor
    val activeStrokeWidthPx = with(density) {
        (if (isEraserMode) selectedEraserSize.widthDp else selectedPenSize.widthDp).dp.toPx()
    }
    val minInputStepPx = with(density) { 1.5.dp.toPx() }.coerceAtLeast(3.5f)
    val minEmitStepPx = with(density) { 0.8.dp.toPx() }.coerceAtLeast(2.0f)

    val latestColor by rememberUpdatedState(activeColor)
    val latestStrokeWidthPx by rememberUpdatedState(activeStrokeWidthPx)
    val latestMinInputStep by rememberUpdatedState(minInputStepPx)
    val latestMinEmitStep by rememberUpdatedState(minEmitStepPx)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        if (!view.isInEditMode) {
            SideEffect {
                val dialogWindow = (view.parent as? DialogWindowProvider)?.window
                if (dialogWindow != null) {
                    dialogWindow.setLayout(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT
                    )
                    dialogWindow.decorView.setPadding(0, 0, 0, 0)
                    dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                    dialogWindow.setBackgroundDrawable(ColorDrawable(android.graphics.Color.WHITE))
                    dialogWindow.setDimAmount(0f)
                    WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
                    @Suppress("DEPRECATION")
                    dialogWindow.statusBarColor = android.graphics.Color.TRANSPARENT
                    @Suppress("DEPRECATION")
                    dialogWindow.navigationBarColor = android.graphics.Color.TRANSPARENT
                    WindowCompat.getInsetsController(dialogWindow, view).apply {
                        isAppearanceLightStatusBars = true
                        isAppearanceLightNavigationBars = true
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .testTag("whiteboard_fullscreen_root")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val stabilizer = WhiteboardPenStabilizer(
                                startPoint = down.position,
                                minInputStepPx = latestMinInputStep,
                                minEmitStepPx = latestMinEmitStep
                            )
                            currentLine = stabilizer.snapshot()

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null) {
                                    val snapshot = stabilizer.snapshot()
                                    if (snapshot.isNotEmpty()) {
                                        lines.add(
                                            DrawingLine(
                                                path = snapshot,
                                                color = latestColor,
                                                strokeWidth = latestStrokeWidthPx
                                            )
                                        )
                                    }
                                    currentLine = emptyList()
                                    break
                                }
                                if (!change.pressed) {
                                    change.consume()
                                    val completed = stabilizer.finish(change.position)
                                    if (completed.isNotEmpty()) {
                                        lines.add(
                                            DrawingLine(
                                                path = completed,
                                                color = latestColor,
                                                strokeWidth = latestStrokeWidthPx
                                            )
                                        )
                                    }
                                    currentLine = emptyList()
                                    break
                                }
                                change.consume()
                                if (stabilizer.addRawPoint(change.position)) {
                                    currentLine = stabilizer.snapshot()
                                }
                            }
                        }
                    }
            ) {
                lines.forEach { line ->
                    if (line.path.size == 1) {
                        drawCircle(
                            color = line.color,
                            radius = line.strokeWidth / 2f,
                            center = line.path[0]
                        )
                    } else if (line.path.size > 1) {
                        drawPath(
                            path = buildSmoothComposePath(line.path),
                            color = line.color,
                            style = Stroke(
                                width = line.strokeWidth,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                if (currentLine.size == 1) {
                    drawCircle(
                        color = activeColor,
                        radius = activeStrokeWidthPx / 2f,
                        center = currentLine[0]
                    )
                } else if (currentLine.size > 1) {
                    drawPath(
                        path = buildSmoothComposePath(currentLine),
                        color = activeColor,
                        style = Stroke(
                            width = activeStrokeWidthPx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            // Floating top toolbar (zero grey/black bars; pure white board behind it)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.96f),
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, Color(0xFFE5E7EB))
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("whiteboard_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close whiteboard",
                            tint = Color(0xFF111827)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.96f),
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, Color(0xFFE5E7EB))
                ) {
                    Row(
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { if (lines.isNotEmpty()) lines.removeAt(lines.lastIndex) },
                            enabled = lines.isNotEmpty(),
                            modifier = Modifier.testTag("whiteboard_undo_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo last stroke",
                                tint = if (lines.isNotEmpty()) Color(0xFF111827) else Color(0xFFCBD5E1)
                            )
                        }

                        TextButton(
                            onClick = {
                                lines.clear()
                                currentLine = emptyList()
                            },
                            enabled = lines.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("whiteboard_clear_all_btn")
                        ) {
                            Text(
                                text = "Clear All",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (lines.isNotEmpty()) Color(0xFFDC2626) else Color(0xFFCBD5E1)
                            )
                        }

                        Button(
                            onClick = {
                                if (lines.isEmpty()) {
                                    Toast.makeText(context, "Draw something on the board first", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                try {
                                    val srcW = canvasSize.width.takeIf { it > 0 }?.toFloat() ?: 1080f
                                    val srcH = canvasSize.height.takeIf { it > 0 }?.toFloat() ?: 1920f
                                    val verticalPadPx = with(density) { 28.dp.toPx() }
                                    var minY = Float.MAX_VALUE
                                    var maxY = Float.MIN_VALUE
                                    lines.forEach { line ->
                                        val halfStroke = line.strokeWidth / 2f
                                        line.path.forEach { pt ->
                                            if (pt.y - halfStroke < minY) minY = pt.y - halfStroke
                                            if (pt.y + halfStroke > maxY) maxY = pt.y + halfStroke
                                        }
                                    }
                                    var cropTop = if (minY < Float.MAX_VALUE) (minY - verticalPadPx).coerceIn(0f, srcH) else 0f
                                    var cropBottom = if (maxY > Float.MIN_VALUE) (maxY + verticalPadPx).coerceIn(0f, srcH) else srcH
                                    val minCropH = (srcW * 0.56f).coerceAtMost(srcH)
                                    if (cropBottom - cropTop < minCropH) {
                                        val centerY = (cropTop + cropBottom) / 2f
                                        cropTop = (centerY - minCropH / 2f).coerceIn(0f, (srcH - minCropH).coerceAtLeast(0f))
                                        cropBottom = (cropTop + minCropH).coerceAtMost(srcH)
                                    }
                                    val cropH = (cropBottom - cropTop).coerceAtLeast(1f)
                                    val width = 1200
                                    val scaleX = width / srcW
                                    val height = ((cropH * scaleX).toInt()).coerceIn(480, 2800)
                                    val scaleY = height / cropH
                                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                    val canvas = android.graphics.Canvas(bitmap)
                                    canvas.drawColor(android.graphics.Color.WHITE)
                                    canvas.save()
                                    canvas.translate(0f, -cropTop * scaleY)

                                    val paint = android.graphics.Paint().apply {
                                        isAntiAlias = true
                                        isDither = true
                                        strokeCap = android.graphics.Paint.Cap.ROUND
                                        strokeJoin = android.graphics.Paint.Join.ROUND
                                    }

                                    lines.forEach { line ->
                                        paint.color = android.graphics.Color.argb(
                                            (line.color.alpha * 255).toInt(),
                                            (line.color.red * 255).toInt(),
                                            (line.color.green * 255).toInt(),
                                            (line.color.blue * 255).toInt()
                                        )
                                        val scaledWidth = line.strokeWidth * ((scaleX + scaleY) / 2f)
                                        paint.strokeWidth = scaledWidth
                                        if (line.path.size == 1) {
                                            paint.style = android.graphics.Paint.Style.FILL
                                            canvas.drawCircle(
                                                line.path[0].x * scaleX,
                                                line.path[0].y * scaleY,
                                                scaledWidth / 2f,
                                                paint
                                            )
                                        } else if (line.path.size > 1) {
                                            paint.style = android.graphics.Paint.Style.STROKE
                                            canvas.drawPath(
                                                buildSmoothAndroidPath(line.path, scaleX, scaleY),
                                                paint
                                            )
                                        }
                                    }
                                    canvas.restore()

                                    val file = File(context.cacheDir, "whiteboard_${System.currentTimeMillis()}.jpg")
                                    FileOutputStream(file).use { out ->
                                        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                                    }
                                    bitmap.recycle()
                                    onSaveFile(file)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Failed to save drawing: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("whiteboard_save_btn")
                        ) {
                            Text("Save", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }

            // Floating bottom dock: Pen Sizes (Small/Medium/Big), Erasers (Small/Big), & 5 Pen Colors
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.96f),
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WhiteboardPenSize.entries.forEach { sizeOption ->
                            val isSelected = !isEraserMode && selectedPenSize == sizeOption
                            val dotDp = when (sizeOption) {
                                WhiteboardPenSize.SMALL -> 6.dp
                                WhiteboardPenSize.MEDIUM -> 10.dp
                                WhiteboardPenSize.BIG -> 15.dp
                            }
                            Surface(
                                onClick = {
                                    isEraserMode = false
                                    selectedPenSize = sizeOption
                                },
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) LenoPrimary.copy(alpha = 0.14f) else Color.White,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) LenoPrimary else Color(0xFFE5E7EB)
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("whiteboard_pen_size_${sizeOption.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(dotDp)
                                            .clip(CircleShape)
                                            .background(selectedPenColor)
                                            .border(
                                                width = if (selectedPenColor == Color(0xFFEAB308)) 1.dp else 0.dp,
                                                color = Color(0xFFCA8A04),
                                                shape = CircleShape
                                            )
                                    )
                                    Text(
                                        text = sizeOption.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) LenoPrimaryDark else Color(0xFF1F2937)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(26.dp)
                                .background(Color(0xFFE5E7EB))
                        )

                        WhiteboardEraserSize.entries.forEach { eraserOption ->
                            val isSelected = isEraserMode && selectedEraserSize == eraserOption
                            val label = if (eraserOption == WhiteboardEraserSize.SMALL) "Erase S" else "Erase Big"
                            Surface(
                                onClick = {
                                    isEraserMode = true
                                    selectedEraserSize = eraserOption
                                },
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) Color(0xFF111827) else Color.White,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) Color(0xFF111827) else Color(0xFFE5E7EB)
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("whiteboard_eraser_${eraserOption.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CleaningServices,
                                        contentDescription = "$label eraser",
                                        tint = if (isSelected) Color.White else Color(0xFF4B5563),
                                        modifier = Modifier.size(if (eraserOption == WhiteboardEraserSize.SMALL) 14.dp else 18.dp)
                                    )
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) Color.White else Color(0xFF1F2937)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WhiteboardPenColors.forEach { option ->
                            val isSelected = !isEraserMode && selectedPenColor == option.color
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .testTag("whiteboard_color_${option.name.lowercase()}")
                                    .clickable {
                                        isEraserMode = false
                                        selectedPenColor = option.color
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(if (isSelected) 32.dp else 26.dp)
                                        .clip(CircleShape)
                                        .background(option.color)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = when {
                                                isSelected && option.color == Color.Black -> LenoPrimary
                                                isSelected -> Color(0xFF111827)
                                                option.color == Color(0xFFEAB308) -> Color(0xFFCA8A04)
                                                else -> Color(0xFFE5E7EB)
                                            },
                                            shape = CircleShape
                                        )
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "${option.name} pen selected",
                                            tint = if (option.color == Color(0xFFEAB308)) Color.Black else Color.White,
                                            modifier = Modifier.size(16.dp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LessonTemplatesBottomSheet(
    currentProse: String,
    onDismiss: () -> Unit,
    onApplyProse: (String) -> Unit,
    onInsertQuiz: (question: String, options: List<String>, correctIdx: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val templates = remember {
        listOf(
            Triple(
                "Standard Lesson Structure",
                "Overview, key concepts, worked example, and summary note",
                "## Overview\nExplain what this topic is and why it matters.\n\n## Key Concepts\n• **Main Idea 1** — clear definition\n• **Main Idea 2** — practical rule\n\n## Worked Example\nWalk through one clear step-by-step problem.\n\n> Summary Takeaway: Remember the core rule before attempting the quiz."
            ),
            Triple(
                "STEM / Science & Maths Guide",
                "Formula block, variables breakdown, worked solution, and check",
                "## Core Principle\nIntroduce the law or formula clearly.\n\nformula = y = mx + c\n\n## Variable Guide\n• **y** — dependent quantity\n• **m** — rate of change (gradient)\n• **c** — initial intercept"
            ),
            Triple(
                "Quick Recap & Self-Check",
                "Bullet checklist and takeaway note",
                "## Quick Recap\n• First key point students must remember\n• Second common mistake to avoid\n\n> Tip: Review your notes aloud or ask a question in Q&A if anything is unclear."
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.DashboardCustomize,
                    contentDescription = null,
                    tint = LenoPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Lesson Templates",
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            templates.forEachIndexed { idx, (title, subtitle, body) ->
                Surface(
                    onClick = {
                        val merged = if (currentProse.isBlank()) body else "$currentProse\n\n$body"
                        onApplyProse(merged)
                        if (idx == 1) {
                            onInsertQuiz(
                                "What does 'm' represent in y = mx + c?",
                                listOf("Y-intercept", "Gradient / Slope", "Constant term", "Origin"),
                                1
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = title,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (currentProse.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        val cleaned = currentProse.lines().joinToString("\n") { line ->
                            if (line.isNotEmpty() && line[0].isLowerCase()) {
                                line.replaceFirstChar { it.uppercase() }
                            } else {
                                line
                            }
                        }
                        onApplyProse(cleaned)
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Auto-Capitalize Sentence Starts",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LessonInsertGridSheet(
    onDismiss: () -> Unit,
    onInsertFormula: () -> Unit,
    onInsertNote: () -> Unit,
    onInsertVideo: () -> Unit,
    onInsertVoice: () -> Unit,
    onInsertWhiteboard: () -> Unit,
    onInsertFile: () -> Unit,
    onInsertCode: (language: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCodeLanguageChooser by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (showCodeLanguageChooser) "Choose Code Language" else "Insert Lesson Block",
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (showCodeLanguageChooser) {
                val languages = listOf("kotlin", "python", "javascript", "java", "html", "sql", "text")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    languages.chunked(3).forEach { rowLangs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowLangs.forEach { lang ->
                                Surface(
                                    onClick = { onInsertCode(lang) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = lang.uppercase(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                    )
                                }
                            }
                            repeat(3 - rowLangs.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                TextButton(onClick = { showCodeLanguageChooser = false }) {
                    Text("Back to Insert Blocks")
                }
            } else {
                val items = listOf(
                    Triple(Icons.Default.Functions, "Formula / Rule", "Equation block") to onInsertFormula,
                    Triple(Icons.Default.FormatQuote, "Study Note", "Highlight callout") to onInsertNote,
                    Triple(Icons.Default.Videocam, "Video Link", "YouTube or web video") to onInsertVideo,
                    Triple(Icons.Default.Mic, "Voice Note", "Record audio clip") to onInsertVoice,
                    Triple(Icons.Default.Draw, "Whiteboard", "Sketch diagram") to onInsertWhiteboard,
                    Triple(Icons.Default.AttachFile, "Document", "PDF or slides") to onInsertFile,
                    Triple(Icons.Default.Code, "Code Snippet", "Syntax block") to { showCodeLanguageChooser = true }
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { (meta, action) ->
                                InsertGridTile(
                                    icon = meta.first,
                                    title = meta.second,
                                    subtitle = meta.third,
                                    onClick = action,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun InsertGridTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalLenoDarkTheme.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (isDark) LenoPrimary.copy(alpha = 0.22f) else LenoPrimaryVeryLight,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isDark) LenoPrimary else LenoPrimaryDark,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 13.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LessonModulePickerSheet(
    moduleOptions: List<String>,
    selectedModule: String,
    onSelectModule: (String) -> Unit,
    onCreateModule: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCreateField by remember { mutableStateOf(false) }
    var newModuleName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Curriculum Module",
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            moduleOptions.forEach { mod ->
                val isSelected = mod == selectedModule
                val displayName = if (mod == "Auto") "Auto Group (Recommended)" else mod
                Surface(
                    onClick = { onSelectModule(mod) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) LenoPrimary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = displayName,
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = LenoPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (showCreateField) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newModuleName,
                        onValueChange = { newModuleName = it },
                        label = { Text("New Module Name") },
                        placeholder = { Text("e.g. Module 1: Foundations") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = newModuleName.trim()
                            if (clean.isNotBlank()) {
                                onCreateModule(clean)
                            }
                        },
                        enabled = newModuleName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary)
                    ) {
                        Text("Add", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { showCreateField = true },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = LenoPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create New Module", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
