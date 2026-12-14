package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.LenoRepository
import com.example.ui.theme.LocalLenoDarkTheme

data class LenoAvatarPreset(
    val id: String,
    val label: String,
    val gradientColors: List<Color>,
    val icon: ImageVector
)

val lenoAvatarPresets = listOf(
    LenoAvatarPreset("preset:emerald", "Emerald", listOf(Color(0xFF087F5B), Color(0xFF10B981)), Icons.Default.AutoAwesome),
    LenoAvatarPreset("preset:ocean", "Ocean", listOf(Color(0xFF0369A1), Color(0xFF06B6D4)), Icons.Default.Public),
    LenoAvatarPreset("preset:violet", "Violet", listOf(Color(0xFF6D28D9), Color(0xFFA855F7)), Icons.Default.School),
    LenoAvatarPreset("preset:sunset", "Sunset", listOf(Color(0xFFEA580C), Color(0xFFF59E0B)), Icons.Default.Bolt),
    LenoAvatarPreset("preset:rose", "Rose", listOf(Color(0xFFBE185D), Color(0xFFF43F5E)), Icons.Default.RocketLaunch),
    LenoAvatarPreset("preset:slate", "Scholar", listOf(Color(0xFF1E293B), Color(0xFF475569)), Icons.Default.MenuBook)
)

@Composable
fun LenoAvatar(
    avatarUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    isOfficial: Boolean = false,
    contentDescription: String? = null,
    userId: String? = null,
    username: String? = null
) {
    val isDark = LocalLenoDarkTheme.current
    val borderColor = if (isDark) MaterialTheme.colorScheme.outlineVariant else Color.White

    val isOfficialUser = userId == LenoRepository.OFFICIAL_LENO_ID ||
        username?.equals("leno", ignoreCase = true) == true ||
        (isOfficial && (userId == LenoRepository.OFFICIAL_LENO_ID || username?.equals("leno", ignoreCase = true) == true))

    if (isOfficialUser) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_official_leno_avatar),
                contentDescription = contentDescription ?: "Official Leno Logo",
                modifier = Modifier.size(size),
                contentScale = ContentScale.Crop
            )
        }
        return
    }

    val matchedPreset = avatarUrl?.takeIf { it.startsWith("preset:") }?.let { token ->
        lenoAvatarPresets.firstOrNull { it.id == token }
    }
    if (matchedPreset != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Brush.linearGradient(matchedPreset.gradientColors))
                .border(1.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = matchedPreset.icon,
                contentDescription = contentDescription ?: "${matchedPreset.label} Avatar",
                tint = Color.White,
                modifier = Modifier.size(size * 0.52f)
            )
        }
        return
    }

    val context = LocalContext.current
    val isDemoAvatar = avatarUrl?.contains("picsum.photos", ignoreCase = true) == true ||
        avatarUrl?.contains("seed/", ignoreCase = true) == true ||
        avatarUrl?.contains("demo_avatar", ignoreCase = true) == true ||
        avatarUrl?.contains("demo_user", ignoreCase = true) == true ||
        avatarUrl?.contains("/demo/", ignoreCase = true) == true ||
        avatarUrl?.startsWith("demo-", ignoreCase = true) == true

    val model = if (!avatarUrl.isNullOrBlank() && !isDemoAvatar) {
        ImageRequest.Builder(context)
            .data(avatarUrl)
            .crossfade(true)
            .build()
    } else {
        null
    }

    val fallbackBg = MaterialTheme.colorScheme.primaryContainer
    val fallbackText = MaterialTheme.colorScheme.onPrimaryContainer

    if (model != null) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription ?: "User Avatar",
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(1.dp, borderColor, CircleShape)
                .background(fallbackBg),
            contentScale = ContentScale.Crop
        )
    } else {
        val initial = (
            contentDescription?.trim()?.firstOrNull { it.isLetter() }
                ?: username?.trim()?.removePrefix("@")?.firstOrNull { it.isLetterOrDigit() }
            )?.uppercaseChar()

        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(1.dp, borderColor, CircleShape)
                .background(fallbackBg),
            contentAlignment = Alignment.Center
        ) {
            if (initial != null) {
                Text(
                    text = initial.toString(),
                    fontWeight = FontWeight.Bold,
                    color = fallbackText,
                    fontSize = ((size.value * 0.44f).coerceAtLeast(10f)).sp
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = contentDescription ?: "User Avatar",
                    tint = fallbackText,
                    modifier = Modifier.size(size * 0.56f)
                )
            }
        }
    }
}
