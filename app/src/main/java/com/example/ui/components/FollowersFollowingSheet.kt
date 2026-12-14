package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.UserEntity
import com.example.data.model.UserFollowRecord
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryVeryLight
import com.example.ui.theme.LocalLenoDarkTheme

/**
 * Compact emerald-mint Followers / Following pill strip placed directly below @username
 * on both ProfileScreen and UserProfileScreen.
 */
@Composable
fun FollowersFollowingBar(
    followersCount: Int,
    followingCount: Int,
    onFollowersClick: () -> Unit,
    onFollowingClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalLenoDarkTheme.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) LenoPrimary.copy(alpha = 0.14f) else LenoPrimaryVeryLight.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, LenoPrimary.copy(alpha = if (isDark) 0.35f else 0.24f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                    .clickable(onClick = onFollowersClick)
                    .padding(vertical = 10.dp, horizontal = 12.dp)
                    .testTag("profile_followers_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = followersCount.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = if (isDark) Color(0xFF9DF1D0) else LenoPrimaryDark
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (followersCount == 1) "Follower" else "Followers",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            VerticalDivider(
                modifier = Modifier.height(26.dp),
                thickness = 1.dp,
                color = LenoPrimary.copy(alpha = 0.24f)
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp))
                    .clickable(onClick = onFollowingClick)
                    .padding(vertical = 10.dp, horizontal = 12.dp)
                    .testTag("profile_following_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = followingCount.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = if (isDark) Color(0xFF9DF1D0) else LenoPrimaryDark
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Following",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FollowersFollowingBottomSheet(
    titleName: String,
    initialTab: Int, // 0 = Followers, 1 = Following
    followers: List<UserFollowRecord>,
    following: List<UserFollowRecord>,
    currentUserId: String,
    myFollowingIds: Set<String>,
    myFollowerIds: Set<String> = emptySet(),
    usersMap: Map<String, UserEntity> = emptyMap(),
    onDismiss: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onToggleFollow: (UserEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = LocalLenoDarkTheme.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var searchQuery by remember(initialTab) { androidx.compose.runtime.mutableStateOf("") }

    val activeList = if (selectedTab == 0) followers else following
    val filteredList = remember(activeList, selectedTab, searchQuery, usersMap) {
        val q = searchQuery.trim().removePrefix("@").lowercase()
        if (q.isBlank()) {
            activeList
        } else {
            activeList.filter { record ->
                val targetUid = if (selectedTab == 0) record.followerId else record.followedId
                val live = usersMap[targetUid]
                val name = (live?.displayName?.ifBlank { null }
                    ?: if (selectedTab == 0) record.followerName else record.followedName).lowercase()
                val username = (live?.username?.ifBlank { null }
                    ?: if (selectedTab == 0) record.followerUsername else record.followedUsername).lowercase()
                name.contains(q) || username.contains(q)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${followers.size} followers • ${following.size} following",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Clean two-tab selector
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Followers (${followers.size})", "Following (${following.size})").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            onClick = { selectedTab = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) LenoPrimary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag(if (idx == 0) "sheet_tab_followers" else "sheet_tab_following")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (activeList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search by name or @username", fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LenoPrimary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("follow_sheet_search_input")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (filteredList.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(if (isDark) LenoPrimary.copy(alpha = 0.2f) else LenoPrimaryVeryLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (activeList.isNotEmpty()) Icons.Default.Search else Icons.Default.Group,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFF9DF1D0) else LenoPrimaryDark,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = when {
                            activeList.isNotEmpty() && searchQuery.isNotBlank() -> "No matching users"
                            selectedTab == 0 -> "No followers yet"
                            else -> "Not following anyone yet"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            activeList.isNotEmpty() && searchQuery.isNotBlank() -> "Try a different name or username."
                            selectedTab == 0 -> "People who follow this account will appear here."
                            else -> "Follow people from Community or search to keep up with them."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                ) {
                    items(filteredList, key = { it.id.ifBlank { "${it.followerId}_${it.followedId}" } }) { record ->
                        val targetUid = if (selectedTab == 0) record.followerId else record.followedId
                        val liveUser = usersMap[targetUid]
                        val targetName = liveUser?.displayName?.ifBlank { null }
                            ?: (if (selectedTab == 0) record.followerName else record.followedName)
                        val targetUsername = liveUser?.username?.ifBlank { null }
                            ?: (if (selectedTab == 0) record.followerUsername else record.followedUsername)
                        val targetAvatar = liveUser?.avatarUrl?.ifBlank { null }
                            ?: (if (selectedTab == 0) record.followerAvatarUrl else record.followedAvatarUrl)
                        val targetRole = liveUser?.let { com.example.data.model.CommunityParser.resolveAuthorRole(it) }
                            ?: (if (selectedTab == 0) record.followerRole else record.followedRole)
                        val targetBadgeTier = com.example.data.model.CommunityParser.resolveBadgeTier(
                            authorOverride = liveUser,
                            storedRole = targetRole,
                            storedIsOfficial = targetRole.equals("Official", ignoreCase = true) ||
                                targetRole.equals("Owner", ignoreCase = true),
                            authorId = targetUid,
                            authorUsername = targetUsername
                        )
                        val targetVerified = targetBadgeTier != com.example.data.entity.LenoBadgeTier.NONE
                        val isMe = targetUid == currentUserId
                        val isFollowingTarget = myFollowingIds.contains(targetUid)
                        val targetFollowsMe = !isMe && myFollowerIds.contains(targetUid)

                        Surface(
                            onClick = {
                                if (targetUid.isNotBlank() && !isMe) {
                                    onDismiss()
                                    onOpenProfile(targetUid)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("follow_sheet_item_$targetUid")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LenoAvatar(
                                    avatarUrl = targetAvatar,
                                    isOfficial = liveUser?.isOfficial == true ||
                                        targetUid == com.example.data.LenoRepository.OFFICIAL_LENO_ID ||
                                        targetRole.equals("Official", ignoreCase = true),
                                    size = 44.dp,
                                    contentDescription = targetName,
                                    username = targetUsername,
                                    userId = targetUid
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = targetName.ifBlank { targetUsername },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (targetVerified) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            OfficialVerifiedBadge(
                                                size = 15.dp,
                                                isGold = targetBadgeTier == com.example.data.entity.LenoBadgeTier.GOLD_OFFICIAL
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "@$targetUsername",
                                            fontSize = 12.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (targetFollowsMe) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (isDark) LenoPrimary.copy(alpha = 0.22f) else LenoPrimaryVeryLight
                                            ) {
                                                Text(
                                                    text = "Follows you",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (!isMe && targetUid.isNotBlank()) {
                                    val userStub = liveUser ?: UserEntity(
                                        userId = targetUid,
                                        username = targetUsername,
                                        displayName = targetName,
                                        avatarUrl = targetAvatar,
                                        role = targetRole.uppercase(),
                                        isVerified = targetVerified
                                    )
                                    if (isFollowingTarget) {
                                        OutlinedButton(
                                            onClick = { onToggleFollow(userStub) },
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.45f)),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = LenoPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Following", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LenoPrimary)
                                        }
                                    } else {
                                        Button(
                                            onClick = { onToggleFollow(userStub) },
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.PersonAdd,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (targetFollowsMe) "Follow Back" else "Follow",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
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

@Composable
fun CommunityPersonDiscoveryCard(
    person: UserEntity,
    isFollowing: Boolean,
    followsYou: Boolean,
    onOpenProfile: () -> Unit,
    onToggleFollow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalLenoDarkTheme.current
    val isOfficialChannel = person.isOfficial || person.userId == com.example.data.LenoRepository.OFFICIAL_LENO_ID

    Surface(
        onClick = onOpenProfile,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.5f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("community_person_card_${person.username}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LenoAvatar(
                avatarUrl = person.avatarUrl,
                isOfficial = isOfficialChannel,
                size = 46.dp,
                contentDescription = person.displayName.ifBlank { person.username },
                userId = person.userId,
                username = person.username
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = person.displayName.ifBlank { person.username },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (person.badgeTier != com.example.data.entity.LenoBadgeTier.NONE) {
                        Spacer(modifier = Modifier.width(4.dp))
                        OfficialVerifiedBadge(
                            size = 14.dp,
                            isGold = person.hasGoldBadge
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (person.linoId.isNotBlank()) "@${person.username} • ${person.linoId}" else "@${person.username}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (followsYou) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDark) LenoPrimary.copy(alpha = 0.22f) else LenoPrimaryVeryLight
                        ) {
                            Text(
                                text = "Follows you",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (person.bio.isNotBlank()) {
                    Text(
                        text = person.bio,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            if (isFollowing) {
                OutlinedButton(
                    onClick = onToggleFollow,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("community_person_follow_btn_${person.username}")
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = LenoPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Following", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LenoPrimary)
                }
            } else {
                Button(
                    onClick = onToggleFollow,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("community_person_follow_btn_${person.username}")
                ) {
                    Icon(
                        Icons.Default.PersonAdd,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (followsYou) "Follow Back" else "Follow",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
