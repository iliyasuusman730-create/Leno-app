package com.example.data.service

import android.util.Log
import com.example.LenoApplication
import com.example.data.LenoRepository
import com.example.data.entity.NotificationEntity
import com.example.data.entity.UserEntity
import com.example.data.model.CommunityComment
import com.example.data.model.CommunityHashtag
import com.example.data.model.CommunityNotificationType
import com.example.data.model.CommunityParser
import com.example.data.model.CommunityPost
import com.example.data.model.CommunityReport
import com.example.data.model.CommunityRepost
import com.example.data.model.UserFollowRecord
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

open class CommunityService(
    private val remoteAccountService: RemoteAccountService
) {
    companion object {
        private const val TAG = "CommunityService"
        const val COLLECTION_POSTS = "community_posts"
        const val COLLECTION_REPOSTS = "community_reposts"
        const val COLLECTION_HASHTAGS = "community_hashtags"
        const val COLLECTION_REPORTS = "community_reports"
        const val COLLECTION_USERS = "users"
        const val COLLECTION_USER_FOLLOWS = "user_follows"
        const val SUBCOLLECTION_LIKES = "likes"
        const val SUBCOLLECTION_VIEWS = "views"
        const val SUBCOLLECTION_COMMENTS = "comments"

        fun buildFollowDocId(followerId: String, followedId: String): String {
            return "${followerId.trim()}_${followedId.trim()}"
        }

        fun buildRepostDocId(reposterId: String, postId: String): String {
            return "${reposterId.trim()}_${postId.trim()}"
        }
    }

    private fun getDb(): FirebaseFirestore? = remoteAccountService.getFirestoreSafe()

    private fun getAuthUid(): String? = remoteAccountService.getAuthUid()

    private fun isFirestoreReady(): Boolean {
        return !remoteAccountService.isRunningInTestMode() &&
            remoteAccountService.isFirestoreAvailable() &&
            getAuthUid() != null
    }

    fun listenToPosts(
        limit: Long = 100L,
        onUpdate: (List<CommunityPost>) -> Unit,
        onError: (String) -> Unit = {}
    ): ListenerRegistration? {
        if (!isFirestoreReady()) return null
        val db = getDb() ?: return null
        return try {
            db.collection(COLLECTION_POSTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .addSnapshotListener(LenoApplication.firestoreCallbackExecutor) { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "listenToPosts error: ${error.message}")
                        onError(error.message ?: "Could not load Community feed.")
                        return@addSnapshotListener
                    }
                    val posts = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            doc.toObject(CommunityPost::class.java)?.copy(id = doc.id)
                        } catch (e: Exception) {
                            Log.w(TAG, "Failed to parse post ${doc.id}: ${e.message}")
                            null
                        }
                    }.orEmpty()
                    onUpdate(posts)
                }
        } catch (e: Exception) {
            Log.w(TAG, "listenToPosts exception: ${e.message}")
            null
        }
    }

    fun listenToReposts(
        limit: Long = 100L,
        onUpdate: (List<CommunityRepost>) -> Unit
    ): ListenerRegistration? {
        if (!isFirestoreReady()) return null
        val db = getDb() ?: return null
        return try {
            db.collection(COLLECTION_REPOSTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .addSnapshotListener(LenoApplication.firestoreCallbackExecutor) { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "listenToReposts error: ${error.message}")
                        return@addSnapshotListener
                    }
                    val reposts = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            doc.toObject(CommunityRepost::class.java)?.copy(id = doc.id)
                        } catch (_: Exception) {
                            null
                        }
                    }.orEmpty()
                    onUpdate(reposts)
                }
        } catch (e: Exception) {
            Log.w(TAG, "listenToReposts exception: ${e.message}")
            null
        }
    }

    suspend fun fetchRepostedPostIds(userId: String): Set<String> = withContext(Dispatchers.IO) {
        if (userId.isBlank() || !isFirestoreReady()) return@withContext emptySet()
        val db = getDb() ?: return@withContext emptySet()
        try {
            val snap = db.collection(COLLECTION_REPOSTS)
                .whereEqualTo("reposterId", userId)
                .get()
                .await()
            snap.documents.mapNotNull { it.getString("postId")?.takeIf { id -> id.isNotBlank() } }.toSet()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptySet()
        }
    }

    suspend fun fetchRepostsByUser(userId: String, limit: Long = 20L): List<CommunityRepost> = withContext(Dispatchers.IO) {
        if (userId.isBlank() || !isFirestoreReady()) return@withContext emptyList()
        val db = getDb() ?: return@withContext emptyList()
        try {
            val snap = db.collection(COLLECTION_REPOSTS)
                .whereEqualTo("reposterId", userId)
                .limit(limit)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                try {
                    doc.toObject(CommunityRepost::class.java)?.copy(id = doc.id)
                } catch (_: Exception) {
                    null
                }
            }.sortedByDescending { it.createdAt }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun listenToHashtags(
        limit: Long = 40L,
        onUpdate: (List<CommunityHashtag>) -> Unit
    ): ListenerRegistration? {
        if (!isFirestoreReady()) return null
        val db = getDb() ?: return null
        return try {
            db.collection(COLLECTION_HASHTAGS)
                .orderBy("postCount", Query.Direction.DESCENDING)
                .limit(limit)
                .addSnapshotListener(LenoApplication.firestoreCallbackExecutor) { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "listenToHashtags error: ${error.message}")
                        return@addSnapshotListener
                    }
                    val tags = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            val tagLower = doc.getString("tagLower") ?: doc.id
                            val displayTag = doc.getString("displayTag") ?: tagLower
                            val postCount = doc.getLong("postCount") ?: 0L
                            val lastUsedAt = doc.getLong("lastUsedAt") ?: 0L
                            val updatedAt = doc.getLong("updatedAt") ?: 0L
                            if (postCount > 0L) {
                                CommunityHashtag(
                                    tagLower = tagLower,
                                    displayTag = displayTag,
                                    postCount = postCount,
                                    lastUsedAt = lastUsedAt,
                                    updatedAt = updatedAt
                                )
                            } else {
                                null
                            }
                        } catch (_: Exception) {
                            null
                        }
                    }.orEmpty()
                    onUpdate(tags)
                }
        } catch (e: Exception) {
            Log.w(TAG, "listenToHashtags exception: ${e.message}")
            null
        }
    }

    fun listenToComments(
        postId: String,
        onUpdate: (List<CommunityComment>) -> Unit
    ): ListenerRegistration? {
        if (postId.isBlank() || !isFirestoreReady()) return null
        val db = getDb() ?: return null
        return try {
            db.collection(COLLECTION_POSTS)
                .document(postId)
                .collection(SUBCOLLECTION_COMMENTS)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(200)
                .addSnapshotListener(LenoApplication.firestoreCallbackExecutor) { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "listenToComments error: ${error.message}")
                        return@addSnapshotListener
                    }
                    val comments = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            doc.toObject(CommunityComment::class.java)?.copy(id = doc.id)
                        } catch (_: Exception) {
                            null
                        }
                    }.orEmpty()
                    onUpdate(comments)
                }
        } catch (e: Exception) {
            Log.w(TAG, "listenToComments exception: ${e.message}")
            null
        }
    }

    suspend fun fetchLikedPostIds(
        userId: String,
        postIds: List<String>
    ): Set<String> = withContext(Dispatchers.IO) {
        if (userId.isBlank() || postIds.isEmpty() || !isFirestoreReady()) return@withContext emptySet()
        val db = getDb() ?: return@withContext emptySet()
        try {
            val liked = mutableSetOf<String>()
            postIds.distinct().chunked(40).forEach { batch ->
                val batchResults = coroutineScope {
                    batch.map { postId ->
                        async {
                            try {
                                val snap = db.collection(COLLECTION_POSTS)
                                    .document(postId)
                                    .collection(SUBCOLLECTION_LIKES)
                                    .document(userId)
                                    .get()
                                    .await()
                                if (snap.exists()) postId else null
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                null
                            }
                        }
                    }.awaitAll().filterNotNull()
                }
                liked.addAll(batchResults)
            }
            liked
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptySet()
        }
    }

    suspend fun fetchPostById(postId: String): CommunityPost? = withContext(Dispatchers.IO) {
        if (postId.isBlank() || !isFirestoreReady()) return@withContext null
        val db = getDb() ?: return@withContext null
        try {
            val snap = db.collection(COLLECTION_POSTS).document(postId).get().await()
            if (snap.exists()) snap.toObject(CommunityPost::class.java)?.copy(id = snap.id) else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "fetchPostById notice: ${e.message}")
            null
        }
    }

    suspend fun fetchPostsByAuthor(authorId: String, limit: Long = 20L): List<CommunityPost> = withContext(Dispatchers.IO) {
        if (authorId.isBlank() || !isFirestoreReady()) return@withContext emptyList()
        val db = getDb() ?: return@withContext emptyList()
        try {
            val snap = try {
                db.collection(COLLECTION_POSTS)
                    .whereEqualTo("authorId", authorId)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(limit)
                    .get()
                    .await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                db.collection(COLLECTION_POSTS)
                    .whereEqualTo("authorId", authorId)
                    .limit(limit)
                    .get()
                    .await()
            }
            snap.documents.mapNotNull { doc ->
                try {
                    doc.toObject(CommunityPost::class.java)?.copy(id = doc.id)
                } catch (_: Exception) {
                    null
                }
            }.sortedByDescending { it.createdAt }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "fetchPostsByAuthor notice: ${e.message}")
            emptyList()
        }
    }

    /**
     * Resolves @mentions against both cached registered users and Firestore /usernames + /users
     * so mentions are strictly limited to real registered accounts.
     */
    suspend fun resolveVerifiedMentionsWithRemoteFallback(
        text: String,
        cachedUsers: List<UserEntity>
    ): List<UserEntity> = withContext(Dispatchers.IO) {
        val tokens = CommunityParser.extractMentionTokens(text, 15)
        if (tokens.isEmpty()) return@withContext emptyList()

        val initial = CommunityParser.resolveVerifiedMentions(text, cachedUsers, 15)
        val matchedUsernames = initial.map { it.username.trim().lowercase() }.toMutableSet()
        val result = initial.toMutableList()

        val missingTokens = tokens.filter { it !in matchedUsernames }
        if (missingTokens.isEmpty() || !isFirestoreReady()) {
            return@withContext result
        }
        val db = getDb() ?: return@withContext result

        for (usernameLower in missingTokens) {
            try {
                val snap = db.collection(COLLECTION_USERS)
                    .whereEqualTo("username_lowercase", usernameLower)
                    .limit(1)
                    .get()
                    .await()
                val doc = snap.documents.firstOrNull() ?: continue
                val uid = doc.getString("userId") ?: doc.id
                val username = doc.getString("username") ?: continue
                val displayName = doc.getString("displayName") ?: username
                val role = doc.getString("role") ?: "USER"
                val teacherStatus = doc.getString("teacherStatus") ?: "NOT_APPLIED"
                val isOfficial = doc.getBoolean("isOfficial") ?: false
                val isVerified = doc.getBoolean("isVerified") ?: false
                val avatarUrl = doc.getString("avatarUrl") ?: ""
                val resolvedUser = UserEntity(
                    userId = uid,
                    username = username,
                    displayName = displayName,
                    avatarUrl = avatarUrl,
                    role = role,
                    teacherStatus = teacherStatus,
                    isOfficial = isOfficial,
                    isVerified = isVerified
                )
                if (result.none { it.userId == uid }) {
                    result.add(resolvedUser)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
        result.take(15)
    }

    private fun cloudAuthRequiredMessage(linkedGoogleEmail: String?, action: String): String {
        val clean = linkedGoogleEmail?.trim().orEmpty()
        return if (clean.isNotBlank()) {
            "Google ($clean) is connected — tap Resume Sync to $action."
        } else {
            "Connect Google to $action."
        }
    }

    suspend fun createPost(
        author: UserEntity,
        text: String,
        imageUrl: String,
        cachedUsers: List<UserEntity>,
        postType: String = CommunityPost.POST_TYPE_STANDARD,
        helpTopic: String = "",
        postAsOfficial: Boolean = false,
        videoUrl: String = "",
        videoDurationSec: Int = 0,
        schoolId: String = "",
        schoolName: String = ""
    ): Result<CommunityPost> = withContext(Dispatchers.IO) {
        val authUid = getAuthUid()
            ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(author.googleEmail, "post in Community")))
        val db = getDb()
            ?: return@withContext Result.failure(Exception("Community service unavailable."))

        val canPostAsOfficial = author.isAdmin || author.isOwner ||
            author.role.equals("ADMIN", ignoreCase = true) ||
            author.role.equals("OWNER", ignoreCase = true)
        if (postAsOfficial && !canPostAsOfficial) {
            return@withContext Result.failure(Exception("Only platform admins can publish as Official Leno."))
        }

        val cleanText = text.trim()
        val cleanImage = imageUrl.trim()
        val cleanVideo = videoUrl.trim()
        if (cleanText.isBlank() && cleanImage.isBlank() && cleanVideo.isBlank()) {
            return@withContext Result.failure(Exception("Write something or attach a photo or short video to share."))
        }
        if (cleanText.length > 4000) {
            return@withContext Result.failure(Exception("Post is too long (max 4,000 characters)."))
        }

        val normalizedType = CommunityParser.normalizePostType(postType)
        val normalizedTopic = if (normalizedType == CommunityPost.POST_TYPE_HELP) {
            CommunityParser.normalizeHelpTopic(helpTopic)
        } else {
            ""
        }

        try {
            val now = System.currentTimeMillis()
            val postId = "post_${now}_${UUID.randomUUID().toString().take(8)}"
            val hashtagPairs = CommunityParser.extractHashtagPairs(cleanText, 15)
            val hashtagsLower = hashtagPairs.map { it.first }
            val mentionedUsers = resolveVerifiedMentionsWithRemoteFallback(cleanText, cachedUsers)
            val mentionUids = mentionedUsers.map { it.userId }.distinct()
            val mentionUsernames = mentionedUsers.map { it.username.trim().lowercase() }.distinct()

            val effectiveAuthorId = if (postAsOfficial) LenoRepository.OFFICIAL_LENO_ID else authUid
            val effectiveAuthorName = if (postAsOfficial) {
                "Official Leno"
            } else {
                author.displayName.ifBlank { author.username }.ifBlank { "Leno Member" }.take(100)
            }
            val effectiveAuthorUsername = if (postAsOfficial) {
                "leno"
            } else {
                author.username.ifBlank { authUid }.take(64)
            }
            val effectiveAuthorAvatarUrl = if (postAsOfficial) {
                "android.resource://com.example/drawable/ic_official_leno_avatar"
            } else {
                author.avatarUrl
            }
            val effectiveAuthorRole = if (postAsOfficial) "Official" else CommunityParser.resolveAuthorRole(author)
            val effectiveIsVerified = if (postAsOfficial) true else author.hasVerifiedBadge
            val effectiveIsOfficial = if (postAsOfficial) true else author.hasGoldBadge

            val postMap = hashMapOf<String, Any>(
                "authorId" to effectiveAuthorId,
                "authorName" to effectiveAuthorName,
                "authorUsername" to effectiveAuthorUsername,
                "authorAvatarUrl" to effectiveAuthorAvatarUrl,
                "authorRole" to effectiveAuthorRole,
                "authorIsVerified" to effectiveIsVerified,
                "authorIsOfficial" to effectiveIsOfficial,
                "text" to cleanText,
                "imageUrl" to cleanImage,
                "videoUrl" to cleanVideo,
                "videoDurationSec" to videoDurationSec,
                "hashtags" to hashtagsLower,
                "mentionUids" to mentionUids,
                "mentionUsernames" to mentionUsernames,
                "postType" to normalizedType,
                "helpTopic" to normalizedTopic,
                "helpStatus" to CommunityPost.HELP_STATUS_OPEN,
                "acceptedCommentId" to "",
                "acceptedSolverId" to "",
                "acceptedSolverName" to "",
                "acceptedSolverUsername" to "",
                "solvedAt" to 0L,
                "likeCount" to 0L,
                "commentCount" to 0L,
                "repostCount" to 0L,
                "viewCount" to 0L,
                "reportCount" to 0L,
                "createdAt" to now,
                "updatedAt" to now
            )
            val cleanSchoolId = schoolId.trim().take(128)
            val cleanSchoolName = schoolName.trim().take(120)
            if (cleanSchoolId.isNotBlank()) {
                postMap["schoolId"] = cleanSchoolId
            }
            if (cleanSchoolName.isNotBlank()) {
                postMap["schoolName"] = cleanSchoolName
            }

            db.collection(COLLECTION_POSTS).document(postId).set(postMap).await()

            // Register/update canonical lowercase hashtags without creating duplicates
            upsertHashtags(db, hashtagPairs, now)

            val createdPost = CommunityPost(
                id = postId,
                authorId = effectiveAuthorId,
                authorName = effectiveAuthorName,
                authorUsername = effectiveAuthorUsername,
                authorAvatarUrl = effectiveAuthorAvatarUrl,
                authorRole = effectiveAuthorRole,
                authorIsVerified = effectiveIsVerified,
                authorIsOfficial = effectiveIsOfficial,
                text = cleanText,
                imageUrl = cleanImage,
                videoUrl = cleanVideo,
                videoDurationSec = videoDurationSec,
                hashtags = hashtagsLower,
                mentionUids = mentionUids,
                mentionUsernames = mentionUsernames,
                postType = normalizedType,
                helpTopic = normalizedTopic,
                helpStatus = CommunityPost.HELP_STATUS_OPEN,
                acceptedCommentId = "",
                acceptedSolverId = "",
                acceptedSolverName = "",
                acceptedSolverUsername = "",
                solvedAt = 0L,
                schoolId = cleanSchoolId,
                schoolName = cleanSchoolName,
                likeCount = 0L,
                commentCount = 0L,
                reportCount = 0L,
                createdAt = now,
                updatedAt = now
            )

            // Send Community mention notifications (never to self)
            val snippet = cleanText.take(80)
            mentionedUsers
                .filter { it.userId != authUid && it.userId != effectiveAuthorId }
                .forEach { target ->
                    dispatchCommunityNotification(
                        recipientId = target.userId,
                        sender = author,
                        senderUid = authUid,
                        title = "${createdPost.authorName} mentioned you",
                        body = if (snippet.isNotBlank()) "In Community: \"$snippet\"" else "Mentioned you in a Community post.",
                        type = CommunityNotificationType.MENTION,
                        postId = postId
                    )
                }

            Result.success(createdPost)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "createPost failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Failed to publish post."))
        }
    }

    suspend fun editPost(
        post: CommunityPost,
        author: UserEntity,
        newText: String,
        cachedUsers: List<UserEntity>,
        newPostType: String = post.postType,
        newHelpTopic: String = post.helpTopic
    ): Result<CommunityPost> = withContext(Dispatchers.IO) {
        val authUid = getAuthUid()
            ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(author.googleEmail, "edit posts")))
        val canManageOfficial = post.authorId == LenoRepository.OFFICIAL_LENO_ID &&
            (author.isAdmin || author.isOwner || author.role.equals("ADMIN", true) || author.role.equals("OWNER", true))
        if (post.authorId != authUid && post.authorId != author.userId && !canManageOfficial) {
            return@withContext Result.failure(Exception("You can only edit your own posts."))
        }
        val db = getDb()
            ?: return@withContext Result.failure(Exception("Community service unavailable."))

        val cleanText = newText.trim()
        if (cleanText.isBlank() && post.imageUrl.isBlank() && post.videoUrl.isBlank()) {
            return@withContext Result.failure(Exception("Post cannot be empty."))
        }
        if (cleanText.length > 4000) {
            return@withContext Result.failure(Exception("Post is too long (max 4,000 characters)."))
        }

        val normalizedType = CommunityParser.normalizePostType(newPostType)
        val normalizedTopic = if (normalizedType == CommunityPost.POST_TYPE_HELP) {
            CommunityParser.normalizeHelpTopic(newHelpTopic)
        } else {
            ""
        }

        try {
            val now = System.currentTimeMillis()
            val hashtagPairs = CommunityParser.extractHashtagPairs(cleanText, 15)
            val hashtagsLower = hashtagPairs.map { it.first }
            val mentionedUsers = resolveVerifiedMentionsWithRemoteFallback(cleanText, cachedUsers)
            val mentionUids = mentionedUsers.map { it.userId }.distinct()
            val mentionUsernames = mentionedUsers.map { it.username.trim().lowercase() }.distinct()

            val updates = hashMapOf<String, Any>(
                "text" to cleanText,
                "hashtags" to hashtagsLower,
                "mentionUids" to mentionUids,
                "mentionUsernames" to mentionUsernames,
                "postType" to normalizedType,
                "helpTopic" to normalizedTopic,
                "updatedAt" to now,
                "editedAt" to now
            )

            db.collection(COLLECTION_POSTS).document(post.id).update(updates).await()

            val previousTags = post.hashtags.map { it.lowercase() }.toSet()
            val addedTagPairs = hashtagPairs.filter { it.first !in previousTags }
            if (addedTagPairs.isNotEmpty()) {
                upsertHashtags(db, addedTagPairs, now)
            }

            val previousMentionUids = post.mentionUids.toSet()
            val snippet = cleanText.take(80)
            mentionedUsers
                .filter { it.userId != authUid && it.userId !in previousMentionUids }
                .forEach { target ->
                    dispatchCommunityNotification(
                        recipientId = target.userId,
                        sender = author,
                        senderUid = authUid,
                        title = "${author.displayName.ifBlank { author.username }} mentioned you",
                        body = if (snippet.isNotBlank()) "In Community: \"$snippet\"" else "Mentioned you in a Community post.",
                        type = CommunityNotificationType.MENTION,
                        postId = post.id
                    )
                }

            Result.success(
                post.copy(
                    text = cleanText,
                    hashtags = hashtagsLower,
                    mentionUids = mentionUids,
                    mentionUsernames = mentionUsernames,
                    postType = normalizedType,
                    helpTopic = normalizedTopic,
                    updatedAt = now,
                    editedAt = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "editPost failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Failed to update post."))
        }
    }

    suspend fun markAcceptedSolution(
        post: CommunityPost,
        comment: CommunityComment,
        author: UserEntity
    ): Result<CommunityPost> = withContext(Dispatchers.IO) {
        val authUid = getAuthUid()
            ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(author.googleEmail, "mark a helpful solution")))
        val canManageOfficial = post.authorId == LenoRepository.OFFICIAL_LENO_ID &&
            (author.isAdmin || author.isOwner || author.role.equals("ADMIN", true) || author.role.equals("OWNER", true))
        if (post.authorId != authUid && post.authorId != author.userId && !canManageOfficial) {
            return@withContext Result.failure(Exception("Only the question author can mark a helpful solution."))
        }
        if (comment.id.isBlank() || comment.authorId.isBlank()) {
            return@withContext Result.failure(Exception("Invalid response selected."))
        }
        if (comment.authorId == authUid || comment.authorId == post.authorId) {
            return@withContext Result.failure(Exception("Mark another member's reply as the helpful solution."))
        }
        val db = getDb()
            ?: return@withContext Result.failure(Exception("Community service unavailable."))

        try {
            val now = System.currentTimeMillis()
            val cleanTopic = CommunityParser.normalizeHelpTopic(post.helpTopic)
            val solverName = comment.authorName.ifBlank { comment.authorUsername }.ifBlank { "Leno Helper" }.take(100)
            val solverUsername = comment.authorUsername.ifBlank { comment.authorId }.take(64)

            val updates = hashMapOf<String, Any>(
                "postType" to CommunityPost.POST_TYPE_HELP,
                "helpTopic" to cleanTopic,
                "helpStatus" to CommunityPost.HELP_STATUS_SOLVED,
                "acceptedCommentId" to comment.id,
                "acceptedSolverId" to comment.authorId,
                "acceptedSolverName" to solverName,
                "acceptedSolverUsername" to solverUsername,
                "solvedAt" to now,
                "updatedAt" to now
            )

            db.collection(COLLECTION_POSTS).document(post.id).update(updates).await()

            val updatedPost = post.copy(
                postType = CommunityPost.POST_TYPE_HELP,
                helpTopic = cleanTopic,
                helpStatus = CommunityPost.HELP_STATUS_SOLVED,
                acceptedCommentId = comment.id,
                acceptedSolverId = comment.authorId,
                acceptedSolverName = solverName,
                acceptedSolverUsername = solverUsername,
                solvedAt = now,
                updatedAt = now
            )

            val authorName = author.displayName.ifBlank { author.username }.ifBlank { "Leno Member" }
            val preview = comment.text.trim().take(80)
            dispatchCommunityNotification(
                recipientId = comment.authorId,
                sender = author,
                senderUid = authUid,
                title = "$authorName marked your answer Helpful ✓",
                body = if (preview.isNotBlank()) "\"$preview\"" else "Your answer solved an Ask & Solve question!",
                type = CommunityNotificationType.SOLUTION,
                postId = post.id
            )

            Result.success(updatedPost)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "markAcceptedSolution failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not mark helpful solution."))
        }
    }

    suspend fun clearAcceptedSolution(
        post: CommunityPost,
        author: UserEntity
    ): Result<CommunityPost> = withContext(Dispatchers.IO) {
        val authUid = getAuthUid()
            ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(author.googleEmail, "reopen this question")))
        val canManageOfficial = post.authorId == LenoRepository.OFFICIAL_LENO_ID &&
            (author.isAdmin || author.isOwner || author.role.equals("ADMIN", true) || author.role.equals("OWNER", true))
        if (post.authorId != authUid && post.authorId != author.userId && !canManageOfficial) {
            return@withContext Result.failure(Exception("Only the question author can reopen this question."))
        }
        val db = getDb()
            ?: return@withContext Result.failure(Exception("Community service unavailable."))

        try {
            val now = System.currentTimeMillis()
            val updates = hashMapOf<String, Any>(
                "helpStatus" to CommunityPost.HELP_STATUS_OPEN,
                "acceptedCommentId" to "",
                "acceptedSolverId" to "",
                "acceptedSolverName" to "",
                "acceptedSolverUsername" to "",
                "solvedAt" to 0L,
                "updatedAt" to now
            )

            db.collection(COLLECTION_POSTS).document(post.id).update(updates).await()

            Result.success(
                post.copy(
                    helpStatus = CommunityPost.HELP_STATUS_OPEN,
                    acceptedCommentId = "",
                    acceptedSolverId = "",
                    acceptedSolverName = "",
                    acceptedSolverUsername = "",
                    solvedAt = 0L,
                    updatedAt = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "clearAcceptedSolution failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not reopen question."))
        }
    }

    suspend fun fetchSolvedHelpsCountForUser(userId: String): Int = withContext(Dispatchers.IO) {
        if (userId.isBlank() || !isFirestoreReady()) return@withContext 0
        val db = getDb() ?: return@withContext 0
        try {
            val snap = db.collection(COLLECTION_POSTS)
                .whereEqualTo("acceptedSolverId", userId)
                .get()
                .await()
            snap.documents.count { doc ->
                val postType = doc.getString("postType").orEmpty()
                val helpStatus = doc.getString("helpStatus").orEmpty()
                val acceptedCommentId = doc.getString("acceptedCommentId").orEmpty()
                postType.equals(CommunityPost.POST_TYPE_HELP, ignoreCase = true) &&
                    helpStatus.equals(CommunityPost.HELP_STATUS_SOLVED, ignoreCase = true) &&
                    acceptedCommentId.isNotBlank()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "fetchSolvedHelpsCountForUser notice: ${e.message}")
            0
        }
    }

    suspend fun toggleLike(
        post: CommunityPost,
        currentUser: UserEntity,
        currentlyLiked: Boolean
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val authUid = getAuthUid()
            ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(currentUser.googleEmail, "like posts")))
        val db = getDb()
            ?: return@withContext Result.failure(Exception("Community service unavailable."))

        try {
            val now = System.currentTimeMillis()
            val postRef = db.collection(COLLECTION_POSTS).document(post.id)
            val likeRef = postRef.collection(SUBCOLLECTION_LIKES).document(authUid)

            val nowLiked = db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                if (!postSnap.exists()) throw IllegalStateException("Post no longer exists")
                val likeSnap = tx.get(likeRef)
                val currentCount = (postSnap.getLong("likeCount") ?: 0L).coerceAtLeast(0L)
                if (likeSnap.exists()) {
                    tx.delete(likeRef)
                    tx.update(
                        postRef,
                        mapOf(
                            "likeCount" to (currentCount - 1L).coerceAtLeast(0L),
                            "updatedAt" to now
                        )
                    )
                    false
                } else {
                    tx.set(
                        likeRef,
                        mapOf(
                            "userId" to authUid,
                            "userName" to currentUser.displayName.ifBlank { currentUser.username },
                            "createdAt" to now
                        )
                    )
                    tx.update(
                        postRef,
                        mapOf(
                            "likeCount" to (currentCount + 1L),
                            "updatedAt" to now
                        )
                    )
                    true
                }
            }.await()

            if (nowLiked && post.authorId != authUid) {
                val preview = post.text.trim().take(70)
                dispatchCommunityNotification(
                    recipientId = post.authorId,
                    sender = currentUser,
                    senderUid = authUid,
                    title = "${currentUser.displayName.ifBlank { currentUser.username }} liked your post",
                    body = if (preview.isNotBlank()) "\"$preview\"" else "Liked your Community photo.",
                    type = CommunityNotificationType.LIKE,
                    postId = post.id
                )
            }

            Result.success(nowLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "toggleLike failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun toggleRepost(
        post: CommunityPost,
        currentUser: UserEntity
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val authUid = getAuthUid()
            ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(currentUser.googleEmail, "repost in Community")))
        val cleanPostId = post.id.trim()
        if (cleanPostId.isBlank()) {
            return@withContext Result.failure(Exception("Invalid post."))
        }
        val db = getDb()
            ?: return@withContext Result.failure(Exception("Community service unavailable."))

        try {
            val now = System.currentTimeMillis()
            val repostDocId = buildRepostDocId(authUid, cleanPostId)
            val postRef = db.collection(COLLECTION_POSTS).document(cleanPostId)
            val repostRef = db.collection(COLLECTION_REPOSTS).document(repostDocId)
            val reposterName = currentUser.displayName.ifBlank { currentUser.username }.ifBlank { "Leno Member" }.take(100)
            val reposterUsername = currentUser.username.ifBlank { authUid }.take(64)
            val originalAuthorId = post.authorId.ifBlank { authUid }.take(128)

            val nowReposted = db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                if (!postSnap.exists()) throw IllegalStateException("Post no longer exists")
                val repostSnap = tx.get(repostRef)
                val currentCount = (postSnap.getLong("repostCount") ?: 0L).coerceAtLeast(0L)
                if (repostSnap.exists()) {
                    tx.delete(repostRef)
                    tx.update(
                        postRef,
                        mapOf(
                            "repostCount" to (currentCount - 1L).coerceAtLeast(0L),
                            "updatedAt" to now
                        )
                    )
                    false
                } else {
                    tx.set(
                        repostRef,
                        mapOf(
                            "postId" to cleanPostId,
                            "reposterId" to authUid,
                            "reposterName" to reposterName,
                            "reposterUsername" to reposterUsername,
                            "originalAuthorId" to originalAuthorId,
                            "createdAt" to now
                        )
                    )
                    tx.update(
                        postRef,
                        mapOf(
                            "repostCount" to (currentCount + 1L),
                            "updatedAt" to now
                        )
                    )
                    true
                }
            }.await()

            if (nowReposted && post.authorId.isNotBlank() && post.authorId != authUid) {
                val preview = post.text.trim().take(70)
                dispatchCommunityNotification(
                    recipientId = post.authorId,
                    sender = currentUser,
                    senderUid = authUid,
                    title = "$reposterName reposted your post",
                    body = if (preview.isNotBlank()) "\"$preview\"" else "Reposted your Community photo.",
                    type = CommunityNotificationType.REPOST,
                    postId = cleanPostId
                )
            }

            Result.success(nowReposted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "toggleRepost failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Records a unique per-user view for [postId]. Returns true if a new view was counted.
     */
    suspend fun recordPostView(postId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        if (postId.isBlank() || !isFirestoreReady()) {
            return@withContext Result.success(false)
        }
        val authUid = getAuthUid() ?: return@withContext Result.success(false)
        val db = getDb() ?: return@withContext Result.success(false)
        try {
            val now = System.currentTimeMillis()
            val postRef = db.collection(COLLECTION_POSTS).document(postId)
            val viewRef = postRef.collection(SUBCOLLECTION_VIEWS).document(authUid)

            val recorded = db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                if (!postSnap.exists()) return@runTransaction false
                val viewSnap = tx.get(viewRef)
                if (viewSnap.exists()) return@runTransaction false

                val currentViews = (postSnap.getLong("viewCount") ?: 0L).coerceAtLeast(0L)
                tx.set(
                    viewRef,
                    mapOf(
                        "userId" to authUid,
                        "createdAt" to now
                    )
                )
                tx.update(
                    postRef,
                    mapOf(
                        "viewCount" to (currentViews + 1L),
                        "updatedAt" to now
                    )
                )
                true
            }.await()

            Result.success(recorded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "recordPostView failed for $postId: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun addCommentOrReply(
        post: CommunityPost,
        author: UserEntity,
        text: String,
        replyToComment: CommunityComment? = null,
        cachedUsers: List<UserEntity>
    ): Result<CommunityComment> = withContext(Dispatchers.IO) {
        val authUid = getAuthUid()
            ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(author.googleEmail, "comment")))
        val db = getDb()
            ?: return@withContext Result.failure(Exception("Community service unavailable."))

        val cleanText = text.trim()
        if (cleanText.isBlank()) {
            return@withContext Result.failure(Exception("Write a comment before posting."))
        }
        if (cleanText.length > 2000) {
            return@withContext Result.failure(Exception("Comment is too long (max 2,000 characters)."))
        }

        try {
            val now = System.currentTimeMillis()
            val commentId = "cmt_${now}_${UUID.randomUUID().toString().take(8)}"
            val hashtagPairs = CommunityParser.extractHashtagPairs(cleanText, 10)
            val hashtagsLower = hashtagPairs.map { it.first }
            val mentionedUsers = resolveVerifiedMentionsWithRemoteFallback(cleanText, cachedUsers).take(10)
            val mentionUids = mentionedUsers.map { it.userId }.distinct()
            val mentionUsernames = mentionedUsers.map { it.username.trim().lowercase() }.distinct()

            val postRef = db.collection(COLLECTION_POSTS).document(post.id)
            val commentRef = postRef.collection(SUBCOLLECTION_COMMENTS).document(commentId)

            val authorName = author.displayName.ifBlank { author.username }.ifBlank { "Leno Member" }.take(100)
            val authorUsername = author.username.ifBlank { authUid }.take(64)
            val authorRole = CommunityParser.resolveAuthorRole(author)

            val commentMap = hashMapOf<String, Any?>(
                "postId" to post.id,
                "authorId" to authUid,
                "authorName" to authorName,
                "authorUsername" to authorUsername,
                "authorAvatarUrl" to author.avatarUrl,
                "authorRole" to authorRole,
                "authorIsVerified" to author.hasVerifiedBadge,
                "authorIsOfficial" to author.hasGoldBadge,
                "text" to cleanText,
                "hashtags" to hashtagsLower,
                "mentionUids" to mentionUids,
                "mentionUsernames" to mentionUsernames,
                "replyToCommentId" to replyToComment?.id,
                "replyToAuthorId" to replyToComment?.authorId,
                "replyToAuthorName" to replyToComment?.authorName,
                "createdAt" to now,
                "updatedAt" to now
            )

            db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                if (!postSnap.exists()) throw IllegalStateException("Post no longer exists")
                val currentCount = (postSnap.getLong("commentCount") ?: 0L).coerceAtLeast(0L)
                tx.set(commentRef, commentMap)
                tx.update(
                    postRef,
                    mapOf(
                        "commentCount" to (currentCount + 1L),
                        "updatedAt" to now
                    )
                )
            }.await()

            upsertHashtags(db, hashtagPairs, now)

            val created = CommunityComment(
                id = commentId,
                postId = post.id,
                authorId = authUid,
                authorName = authorName,
                authorUsername = authorUsername,
                authorAvatarUrl = author.avatarUrl,
                authorRole = authorRole,
                authorIsVerified = author.hasVerifiedBadge,
                authorIsOfficial = author.hasGoldBadge,
                text = cleanText,
                hashtags = hashtagsLower,
                mentionUids = mentionUids,
                mentionUsernames = mentionUsernames,
                replyToCommentId = replyToComment?.id,
                replyToAuthorId = replyToComment?.authorId,
                replyToAuthorName = replyToComment?.authorName,
                createdAt = now,
                updatedAt = now
            )

            val preview = cleanText.take(80)
            val alreadyNotified = mutableSetOf(authUid)

            // 1. Reply notification to parent comment author
            if (replyToComment != null && replyToComment.authorId.isNotBlank() && replyToComment.authorId !in alreadyNotified) {
                alreadyNotified.add(replyToComment.authorId)
                dispatchCommunityNotification(
                    recipientId = replyToComment.authorId,
                    sender = author,
                    senderUid = authUid,
                    title = "$authorName replied to your comment",
                    body = "\"$preview\"",
                    type = CommunityNotificationType.REPLY,
                    postId = post.id
                )
            }

            // 2. Comment notification to post author
            if (post.authorId.isNotBlank() && post.authorId !in alreadyNotified) {
                alreadyNotified.add(post.authorId)
                dispatchCommunityNotification(
                    recipientId = post.authorId,
                    sender = author,
                    senderUid = authUid,
                    title = "$authorName commented on your post",
                    body = "\"$preview\"",
                    type = CommunityNotificationType.COMMENT,
                    postId = post.id
                )
            }

            // 3. Mention notifications to mentioned registered users
            mentionedUsers
                .filter { it.userId !in alreadyNotified }
                .forEach { target ->
                    alreadyNotified.add(target.userId)
                    dispatchCommunityNotification(
                        recipientId = target.userId,
                        sender = author,
                        senderUid = authUid,
                        title = "$authorName mentioned you in a comment",
                        body = "\"$preview\"",
                        type = CommunityNotificationType.MENTION,
                        postId = post.id
                    )
                }

            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "addCommentOrReply failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not post comment."))
        }
    }

    suspend fun deleteComment(
        postId: String,
        commentId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (postId.isBlank() || commentId.isBlank() || !isFirestoreReady()) {
            return@withContext Result.failure(Exception("Cannot delete comment offline."))
        }
        val db = getDb() ?: return@withContext Result.failure(Exception("Community service unavailable."))
        try {
            val now = System.currentTimeMillis()
            val postRef = db.collection(COLLECTION_POSTS).document(postId)
            val commentRef = postRef.collection(SUBCOLLECTION_COMMENTS).document(commentId)
            db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                val commentSnap = tx.get(commentRef)
                if (commentSnap.exists()) {
                    tx.delete(commentRef)
                    if (postSnap.exists()) {
                        val currentCount = (postSnap.getLong("commentCount") ?: 0L).coerceAtLeast(0L)
                        tx.update(
                            postRef,
                            mapOf(
                                "commentCount" to (currentCount - 1L).coerceAtLeast(0L),
                                "updatedAt" to now
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "deleteComment failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun deletePost(
        post: CommunityPost,
        requesterId: String,
        isAdmin: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val authUid = getAuthUid()
            ?: return@withContext Result.failure(Exception("Sign in with Google to delete posts."))
        if (post.authorId != authUid && post.authorId != requesterId && !isAdmin) {
            return@withContext Result.failure(Exception("You can only delete your own posts."))
        }
        val db = getDb() ?: return@withContext Result.failure(Exception("Community service unavailable."))

        try {
            val postRef = db.collection(COLLECTION_POSTS).document(post.id)
            postRef.delete().await()

            val now = System.currentTimeMillis()
            for (tagLower in post.hashtags.distinct()) {
                try {
                    val tagRef = db.collection(COLLECTION_HASHTAGS).document(tagLower)
                    db.runTransaction { tx ->
                        val snap = tx.get(tagRef)
                        if (snap.exists()) {
                            val current = snap.getLong("postCount") ?: 1L
                            val next = (current - 1L).coerceAtLeast(0L)
                            tx.update(
                                tagRef,
                                mapOf(
                                    "postCount" to next,
                                    "updatedAt" to now
                                )
                            )
                        }
                    }.await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "deletePost failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Failed to delete post."))
        }
    }

    suspend fun reportPost(
        post: CommunityPost,
        reporter: UserEntity,
        reason: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val authUid = getAuthUid()
            ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(reporter.googleEmail, "submit a report")))
        val db = getDb() ?: return@withContext Result.failure(Exception("Community service unavailable."))
        val cleanReason = reason.trim().take(500)
        if (cleanReason.length < 2) {
            return@withContext Result.failure(Exception("Please provide a brief reason for your report."))
        }
        try {
            val now = System.currentTimeMillis()
            val reportId = "${post.id}_${authUid}"
            val reportRef = db.collection(COLLECTION_REPORTS).document(reportId)
            val existing = reportRef.get().await()
            if (existing.exists()) {
                return@withContext Result.success(Unit)
            }
            val reportMap = hashMapOf<String, Any>(
                "postId" to post.id,
                "postAuthorId" to post.authorId,
                "postTextPreview" to post.text.trim().take(160),
                "reporterId" to authUid,
                "reporterName" to reporter.displayName.ifBlank { reporter.username }.ifBlank { "Leno Member" },
                "reason" to cleanReason,
                "status" to "OPEN",
                "createdAt" to now
            )
            val postRef = db.collection(COLLECTION_POSTS).document(post.id)
            db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                tx.set(reportRef, reportMap)
                if (postSnap.exists()) {
                    val count = (postSnap.getLong("reportCount") ?: 0L).coerceAtLeast(0L)
                    tx.update(
                        postRef,
                        mapOf(
                            "reportCount" to (count + 1L),
                            "updatedAt" to now
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "reportPost failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not submit report."))
        }
    }

    fun listenToOpenReports(
        onUpdate: (List<CommunityReport>) -> Unit
    ): ListenerRegistration? {
        if (!isFirestoreReady()) return null
        val db = getDb() ?: return null
        return try {
            db.collection(COLLECTION_REPORTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener(LenoApplication.firestoreCallbackExecutor) { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "listenToOpenReports notice: ${error.message}")
                        return@addSnapshotListener
                    }
                    val reports = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            doc.toObject(CommunityReport::class.java)?.copy(id = doc.id)
                        } catch (_: Exception) {
                            null
                        }
                    }.orEmpty()
                    onUpdate(reports)
                }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun resolveReport(
        report: CommunityReport,
        dismissOnly: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isFirestoreReady()) return@withContext Result.failure(Exception("Offline"))
        val db = getDb() ?: return@withContext Result.failure(Exception("Unavailable"))
        try {
            val newStatus = if (dismissOnly) "DISMISSED" else "REMOVED"
            db.collection(COLLECTION_REPORTS).document(report.id)
                .set(mapOf("status" to newStatus), SetOptions.merge())
                .await()
            if (!dismissOnly && report.postId.isNotBlank()) {
                try {
                    if (report.postId.startsWith("school:")) {
                        val schoolId = report.postId.removePrefix("school:").trim()
                        if (schoolId.isNotBlank()) {
                            db.collection(SchoolService.COLLECTION_SCHOOLS).document(schoolId).delete().await()
                        }
                    } else {
                        db.collection(COLLECTION_POSTS).document(report.postId).delete().await()
                    }
                } catch (_: Exception) {
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun upsertHashtags(
        db: FirebaseFirestore,
        hashtagPairs: List<Pair<String, String>>,
        now: Long
    ) {
        for ((tagLower, displayTag) in hashtagPairs) {
            if (tagLower.isBlank()) continue
            try {
                val ref = db.collection(COLLECTION_HASHTAGS).document(tagLower)
                db.runTransaction { tx ->
                    val snap = tx.get(ref)
                    if (snap.exists()) {
                        val currentCount = (snap.getLong("postCount") ?: 0L).coerceAtLeast(0L)
                        tx.update(
                            ref,
                            mapOf(
                                "postCount" to (currentCount + 1L),
                                "lastUsedAt" to now,
                                "updatedAt" to now
                            )
                        )
                    } else {
                        tx.set(
                            ref,
                            mapOf(
                                "tagLower" to tagLower,
                                "displayTag" to displayTag,
                                "postCount" to 1L,
                                "lastUsedAt" to now,
                                "updatedAt" to now
                            )
                        )
                    }
                }.await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "upsertHashtags notice for #$tagLower: ${e.message}")
            }
        }
    }

    private suspend fun dispatchCommunityNotification(
        recipientId: String,
        sender: UserEntity,
        senderUid: String,
        title: String,
        body: String,
        type: String,
        postId: String
    ) {
        if (recipientId.isBlank() || recipientId == senderUid || recipientId == sender.userId) return
        try {
            val notif = NotificationEntity(
                id = "cnotif_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}",
                userId = recipientId,
                senderId = senderUid,
                title = title,
                body = body,
                type = type,
                timestamp = System.currentTimeMillis(),
                isRead = false,
                targetId = postId
            )
            remoteAccountService.saveNotificationToRemote(notif)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "dispatchCommunityNotification notice: ${e.message}")
        }
    }

    fun listenToFollowers(
        userId: String,
        onUpdate: (List<UserFollowRecord>) -> Unit
    ): ListenerRegistration? {
        if (userId.isBlank() || !isFirestoreReady()) return null
        val db = getDb() ?: return null
        return try {
            db.collection(COLLECTION_USER_FOLLOWS)
                .whereEqualTo("followedId", userId)
                .addSnapshotListener(LenoApplication.firestoreCallbackExecutor) { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "listenToFollowers error: ${error.message}")
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            doc.toObject(UserFollowRecord::class.java)?.copy(id = doc.id)
                        } catch (_: Exception) {
                            null
                        }
                    }.orEmpty().sortedByDescending { it.createdAt }
                    onUpdate(list)
                }
        } catch (e: Exception) {
            Log.w(TAG, "listenToFollowers exception: ${e.message}")
            null
        }
    }

    fun listenToFollowing(
        userId: String,
        onUpdate: (List<UserFollowRecord>) -> Unit
    ): ListenerRegistration? {
        if (userId.isBlank() || !isFirestoreReady()) return null
        val db = getDb() ?: return null
        return try {
            db.collection(COLLECTION_USER_FOLLOWS)
                .whereEqualTo("followerId", userId)
                .addSnapshotListener(LenoApplication.firestoreCallbackExecutor) { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "listenToFollowing error: ${error.message}")
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            doc.toObject(UserFollowRecord::class.java)?.copy(id = doc.id)
                        } catch (_: Exception) {
                            null
                        }
                    }.orEmpty().sortedByDescending { it.createdAt }
                    onUpdate(list)
                }
        } catch (e: Exception) {
            Log.w(TAG, "listenToFollowing exception: ${e.message}")
            null
        }
    }

    suspend fun toggleFollow(
        currentUser: UserEntity,
        targetUser: UserEntity
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val authUid = getAuthUid()
            ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(currentUser.googleEmail, "follow people on Leno")))
        val targetId = targetUser.userId.trim()
        if (targetId.isBlank()) {
            return@withContext Result.failure(Exception("Invalid user profile."))
        }
        if (authUid == targetId || currentUser.userId == targetId) {
            return@withContext Result.failure(Exception("You cannot follow yourself."))
        }
        val db = getDb()
            ?: return@withContext Result.failure(Exception("Follow service unavailable."))

        try {
            val now = System.currentTimeMillis()
            val followDocId = buildFollowDocId(authUid, targetId)
            val followRef = db.collection(COLLECTION_USER_FOLLOWS).document(followDocId)

            val followerName = currentUser.displayName.ifBlank { currentUser.username }.ifBlank { "Leno Member" }.take(100)
            val followerUsername = currentUser.username.ifBlank { authUid }.take(64)
            val followedName = targetUser.displayName.ifBlank { targetUser.username }.ifBlank { "Leno Member" }.take(100)
            val followedUsername = targetUser.username.ifBlank { targetId }.take(64)

            val safeFollowerAvatar = if (currentUser.avatarUrl.startsWith("data:") || currentUser.avatarUrl.length > 1000) "" else currentUser.avatarUrl
            val safeFollowedAvatar = if (targetUser.avatarUrl.startsWith("data:") || targetUser.avatarUrl.length > 1000) "" else targetUser.avatarUrl

            val payload = hashMapOf<String, Any>(
                "followerId" to authUid,
                "followedId" to targetId,
                "followerName" to followerName,
                "followerUsername" to followerUsername,
                "followerAvatarUrl" to safeFollowerAvatar,
                "followerRole" to CommunityParser.resolveAuthorRole(currentUser),
                "followerIsVerified" to currentUser.hasVerifiedBadge,
                "followedName" to followedName,
                "followedUsername" to followedUsername,
                "followedAvatarUrl" to safeFollowedAvatar,
                "followedRole" to CommunityParser.resolveAuthorRole(targetUser),
                "followedIsVerified" to targetUser.hasVerifiedBadge,
                "createdAt" to now
            )

            val nowFollowing = db.runTransaction { tx ->
                val snap = tx.get(followRef)
                if (snap.exists()) {
                    tx.delete(followRef)
                    false
                } else {
                    tx.set(followRef, payload)
                    true
                }
            }.await()

            if (nowFollowing) {
                dispatchCommunityNotification(
                    recipientId = targetId,
                    sender = currentUser,
                    senderUid = authUid,
                    title = "$followerName started following you",
                    body = "@$followerUsername is now following your Leno profile.",
                    type = CommunityNotificationType.FOLLOW,
                    postId = authUid
                )
            }

            Result.success(nowFollowing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "toggleFollow failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not update follow status."))
        }
    }
}
