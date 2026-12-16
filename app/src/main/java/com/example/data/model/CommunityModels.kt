package com.example.data.model

import androidx.annotation.Keep
import com.example.data.entity.LenoBadgeTier
import com.example.data.entity.UserEntity
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String = "",
    val authorRole: String = "Student",
    val authorIsVerified: Boolean = false,
    val authorIsOfficial: Boolean = false,
    val text: String = "",
    val imageUrl: String = "",
    val videoUrl: String = "",
    val videoDurationSec: Int = 0,
    val hashtags: List<String> = emptyList(),
    val mentionUids: List<String> = emptyList(),
    val mentionUsernames: List<String> = emptyList(),
    val postType: String = POST_TYPE_STANDARD,
    val helpTopic: String = "",
    val helpStatus: String = HELP_STATUS_OPEN,
    val acceptedCommentId: String = "",
    val acceptedSolverId: String = "",
    val acceptedSolverName: String = "",
    val acceptedSolverUsername: String = "",
    val solvedAt: Long = 0L,
    val schoolId: String = "",
    val schoolName: String = "",
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    val repostCount: Long = 0L,
    val viewCount: Long = 0L,
    val reportCount: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val editedAt: Long = 0L
) {
    @get:Exclude
    val isHelpRequest: Boolean
        get() = postType.equals(POST_TYPE_HELP, ignoreCase = true)

    @get:Exclude
    val isSolvedHelp: Boolean
        get() = isHelpRequest &&
            helpStatus.equals(HELP_STATUS_SOLVED, ignoreCase = true) &&
            acceptedCommentId.isNotBlank()

    companion object {
        const val POST_TYPE_STANDARD = "POST"
        const val POST_TYPE_HELP = "HELP"
        const val HELP_STATUS_OPEN = "OPEN"
        const val HELP_STATUS_SOLVED = "SOLVED"
        val HELP_TOPICS = listOf(
            "General",
            "Maths",
            "Science",
            "Coding",
            "English",
            "Exam Prep",
            "Business",
            "Career"
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CommunityRepost(
    @DocumentId val id: String = "",
    val postId: String = "",
    val reposterId: String = "",
    val reposterName: String = "",
    val reposterUsername: String = "",
    val originalAuthorId: String = "",
    val createdAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class CommunityComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String = "",
    val authorRole: String = "Student",
    val authorIsVerified: Boolean = false,
    val authorIsOfficial: Boolean = false,
    val text: String = "",
    val hashtags: List<String> = emptyList(),
    val mentionUids: List<String> = emptyList(),
    val mentionUsernames: List<String> = emptyList(),
    val replyToCommentId: String? = null,
    val replyToAuthorId: String? = null,
    val replyToAuthorName: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class CommunityHashtag(
    val tagLower: String = "",
    val displayTag: String = "",
    val postCount: Long = 0L,
    val lastUsedAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class CommunityReport(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postAuthorId: String = "",
    val postTextPreview: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    val createdAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class UserFollowRecord(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val followedId: String = "",
    val followerName: String = "",
    val followerUsername: String = "",
    val followerAvatarUrl: String = "",
    val followerRole: String = "Student",
    val followerIsVerified: Boolean = false,
    val followedName: String = "",
    val followedUsername: String = "",
    val followedAvatarUrl: String = "",
    val followedRole: String = "Student",
    val followedIsVerified: Boolean = false,
    val createdAt: Long = 0L
)

data class MentionQueryState(
    val startIndex: Int,
    val endIndex: Int,
    val query: String
)

object CommunityNotificationType {
    const val LIKE = "COMMUNITY_LIKE"
    const val COMMENT = "COMMUNITY_COMMENT"
    const val REPLY = "COMMUNITY_REPLY"
    const val MENTION = "COMMUNITY_MENTION"
    const val FOLLOW = "COMMUNITY_FOLLOW"
    const val REPOST = "COMMUNITY_REPOST"
    const val SOLUTION = "COMMUNITY_SOLUTION"

    fun isCommunityType(type: String?): Boolean {
        return type == LIKE ||
            type == COMMENT ||
            type == REPLY ||
            type == MENTION ||
            type == FOLLOW ||
            type == REPOST ||
            type == SOLUTION
    }
}

object CommunityParser {
    private val HASHTAG_REGEX = Regex("(?<![A-Za-z0-9_])#([A-Za-z0-9_]{1,40})")
    private val MENTION_REGEX = Regex("(?<![A-Za-z0-9_.-])@([A-Za-z0-9_.-]{1,40})")

    fun normalizeTag(rawTag: String): String {
        return rawTag.trim().removePrefix("#").lowercase().filter {
            it in 'a'..'z' || it in '0'..'9' || it == '_'
        }.take(40)
    }

    /**
     * Extracts unique normalized lowercase hashtags preserving order, max 15 by default.
     */
    fun extractHashtags(text: String, maxCount: Int = 15): List<String> {
        if (text.isBlank()) return emptyList()
        val seen = LinkedHashSet<String>()
        HASHTAG_REGEX.findAll(text).forEach { match ->
            val norm = normalizeTag(match.groupValues[1])
            if (norm.isNotBlank()) {
                seen.add(norm)
            }
        }
        return seen.take(maxCount)
    }

    /**
     * Returns pairs of (tagLower, firstSeenDisplayTag) without duplicates.
     */
    fun extractHashtagPairs(text: String, maxCount: Int = 15): List<Pair<String, String>> {
        if (text.isBlank()) return emptyList()
        val map = LinkedHashMap<String, String>()
        HASHTAG_REGEX.findAll(text).forEach { match ->
            val raw = match.groupValues[1].take(40)
            val norm = normalizeTag(raw)
            if (norm.isNotBlank() && !map.containsKey(norm)) {
                map[norm] = raw
            }
        }
        return map.entries.take(maxCount).map { it.key to it.value }
    }

    /**
     * Extracts candidate @mention usernames (lowercased, deduplicated).
     */
    fun extractMentionTokens(text: String, maxCount: Int = 15): List<String> {
        if (text.isBlank()) return emptyList()
        val seen = LinkedHashSet<String>()
        MENTION_REGEX.findAll(text).forEach { match ->
            val username = match.groupValues[1].trim().lowercase()
            if (username.isNotBlank()) {
                seen.add(username)
            }
        }
        return seen.take(maxCount)
    }

    /**
     * Resolves @mentions ONLY against real registered Leno users, preventing fake/invalid mentions.
     */
    fun resolveVerifiedMentions(
        text: String,
        registeredUsers: Collection<UserEntity>,
        maxCount: Int = 15
    ): List<UserEntity> {
        val tokens = extractMentionTokens(text, maxCount * 2)
        if (tokens.isEmpty() || registeredUsers.isEmpty()) return emptyList()
        val byUsernameLower = registeredUsers
            .filter { it.userId.isNotBlank() && it.username.isNotBlank() }
            .associateBy { it.username.trim().lowercase() }
        val resolved = LinkedHashMap<String, UserEntity>()
        for (token in tokens) {
            val user = byUsernameLower[token]
            if (user != null) {
                resolved[user.userId] = user
            }
            if (resolved.size >= maxCount) break
        }
        return resolved.values.toList()
    }

    /**
     * Finds an active @query immediately preceding cursorPosition for live user autocomplete.
     */
    fun findActiveMentionQuery(text: String, cursorPosition: Int): MentionQueryState? {
        if (text.isEmpty() || cursorPosition <= 0) return null
        val safeCursor = cursorPosition.coerceIn(0, text.length)
        var i = safeCursor - 1
        while (i >= 0) {
            val ch = text[i]
            if (ch == '@') {
                val validBoundary = (i == 0) || text[i - 1].isWhitespace()
                if (!validBoundary) return null
                val query = text.substring(i + 1, safeCursor)
                if (query.any { it.isWhitespace() }) return null
                return MentionQueryState(startIndex = i, endIndex = safeCursor, query = query)
            }
            if (ch.isWhitespace() || ch == '#') return null
            if (!ch.isLetterOrDigit() && ch != '_' && ch != '.' && ch != '-') return null
            i--
        }
        return null
    }

    /**
     * Replaces an active @query with a verified "@username " and returns (updatedText, newCursorOffset).
     */
    fun insertMention(
        text: String,
        queryState: MentionQueryState,
        username: String
    ): Pair<String, Int> {
        val cleanUsername = username.trim().removePrefix("@")
        if (cleanUsername.isBlank()) return text to queryState.endIndex
        val before = text.substring(0, queryState.startIndex)
        val after = text.substring(queryState.endIndex)
        val insertion = "@$cleanUsername" + if (after.startsWith(" ")) "" else " "
        val updated = before + insertion + after
        val nextCursor = before.length + insertion.length
        return updated to nextCursor
    }

    /**
     * Filters registered users for @mention autocomplete by displayName or username.
     */
    fun searchMentionCandidates(
        query: String,
        registeredUsers: List<UserEntity>,
        excludeUserId: String? = null,
        limit: Int = 8
    ): List<UserEntity> {
        val q = query.trim().removePrefix("@").lowercase()
        return registeredUsers
            .asSequence()
            .filter { it.userId.isNotBlank() && it.username.isNotBlank() && it.userId != excludeUserId }
            .filter { user ->
                q.isBlank() ||
                    user.username.contains(q, ignoreCase = true) ||
                    user.displayName.contains(q, ignoreCase = true)
            }
            .distinctBy { it.userId }
            .sortedWith(
                compareByDescending<UserEntity> { it.username.startsWith(q, ignoreCase = true) }
                    .thenByDescending { it.displayName.startsWith(q, ignoreCase = true) }
                    .thenByDescending { it.isTeacher || it.isAdmin || it.isOfficial }
                    .thenBy { it.displayName.lowercase() }
            )
            .take(limit)
            .toList()
    }

    fun resolveAuthorRole(user: UserEntity): String {
        return when {
            user.isOwner -> "Owner"
            user.isOfficial || user.role.equals("OFFICIAL", ignoreCase = true) || user.userId == "official_leno_account" -> "Official"
            user.isAdmin -> "Admin"
            user.isTeacher -> "Teacher"
            else -> "Student"
        }
    }

    fun resolveBadgeTier(
        authorOverride: UserEntity?,
        storedRole: String,
        storedIsOfficial: Boolean,
        authorId: String = "",
        authorUsername: String = ""
    ): LenoBadgeTier {
        if (authorOverride != null) {
            return authorOverride.badgeTier
        }
        if (storedIsOfficial ||
            authorId == "official_leno_account" ||
            authorId == "usr_officialjaiby_2026" ||
            authorUsername.equals("officialjaiby", ignoreCase = true) ||
            authorUsername.equals("leno", ignoreCase = true) ||
            storedRole.equals("Owner", ignoreCase = true) ||
            storedRole.equals("Official", ignoreCase = true)
        ) {
            return LenoBadgeTier.GOLD_OFFICIAL
        }
        if (storedRole.equals("Teacher", ignoreCase = true) ||
            storedRole.equals("Admin", ignoreCase = true)
        ) {
            return LenoBadgeTier.GREEN_TEACHER
        }
        return LenoBadgeTier.NONE
    }

    /**
     * Searches registered Leno users by display name, @username, or Leno ID (LEN-...).
     */
    fun searchPeopleDirectory(
        query: String,
        registeredUsers: List<UserEntity>,
        excludeUserId: String? = null,
        limit: Int = 8
    ): List<UserEntity> {
        val raw = query.trim()
        if (raw.isBlank()) return emptyList()
        val clean = raw.removePrefix("@").removePrefix("#").lowercase()
        val cleanIdDigits = clean.removePrefix("len-").removePrefix("len").replace("-", "").trim()

        return registeredUsers
            .asSequence()
            .filter { it.userId.isNotBlank() && it.username.isNotBlank() && it.userId != excludeUserId }
            .filter { user ->
                val lid = user.linoId.trim().lowercase()
                val lidDigits = lid.removePrefix("len-").removePrefix("len").replace("-", "").trim()
                user.displayName.contains(clean, ignoreCase = true) ||
                    user.username.contains(clean, ignoreCase = true) ||
                    (lid.isNotBlank() && lid.contains(clean, ignoreCase = true)) ||
                    (cleanIdDigits.length >= 3 && lidDigits.isNotBlank() && lidDigits.contains(cleanIdDigits))
            }
            .distinctBy { it.userId }
            .sortedWith(
                compareByDescending<UserEntity> { it.username.equals(clean, ignoreCase = true) || it.linoId.equals(raw, ignoreCase = true) }
                    .thenByDescending { it.username.startsWith(clean, ignoreCase = true) || it.displayName.startsWith(clean, ignoreCase = true) }
                    .thenByDescending { it.hasGoldBadge }
                    .thenByDescending { it.hasVerifiedBadge }
                    .thenBy { it.displayName.ifBlank { it.username }.lowercase() }
            )
            .take(limit)
            .toList()
    }

    /**
     * Suggests verified educators, Official Leno, and registered members to follow.
     */
    fun suggestPeopleToFollow(
        registeredUsers: List<UserEntity>,
        excludeUserId: String? = null,
        alreadyFollowingIds: Set<String> = emptySet(),
        limit: Int = 6
    ): List<UserEntity> {
        return registeredUsers
            .asSequence()
            .filter {
                it.userId.isNotBlank() &&
                    it.username.isNotBlank() &&
                    it.userId != excludeUserId &&
                    it.userId !in alreadyFollowingIds
            }
            .distinctBy { it.userId }
            .sortedWith(
                compareByDescending<UserEntity> { it.hasGoldBadge }
                    .thenByDescending { it.hasVerifiedBadge }
                    .thenByDescending { it.bio.isNotBlank() }
                    .thenBy { it.displayName.ifBlank { it.username }.lowercase() }
            )
            .take(limit)
            .toList()
    }

    /**
     * Builds the pure-discovery People tab list:
     * excludes the current user, anyone they already follow, AND anyone who already follows them,
     * then ranks the most popular & active Leno accounts first with full scrollable results.
     */
    fun discoverUnconnectedPopularPeople(
        registeredUsers: List<UserEntity>,
        excludeUserId: String? = null,
        alreadyFollowingIds: Set<String> = emptySet(),
        followerIds: Set<String> = emptySet(),
        posts: List<CommunityPost> = emptyList(),
        helpfulSolutionsCounts: Map<String, Int> = emptyMap(),
        publishedClassCounts: Map<String, Int> = emptyMap(),
        query: String = ""
    ): List<UserEntity> {
        val raw = query.trim()
        val clean = raw.removePrefix("@").removePrefix("#").lowercase()
        val cleanIdDigits = clean.removePrefix("len-").removePrefix("len").replace("-", "").trim()

        val postEngagementByAuthor = HashMap<String, Long>()
        for (post in posts) {
            if (post.authorId.isBlank()) continue
            val engagement = (post.likeCount * 3L) +
                (post.commentCount * 4L) +
                (post.repostCount * 5L) +
                post.viewCount.coerceAtLeast(0L)
            postEngagementByAuthor[post.authorId] = (postEngagementByAuthor[post.authorId] ?: 0L) + engagement
        }

        fun popularityScore(user: UserEntity): Long {
            val tierScore = when {
                user.hasGoldBadge -> 1_000_000L
                user.hasVerifiedBadge -> 250_000L
                else -> 0L
            }
            val engagementScore = postEngagementByAuthor[user.userId] ?: 0L
            val helpfulScore = (helpfulSolutionsCounts[user.userId] ?: 0) * 25L
            val classScore = (publishedClassCounts[user.userId] ?: 0) * 50L
            val profileScore = (if (user.bio.isNotBlank()) 10L else 0L) + (if (user.avatarUrl.isNotBlank()) 10L else 0L)
            return tierScore + engagementScore + helpfulScore + classScore + profileScore
        }

        return registeredUsers
            .asSequence()
            .filter { user ->
                user.userId.isNotBlank() &&
                    user.username.isNotBlank() &&
                    user.userId != excludeUserId &&
                    user.userId !in alreadyFollowingIds &&
                    user.userId !in followerIds
            }
            .filter { user ->
                if (clean.isBlank()) {
                    true
                } else {
                    val lid = user.linoId.trim().lowercase()
                    val lidDigits = lid.removePrefix("len-").removePrefix("len").replace("-", "").trim()
                    user.displayName.contains(clean, ignoreCase = true) ||
                        user.username.contains(clean, ignoreCase = true) ||
                        (lid.isNotBlank() && lid.contains(clean, ignoreCase = true)) ||
                        (cleanIdDigits.length >= 3 && lidDigits.isNotBlank() && lidDigits.contains(cleanIdDigits))
                }
            }
            .distinctBy { it.userId }
            .sortedWith(
                compareByDescending<UserEntity> { popularityScore(it) }
                    .thenBy { it.displayName.ifBlank { it.username }.lowercase() }
            )
            .toList()
    }

    /**
     * Formats social engagement counts cleanly (e.g. 0 -> "0", 1200 -> "1.2K", 1000000 -> "1M").
     */
    fun formatCompactCount(count: Long): String {
        val safe = count.coerceAtLeast(0L)
        return when {
            safe >= 1_000_000L -> {
                val whole = safe / 1_000_000L
                val tenths = (safe % 1_000_000L) / 100_000L
                if (tenths == 0L || whole >= 10L) "${whole}M" else "${whole}.${tenths}M"
            }
            safe >= 1_000L -> {
                val whole = safe / 1_000L
                val tenths = (safe % 1_000L) / 100L
                if (tenths == 0L || whole >= 10L) "${whole}K" else "${whole}.${tenths}K"
            }
            else -> safe.toString()
        }
    }

    enum class HelperRankBadge(val label: String) {
        NONE(""),
        VERIFIED_HELPER("Verified Helper"),
        TOP_SOLVER("Top Solver"),
        MASTER_SOLVER("Master Solver")
    }

    fun normalizePostType(raw: String?): String {
        return if (raw.equals(CommunityPost.POST_TYPE_HELP, ignoreCase = true)) {
            CommunityPost.POST_TYPE_HELP
        } else {
            CommunityPost.POST_TYPE_STANDARD
        }
    }

    fun normalizeHelpTopic(raw: String?): String {
        val clean = raw?.trim().orEmpty().take(40)
        return clean.ifBlank { "General" }
    }

    fun countHelpfulSolutionsBySolver(posts: Collection<CommunityPost>): Map<String, Int> {
        if (posts.isEmpty()) return emptyMap()
        val counts = LinkedHashMap<String, Int>()
        posts.forEach { post ->
            if (post.isSolvedHelp && post.acceptedSolverId.isNotBlank()) {
                counts[post.acceptedSolverId] = (counts[post.acceptedSolverId] ?: 0) + 1
            }
        }
        return counts
    }

    fun resolveHelperBadge(solvedCount: Int): HelperRankBadge {
        return when {
            solvedCount >= 15 -> HelperRankBadge.MASTER_SOLVER
            solvedCount >= 5 -> HelperRankBadge.TOP_SOLVER
            solvedCount >= 1 -> HelperRankBadge.VERIFIED_HELPER
            else -> HelperRankBadge.NONE
        }
    }
}
