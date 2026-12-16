package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.LenoRepository
import com.example.data.entity.LenoBadgeTier
import com.example.data.entity.UserEntity
import com.example.data.model.CommunityParser
import com.example.data.model.CommunityPost
import com.example.ui.theme.LenoPostLikeActive
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryLight
import com.example.ui.theme.LenoPrimaryVeryLight
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.util.TimeUtils

fun shareCommunityPost(
    context: Context,
    post: CommunityPost,
    authorNameOverride: String? = null,
    authorUsernameOverride: String? = null
) {
    val name = authorNameOverride?.ifBlank { null } ?: post.authorName.ifBlank { "Leno Member" }
    val uname = authorUsernameOverride?.ifBlank { null } ?: post.authorUsername
    val header = if (uname.isNotBlank()) "$name (@$uname) on Leno Community:" else "$name on Leno Community:"
    val body = post.text.trim()
    val shareText = buildString {
        append(header)
        if (body.isNotBlank()) {
            append("\n\n")
            append(body)
        }
        if (post.imageUrl.isNotBlank() && post.imageUrl.startsWith("http", ignoreCase = true)) {
            append("\n\n")
            append(post.imageUrl)
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Leno Community Post by $name")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Share post"))
    } catch (_: Exception) {
        Toast.makeText(context, "No sharing app available.", Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunityPostCard(
    post: CommunityPost,
    isLiked: Boolean,
    isReposted: Boolean = false,
    isSaved: Boolean = false,
    repostedByLabel: String? = null,
    canDelete: Boolean,
    canEdit: Boolean = false,
    authorOverride: UserEntity? = null,
    authorSolvedCount: Int = 0,
    isHighlighted: Boolean = false,
    knownUsernames: Set<String> = emptySet(),
    showFollowButton: Boolean = false,
    isFollowingAuthor: Boolean = false,
    followsYou: Boolean = false,
    onAuthorClick: (String) -> Unit,
    onFollowClick: (() -> Unit)? = null,
    onPostClick: (() -> Unit)? = null,
    onLikeClick: () -> Unit,
    onRepostClick: (() -> Unit)? = null,
    onCommentClick: () -> Unit,
    onBookmarkClick: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null,
    onHashtagClick: (String) -> Unit,
    onMentionClick: (String) -> Unit,
    onImageClick: (String) -> Unit,
    onEditClick: () -> Unit = {},
    onDeleteClick: () -> Unit,
    onReportClick: () -> Unit,
    onBlockUserClick: (() -> Unit)? = null,
    onSchoolClick: ((String) -> Unit)? = null,
    showBottomDivider: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isDark = LocalLenoDarkTheme.current
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }

    val displayAuthorName = authorOverride?.displayName?.ifBlank { null } ?: post.authorName.ifBlank { "Leno Member" }
    val displayAuthorUsername = authorOverride?.username?.ifBlank { null } ?: post.authorUsername
    val displayAvatarUrl = authorOverride?.avatarUrl?.ifBlank { null } ?: post.authorAvatarUrl
    val badgeTier = CommunityParser.resolveBadgeTier(
        authorOverride = authorOverride,
        storedRole = post.authorRole,
        storedIsOfficial = post.authorIsOfficial,
        authorId = post.authorId,
        authorUsername = displayAuthorUsername
    )
    val isOfficialChannel = post.authorId == LenoRepository.OFFICIAL_LENO_ID ||
        displayAuthorUsername.equals("leno", ignoreCase = true)
    val authorHelperBadge = CommunityParser.resolveHelperBadge(authorSolvedCount)

    val verifiedMentionsSet = remember(post.mentionUsernames, knownUsernames) {
        (post.mentionUsernames.map { it.lowercase() } + knownUsernames).toSet()
    }
    val relativeTime = remember(post.createdAt) {
        TimeUtils.formatTimeAgo(post.createdAt)
    }
    val compactTime = remember(relativeTime) {
        when {
            relativeTime.equals("Just now", ignoreCase = true) -> "now"
            relativeTime.endsWith(" ago") -> relativeTime.removeSuffix(" ago")
            else -> relativeTime
        }
    }
    val isEdited = post.editedAt > post.createdAt && post.createdAt > 0L

    val extraHashtags = remember(post.hashtags, post.text) {
        post.hashtags.distinct().filter { tag ->
            tag.isNotBlank() && !post.text.contains("#$tag", ignoreCase = true)
        }
    }

    val containerColor = if (isHighlighted) {
        LenoPrimary.copy(alpha = if (isDark) 0.14f else 0.08f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    val formattedViews = remember(post.viewCount) {
        CommunityParser.formatCompactCount(post.viewCount)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onPostClick != null) {
                    Modifier.clickable { onPostClick() }
                } else {
                    Modifier
                }
            )
            .testTag("community_post_card_${post.id}"),
        color = containerColor,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!repostedByLabel.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 42.dp, end = 16.dp, top = 8.dp, bottom = 0.dp),
                    verticalAlignment = Alignment.CenterVertically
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
                        fontSize = 12.sp,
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
                    .padding(
                        start = 16.dp,
                        end = 8.dp,
                        top = if (!repostedByLabel.isNullOrBlank()) 4.dp else 12.dp,
                        bottom = 2.dp
                    ),
                verticalAlignment = Alignment.Top
            ) {
                // Left column: Author avatar
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clip(CircleShape)
                        .clickable { onAuthorClick(post.authorId) }
                        .testTag("community_post_avatar_${post.id}")
                ) {
                    LenoAvatar(
                        avatarUrl = displayAvatarUrl,
                        isOfficial = isOfficialChannel,
                        size = 42.dp,
                        contentDescription = displayAuthorName,
                        userId = post.authorId,
                        username = displayAuthorUsername
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Right column: Header + Post Body + Media + X-Style Engagement Bar
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onAuthorClick(post.authorId) }
                                .padding(vertical = 2.dp)
                                .testTag("community_post_author_${post.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = displayAuthorName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (badgeTier != LenoBadgeTier.NONE) {
                                Spacer(modifier = Modifier.width(4.dp))
                                OfficialVerifiedBadge(
                                    size = 15.dp,
                                    isGold = badgeTier == LenoBadgeTier.GOLD_OFFICIAL
                                )
                            }
                            if (authorHelperBadge != CommunityParser.HelperRankBadge.NONE) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isDark) LenoPrimary.copy(alpha = 0.22f) else LenoPrimaryVeryLight
                                ) {
                                    Text(
                                        text = when (authorHelperBadge) {
                                            CommunityParser.HelperRankBadge.MASTER_SOLVER -> "Master Solver"
                                            CommunityParser.HelperRankBadge.TOP_SOLVER -> "Top Solver"
                                            CommunityParser.HelperRankBadge.VERIFIED_HELPER -> "Helper ✓"
                                            CommunityParser.HelperRankBadge.NONE -> ""
                                        },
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
                                text = "@$displayAuthorUsername",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(0.8f, fill = false)
                            )
                            Text(
                                text = " · $compactTime" + if (isEdited) " · Edited" else "",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }

                        if (showFollowButton && !isFollowingAuthor && onFollowClick != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .padding(start = 6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onFollowClick)
                                    .testTag("community_post_follow_btn_${post.id}")
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.onSurface
                                ) {
                                    Text(
                                        text = if (followsYou) "Follow Back" else "Follow",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { showMenu = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("community_post_menu_btn_${post.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreHoriz,
                                    contentDescription = "Post options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                if (canEdit) {
                                    DropdownMenuItem(
                                        text = { Text("Edit post") },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            onEditClick()
                                        },
                                        modifier = Modifier.testTag("community_post_edit_item_${post.id}")
                                    )
                                }
                                if (canDelete) {
                                    DropdownMenuItem(
                                        text = { Text("Delete post", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            onDeleteClick()
                                        },
                                        modifier = Modifier.testTag("community_post_delete_item_${post.id}")
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Share post") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.Share,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        if (onShareClick != null) {
                                            onShareClick()
                                        } else {
                                            shareCommunityPost(
                                                context = context,
                                                post = post,
                                                authorNameOverride = displayAuthorName,
                                                authorUsernameOverride = displayAuthorUsername
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("community_post_share_item_${post.id}")
                                )
                                DropdownMenuItem(
                                    text = { Text("Report post") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Flag,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onReportClick()
                                    },
                                    modifier = Modifier.testTag("community_post_report_item_${post.id}")
                                )
                                if (onBlockUserClick != null && !isOfficialChannel) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (displayAuthorUsername.isNotBlank()) "Block @$displayAuthorUsername" else "Block user",
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Block,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            onBlockUserClick()
                                        },
                                        modifier = Modifier.testTag("community_post_block_item_${post.id}")
                                    )
                                }
                            }
                        }
                    }

                    if (post.isHelpRequest) {
                        val topicLabel = CommunityParser.normalizeHelpTopic(post.helpTopic)
                        val isSolved = post.isSolvedHelp
                        val solverHandle = post.acceptedSolverUsername.ifBlank { post.acceptedSolverName }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp, bottom = 6.dp)
                                .testTag("community_post_help_strip_${post.id}")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSolved) LenoPrimary else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.55f else 0.8f),
                                border = if (!isSolved) {
                                    BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                } else null
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isSolved) Icons.Default.CheckCircle else Icons.Default.HelpOutline,
                                        contentDescription = null,
                                        tint = if (isSolved) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isSolved) {
                                            if (solverHandle.isNotBlank()) "Solved ✓ · @$solverHandle" else "Solved ✓"
                                        } else {
                                            "Needs Help"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSolved) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isDark) LenoPrimary.copy(alpha = 0.18f) else LenoPrimaryVeryLight
                            ) {
                                Text(
                                    text = topicLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (post.schoolName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = LenoPrimary.copy(alpha = if (isDark) 0.22f else 0.12f),
                            border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .padding(end = 8.dp, bottom = 6.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = onSchoolClick != null && post.schoolId.isNotBlank()) {
                                    onSchoolClick?.invoke(post.schoolId)
                                }
                                .testTag("community_post_school_badge_${post.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.School,
                                    contentDescription = null,
                                    tint = if (isDark) LenoPrimaryLight else LenoPrimaryDark,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "${post.schoolName} · School Update",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) LenoPrimaryLight else LenoPrimaryDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Post Text with clickable inline #hashtags & @mentions
                    if (post.text.isNotBlank()) {
                        CommunityRichText(
                            text = post.text,
                            verifiedMentionUsernames = verifiedMentionsSet,
                            onHashtagClick = onHashtagClick,
                            onMentionClick = onMentionClick,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 15.sp,
                                lineHeight = 21.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp)
                        )
                    }

                    // Extra hashtag links only if not already inline in post.text
                    if (extraHashtags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            extraHashtags.forEach { tagLower ->
                                Text(
                                    text = "#$tagLower",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) Color(0xFF6EE7B7) else LenoPrimary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onHashtagClick(tagLower) }
                                        .padding(vertical = 2.dp)
                                        .testTag("post_hashtag_chip_${post.id}_$tagLower")
                                )
                            }
                        }
                    }

                    // Optional Post Photo
                    if (post.imageUrl.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onImageClick(post.imageUrl) }
                                .testTag("community_post_image_${post.id}")
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(post.imageUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Community post image by $displayAuthorName",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 160.dp, max = 300.dp)
                            )
                        }
                    }

                    // Optional Short Video
                    if (post.videoUrl.isNotBlank()) {
                        var showPostVideoPlayer by remember { mutableStateOf(false) }
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = 0.5.dp,
                                color = LenoPrimary.copy(alpha = 0.45f)
                            ),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showPostVideoPlayer = true }
                                .testTag("community_post_video_${post.id}")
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
                                        modifier = Modifier.size(50.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Play Short Video",
                                                tint = Color.White,
                                                modifier = Modifier.size(30.dp)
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
                                            fontSize = 13.sp,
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

                        if (showPostVideoPlayer) {
                            CommunityVideoPlayerDialog(
                                videoUrl = post.videoUrl,
                                videoDurationSec = post.videoDurationSec,
                                authorName = displayAuthorName,
                                onDismiss = { showPostVideoPlayer = false }
                            )
                        }
                    }

                    // X-style Engagement Bar: Reply, Repost, Like, Views
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Reply / Comments
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onCommentClick)
                                .padding(horizontal = 6.dp)
                                .testTag("community_comment_btn_${post.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = if (post.commentCount > 0) {
                                    "Comments (${post.commentCount})"
                                } else {
                                    "Comment"
                                },
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            if (post.commentCount > 0) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = CommunityParser.formatCompactCount(post.commentCount),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 2. Repost
                        val repostTint = if (isReposted) {
                            if (isDark) Color(0xFF6EE7B7) else LenoPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .then(
                                    if (onRepostClick != null) {
                                        Modifier.clickable(onClick = onRepostClick)
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 6.dp)
                                .testTag("community_repost_btn_${post.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = if (isReposted) {
                                    "Undo repost (${post.repostCount})"
                                } else {
                                    "Repost"
                                },
                                tint = repostTint,
                                modifier = Modifier.size(19.dp)
                            )
                            if (post.repostCount > 0) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = CommunityParser.formatCompactCount(post.repostCount),
                                    fontSize = 13.sp,
                                    fontWeight = if (isReposted) FontWeight.SemiBold else FontWeight.Normal,
                                    color = repostTint
                                )
                            }
                        }

                        // 3. Like
                        val likeTint = if (isLiked) {
                            if (isDark) Color(0xFF6EE7B7) else LenoPostLikeActive
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onLikeClick)
                                .padding(horizontal = 6.dp)
                                .testTag("community_like_btn_${post.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isLiked) {
                                    "Unlike (${post.likeCount})"
                                } else {
                                    "Like"
                                },
                                tint = likeTint,
                                modifier = Modifier.size(18.dp)
                            )
                            if (post.likeCount > 0) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = CommunityParser.formatCompactCount(post.likeCount),
                                    fontSize = 13.sp,
                                    fontWeight = if (isLiked) FontWeight.SemiBold else FontWeight.Normal,
                                    color = likeTint
                                )
                            }
                        }

                        // 4. Views
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { (onPostClick ?: onCommentClick).invoke() }
                                .padding(horizontal = 6.dp)
                                .testTag("community_views_btn_${post.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BarChart,
                                contentDescription = "${post.viewCount} views",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = formattedViews,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // 5. Bookmark / Save
                        if (onBookmarkClick != null) {
                            val bookmarkTint = if (isSaved) {
                                if (isDark) Color(0xFF6EE7B7) else LenoPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onBookmarkClick)
                                    .padding(horizontal = 6.dp)
                                    .testTag("community_bookmark_btn_${post.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove saved post" else "Save post",
                                    tint = bookmarkTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (showBottomDivider) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.6f)
                )
            }
        }
    }
}
