package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.entity.UserEntity
import com.example.data.model.CommunityHashtag
import com.example.data.model.CommunityParser
import com.example.data.model.CommunityPost
import com.example.data.model.SchoolShareHelper
import com.example.ui.components.CommunityCommentsSheet
import com.example.ui.components.CommunityComposerDialog
import com.example.ui.components.CommunityPersonDiscoveryCard
import com.example.ui.components.CommunityPostCard
import com.example.ui.components.CommunityReportDialog
import com.example.ui.components.FullScreenImageViewerDialog
import com.example.ui.components.LenoBackHeader
import com.example.ui.components.LenoEmptyState
import com.example.ui.components.LenoHeaderActionButton
import com.example.ui.components.LenoPostSkeletonList
import com.example.ui.components.LenoSearchPill
import com.example.ui.components.LenoTabHeader
import com.example.ui.components.SchoolDetailDialog
import com.example.ui.components.SchoolDirectoryCard
import com.example.ui.components.shareCommunityPost
import com.example.ui.theme.LenoPrimary
import com.example.ui.theme.LenoPrimaryDark
import com.example.ui.theme.LenoPrimaryLight
import com.example.ui.theme.LenoPrimaryVeryLight
import com.example.ui.theme.LocalLenoDarkTheme
import com.example.util.GoogleAuthHelper
import com.example.util.MaxContentWidth
import com.example.util.NetworkUtils
import com.example.viewmodel.LenoViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CommunityScreen(
    viewModel: LenoViewModel,
    onOpenProfile: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenChat: (String) -> Unit = {},
    retapTrigger: Int = 0
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = LocalLenoDarkTheme.current

    val currentUser by viewModel.currentUser.collectAsState()
    val isCloudAuthenticated by viewModel.isCloudAuthenticated.collectAsState()
    val isRestoringCloudSession by viewModel.isRestoringCloudSession.collectAsState()
    val allUsers by viewModel.allUsers.collectAsState()
    val chatPartners by viewModel.chatPartners.collectAsState()

    val posts by viewModel.communityPosts.collectAsState()
    val feedLimit by viewModel.communityFeedLimit.collectAsState()
    val myFollowers by viewModel.myFollowers.collectAsState()
    val myFollowing by viewModel.myFollowing.collectAsState()
    val trendingHashtags by viewModel.communityHashtags.collectAsState()
    val likedPostIds by viewModel.likedPostIds.collectAsState()
    val reposts by viewModel.communityReposts.collectAsState()
    val repostedPostIds by viewModel.repostedPostIds.collectAsState()
    val savedPostIds by viewModel.savedPostIds.collectAsState()
    val helpfulSolutionsCounts by viewModel.helpfulSolutionsCounts.collectAsState()
    val isLoading by viewModel.isLoadingCommunity.collectAsState()
    val isRefreshing by viewModel.isRefreshingCommunity.collectAsState()
    val communityError by viewModel.communityError.collectAsState()
    val selectedHashtag by viewModel.selectedHashtag.collectAsState()
    val activeCommentsPostId by viewModel.activeCommentsPostId.collectAsState()
    val activePostComments by viewModel.activePostComments.collectAsState()
    val pendingCommunityPostId by viewModel.pendingCommunityPostId.collectAsState()
    val pendingOpenSchoolsDirectory by viewModel.pendingOpenSchoolsDirectory.collectAsState()
    val schools by viewModel.schools.collectAsState()
    val followedSchoolIds by viewModel.followedSchoolIds.collectAsState()
    val isLoadingSchools by viewModel.isLoadingSchools.collectAsState()
    val activeSchoolId by viewModel.activeSchoolId.collectAsState()
    val publishedClasses by viewModel.publishedClasses.collectAsState()
    val blockedUsers by viewModel.blockedUsers.collectAsState()

    val registeredUsers = remember(allUsers, chatPartners, currentUser) {
        (allUsers + chatPartners + listOfNotNull(currentUser))
            .distinctBy { it.userId }
            .filter { it.userId.isNotBlank() && it.username.isNotBlank() }
    }
    val usersMap = remember(registeredUsers) {
        registeredUsers.associateBy { it.userId }
    }
    val knownUsernames = remember(registeredUsers) {
        registeredUsers.map { it.username.trim().lowercase() }.toSet()
    }
    val myFollowerIds = remember(myFollowers) {
        myFollowers.map { it.followerId }.toSet()
    }
    val followedIds = remember(myFollowing) {
        myFollowing.map { it.followedId }.toSet()
    }
    val blockedIds = remember(blockedUsers) {
        blockedUsers.map { it.targetId }.toSet()
    }

    var searchQuery by remember { mutableStateOf("") }
    var isSearchOpen by remember { mutableStateOf(false) }
    var feedFilter by remember { mutableStateOf("All") }
    var helpStatusFilter by remember { mutableStateOf("All") } // "All", "Open", "Solved"
    var helpTopicFilter by remember { mutableStateOf("All") } // "All" or HELP_TOPICS item
    var showComposer by remember { mutableStateOf(false) }
    var composerInitialText by remember { mutableStateOf("") }
    var composerInitialPostType by remember { mutableStateOf(CommunityPost.POST_TYPE_STANDARD) }
    var postToEdit by remember { mutableStateOf<CommunityPost?>(null) }
    var showHashtagExplorer by remember { mutableStateOf(false) }
    var postToDelete by remember { mutableStateOf<CommunityPost?>(null) }
    var postToReport by remember { mutableStateOf<CommunityPost?>(null) }
    var postToBlockAuthor by remember { mutableStateOf<CommunityPost?>(null) }
    var imageToPreview by remember { mutableStateOf<Pair<String, String>?>(null) }
    var isLinkingGoogle by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val pullToRefreshState = rememberPullToRefreshState()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val hideFilterThresholdPx = remember(density) { with(density) { 18.dp.toPx() } }
    val showFilterThresholdPx = remember(density) { with(density) { 8.dp.toPx() } }
    var showFilterPills by remember { mutableStateOf(true) }
    var scrollAccumulatedDy by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(listState, selectedHashtag) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            if (selectedHashtag == null && index == 0 && offset <= 12) {
                showFilterPills = true
                scrollAccumulatedDy = 0f
            }
        }
    }

    val filterNestedScrollConnection = remember(hideFilterThresholdPx, showFilterThresholdPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && consumed.y != 0f) {
                    val dy = consumed.y
                    if ((dy < 0f && scrollAccumulatedDy > 0f) || (dy > 0f && scrollAccumulatedDy < 0f)) {
                        scrollAccumulatedDy = 0f
                    }
                    scrollAccumulatedDy += dy
                    if (scrollAccumulatedDy <= -hideFilterThresholdPx && showFilterPills) {
                        showFilterPills = false
                        scrollAccumulatedDy = 0f
                    } else if (scrollAccumulatedDy >= showFilterThresholdPx && !showFilterPills) {
                        showFilterPills = true
                        scrollAccumulatedDy = 0f
                    }
                }
                return Offset.Zero
            }
        }
    }

    var lastAutoLoadLimit by remember { mutableStateOf(0L) }
    LaunchedEffect(listState, selectedHashtag, feedFilter, searchQuery, posts.size, feedLimit) {
        if (selectedHashtag == null && feedFilter == "All" && searchQuery.isBlank() && posts.size >= feedLimit.toInt()) {
            snapshotFlow {
                val layoutInfo = listState.layoutInfo
                val totalItems = layoutInfo.totalItemsCount
                val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                totalItems > 0 && lastVisibleIndex >= totalItems - 3
            }.collect { nearBottom ->
                if (nearBottom && lastAutoLoadLimit < feedLimit) {
                    lastAutoLoadLimit = feedLimit
                    viewModel.loadMoreCommunityPosts()
                }
            }
        }
    }

    LaunchedEffect(retapTrigger) {
        if (retapTrigger > 0) {
            showFilterPills = true
            scrollAccumulatedDy = 0f
            if (selectedHashtag != null) {
                viewModel.closeHashtagFeed()
            }
            listState.animateScrollToItem(0)
            viewModel.refreshCommunityFeed()
        }
    }

    // Ensure Community feed listeners start whenever cloud auth becomes active
    LaunchedEffect(currentUser?.userId, isCloudAuthenticated) {
        if (currentUser != null && isCloudAuthenticated) {
            viewModel.startCommunityListeners(currentUser)
        }
    }

    LaunchedEffect(pendingOpenSchoolsDirectory) {
        if (pendingOpenSchoolsDirectory) {
            feedFilter = "Schools"
            showFilterPills = true
            viewModel.closeHashtagFeed()
            viewModel.clearPendingOpenSchoolsDirectory()
        }
    }

    // Handle deep navigation from Community notification (including remote fallback if outside loaded window)
    LaunchedEffect(pendingCommunityPostId, posts) {
        val targetId = pendingCommunityPostId ?: return@LaunchedEffect
        val existsInFeed = posts.any { it.id == targetId }
        if (existsInFeed) {
            searchQuery = ""
            isSearchOpen = false
            feedFilter = "All"
            showFilterPills = true
            viewModel.closeHashtagFeed()
            val idx = posts.indexOfFirst { it.id == targetId }
            if (idx >= 0) {
                listState.animateScrollToItem(idx)
            }
            viewModel.openCommentsForPost(targetId)
            viewModel.clearPendingCommunityPost()
        } else if (!isLoading && isCloudAuthenticated) {
            viewModel.resolveCommunityPostForDeepLink(targetId) { fetched ->
                if (fetched != null) {
                    searchQuery = ""
                    isSearchOpen = false
                    feedFilter = "All"
                    viewModel.closeHashtagFeed()
                    viewModel.openCommentsForPost(fetched.id)
                } else {
                    Toast.makeText(context, "This post is no longer available.", Toast.LENGTH_SHORT).show()
                }
                viewModel.clearPendingCommunityPost()
            }
        }
    }

    // Back handler when browsing a #Hashtag feed page
    BackHandler(enabled = selectedHashtag != null) {
        viewModel.closeHashtagFeed()
    }

    // Derive full hashtag directory from both canonical collection and posts so every tag is discoverable
    val allDiscoverableHashtags = remember(trendingHashtags, posts) {
        val map = LinkedHashMap<String, CommunityHashtag>()
        trendingHashtags.forEach { tag ->
            if (tag.tagLower.isNotBlank() && tag.postCount > 0) {
                map[tag.tagLower] = tag
            }
        }
        val localCounts = mutableMapOf<String, Int>()
        val localDisplays = mutableMapOf<String, String>()
        posts.forEach { post ->
            CommunityParser.extractHashtagPairs(post.text).forEach { (norm, disp) ->
                localCounts[norm] = (localCounts[norm] ?: 0) + 1
                localDisplays.putIfAbsent(norm, disp)
            }
            post.hashtags.forEach { tagLower ->
                val norm = CommunityParser.normalizeTag(tagLower)
                if (norm.isNotBlank() && !localCounts.containsKey(norm)) {
                    localCounts[norm] = 1
                    localDisplays.putIfAbsent(norm, norm)
                }
            }
        }
        localCounts.forEach { (norm, cnt) ->
            val existing = map[norm]
            if (existing == null || existing.postCount < cnt) {
                map[norm] = CommunityHashtag(
                    tagLower = norm,
                    displayTag = existing?.displayTag ?: localDisplays[norm] ?: norm,
                    postCount = maxOf(existing?.postCount ?: 0L, cnt.toLong())
                )
            }
        }
        map.values.sortedByDescending { it.postCount }
    }

    val postsById = remember(posts) { posts.associateBy { it.id } }

    val filteredFeedEntries = remember(
        posts,
        postsById,
        reposts,
        selectedHashtag,
        searchQuery,
        feedFilter,
        helpStatusFilter,
        helpTopicFilter,
        followedIds,
        followedSchoolIds,
        blockedIds,
        currentUser?.userId,
        usersMap,
        savedPostIds
    ) {
        val myUid = currentUser?.userId
        val rawEntries: List<CommunityFeedEntry> = when {
            selectedHashtag != null -> {
                val activeTag = selectedHashtag!!
                posts.filter { post ->
                    post.hashtags.any { it.equals(activeTag, ignoreCase = true) } ||
                        CommunityParser.extractHashtags(post.text).any { it.equals(activeTag, ignoreCase = true) }
                }.map { post ->
                    CommunityFeedEntry(
                        key = "post_${post.id}",
                        post = post,
                        sortTime = post.createdAt
                    )
                }
            }
            feedFilter == "Ask & Solve" -> {
                posts.filter { post ->
                    if (!post.isHelpRequest) return@filter false
                    val matchesStatus = when (helpStatusFilter) {
                        "Open" -> !post.isSolvedHelp
                        "Solved" -> post.isSolvedHelp
                        else -> true
                    }
                    val matchesTopic = helpTopicFilter == "All" ||
                        CommunityParser.normalizeHelpTopic(post.helpTopic).equals(helpTopicFilter, ignoreCase = true)
                    matchesStatus && matchesTopic
                }.sortedByDescending { it.createdAt }
                    .map { post ->
                        CommunityFeedEntry(
                            key = "help_${post.id}",
                            post = post,
                            sortTime = post.createdAt
                        )
                    }
            }
            feedFilter == "Following" -> {
                val authored = posts.filter { post ->
                    post.authorId in followedIds ||
                        (myUid != null && post.authorId == myUid) ||
                        (post.schoolId.isNotBlank() && post.schoolId in followedSchoolIds)
                }.map { post ->
                    CommunityFeedEntry(
                        key = "post_${post.id}",
                        post = post,
                        sortTime = post.createdAt
                    )
                }
                val reposted = reposts.mapNotNull { rep ->
                    val isFollowingReposter = rep.reposterId in followedIds || (myUid != null && rep.reposterId == myUid)
                    if (!isFollowingReposter) return@mapNotNull null
                    val originalPost = postsById[rep.postId] ?: return@mapNotNull null
                    val liveReposterName = usersMap[rep.reposterId]?.displayName?.ifBlank { null }
                        ?: rep.reposterName.ifBlank { rep.reposterUsername }
                    val label = if (myUid != null && rep.reposterId == myUid) {
                        "You reposted"
                    } else {
                        "$liveReposterName reposted"
                    }
                    CommunityFeedEntry(
                        key = "repost_${rep.id}",
                        post = originalPost,
                        sortTime = rep.createdAt,
                        repostedByLabel = label
                    )
                }
                (reposted + authored)
                    .sortedByDescending { it.sortTime }
                    .distinctBy { it.post.id }
            }
            feedFilter == "Saved" -> {
                posts.filter { post -> savedPostIds.contains(post.id) }
                    .sortedByDescending { it.createdAt }
                    .map { post ->
                        CommunityFeedEntry(
                            key = "saved_${post.id}",
                            post = post,
                            sortTime = post.createdAt
                        )
                    }
            }
            else -> {
                val authored = posts.map { post ->
                    CommunityFeedEntry(
                        key = "post_${post.id}",
                        post = post,
                        sortTime = post.createdAt
                    )
                }
                val nonSelfReposts = reposts.mapNotNull { rep ->
                    if (myUid != null && rep.reposterId == myUid) return@mapNotNull null
                    val originalPost = postsById[rep.postId] ?: return@mapNotNull null
                    val liveReposterName = usersMap[rep.reposterId]?.displayName?.ifBlank { null }
                        ?: rep.reposterName.ifBlank { rep.reposterUsername }
                    CommunityFeedEntry(
                        key = "repost_${rep.id}",
                        post = originalPost,
                        sortTime = rep.createdAt,
                        repostedByLabel = "$liveReposterName reposted"
                    )
                }
                (nonSelfReposts + authored)
                    .sortedByDescending { it.sortTime }
                    .distinctBy { it.post.id }
            }
        }

        val unblockedEntries = rawEntries.filter { entry ->
            !blockedIds.contains(entry.post.authorId)
        }
        val q = searchQuery.trim()
        if (q.isBlank()) {
            unblockedEntries
        } else {
            val cleanToken = q.removePrefix("#").removePrefix("@")
            unblockedEntries.filter { entry ->
                val post = entry.post
                val author = usersMap[post.authorId]
                val displayName = author?.displayName?.ifBlank { null } ?: post.authorName
                val username = author?.username?.ifBlank { null } ?: post.authorUsername
                post.text.contains(q, ignoreCase = true) ||
                    post.helpTopic.contains(cleanToken, ignoreCase = true) ||
                    displayName.contains(cleanToken, ignoreCase = true) ||
                    username.contains(cleanToken, ignoreCase = true) ||
                    post.hashtags.any { it.contains(cleanToken, ignoreCase = true) } ||
                    post.mentionUsernames.any { it.contains(cleanToken, ignoreCase = true) }
            }
        }
    }

    val activeHashtagInfo = remember(selectedHashtag, allDiscoverableHashtags) {
        selectedHashtag?.let { tag ->
            allDiscoverableHashtags.firstOrNull { it.tagLower == tag }
        }
    }

    val matchingPeople = remember(searchQuery, registeredUsers, currentUser?.userId, selectedHashtag) {
        if (selectedHashtag == null && searchQuery.isNotBlank()) {
            CommunityParser.searchPeopleDirectory(
                query = searchQuery,
                registeredUsers = registeredUsers,
                excludeUserId = currentUser?.userId,
                limit = 6
            )
        } else {
            emptyList()
        }
    }

    val suggestedPeople = remember(registeredUsers, currentUser?.userId, followedIds) {
        CommunityParser.suggestPeopleToFollow(
            registeredUsers = registeredUsers,
            excludeUserId = currentUser?.userId,
            alreadyFollowingIds = followedIds,
            limit = 6
        )
    }

    val publishedClassCounts = remember(publishedClasses) {
        publishedClasses
            .filter { it.instructorUserId.isNotBlank() }
            .groupingBy { it.instructorUserId }
            .eachCount()
    }

    val discoverPeopleDirectory = remember(
        registeredUsers,
        currentUser?.userId,
        followedIds,
        myFollowerIds,
        blockedIds,
        posts,
        helpfulSolutionsCounts,
        publishedClassCounts,
        searchQuery
    ) {
        CommunityParser.discoverUnconnectedPopularPeople(
            registeredUsers = registeredUsers.filter { !blockedIds.contains(it.userId) },
            excludeUserId = currentUser?.userId,
            alreadyFollowingIds = followedIds,
            followerIds = myFollowerIds,
            posts = posts,
            helpfulSolutionsCounts = helpfulSolutionsCounts,
            publishedClassCounts = publishedClassCounts,
            query = searchQuery
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = MaxContentWidth)
        ) {
            if (selectedHashtag != null) {
                val displayTag = activeHashtagInfo?.displayTag ?: selectedHashtag!!
                LenoBackHeader(
                    title = "#$displayTag",
                    subtitle = "Public Space",
                    onBack = { viewModel.closeHashtagFeed() },
                    backTestTag = "hashtag_feed_back_btn",
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    LenoHeaderActionButton(
                        icon = Icons.Default.Explore,
                        contentDescription = "Explore all hashtags",
                        onClick = { showHashtagExplorer = true },
                        modifier = Modifier.testTag("hashtag_explore_btn")
                    )
                }

                // Hashtag Hero Strip
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) LenoPrimary.copy(alpha = 0.16f) else LenoPrimaryVeryLight,
                    border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Public topic #${activeHashtagInfo?.displayTag ?: selectedHashtag}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark
                            )
                            Text(
                                text = "Showing all Community posts tagged with #$selectedHashtag",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                composerInitialText = "#${activeHashtagInfo?.displayTag ?: selectedHashtag} "
                                showComposer = true
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("Post", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            } else {
                // Pinned Community + Public Space + Search header
                LenoTabHeader(
                    title = "Community",
                    subtitle = "Public Space",
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    LenoHeaderActionButton(
                        icon = if (isSearchOpen) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = if (isSearchOpen) "Close search" else "Search posts, #hashtags or people",
                        isActive = isSearchOpen,
                        onClick = {
                            isSearchOpen = !isSearchOpen
                            if (!isSearchOpen) searchQuery = ""
                            showFilterPills = true
                        },
                        modifier = Modifier.testTag("community_search_toggle_btn")
                    )
                }

                LenoSearchPill(
                    visible = isSearchOpen || searchQuery.isNotEmpty(),
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = when (feedFilter) {
                        "Schools" -> "Search schools by name, state, or code..."
                        "People" -> "Search people by name, @username, or Leno ID..."
                        else -> "Search posts, #tags, or people..."
                    },
                    onCloseOrClear = {
                        if (searchQuery.isNotEmpty()) searchQuery = "" else isSearchOpen = false
                    },
                    inputTestTag = "community_search_input",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // X-style smart auto-hide filter pills:
                // collapses on scroll down to free screen space and immediately reveals on scroll up
                val shouldShowFilterBar = showFilterPills || isSearchOpen || searchQuery.isNotEmpty() || feedFilter == "People" || feedFilter == "Schools" || feedFilter == "Ask & Solve" || filteredFeedEntries.isEmpty()
                AnimatedVisibility(
                    visible = shouldShowFilterBar,
                    enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(180)),
                    exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(animationSpec = tween(150))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val openHelpCount = remember(posts) {
                            posts.count { it.isHelpRequest && !it.isSolvedHelp }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 2.dp)
                        ) {
                            listOf("All", "People", "Ask & Solve", "Following", "Schools", "Saved").forEach { tab ->
                                val isSelected = feedFilter == tab
                                val tabLabel = when {
                                    tab == "People" -> "People"
                                    tab == "Ask & Solve" && openHelpCount > 0 -> "Ask & Solve ($openHelpCount)"
                                    tab == "Saved" && savedPostIds.isNotEmpty() -> {
                                        val savedVisibleCount = posts.count { savedPostIds.contains(it.id) }
                                        if (savedVisibleCount > 0) "Saved ($savedVisibleCount)" else "Saved"
                                    }
                                    tab == "Schools" && schools.isNotEmpty() -> "Schools (${schools.size})"
                                    else -> tab
                                }
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        feedFilter = tab
                                        showFilterPills = true
                                    },
                                    label = {
                                        Text(
                                            text = tabLabel,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                        selectedBorderColor = LenoPrimary
                                    ),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LenoPrimary,
                                        selectedLabelColor = Color.White,
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(
                                        "community_filter_${tab.lowercase().replace(" & ", "_").replace(" ", "_")}"
                                    )
                                )
                            }
                        }

                        if (feedFilter == "Ask & Solve") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .testTag("community_ask_solve_subfilters")
                            ) {
                                Button(
                                    onClick = {
                                        postToEdit = null
                                        composerInitialText = ""
                                        composerInitialPostType = CommunityPost.POST_TYPE_HELP
                                        showComposer = true
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("ask_solve_quick_ask_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HelpOutline,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Ask Question",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }

                                listOf(
                                    "All" to "All",
                                    "Open" to "Needs Help",
                                    "Solved" to "Solved ✓"
                                ).forEach { (statusKey, statusLabel) ->
                                    val selected = helpStatusFilter == statusKey
                                    FilterChip(
                                        selected = selected,
                                        onClick = { helpStatusFilter = statusKey },
                                        label = {
                                            Text(
                                                text = statusLabel,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = if (isDark) LenoPrimary.copy(alpha = 0.25f) else LenoPrimaryVeryLight,
                                            selectedLabelColor = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }

                                (listOf("All") + CommunityPost.HELP_TOPICS).forEach { topic ->
                                    val selected = helpTopicFilter.equals(topic, ignoreCase = true)
                                    if (topic != "All") {
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                helpTopicFilter = if (selected) "All" else topic
                                            },
                                            label = {
                                                Text(
                                                    text = topic,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            shape = RoundedCornerShape(50),
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = LenoPrimary.copy(alpha = 0.18f),
                                                selectedLabelColor = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
                                                containerColor = MaterialTheme.colorScheme.surface,
                                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.4f else 0.5f)
                )
            }

            // Require Google Cloud Auth notice if user hasn't verified cloud session yet
            if (currentUser != null && !isCloudAuthenticated && !isRestoringCloudSession) {
                val linkedGoogleEmail = currentUser?.googleEmail?.trim().orEmpty()
                val hasLinkedEmail = linkedGoogleEmail.isNotBlank()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (hasLinkedEmail) Icons.Default.CloudSync else Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = LenoPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasLinkedEmail) "Resume Live Community Sync" else "Connect Google for Live Community",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = if (hasLinkedEmail) {
                                    "Google ($linkedGoogleEmail) is connected. Tap Resume to verify your session and post live."
                                } else {
                                    "Link your Google account to view and publish public posts."
                                },
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (isLinkingGoogle) return@Button
                                if (!NetworkUtils.isNetworkAvailable(context)) {
                                    Toast.makeText(context, "Connect to the internet first.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                isLinkingGoogle = true
                                viewModel.setInteractiveGoogleAuthActive(active = true, inAuthTransition = false)
                                GoogleAuthHelper.launchGoogleSignIn(
                                    context = context,
                                    scope = coroutineScope,
                                    onBeforeFirebaseSignIn = {
                                        viewModel.setInteractiveGoogleAuthActive(active = true, inAuthTransition = true)
                                    },
                                    onSignInAborted = {
                                        viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
                                    },
                                    onAuthSuccess = { fbUser ->
                                        if (hasLinkedEmail) {
                                            viewModel.resumeGoogleSessionForCurrentUser(fbUser) { res ->
                                                viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
                                                isLinkingGoogle = false
                                                if (res.isFailure) {
                                                    Toast.makeText(
                                                        context,
                                                        res.exceptionOrNull()?.message ?: "Could not resume Google session.",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }
                                        } else {
                                            viewModel.linkVerifiedGoogleAccount(fbUser) { res ->
                                                viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
                                                isLinkingGoogle = false
                                                if (res.isFailure) {
                                                    Toast.makeText(
                                                        context,
                                                        res.exceptionOrNull()?.message ?: "Could not connect Google account.",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }
                                        }
                                    },
                                    onAuthError = { err ->
                                        viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
                                        isLinkingGoogle = false
                                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                    },
                                    onAuthCancelled = {
                                        viewModel.setInteractiveGoogleAuthActive(active = false, inAuthTransition = false)
                                        isLinkingGoogle = false
                                    },
                                    onAuthCancelledWithReason = { reason ->
                                        val msg = if (reason.isBlank()) {
                                            "Google Sign-In was cancelled before completion. Please try again."
                                        } else {
                                            "Google Sign-In cancelled: $reason"
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                )
                            },
                            enabled = !isLinkingGoogle,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = LenoPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isLinkingGoogle) "..." else if (hasLinkedEmail) "Resume" else "Connect",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.refreshCommunityFeed()
                },
                state = pullToRefreshState,
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = pullToRefreshState,
                        isRefreshing = isRefreshing,
                        containerColor = MaterialTheme.colorScheme.surface,
                        color = LenoPrimary,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(filterNestedScrollConnection)
                    .testTag("community_pull_to_refresh")
            ) {
                if (feedFilter == "Schools" && selectedHashtag == null) {
                    val myUid = currentUser?.userId ?: ""
                    val q = searchQuery.trim().lowercase()
                    val filteredSchools = remember(schools, q) {
                        schools.filter { sch ->
                            q.isBlank() ||
                                sch.name.lowercase().contains(q) ||
                                sch.city.lowercase().contains(q) ||
                                sch.stateLocation.lowercase().contains(q) ||
                                sch.category.lowercase().contains(q) ||
                                sch.schoolCode.lowercase().contains(q) ||
                                SchoolShareHelper.formatSchoolCode(sch.schoolId).lowercase().contains(q)
                        }.sortedWith(
                            compareByDescending<com.example.data.model.School> { it.isStaff(myUid) }
                                .thenByDescending { followedSchoolIds.contains(it.schoolId) }
                                .thenByDescending { it.followerCount }
                                .thenByDescending { it.updatedAt }
                        )
                    }
                    val mySchoolsList = remember(filteredSchools, myUid, followedSchoolIds) {
                        filteredSchools.filter { it.isStaff(myUid) || followedSchoolIds.contains(it.schoolId) }
                    }
                    val discoverSchoolsList = remember(filteredSchools, myUid, followedSchoolIds) {
                        filteredSchools.filterNot { it.isStaff(myUid) || followedSchoolIds.contains(it.schoolId) }
                    }

                    if (isLoadingSchools && schools.isEmpty()) {
                        LenoPostSkeletonList(modifier = Modifier.fillMaxSize())
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            if (filteredSchools.isEmpty()) {
                                item(key = "schools_empty_state") {
                                    LenoEmptyState(
                                        icon = Icons.Default.School,
                                        title = if (q.isNotBlank()) "No matching schools" else "No public schools yet",
                                        subtitle = if (q.isNotBlank()) {
                                            "Try searching by school name, state, category, or school code."
                                        } else {
                                            "Public schools created from Profile will appear here for everyone to discover and follow."
                                        },
                                        actionLabel = if (q.isNotBlank()) "Clear Search" else null,
                                        onAction = if (q.isNotBlank()) {
                                            { searchQuery = "" }
                                        } else null,
                                        actionTestTag = "schools_empty_action_btn"
                                    )
                                }
                            } else {
                                if (mySchoolsList.isNotEmpty()) {
                                    item(key = "schools_my_header") {
                                        Text(
                                            text = "YOUR & FOLLOWED SCHOOLS (${mySchoolsList.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                    items(mySchoolsList, key = { "my_sch_${it.schoolId}" }) { school ->
                                        SchoolDirectoryCard(
                                            school = school,
                                            isFollowing = followedSchoolIds.contains(school.schoolId),
                                            isOwner = school.ownerId == myUid,
                                            isTeacher = school.teacherIds.contains(myUid),
                                            onOpen = { viewModel.openSchoolDetail(school.schoolId) },
                                            onToggleFollow = {
                                                viewModel.toggleFollowSchool(school) { _, msg ->
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        )
                                    }
                                }
                                if (discoverSchoolsList.isNotEmpty()) {
                                    item(key = "schools_directory_header") {
                                        Text(
                                            text = "DISCOVER SCHOOLS (${discoverSchoolsList.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                    items(discoverSchoolsList, key = { "sch_${it.schoolId}" }) { school ->
                                        SchoolDirectoryCard(
                                            school = school,
                                            isFollowing = followedSchoolIds.contains(school.schoolId),
                                            isOwner = school.ownerId == myUid,
                                            isTeacher = school.teacherIds.contains(myUid),
                                            onOpen = { viewModel.openSchoolDetail(school.schoolId) },
                                            onToggleFollow = {
                                                viewModel.toggleFollowSchool(school) { _, msg ->
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        )
                                    }
                                }
                                item(key = "schools_bottom_spacer") {
                                    Spacer(modifier = Modifier.height(76.dp))
                                }
                            }
                        }
                    }
                } else if (feedFilter == "People" && selectedHashtag == null) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("community_people_directory_list"),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        if (discoverPeopleDirectory.isEmpty()) {
                            item(key = "people_empty_state") {
                                LenoEmptyState(
                                    icon = Icons.Default.People,
                                    title = if (searchQuery.isNotBlank()) "No matching people" else "No new people to discover",
                                    subtitle = if (searchQuery.isNotBlank()) {
                                        "Try searching by display name, @username, or Leno ID."
                                    } else {
                                        "New people you haven't connected with yet will appear here. Check your Profile for Followers and Following."
                                    },
                                    actionLabel = if (searchQuery.isNotBlank()) "Clear Search" else null,
                                    onAction = if (searchQuery.isNotBlank()) {
                                        { searchQuery = "" }
                                    } else null,
                                    actionTestTag = "people_empty_action_btn"
                                )
                            }
                        } else {
                            item(key = "people_discover_header") {
                                Text(
                                    text = "DISCOVER PEOPLE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                            items(discoverPeopleDirectory, key = { "pub_person_${it.userId}" }) { person ->
                                CommunityPersonDiscoveryCard(
                                    person = person,
                                    isFollowing = false,
                                    followsYou = false,
                                    onOpenProfile = { onOpenProfile(person.userId) },
                                    onToggleFollow = {
                                        viewModel.toggleFollowUser(person) { _, msg ->
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                            item(key = "people_bottom_spacer") {
                                Spacer(modifier = Modifier.height(76.dp))
                            }
                        }
                    }
                } else if (isLoading && posts.isEmpty()) {
                    LenoPostSkeletonList(modifier = Modifier.fillMaxSize())
                } else if (filteredFeedEntries.isEmpty() && matchingPeople.isEmpty()) {
                    if (feedFilter == "Following" && searchQuery.isBlank() && selectedHashtag == null && suggestedPeople.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            item(key = "following_empty_banner") {
                                LenoEmptyState(
                                    icon = Icons.Default.Forum,
                                    title = "No posts from people you follow",
                                    subtitle = "Follow teachers, Official Leno, or peers below to see their posts right here."
                                )
                            }
                            item(key = "suggested_people_header") {
                                Text(
                                    text = "People to Follow",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                                )
                            }
                            items(suggestedPeople, key = { "suggest_${it.userId}" }) { person ->
                                CommunityPersonDiscoveryCard(
                                    person = person,
                                    isFollowing = followedIds.contains(person.userId),
                                    followsYou = myFollowerIds.contains(person.userId),
                                    onOpenProfile = { onOpenProfile(person.userId) },
                                    onToggleFollow = {
                                        viewModel.toggleFollowUser(person) { _, msg ->
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                            item(key = "suggested_people_bottom_spacer") {
                                Spacer(modifier = Modifier.height(80.dp))
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                if (searchQuery.isBlank() && selectedHashtag == null && feedFilter == "All") {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            AsyncImage(
                                                model = com.example.R.drawable.img_leno_community_study,
                                                contentDescription = "Leno Community Hub",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                                            listOf(
                                                                Color.Black.copy(alpha = 0.1f),
                                                                Color.Black.copy(alpha = 0.55f)
                                                            )
                                                        )
                                                    )
                                            )
                                            Text(
                                                text = "Leno Study Community",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(14.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                }

                                LenoEmptyState(
                                icon = when {
                                    searchQuery.isNotBlank() -> Icons.Default.Search
                                    selectedHashtag != null -> Icons.Default.Tag
                                    feedFilter == "Ask & Solve" -> Icons.Default.HelpOutline
                                    else -> Icons.Default.Forum
                                },
                                title = when {
                                    searchQuery.isNotBlank() -> "No matching posts or people"
                                    selectedHashtag != null -> "No posts for #$selectedHashtag yet"
                                    feedFilter == "Ask & Solve" -> "No questions here yet"
                                    feedFilter == "Following" -> "No posts from people you follow"
                                    feedFilter == "Saved" -> "No saved posts yet"
                                    communityError != null -> "Couldn't load Community"
                                    else -> "Welcome to Leno Community"
                                },
                                subtitle = when {
                                    searchQuery.isNotBlank() -> "No posts or registered accounts match \"$searchQuery\"."
                                    selectedHashtag != null -> "Be the first to start a conversation with #$selectedHashtag!"
                                    feedFilter == "Ask & Solve" -> "Stuck on Maths, Coding, or Exam Prep? Ask a question and get verified answers from teachers & peers."
                                    feedFilter == "Following" -> "Follow teachers or students from Community to see their updates here, or swipe down to refresh."
                                    feedFilter == "Saved" -> "Tap the bookmark icon on any study note or update to save it for quick access."
                                    communityError != null -> communityError!!
                                    else -> "Share updates, ideas, photos, #hashtags, and @mentions in the Public Space."
                                },
                                actionLabel = when {
                                    searchQuery.isNotBlank() -> "Clear Search"
                                    selectedHashtag != null -> "Write #$selectedHashtag Post"
                                    feedFilter == "Ask & Solve" -> "Ask First Question"
                                    feedFilter == "Saved" -> "Browse All Posts"
                                    else -> "Create First Post"
                                },
                                onAction = {
                                    if (searchQuery.isNotBlank()) {
                                        searchQuery = ""
                                    } else if (feedFilter == "Saved") {
                                        feedFilter = "All"
                                    } else {
                                        composerInitialText = if (selectedHashtag != null) "#$selectedHashtag " else ""
                                        composerInitialPostType = if (feedFilter == "Ask & Solve") {
                                            CommunityPost.POST_TYPE_HELP
                                        } else {
                                            CommunityPost.POST_TYPE_STANDARD
                                        }
                                        showComposer = true
                                    }
                                },
                                actionTestTag = "community_empty_create_btn"
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        contentPadding = PaddingValues(top = 0.dp, bottom = 92.dp)
                    ) {

                        if (matchingPeople.isNotEmpty()) {
                            item(key = "community_people_search_header") {
                                Text(
                                    text = "People on Leno",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                            items(matchingPeople, key = { "person_${it.userId}" }) { person ->
                                CommunityPersonDiscoveryCard(
                                    person = person,
                                    isFollowing = followedIds.contains(person.userId),
                                    followsYou = myFollowerIds.contains(person.userId),
                                    onOpenProfile = { onOpenProfile(person.userId) },
                                    onToggleFollow = {
                                        viewModel.toggleFollowUser(person) { _, msg ->
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                            }
                            if (filteredFeedEntries.isNotEmpty()) {
                                item(key = "community_posts_search_header") {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.6f)
                                        )
                                        Text(
                                            text = "Posts",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                        )
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.6f)
                                        )
                                    }
                                }
                            } else {
                                item(key = "community_posts_search_none") {
                                    Text(
                                        text = "No Community posts mention \"$searchQuery\" yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        items(filteredFeedEntries, key = { it.key }) { entry ->
                            val post = entry.post
                            val isLiked = likedPostIds.contains(post.id)
                            val isReposted = repostedPostIds.contains(post.id)
                            val canDelete = currentUser != null &&
                                (post.authorId == currentUser?.userId ||
                                    currentUser?.isAdmin == true ||
                                    currentUser?.isOwner == true)
                            val canEdit = currentUser != null && (
                                post.authorId == currentUser?.userId ||
                                    ((currentUser?.isAdmin == true || currentUser?.isOwner == true) &&
                                        post.authorId == com.example.data.LenoRepository.OFFICIAL_LENO_ID)
                            )
                            val liveAuthor = usersMap[post.authorId]
                            val isSelfPost = currentUser?.userId != null && post.authorId == currentUser?.userId
                            val isFollowingAuthor = followedIds.contains(post.authorId)
                            CommunityPostCard(
                                post = post,
                                isLiked = isLiked,
                                isReposted = isReposted,
                                isSaved = savedPostIds.contains(post.id),
                                repostedByLabel = entry.repostedByLabel,
                                canDelete = canDelete,
                                canEdit = canEdit,
                                authorOverride = liveAuthor,
                                authorSolvedCount = helpfulSolutionsCounts[post.authorId] ?: 0,
                                isHighlighted = pendingCommunityPostId == post.id,
                                knownUsernames = knownUsernames,
                                showFollowButton = currentUser != null && post.authorId.isNotBlank() && !isSelfPost,
                                isFollowingAuthor = isFollowingAuthor,
                                followsYou = myFollowerIds.contains(post.authorId),
                                onAuthorClick = { uid -> onOpenProfile(uid) },
                                onFollowClick = {
                                    val target = liveAuthor ?: UserEntity(
                                        userId = post.authorId,
                                        username = post.authorUsername.ifBlank { post.authorId },
                                        displayName = post.authorName,
                                        avatarUrl = post.authorAvatarUrl,
                                        role = post.authorRole.uppercase(),
                                        isOfficial = post.authorIsOfficial
                                    )
                                    viewModel.toggleFollowUser(target) { _, msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onPostClick = { viewModel.openCommentsForPost(post.id) },
                                onLikeClick = { viewModel.toggleCommunityLike(post) },
                                onRepostClick = { viewModel.toggleCommunityRepost(post) },
                                onCommentClick = { viewModel.openCommentsForPost(post.id) },
                                onBookmarkClick = {
                                    val savedNow = viewModel.toggleSaveCommunityPost(post.id)
                                    Toast.makeText(
                                        context,
                                        if (savedNow) "Post saved to Profile" else "Removed from Saved",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onShareClick = {
                                    shareCommunityPost(
                                        context = context,
                                        post = post,
                                        authorNameOverride = liveAuthor?.displayName,
                                        authorUsernameOverride = liveAuthor?.username
                                    )
                                },
                                onHashtagClick = { tag -> viewModel.openHashtagFeed(tag) },
                                onMentionClick = { uname ->
                                    viewModel.resolveUserIdForMention(
                                        username = uname,
                                        mentionUids = post.mentionUids,
                                        mentionUsernames = post.mentionUsernames
                                    ) { resolvedUid ->
                                        if (!resolvedUid.isNullOrBlank()) {
                                            onOpenProfile(resolvedUid)
                                        } else {
                                            Toast.makeText(context, "User @$uname not found.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onImageClick = { img ->
                                    imageToPreview = img to (liveAuthor?.displayName?.ifBlank { null } ?: post.authorName)
                                },
                                onEditClick = {
                                    postToEdit = post
                                    showComposer = true
                                },
                                onDeleteClick = { postToDelete = post },
                                onReportClick = { postToReport = post },
                                onBlockUserClick = if (!isSelfPost && post.authorId.isNotBlank() && post.authorId != com.example.data.LenoRepository.OFFICIAL_LENO_ID) {
                                    { postToBlockAuthor = post }
                                } else null,
                                onSchoolClick = { sId -> viewModel.openSchoolDetail(sId) }
                            )
                        }

                        if (selectedHashtag == null && feedFilter == "All" && searchQuery.isBlank() && posts.size >= feedLimit.toInt()) {
                            item(key = "community_load_more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    OutlinedButton(
                                        onClick = { viewModel.loadMoreCommunityPosts() },
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.45f)),
                                        modifier = Modifier.testTag("community_load_more_btn")
                                    ) {
                                        Text(
                                            text = "Load more posts",
                                            fontWeight = FontWeight.SemiBold,
                                            color = LenoPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Create Post FAB (hidden on Schools directory so Create School lives exclusively in Profile)
        if (feedFilter != "Schools" || selectedHashtag != null) {
            FloatingActionButton(
                onClick = {
                    postToEdit = null
                    composerInitialText = if (selectedHashtag != null) "#$selectedHashtag " else ""
                    composerInitialPostType = if (feedFilter == "Ask & Solve" && selectedHashtag == null) {
                        CommunityPost.POST_TYPE_HELP
                    } else {
                        CommunityPost.POST_TYPE_STANDARD
                    }
                    showComposer = true
                },
                shape = CircleShape,
                containerColor = LenoPrimary,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 16.dp, end = 16.dp)
                    .size(56.dp)
                    .testTag("community_create_post_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Create Community post",
                    tint = Color.White
                )
            }
        }
    }

    val activeSchool = remember(activeSchoolId, schools) {
        activeSchoolId?.let { id -> schools.firstOrNull { it.schoolId == id } }
    }
    if (activeSchool != null) {
        SchoolDetailDialog(
            school = activeSchool,
            viewModel = viewModel,
            registeredUsers = registeredUsers,
            onOpenProfile = { uid ->
                viewModel.closeSchoolDetail()
                onOpenProfile(uid)
            },
            onOpenChat = { uid ->
                viewModel.closeSchoolDetail()
                onOpenChat(uid)
            },
            onDismiss = { viewModel.closeSchoolDetail() }
        )
    }

    // Create / Edit Post Composer Dialog
    if (showComposer) {
        CommunityComposerDialog(
            currentUser = currentUser,
            registeredUsers = registeredUsers,
            initialText = composerInitialText,
            initialPostType = composerInitialPostType,
            initialHelpTopic = if (helpTopicFilter != "All") helpTopicFilter else "General",
            editingPost = postToEdit,
            onDismiss = {
                showComposer = false
                postToEdit = null
                composerInitialPostType = CommunityPost.POST_TYPE_STANDARD
            },
            onPublish = { text, imageUri, postType, helpTopic, postAsOfficial, videoUri, videoDurationSec, onDone ->
                val editing = postToEdit
                if (editing != null) {
                    viewModel.editCommunityPost(editing, text, postType, helpTopic, onDone)
                } else {
                    viewModel.createCommunityPost(
                        text = text,
                        imageUri = imageUri,
                        context = context,
                        postType = postType,
                        helpTopic = helpTopic,
                        postAsOfficial = postAsOfficial,
                        videoUri = videoUri,
                        videoDurationSec = videoDurationSec
                    ) { ok, msg ->
                        onDone(ok, msg)
                        if (ok) {
                            if (feedFilter == "Saved" || (postAsOfficial && feedFilter == "Following")) {
                                feedFilter = "All"
                            }
                            showFilterPills = true
                            scrollAccumulatedDy = 0f
                            coroutineScope.launch {
                                listState.animateScrollToItem(0)
                            }
                        }
                    }
                }
            }
        )
    }

    // Comments & Replies Bottom Sheet
    val activePost = remember(activeCommentsPostId, postsById) {
        activeCommentsPostId?.let { pid -> postsById[pid] }
    }
    if (activePost != null) {
        val activeAuthor = usersMap[activePost.authorId]
        val activeRepostLabel = filteredFeedEntries.firstOrNull { it.post.id == activePost.id }?.repostedByLabel
        CommunityCommentsSheet(
            post = activePost,
            comments = activePostComments,
            currentUser = currentUser,
            registeredUsers = registeredUsers,
            knownUsernames = knownUsernames,
            usersMap = usersMap,
            helpfulSolutionsCounts = helpfulSolutionsCounts,
            myFollowerIds = myFollowerIds,
            isLiked = likedPostIds.contains(activePost.id),
            isReposted = repostedPostIds.contains(activePost.id),
            repostedByLabel = activeRepostLabel,
            onLikeClick = { viewModel.toggleCommunityLike(activePost) },
            onRepostClick = { viewModel.toggleCommunityRepost(activePost) },
            onShareClick = {
                shareCommunityPost(
                    context = context,
                    post = activePost,
                    authorNameOverride = activeAuthor?.displayName,
                    authorUsernameOverride = activeAuthor?.username
                )
            },
            onImageClick = { img ->
                imageToPreview = img to (activeAuthor?.displayName?.ifBlank { null } ?: activePost.authorName)
            },
            onMarkSolution = { comment ->
                viewModel.markCommentAsAcceptedSolution(activePost, comment) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onClearSolution = {
                viewModel.clearAcceptedSolution(activePost) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onMessageUser = { uid ->
                viewModel.closeCommentsSheet()
                onOpenChat(uid)
            },
            onDismiss = { viewModel.closeCommentsSheet() },
            onAuthorClick = { uid ->
                viewModel.closeCommentsSheet()
                onOpenProfile(uid)
            },
            onHashtagClick = { tag ->
                viewModel.closeCommentsSheet()
                viewModel.openHashtagFeed(tag)
            },
            onMentionClick = { uname, uids, unames ->
                viewModel.resolveUserIdForMention(uname, uids, unames) { resolvedUid ->
                    if (!resolvedUid.isNullOrBlank()) {
                        viewModel.closeCommentsSheet()
                        onOpenProfile(resolvedUid)
                    }
                }
            },
            onSendComment = { text, replyTo, onDone ->
                viewModel.addCommunityComment(activePost, text, replyTo, onDone)
            },
            onDeleteComment = { comment ->
                viewModel.deleteCommunityComment(activePost.id, comment.id) { ok, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Hashtags Explorer Sheet (Search & Discover Hashtags)
    if (showHashtagExplorer) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var tagSearch by remember { mutableStateOf("") }
        val matchingTags = remember(tagSearch, allDiscoverableHashtags) {
            val q = tagSearch.trim().removePrefix("#").lowercase()
            if (q.isBlank()) allDiscoverableHashtags
            else allDiscoverableHashtags.filter {
                it.tagLower.contains(q) || it.displayTag.contains(q, ignoreCase = true)
            }
        }
        val starterSuggestions = listOf("Leno", "Education", "Future", "Students", "Teachers", "SchoolLife")

        ModalBottomSheet(
            onDismissRequest = { showHashtagExplorer = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Explore #Hashtags",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Tap any topic to view posts or search your own",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showHashtagExplorer = false }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close hashtags")
                    }
                }

                OutlinedTextField(
                    value = tagSearch,
                    onValueChange = { tagSearch = it },
                    placeholder = { Text("Search or open any #hashtag...") },
                    leadingIcon = { Icon(Icons.Default.Tag, contentDescription = null, tint = LenoPrimary) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LenoPrimary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hashtag_explorer_search_input")
                )

                val cleanTyped = CommunityParser.normalizeTag(tagSearch)
                if (cleanTyped.isNotBlank() && matchingTags.none { it.tagLower == cleanTyped }) {
                    Surface(
                        onClick = {
                            showHashtagExplorer = false
                            viewModel.openHashtagFeed(cleanTyped)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDark) LenoPrimary.copy(alpha = 0.22f) else LenoPrimaryVeryLight,
                        border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Open #$cleanTyped feed",
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark
                            )
                            Text(
                                text = "View",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = LenoPrimary
                            )
                        }
                    }
                }

                if (matchingTags.isEmpty()) {
                    Text(
                        text = "Popular ideas to start a tag:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        starterSuggestions.forEach { sample ->
                            Surface(
                                onClick = {
                                    showHashtagExplorer = false
                                    composerInitialText = "#$sample "
                                    showComposer = true
                                },
                                shape = RoundedCornerShape(50),
                                color = if (isDark) LenoPrimary.copy(alpha = 0.18f) else LenoPrimaryVeryLight,
                                border = BorderStroke(1.dp, LenoPrimary.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "#$sample",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                    ) {
                        items(matchingTags, key = { it.tagLower }) { tag ->
                            Surface(
                                onClick = {
                                    showHashtagExplorer = false
                                    viewModel.openHashtagFeed(tag.tagLower)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hashtag_explorer_item_${tag.tagLower}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(if (isDark) LenoPrimary.copy(alpha = 0.25f) else LenoPrimaryLight),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Tag,
                                                contentDescription = null,
                                                tint = if (isDark) Color(0xFF8CE9C6) else LenoPrimaryDark,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "#${tag.displayTag}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            )
                                            Text(
                                                text = "Public topic",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

    // Delete Post Confirmation Dialog
    postToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { postToDelete = null },
            title = { Text("Delete Post?", fontWeight = FontWeight.Bold) },
            text = { Text("This post and its comments will be permanently removed from Leno Community.") },
            confirmButton = {
                Button(
                    onClick = {
                        val removing = target
                        postToDelete = null
                        viewModel.deleteCommunityPost(removing) { _, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("community_confirm_delete_btn")
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { postToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Report Post Dialog
    postToReport?.let { target ->
        CommunityReportDialog(
            onDismiss = { postToReport = null },
            onSubmit = { reason ->
                val reporting = target
                postToReport = null
                viewModel.reportCommunityPost(reporting, reason) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Block Author Confirmation Dialog
    postToBlockAuthor?.let { target ->
        val authorLabel = usersMap[target.authorId]?.displayName?.ifBlank { null }
            ?: target.authorName.ifBlank { "this user" }
        AlertDialog(
            onDismissRequest = { postToBlockAuthor = null },
            title = { Text("Block $authorLabel?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Their posts and updates will be hidden from your Community feed, and they won't be able to message you. You can unblock them anytime in Settings."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val blocking = target
                        postToBlockAuthor = null
                        viewModel.blockUser(blocking.authorId, "Blocked from Community post")
                        Toast.makeText(context, "Blocked $authorLabel", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("community_confirm_block_btn")
                ) {
                    Text("Block User", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { postToBlockAuthor = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Full-Screen Image Viewer with Save
    imageToPreview?.let { (url, authorName) ->
        FullScreenImageViewerDialog(
            imageUrl = url,
            title = authorName,
            subtitle = "Leno Community Photo",
            saveFilePrefix = "Leno_Community",
            onDismiss = { imageToPreview = null }
        )
    }
}

private data class CommunityFeedEntry(
    val key: String,
    val post: CommunityPost,
    val sortTime: Long,
    val repostedByLabel: String? = null
)
