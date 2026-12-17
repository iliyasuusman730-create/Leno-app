package com.example.ui.components

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.util.MediaSaveHelper
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun FullScreenImageViewerDialog(
    imageUrl: String? = null,
    @DrawableRes drawableResId: Int? = null,
    title: String = "",
    subtitle: String = "",
    usernameFallback: String? = null,
    allowSave: Boolean = true,
    saveFilePrefix: String = "Leno_Photo",
    isLightBackground: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var isSaving by remember { mutableStateOf(false) }

    val cleanUrl = imageUrl?.trim().orEmpty()
    val matchedPreset = cleanUrl.takeIf { it.startsWith("preset:") }?.let { token ->
        lenoAvatarPresets.firstOrNull { it.id == token }
    }
    val effectiveDrawableRes = drawableResId
        ?: if (cleanUrl.startsWith("android.resource://") && cleanUrl.contains("ic_official_leno_avatar")) {
            R.drawable.ic_official_leno_avatar
        } else {
            null
        }
    val canSaveToGallery = allowSave && (
        effectiveDrawableRes != null ||
            (cleanUrl.isNotBlank() && matchedPreset == null)
        )

    val imageModel = remember(cleanUrl) {
        when {
            cleanUrl.isBlank() || matchedPreset != null -> null
            !cleanUrl.startsWith("http", ignoreCase = true) &&
                !cleanUrl.startsWith("data:", ignoreCase = true) &&
                !cleanUrl.startsWith("content://", ignoreCase = true) &&
                !cleanUrl.startsWith("android.resource://", ignoreCase = true) &&
                !cleanUrl.startsWith("file://", ignoreCase = true) -> {
                val f = File(cleanUrl)
                if (f.exists()) f else cleanUrl
            }
            else -> cleanUrl
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isLightBackground) Color.White else Color.Black)
                .testTag("fullscreen_image_viewer")
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.05f) {
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                            } else {
                                scale = 2.5f
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = newScale
                        if (newScale > 1.01f) {
                            offsetX += pan.x
                            offsetY += pan.y
                        } else {
                            offsetX = 0f
                            offsetY = 0f
                        }
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offsetX,
                        translationY = offsetY
                    ),
                contentAlignment = Alignment.Center
            ) {
                when {
                    effectiveDrawableRes != null -> {
                        Image(
                            painter = painterResource(id = effectiveDrawableRes),
                            contentDescription = title.ifBlank { "Full Screen Photo" },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                    }
                    matchedPreset != null -> {
                        Box(
                            modifier = Modifier
                                .size(240.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(matchedPreset.gradientColors)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = matchedPreset.icon,
                                contentDescription = title.ifBlank { matchedPreset.label },
                                tint = Color.White,
                                modifier = Modifier.size(120.dp)
                            )
                        }
                    }
                    imageModel != null -> {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(imageModel)
                                .crossfade(true)
                                .build(),
                            contentDescription = title.ifBlank { "Full Screen Photo" },
                            contentScale = if (isLightBackground) ContentScale.FillWidth else ContentScale.Fit,
                            modifier = if (isLightBackground) Modifier.fillMaxWidth() else Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        LenoAvatar(
                            avatarUrl = null,
                            size = 200.dp,
                            contentDescription = title.ifBlank { "Profile Avatar" },
                            username = usernameFallback ?: title
                        )
                    }
                }
            }

            // Top overlay bar (Title + Save + Close)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .testTag("fullscreen_viewer_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }

                    if (title.isNotBlank() || subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (title.isNotBlank()) {
                                Text(
                                    text = title,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (canSaveToGallery) {
                    Surface(
                        onClick = {
                            if (!isSaving) {
                                isSaving = true
                                coroutineScope.launch {
                                    val res = MediaSaveHelper.saveImageToGallery(
                                        context = context,
                                        imageSource = cleanUrl.takeIf { it.isNotBlank() },
                                        drawableResId = effectiveDrawableRes,
                                        fileNamePrefix = saveFilePrefix
                                    )
                                    isSaving = false
                                    res.onSuccess { msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }.onFailure { err ->
                                        Toast.makeText(
                                            context,
                                            err.message ?: "Could not save photo to gallery",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = if (isLightBackground) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .testTag("fullscreen_viewer_save_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Save to Gallery",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSaving) "Saving..." else "Save",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Bottom subtle hint
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
            ) {
                Text(
                    text = "Pinch or double-tap to zoom",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}
