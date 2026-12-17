package com.example.data.service

import android.util.Log
import com.example.LenoApplication
import com.example.data.entity.UserEntity
import com.example.data.model.School
import com.example.data.model.SchoolComment
import com.example.data.model.SchoolPost
import com.example.data.model.SchoolShareHelper
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

open class SchoolService(
    private val remoteAccountService: RemoteAccountService
) {
    companion object {
        private const val TAG = "SchoolService"
        const val COLLECTION_SCHOOLS = "schools"
        const val COLLECTION_SCHOOL_FOLLOWS = "school_follows"
        const val SUBCOLLECTION_POSTS = "posts"
        const val SUBCOLLECTION_LIKES = "likes"
        const val SUBCOLLECTION_COMMENTS = "comments"
        const val COLLECTION_REPORTS = "community_reports"

        fun buildSchoolFollowDocId(userId: String, schoolId: String): String {
            return "${userId.trim()}_${schoolId.trim()}"
        }
    }

    // In-memory store used strictly when running JVM unit tests (isRunningInTestMode == true)
    private val testSchools = ConcurrentHashMap<String, School>()
    private val testFollows = ConcurrentHashMap<String, MutableSet<String>>() // userId -> Set<schoolId>
    private val testPosts = ConcurrentHashMap<String, MutableList<SchoolPost>>() // schoolId -> List<SchoolPost>
    private val testLikes = ConcurrentHashMap<String, MutableSet<String>>() // "$schoolId/$postId" -> Set<userId>
    private val testComments = ConcurrentHashMap<String, MutableList<SchoolComment>>() // "$schoolId/$postId" -> List<SchoolComment>
    private val testReports = ConcurrentHashMap<String, Map<String, Any>>() // reportId -> payload

    private fun getDb(): FirebaseFirestore? = remoteAccountService.getFirestoreSafe()

    private fun getAuthUid(): String? = remoteAccountService.getAuthUid()

    private fun isFirestoreReady(): Boolean {
        return !remoteAccountService.isRunningInTestMode() &&
            remoteAccountService.isFirestoreAvailable() &&
            getAuthUid() != null
    }

    private fun parseSchool(doc: DocumentSnapshot): School? {
        if (!doc.exists()) return null
        val schoolId = (doc.getString("schoolId") ?: doc.id).trim()
        val name = (doc.getString("name") ?: "").trim()
        if (schoolId.isBlank() || name.isBlank()) return null
        @Suppress("UNCHECKED_CAST")
        val rawTeachers = doc.get("teacherIds") as? List<*>
        val teacherIds = rawTeachers?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotBlank) }?.distinct().orEmpty()
        return School(
            schoolId = schoolId,
            schoolCode = (doc.getString("schoolCode") ?: SchoolShareHelper.formatSchoolCode(schoolId)).trim(),
            name = name,
            description = doc.getString("description") ?: "",
            category = doc.getString("category") ?: "",
            stateLocation = doc.getString("stateLocation") ?: "",
            city = doc.getString("city") ?: "",
            avatarUrl = doc.getString("avatarUrl") ?: "",
            ownerId = doc.getString("ownerId") ?: "",
            ownerName = doc.getString("ownerName") ?: "",
            ownerUsername = doc.getString("ownerUsername") ?: "",
            teacherIds = teacherIds,
            pinnedNotice = doc.getString("pinnedNotice") ?: "",
            isVerified = doc.getBoolean("isVerified") ?: false,
            followerCount = (doc.getLong("followerCount") ?: 0L).coerceAtLeast(0L),
            postCount = (doc.getLong("postCount") ?: 0L).coerceAtLeast(0L),
            createdAt = doc.getLong("createdAt") ?: 0L,
            updatedAt = doc.getLong("updatedAt") ?: 0L
        )
    }

    private fun parseSchoolPost(doc: DocumentSnapshot, fallbackSchoolId: String): SchoolPost? {
        if (!doc.exists()) return null
        return SchoolPost(
            id = doc.id,
            schoolId = doc.getString("schoolId") ?: fallbackSchoolId,
            authorId = doc.getString("authorId") ?: "",
            authorName = doc.getString("authorName") ?: "",
            authorUsername = doc.getString("authorUsername") ?: "",
            authorAvatarUrl = doc.getString("authorAvatarUrl") ?: "",
            authorRole = doc.getString("authorRole") ?: "Teacher",
            text = doc.getString("text") ?: "",
            imageUrl = doc.getString("imageUrl") ?: "",
            likeCount = (doc.getLong("likeCount") ?: 0L).coerceAtLeast(0L),
            commentCount = (doc.getLong("commentCount") ?: 0L).coerceAtLeast(0L),
            createdAt = doc.getLong("createdAt") ?: 0L,
            updatedAt = doc.getLong("updatedAt") ?: 0L
        )
    }

    private fun parseSchoolComment(doc: DocumentSnapshot, fallbackSchoolId: String, fallbackPostId: String): SchoolComment? {
        if (!doc.exists()) return null
        return SchoolComment(
            id = doc.id,
            schoolId = doc.getString("schoolId") ?: fallbackSchoolId,
            postId = doc.getString("postId") ?: fallbackPostId,
            authorId = doc.getString("authorId") ?: "",
            authorName = doc.getString("authorName") ?: "",
            authorUsername = doc.getString("authorUsername") ?: "",
            authorAvatarUrl = doc.getString("authorAvatarUrl") ?: "",
            authorRole = doc.getString("authorRole") ?: "Student",
            text = doc.getString("text") ?: "",
            createdAt = doc.getLong("createdAt") ?: 0L,
            updatedAt = doc.getLong("updatedAt") ?: 0L
        )
    }

    fun listenToSchools(
        limit: Long = 100L,
        onUpdate: (List<School>) -> Unit,
        onError: (String) -> Unit = {}
    ): ListenerRegistration? {
        if (remoteAccountService.isRunningInTestMode()) {
            onUpdate(testSchools.values.sortedByDescending { it.followerCount }.take(limit.toInt()))
            return null
        }
        if (!isFirestoreReady()) return null
        val db = getDb() ?: return null
        return try {
            db.collection(COLLECTION_SCHOOLS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .addSnapshotListener(LenoApplication.firestoreCallbackExecutor) { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "listenToSchools error: ${error.message}")
                        onError(error.message ?: "Could not load Schools.")
                        return@addSnapshotListener
                    }
                    val schools = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            parseSchool(doc)
                        } catch (e: Exception) {
                            Log.w(TAG, "Failed to parse school ${doc.id}: ${e.message}")
                            null
                        }
                    }.orEmpty()
                    onUpdate(schools)
                }
        } catch (e: Exception) {
            Log.w(TAG, "listenToSchools exception: ${e.message}")
            null
        }
    }

    fun listenToFollowedSchoolIds(
        userId: String,
        onUpdate: (Set<String>) -> Unit
    ): ListenerRegistration? {
        if (userId.isBlank()) {
            onUpdate(emptySet())
            return null
        }
        if (remoteAccountService.isRunningInTestMode()) {
            onUpdate(testFollows[userId]?.toSet().orEmpty())
            return null
        }
        if (!isFirestoreReady()) return null
        val db = getDb() ?: return null
        return try {
            db.collection(COLLECTION_SCHOOL_FOLLOWS)
                .whereEqualTo("userId", userId)
                .addSnapshotListener(LenoApplication.firestoreCallbackExecutor) { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "listenToFollowedSchoolIds error: ${error.message}")
                        return@addSnapshotListener
                    }
                    val ids = snapshot?.documents
                        ?.mapNotNull { it.getString("schoolId")?.takeIf(String::isNotBlank) }
                        ?.toSet()
                        .orEmpty()
                    onUpdate(ids)
                }
        } catch (e: Exception) {
            Log.w(TAG, "listenToFollowedSchoolIds exception: ${e.message}")
            null
        }
    }

    private fun cloudAuthRequiredMessage(linkedGoogleEmail: String?, action: String): String {
        val clean = linkedGoogleEmail?.trim().orEmpty()
        return if (clean.isNotBlank()) {
            "Google ($clean) is connected — tap Resume Sync to $action."
        } else {
            "Connect Google to $action."
        }
    }

    suspend fun createSchool(
        owner: UserEntity,
        name: String,
        description: String,
        category: String,
        stateLocation: String,
        city: String,
        avatarUrl: String = "",
        pinnedNotice: String = ""
    ): Result<School> = withContext(Dispatchers.IO) {
        val cleanName = name.trim().take(120)
        if (cleanName.length < 2) {
            return@withContext Result.failure(Exception("School name must be at least 2 characters."))
        }
        val cleanDescription = description.trim().take(1000)
        val cleanCategory = category.trim().take(60)
        val cleanState = stateLocation.trim().take(60)
        val cleanCity = city.trim().take(80)
        val cleanAvatar = avatarUrl.trim().take(450000)
        val cleanNotice = pinnedNotice.trim().take(500)

        val now = System.currentTimeMillis()
        val schoolId = "sch_${now}_${UUID.randomUUID().toString().replace("-", "").take(6)}"
        val schoolCode = SchoolShareHelper.formatSchoolCode(schoolId)
        val ownerName = owner.displayName.ifBlank { owner.username }.ifBlank { "Leno Educator" }.take(100)
        val ownerUsername = owner.username.ifBlank { owner.userId }.take(64)

        if (remoteAccountService.isRunningInTestMode()) {
            val created = School(
                schoolId = schoolId,
                schoolCode = schoolCode,
                name = cleanName,
                description = cleanDescription,
                category = cleanCategory,
                stateLocation = cleanState,
                city = cleanCity,
                avatarUrl = cleanAvatar,
                ownerId = owner.userId,
                ownerName = ownerName,
                ownerUsername = ownerUsername,
                teacherIds = emptyList(),
                pinnedNotice = cleanNotice,
                isVerified = false,
                followerCount = 0L,
                postCount = 0L,
                createdAt = now,
                updatedAt = now
            )
            testSchools[schoolId] = created
            return@withContext Result.success(created)
        }

        val authUid = getAuthUid()
            ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(owner.googleEmail, "create a school")))
        val db = getDb()
            ?: return@withContext Result.failure(Exception("Schools service unavailable."))

        try {
            val payload = hashMapOf<String, Any>(
                "schoolId" to schoolId,
                "schoolCode" to schoolCode,
                "name" to cleanName,
                "description" to cleanDescription,
                "category" to cleanCategory,
                "stateLocation" to cleanState,
                "city" to cleanCity,
                "avatarUrl" to cleanAvatar,
                "ownerId" to authUid,
                "ownerName" to ownerName,
                "ownerUsername" to ownerUsername,
                "teacherIds" to emptyList<String>(),
                "pinnedNotice" to cleanNotice,
                "isVerified" to false,
                "followerCount" to 0L,
                "postCount" to 0L,
                "createdAt" to now,
                "updatedAt" to now
            )
            db.collection(COLLECTION_SCHOOLS).document(schoolId).set(payload).await()
            val created = School(
                schoolId = schoolId,
                schoolCode = schoolCode,
                name = cleanName,
                description = cleanDescription,
                category = cleanCategory,
                stateLocation = cleanState,
                city = cleanCity,
                avatarUrl = cleanAvatar,
                ownerId = authUid,
                ownerName = ownerName,
                ownerUsername = ownerUsername,
                teacherIds = emptyList(),
                pinnedNotice = cleanNotice,
                isVerified = false,
                followerCount = 0L,
                postCount = 0L,
                createdAt = now,
                updatedAt = now
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "createSchool failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not create school."))
        }
    }

    suspend fun updateSchool(
        school: School,
        actorId: String,
        isAdmin: Boolean,
        name: String,
        description: String,
        category: String,
        stateLocation: String,
        city: String,
        avatarUrl: String,
        pinnedNotice: String
    ): Result<School> = withContext(Dispatchers.IO) {
        if (school.ownerId != actorId && !isAdmin) {
            return@withContext Result.failure(Exception("Only the school owner can edit school details."))
        }
        val cleanName = name.trim().take(120)
        if (cleanName.length < 2) {
            return@withContext Result.failure(Exception("School name must be at least 2 characters."))
        }
        val cleanDescription = description.trim().take(1000)
        val cleanCategory = category.trim().take(60)
        val cleanState = stateLocation.trim().take(60)
        val cleanCity = city.trim().take(80)
        val cleanAvatar = avatarUrl.trim().take(450000)
        val cleanNotice = pinnedNotice.trim().take(500)
        val now = System.currentTimeMillis()

        val updatedSchool = school.copy(
            name = cleanName,
            description = cleanDescription,
            category = cleanCategory,
            stateLocation = cleanState,
            city = cleanCity,
            avatarUrl = cleanAvatar,
            pinnedNotice = cleanNotice,
            updatedAt = now
        )

        if (remoteAccountService.isRunningInTestMode()) {
            testSchools[school.schoolId] = updatedSchool
            return@withContext Result.success(updatedSchool)
        }

        val db = getDb() ?: return@withContext Result.failure(Exception("Schools service unavailable."))
        try {
            val updates = hashMapOf<String, Any>(
                "schoolId" to school.schoolId,
                "schoolCode" to school.schoolCode.ifBlank { SchoolShareHelper.formatSchoolCode(school.schoolId) },
                "name" to cleanName,
                "description" to cleanDescription,
                "category" to cleanCategory,
                "stateLocation" to cleanState,
                "city" to cleanCity,
                "avatarUrl" to cleanAvatar,
                "ownerId" to school.ownerId,
                "ownerName" to school.ownerName,
                "ownerUsername" to school.ownerUsername,
                "teacherIds" to school.teacherIds.distinct().take(50),
                "pinnedNotice" to cleanNotice,
                "isVerified" to school.isVerified,
                "followerCount" to school.followerCount.coerceAtLeast(0L),
                "postCount" to school.postCount.coerceAtLeast(0L),
                "createdAt" to school.createdAt,
                "updatedAt" to now
            )
            db.collection(COLLECTION_SCHOOLS).document(school.schoolId).set(updates).await()
            Result.success(updatedSchool)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "updateSchool failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not update school."))
        }
    }

    suspend fun updateSchoolTeachers(
        school: School,
        actorId: String,
        isAdmin: Boolean,
        teacherIds: List<String>
    ): Result<School> = withContext(Dispatchers.IO) {
        if (school.ownerId != actorId && !isAdmin) {
            return@withContext Result.failure(Exception("Only the school owner can manage teachers."))
        }
        val sanitized = teacherIds
            .map { it.trim() }
            .filter { it.isNotBlank() && it != school.ownerId }
            .distinct()
            .take(50)
        val now = System.currentTimeMillis()
        val updated = school.copy(teacherIds = sanitized, updatedAt = now)

        if (remoteAccountService.isRunningInTestMode()) {
            testSchools[school.schoolId] = updated
            return@withContext Result.success(updated)
        }

        val db = getDb() ?: return@withContext Result.failure(Exception("Schools service unavailable."))
        try {
            val payload = hashMapOf<String, Any>(
                "schoolId" to school.schoolId,
                "schoolCode" to school.schoolCode.ifBlank { SchoolShareHelper.formatSchoolCode(school.schoolId) },
                "name" to school.name,
                "description" to school.description,
                "category" to school.category,
                "stateLocation" to school.stateLocation,
                "city" to school.city,
                "avatarUrl" to school.avatarUrl,
                "ownerId" to school.ownerId,
                "ownerName" to school.ownerName,
                "ownerUsername" to school.ownerUsername,
                "teacherIds" to sanitized,
                "pinnedNotice" to school.pinnedNotice,
                "isVerified" to school.isVerified,
                "followerCount" to school.followerCount.coerceAtLeast(0L),
                "postCount" to school.postCount.coerceAtLeast(0L),
                "createdAt" to school.createdAt,
                "updatedAt" to now
            )
            db.collection(COLLECTION_SCHOOLS).document(school.schoolId).set(payload).await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "updateSchoolTeachers failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not update teachers."))
        }
    }

    suspend fun deleteSchool(
        school: School,
        actorId: String,
        isAdmin: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (school.ownerId != actorId && !isAdmin) {
            return@withContext Result.failure(Exception("Only the school owner can delete this school."))
        }
        if (remoteAccountService.isRunningInTestMode()) {
            testSchools.remove(school.schoolId)
            testPosts.remove(school.schoolId)
            testFollows.values.forEach { it.remove(school.schoolId) }
            return@withContext Result.success(Unit)
        }
        val db = getDb() ?: return@withContext Result.failure(Exception("Schools service unavailable."))
        try {
            db.collection(COLLECTION_SCHOOLS).document(school.schoolId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "deleteSchool failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not delete school."))
        }
    }

    suspend fun toggleFollowSchool(
        currentUser: UserEntity,
        school: School
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (remoteAccountService.isRunningInTestMode()) {
            val existingSchool = testSchools[school.schoolId] ?: school
            val userSet = testFollows.getOrPut(currentUser.userId) { mutableSetOf() }
            val nowFollowing = if (userSet.contains(school.schoolId)) {
                userSet.remove(school.schoolId)
                testSchools[school.schoolId] = existingSchool.copy(
                    followerCount = (existingSchool.followerCount - 1L).coerceAtLeast(0L)
                )
                false
            } else {
                userSet.add(school.schoolId)
                testSchools[school.schoolId] = existingSchool.copy(
                    followerCount = existingSchool.followerCount + 1L
                )
                true
            }
            return@withContext Result.success(nowFollowing)
        }

        val authUid = getAuthUid()
            ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(currentUser.googleEmail, "follow schools")))
        val db = getDb()
            ?: return@withContext Result.failure(Exception("Schools service unavailable."))

        try {
            val now = System.currentTimeMillis()
            val followDocId = buildSchoolFollowDocId(authUid, school.schoolId)
            val schoolRef = db.collection(COLLECTION_SCHOOLS).document(school.schoolId)
            val followRef = db.collection(COLLECTION_SCHOOL_FOLLOWS).document(followDocId)

            val userName = currentUser.displayName.ifBlank { currentUser.username }.ifBlank { "Leno Member" }.take(100)
            val userUsername = currentUser.username.ifBlank { authUid }.take(64)
            val followPayload = hashMapOf<String, Any>(
                "userId" to authUid,
                "schoolId" to school.schoolId,
                "schoolName" to school.name.take(120).ifBlank { "Leno School" },
                "userName" to userName,
                "userUsername" to userUsername,
                "createdAt" to now
            )

            val nowFollowing = db.runTransaction { tx ->
                val schoolSnap = tx.get(schoolRef)
                if (!schoolSnap.exists()) throw IllegalStateException("School no longer exists")
                val followSnap = tx.get(followRef)
                val currentFollowers = (schoolSnap.getLong("followerCount") ?: 0L).coerceAtLeast(0L)
                if (followSnap.exists()) {
                    tx.delete(followRef)
                    if (currentFollowers > 0L) {
                        tx.update(
                            schoolRef,
                            mapOf(
                                "followerCount" to (currentFollowers - 1L),
                                "updatedAt" to now
                            )
                        )
                    }
                    false
                } else {
                    tx.set(followRef, followPayload)
                    tx.update(
                        schoolRef,
                        mapOf(
                            "followerCount" to (currentFollowers + 1L),
                            "updatedAt" to now
                        )
                    )
                    true
                }
            }.await()

            Result.success(nowFollowing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "toggleFollowSchool failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not update school follow status."))
        }
    }

    fun listenToSchoolPosts(
        schoolId: String,
        limit: Long = 100L,
        onUpdate: (List<SchoolPost>) -> Unit
    ): ListenerRegistration? {
        if (schoolId.isBlank()) {
            onUpdate(emptyList())
            return null
        }
        if (remoteAccountService.isRunningInTestMode()) {
            onUpdate(testPosts[schoolId]?.sortedByDescending { it.createdAt }?.take(limit.toInt()).orEmpty())
            return null
        }
        if (!isFirestoreReady()) return null
        val db = getDb() ?: return null
        return try {
            db.collection(COLLECTION_SCHOOLS)
                .document(schoolId)
                .collection(SUBCOLLECTION_POSTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .addSnapshotListener(LenoApplication.firestoreCallbackExecutor) { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "listenToSchoolPosts error: ${error.message}")
                        return@addSnapshotListener
                    }
                    val posts = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            parseSchoolPost(doc, schoolId)
                        } catch (_: Exception) {
                            null
                        }
                    }.orEmpty()
                    onUpdate(posts)
                }
        } catch (e: Exception) {
            Log.w(TAG, "listenToSchoolPosts exception: ${e.message}")
            null
        }
    }

    suspend fun createSchoolPost(
        school: School,
        author: UserEntity,
        text: String,
        imageUrl: String = ""
    ): Result<SchoolPost> = withContext(Dispatchers.IO) {
        val cleanText = text.trim().take(4000)
        val cleanImage = imageUrl.trim().take(450000)
        if (cleanText.isBlank() && cleanImage.isBlank()) {
            return@withContext Result.failure(Exception("Write an update or attach a photo to post."))
        }

        val actorId = if (remoteAccountService.isRunningInTestMode()) author.userId else (getAuthUid() ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(author.googleEmail, "post school updates"))))
        val isStaff = school.isStaff(actorId) || author.isAdmin || author.isOwner
        if (!isStaff) {
            return@withContext Result.failure(Exception("Only the school owner or assigned teachers can post updates."))
        }

        val now = System.currentTimeMillis()
        val postId = "spost_${now}_${UUID.randomUUID().toString().take(8)}"
        val authorName = author.displayName.ifBlank { author.username }.ifBlank { "Educator" }.take(100)
        val authorUsername = author.username.ifBlank { actorId }.take(64)
        val authorRole = when {
            school.ownerId == actorId -> "School Owner"
            school.teacherIds.contains(actorId) -> "School Teacher"
            author.isAdmin || author.isOwner -> "Leno Admin"
            else -> "Teacher"
        }

        if (remoteAccountService.isRunningInTestMode()) {
            val created = SchoolPost(
                id = postId,
                schoolId = school.schoolId,
                authorId = actorId,
                authorName = authorName,
                authorUsername = authorUsername,
                authorAvatarUrl = author.avatarUrl,
                authorRole = authorRole,
                text = cleanText,
                imageUrl = cleanImage,
                likeCount = 0L,
                commentCount = 0L,
                createdAt = now,
                updatedAt = now
            )
            testPosts.getOrPut(school.schoolId) { mutableListOf() }.add(0, created)
            testSchools[school.schoolId]?.let { existing ->
                testSchools[school.schoolId] = existing.copy(postCount = existing.postCount + 1L, updatedAt = now)
            }
            return@withContext Result.success(created)
        }

        val db = getDb() ?: return@withContext Result.failure(Exception("Schools service unavailable."))
        try {
            val schoolRef = db.collection(COLLECTION_SCHOOLS).document(school.schoolId)
            val postRef = schoolRef.collection(SUBCOLLECTION_POSTS).document(postId)
            val postMap = hashMapOf<String, Any>(
                "schoolId" to school.schoolId,
                "authorId" to actorId,
                "authorName" to authorName,
                "authorUsername" to authorUsername,
                "authorAvatarUrl" to author.avatarUrl,
                "authorRole" to authorRole,
                "text" to cleanText,
                "imageUrl" to cleanImage,
                "likeCount" to 0L,
                "commentCount" to 0L,
                "createdAt" to now,
                "updatedAt" to now
            )

            db.runTransaction { tx ->
                val schoolSnap = tx.get(schoolRef)
                if (!schoolSnap.exists()) throw IllegalStateException("School no longer exists")
                val currentPosts = (schoolSnap.getLong("postCount") ?: 0L).coerceAtLeast(0L)
                tx.set(postRef, postMap)
                tx.update(
                    schoolRef,
                    mapOf(
                        "postCount" to (currentPosts + 1L),
                        "updatedAt" to now
                    )
                )
            }.await()

            Result.success(
                SchoolPost(
                    id = postId,
                    schoolId = school.schoolId,
                    authorId = actorId,
                    authorName = authorName,
                    authorUsername = authorUsername,
                    authorAvatarUrl = author.avatarUrl,
                    authorRole = authorRole,
                    text = cleanText,
                    imageUrl = cleanImage,
                    likeCount = 0L,
                    commentCount = 0L,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "createSchoolPost failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not publish school update."))
        }
    }

    suspend fun deleteSchoolPost(
        school: School,
        post: SchoolPost,
        actorId: String,
        isAdmin: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (post.authorId != actorId && school.ownerId != actorId && !isAdmin) {
            return@withContext Result.failure(Exception("You don't have permission to delete this update."))
        }
        val now = System.currentTimeMillis()
        if (remoteAccountService.isRunningInTestMode()) {
            testPosts[school.schoolId]?.removeAll { it.id == post.id }
            testSchools[school.schoolId]?.let { existing ->
                testSchools[school.schoolId] = existing.copy(
                    postCount = (existing.postCount - 1L).coerceAtLeast(0L),
                    updatedAt = now
                )
            }
            return@withContext Result.success(Unit)
        }

        val db = getDb() ?: return@withContext Result.failure(Exception("Schools service unavailable."))
        try {
            val schoolRef = db.collection(COLLECTION_SCHOOLS).document(school.schoolId)
            val postRef = schoolRef.collection(SUBCOLLECTION_POSTS).document(post.id)
            db.runTransaction { tx ->
                val schoolSnap = tx.get(schoolRef)
                val postSnap = tx.get(postRef)
                if (postSnap.exists()) {
                    tx.delete(postRef)
                    if (schoolSnap.exists()) {
                        val currentPosts = (schoolSnap.getLong("postCount") ?: 0L).coerceAtLeast(0L)
                        if (currentPosts > 0L) {
                            tx.update(
                                schoolRef,
                                mapOf(
                                    "postCount" to (currentPosts - 1L),
                                    "updatedAt" to now
                                )
                            )
                        }
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "deleteSchoolPost failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not delete update."))
        }
    }

    suspend fun fetchLikedSchoolPostIds(
        userId: String,
        schoolId: String,
        postIds: List<String>
    ): Set<String> = withContext(Dispatchers.IO) {
        if (userId.isBlank() || schoolId.isBlank() || postIds.isEmpty()) return@withContext emptySet()
        if (remoteAccountService.isRunningInTestMode()) {
            return@withContext postIds.filter { pid ->
                testLikes["$schoolId/$pid"]?.contains(userId) == true
            }.toSet()
        }
        if (!isFirestoreReady()) return@withContext emptySet()
        val db = getDb() ?: return@withContext emptySet()
        try {
            val liked = mutableSetOf<String>()
            postIds.distinct().chunked(40).forEach { batch ->
                val batchResults = coroutineScope {
                    batch.map { postId ->
                        async {
                            try {
                                val snap = db.collection(COLLECTION_SCHOOLS)
                                    .document(schoolId)
                                    .collection(SUBCOLLECTION_POSTS)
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

    suspend fun toggleSchoolPostLike(
        schoolId: String,
        post: SchoolPost,
        currentUser: UserEntity
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (remoteAccountService.isRunningInTestMode()) {
            val key = "$schoolId/${post.id}"
            val set = testLikes.getOrPut(key) { mutableSetOf() }
            val nowLiked = if (set.contains(currentUser.userId)) {
                set.remove(currentUser.userId)
                false
            } else {
                set.add(currentUser.userId)
                true
            }
            testPosts[schoolId]?.let { list ->
                val idx = list.indexOfFirst { it.id == post.id }
                if (idx >= 0) {
                    val cur = list[idx]
                    list[idx] = cur.copy(
                        likeCount = (cur.likeCount + if (nowLiked) 1L else -1L).coerceAtLeast(0L)
                    )
                }
            }
            return@withContext Result.success(nowLiked)
        }

        val authUid = getAuthUid()
            ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(currentUser.googleEmail, "like school updates")))
        val db = getDb()
            ?: return@withContext Result.failure(Exception("Schools service unavailable."))

        try {
            val now = System.currentTimeMillis()
            val postRef = db.collection(COLLECTION_SCHOOLS)
                .document(schoolId)
                .collection(SUBCOLLECTION_POSTS)
                .document(post.id)
            val likeRef = postRef.collection(SUBCOLLECTION_LIKES).document(authUid)

            val nowLiked = db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                if (!postSnap.exists()) throw IllegalStateException("Update no longer exists")
                val likeSnap = tx.get(likeRef)
                val currentCount = (postSnap.getLong("likeCount") ?: 0L).coerceAtLeast(0L)
                if (likeSnap.exists()) {
                    tx.delete(likeRef)
                    if (currentCount > 0L) {
                        tx.update(
                            postRef,
                            mapOf(
                                "likeCount" to (currentCount - 1L),
                                "updatedAt" to now
                            )
                        )
                    }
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

            Result.success(nowLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "toggleSchoolPostLike failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not update like."))
        }
    }

    fun listenToSchoolComments(
        schoolId: String,
        postId: String,
        onUpdate: (List<SchoolComment>) -> Unit
    ): ListenerRegistration? {
        if (schoolId.isBlank() || postId.isBlank()) {
            onUpdate(emptyList())
            return null
        }
        if (remoteAccountService.isRunningInTestMode()) {
            onUpdate(testComments["$schoolId/$postId"]?.sortedBy { it.createdAt }.orEmpty())
            return null
        }
        if (!isFirestoreReady()) return null
        val db = getDb() ?: return null
        return try {
            db.collection(COLLECTION_SCHOOLS)
                .document(schoolId)
                .collection(SUBCOLLECTION_POSTS)
                .document(postId)
                .collection(SUBCOLLECTION_COMMENTS)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(200)
                .addSnapshotListener(LenoApplication.firestoreCallbackExecutor) { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "listenToSchoolComments error: ${error.message}")
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            parseSchoolComment(doc, schoolId, postId)
                        } catch (_: Exception) {
                            null
                        }
                    }.orEmpty()
                    onUpdate(list)
                }
        } catch (e: Exception) {
            Log.w(TAG, "listenToSchoolComments exception: ${e.message}")
            null
        }
    }

    suspend fun addSchoolComment(
        school: School,
        post: SchoolPost,
        author: UserEntity,
        text: String
    ): Result<SchoolComment> = withContext(Dispatchers.IO) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) {
            return@withContext Result.failure(Exception("Write a comment before posting."))
        }
        if (cleanText.length > 2000) {
            return@withContext Result.failure(Exception("Comment is too long (max 2,000 characters)."))
        }

        val now = System.currentTimeMillis()
        val commentId = "scmt_${now}_${UUID.randomUUID().toString().take(8)}"
        val actorId = if (remoteAccountService.isRunningInTestMode()) author.userId else (getAuthUid() ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(author.googleEmail, "comment"))))
        val authorName = author.displayName.ifBlank { author.username }.ifBlank { "Leno Member" }.take(100)
        val authorUsername = author.username.ifBlank { actorId }.take(64)
        val authorRole = when {
            school.ownerId == actorId -> "School Owner"
            school.teacherIds.contains(actorId) -> "School Teacher"
            author.isApprovedTeacher -> "Teacher"
            else -> "Student"
        }

        if (remoteAccountService.isRunningInTestMode()) {
            val created = SchoolComment(
                id = commentId,
                schoolId = school.schoolId,
                postId = post.id,
                authorId = actorId,
                authorName = authorName,
                authorUsername = authorUsername,
                authorAvatarUrl = author.avatarUrl,
                authorRole = authorRole,
                text = cleanText,
                createdAt = now,
                updatedAt = now
            )
            testComments.getOrPut("${school.schoolId}/${post.id}") { mutableListOf() }.add(created)
            testPosts[school.schoolId]?.let { list ->
                val idx = list.indexOfFirst { it.id == post.id }
                if (idx >= 0) {
                    val cur = list[idx]
                    list[idx] = cur.copy(commentCount = cur.commentCount + 1L)
                }
            }
            return@withContext Result.success(created)
        }

        val db = getDb() ?: return@withContext Result.failure(Exception("Schools service unavailable."))
        try {
            val postRef = db.collection(COLLECTION_SCHOOLS)
                .document(school.schoolId)
                .collection(SUBCOLLECTION_POSTS)
                .document(post.id)
            val commentRef = postRef.collection(SUBCOLLECTION_COMMENTS).document(commentId)

            val commentMap = hashMapOf<String, Any>(
                "schoolId" to school.schoolId,
                "postId" to post.id,
                "authorId" to actorId,
                "authorName" to authorName,
                "authorUsername" to authorUsername,
                "authorAvatarUrl" to author.avatarUrl,
                "authorRole" to authorRole,
                "text" to cleanText,
                "createdAt" to now,
                "updatedAt" to now
            )

            db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                if (!postSnap.exists()) throw IllegalStateException("Update no longer exists")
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

            Result.success(
                SchoolComment(
                    id = commentId,
                    schoolId = school.schoolId,
                    postId = post.id,
                    authorId = actorId,
                    authorName = authorName,
                    authorUsername = authorUsername,
                    authorAvatarUrl = author.avatarUrl,
                    authorRole = authorRole,
                    text = cleanText,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "addSchoolComment failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not add comment."))
        }
    }

    suspend fun deleteSchoolComment(
        school: School,
        postId: String,
        comment: SchoolComment,
        actorId: String,
        isAdmin: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (comment.authorId != actorId && school.ownerId != actorId && !isAdmin) {
            return@withContext Result.failure(Exception("You cannot delete this comment."))
        }
        val now = System.currentTimeMillis()
        if (remoteAccountService.isRunningInTestMode()) {
            testComments["${school.schoolId}/$postId"]?.removeAll { it.id == comment.id }
            testPosts[school.schoolId]?.let { list ->
                val idx = list.indexOfFirst { it.id == postId }
                if (idx >= 0) {
                    val cur = list[idx]
                    list[idx] = cur.copy(commentCount = (cur.commentCount - 1L).coerceAtLeast(0L))
                }
            }
            return@withContext Result.success(Unit)
        }
        val db = getDb() ?: return@withContext Result.failure(Exception("Schools service unavailable."))
        try {
            val postRef = db.collection(COLLECTION_SCHOOLS)
                .document(school.schoolId)
                .collection(SUBCOLLECTION_POSTS)
                .document(postId)
            val commentRef = postRef.collection(SUBCOLLECTION_COMMENTS).document(comment.id)
            db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                val commentSnap = tx.get(commentRef)
                if (commentSnap.exists()) {
                    tx.delete(commentRef)
                    if (postSnap.exists()) {
                        val currentCount = (postSnap.getLong("commentCount") ?: 0L).coerceAtLeast(0L)
                        if (currentCount > 0L) {
                            tx.update(
                                postRef,
                                mapOf(
                                    "commentCount" to (currentCount - 1L),
                                    "updatedAt" to now
                                )
                            )
                        }
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "deleteSchoolComment failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not delete comment."))
        }
    }

    suspend fun reportSchool(
        school: School,
        reporter: UserEntity,
        reason: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanReason = reason.trim().take(500)
        if (cleanReason.length < 2) {
            return@withContext Result.failure(Exception("Please provide a brief reason for your report."))
        }
        val now = System.currentTimeMillis()
        val code = school.schoolCode.ifBlank { SchoolShareHelper.formatSchoolCode(school.schoolId) }
        val reporterName = reporter.displayName.ifBlank { reporter.username }.ifBlank { "Leno Member" }
        if (remoteAccountService.isRunningInTestMode()) {
            val actorId = reporter.userId.ifBlank { return@withContext Result.failure(Exception("Sign in first.")) }
            val reportId = "school_${school.schoolId}_$actorId"
            testReports[reportId] = mapOf(
                "postId" to "school:${school.schoolId}",
                "postAuthorId" to school.ownerId,
                "postTextPreview" to "[Public School] ${school.name} ($code)",
                "reporterId" to actorId,
                "reporterName" to reporterName,
                "reason" to cleanReason,
                "status" to "OPEN",
                "createdAt" to now
            )
            return@withContext Result.success(Unit)
        }
        val authUid = getAuthUid()
            ?: return@withContext Result.failure(Exception(cloudAuthRequiredMessage(reporter.googleEmail, "report a public school")))
        val db = getDb() ?: return@withContext Result.failure(Exception("Schools service unavailable."))
        try {
            val reportId = "school_${school.schoolId}_$authUid"
            val reportRef = db.collection(COLLECTION_REPORTS).document(reportId)
            val existing = reportRef.get().await()
            if (existing.exists()) {
                return@withContext Result.success(Unit)
            }
            val reportMap = hashMapOf<String, Any>(
                "postId" to "school:${school.schoolId}",
                "postAuthorId" to school.ownerId,
                "postTextPreview" to "[Public School] ${school.name} ($code)",
                "reporterId" to authUid,
                "reporterName" to reporterName,
                "reason" to cleanReason,
                "status" to "OPEN",
                "createdAt" to now
            )
            reportRef.set(reportMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "reportSchool failed: ${e.message}", e)
            Result.failure(Exception(e.message ?: "Could not submit report."))
        }
    }
}
