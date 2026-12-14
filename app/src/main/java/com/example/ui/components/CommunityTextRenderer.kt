package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LenoRepository
import com.example.data.entity.LenoBadgeTier
import com.example.data.entity.UserEntity
import com.example.data.model.CommunityParser
import com.example.ui.theme.LenoActionGreen
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryLight
import com.example.ui.theme.LenoPrimaryVeryLight
import com.example.ui.theme.LocalLenoDarkTheme

private val TOKEN_PATTERN = Regex("(?<![A-Za-z0-9_])#([A-Za-z0-9_]{1,40})|(?<![A-Za-z0-9_.-])@([A-Za-z0-9_.-]{1,40})")

@Composable
fun CommunityRichText(
    text: String,
    verifiedMentionUsernames: Set<String>,
    onHashtagClick: (String) -> Unit,
    onMentionClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 14.5.sp,
        lineHeight = 21.sp,
        color = MaterialTheme.colorScheme.onSurface
    )
) {
    val isDark = LocalLenoDarkTheme.current
    val hashtagColor = if (isDark) Color(0xFF6EE7B7) else LenoPrimary
    val mentionColor = if (isDark) Color(0xFF34D399) else LenoPrimaryDark
    val mentionBgColor = if (isDark) LenoPrimary.copy(alpha = 0.22f) else LenoPrimaryVeryLight

    val annotated: AnnotatedString = remember(text, verifiedMentionUsernames, isDark) {
        buildAnnotatedString {
            var lastIndex = 0
            TOKEN_PATTERN.findAll(text).forEach { match ->
                if (match.range.first > lastIndex) {
                    append(text.substring(lastIndex, match.range.first))
                }
                val raw = match.value
                val hashtagGroup = match.groupValues.getOrNull(1).orEmpty()
                val mentionGroup = match.groupValues.getOrNull(2).orEmpty()

                if (hashtagGroup.isNotEmpty()) {
                    val normTag = CommunityParser.normalizeTag(hashtagGroup)
                    if (normTag.isNotEmpty()) {
                        pushLink(
                            LinkAnnotation.Clickable(
                                tag = "hashtag_$normTag",
                                styles = TextLinkStyles(
                                    style = SpanStyle(
                                        color = hashtagColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                ),
                                linkInteractionListener = {
                                    onHashtagClick(normTag)
                                }
                            )
                        )
                        append(raw)
                        pop()
                    } else {
                        append(raw)
                    }
                } else if (mentionGroup.isNotEmpty()) {
                    val mentionLower = mentionGroup.lowercase()
                    if (mentionLower in verifiedMentionUsernames) {
                        pushLink(
                            LinkAnnotation.Clickable(
                                tag = "mention_$mentionLower",
                                styles = TextLinkStyles(
                                    style = SpanStyle(
                                        color = mentionColor,
                                        background = mentionBgColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                ),
                                linkInteractionListener = {
                                    onMentionClick(mentionLower)
                                }
                            )
                        )
                        append(raw)
                        pop()
                    } else {
                        append(raw)
                    }
                } else {
                    append(raw)
                }
                lastIndex = match.range.last + 1
            }
            if (lastIndex < text.length) {
                append(text.substring(lastIndex))
            }
        }
    }

    Text(
        text = annotated,
        style = style,
        modifier = modifier
    )
}

@Composable
fun CommunityRoleBadge(
    role: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalLenoDarkTheme.current
    val normalized = role.trim().lowercase()
    val (bg, fg, icon) = when (normalized) {
        "owner", "official" -> Triple(
            if (isDark) LenoPrimary.copy(alpha = 0.28f) else LenoPrimaryLight,
            if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
            Icons.Default.Verified
        )
        "admin" -> Triple(
            if (isDark) Color(0xFF0F3B2E) else Color(0xFFD8F3E9),
            if (isDark) Color(0xFF6EE7B7) else LenoPrimaryDark,
            Icons.Default.Shield
        )
        "teacher" -> Triple(
            if (isDark) LenoActionGreen.copy(alpha = 0.22f) else LenoPrimaryVeryLight,
            if (isDark) Color(0xFF8CE9C6) else LenoPrimary,
            Icons.Default.School
        )
        else -> Triple(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
            MaterialTheme.colorScheme.onSurfaceVariant,
            null
        )
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(0.5.dp, fg.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(11.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = role.ifBlank { "Student" },
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CommunityMentionSuggestionPopup(
    candidates: List<UserEntity>,
    query: String,
    onSelectUser: (UserEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalLenoDarkTheme.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.35f)),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("community_mention_popup")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isDark) LenoPrimary.copy(alpha = 0.16f) else LenoPrimaryVeryLight)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AlternateEmail,
                    contentDescription = null,
                    tint = LenoPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (query.isBlank()) "Mention a Leno member" else "Matching \"$query\"",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark
                )
            }
            if (candidates.isEmpty()) {
                Text(
                    text = "No registered user matches \"@$query\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                ) {
                    items(candidates, key = { it.userId }) { candidate ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectUser(candidate) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("mention_suggestion_${candidate.username}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LenoAvatar(
                                avatarUrl = candidate.avatarUrl,
                                isOfficial = candidate.isOfficial || candidate.userId == LenoRepository.OFFICIAL_LENO_ID,
                                size = 34.dp,
                                contentDescription = candidate.displayName,
                                userId = candidate.userId,
                                username = candidate.username
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = candidate.displayName.ifBlank { candidate.username },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (candidate.badgeTier != LenoBadgeTier.NONE) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        OfficialVerifiedBadge(
                                            size = 13.dp,
                                            isGold = candidate.hasGoldBadge
                                        )
                                    }
                                }
                                Text(
                                    text = "@${candidate.username}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CommunityReportDialog(
    title: String = "Report Community Post",
    subtitle: String = "Help keep Leno Community safe and respectful for students and teachers.",
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val presetReasons = listOf(
        "Inappropriate or offensive content",
        "Spam or misleading promotion",
        "Harassment or disrespect",
        "False information",
        "Other"
    )
    var selectedReason by remember { mutableStateOf(presetReasons.first()) }
    var customReason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Flag,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                presetReasons.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            colors = RadioButtonDefaults.colors(selectedColor = LenoPrimary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = reason, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (selectedReason == "Other") {
                    OutlinedTextField(
                        value = customReason,
                        onValueChange = { customReason = it.take(300) },
                        placeholder = { Text("Describe the issue...") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .testTag("community_report_custom_input")
                    )
                }
            }
        },
        confirmButton = {
            val finalReason = if (selectedReason == "Other") customReason.trim() else selectedReason
            Button(
                onClick = { if (finalReason.length >= 2) onSubmit(finalReason) },
                enabled = finalReason.length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("community_report_submit_btn")
            ) {
                Text("Submit Report", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
