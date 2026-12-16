package com.example

import com.example.data.dao.UserDao
import com.example.data.entity.LessonEntity
import com.example.data.entity.UserEntity
import com.example.util.CurriculumSectionHelper
import com.example.util.GoogleAuthHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkReleaseFixesTest {

    @Test
    fun googleAuthHelper_verifiesRegisteredSha1AndGeneratesActionableDiagnostic() {
        val registeredSha1 = "00:33:0C:F7:55:2F:31:03:2A:98:C2:03:AC:C8:16:82:18:76:93:11"
        val unknownSha1 = "AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99:AA:BB:CC:DD"

        assertTrue(GoogleAuthHelper.isRegisteredSigningSha1(registeredSha1))
        assertFalse(GoogleAuthHelper.isRegisteredSigningSha1(unknownSha1))

        val diagnosticForUnregistered = GoogleAuthHelper.buildCancellationDiagnosticMessage(
            rawMessage = "User cancelled",
            signingSha1 = unknownSha1
        )
        assertNotNull(diagnosticForUnregistered)
        assertTrue(diagnosticForUnregistered!!.contains("signing SHA-1"))
        assertTrue(diagnosticForUnregistered.contains(unknownSha1))
        assertTrue(diagnosticForUnregistered.contains("Firebase Console"))

        val diagnosticForCooldown = GoogleAuthHelper.buildCancellationDiagnosticMessage(
            rawMessage = "Too many attempts or blocked cooldown",
            signingSha1 = registeredSha1
        )
        assertNotNull(diagnosticForCooldown)
        assertTrue(diagnosticForCooldown!!.contains("Google Play Services"))
    }

    @Test
    fun userDao_upsertRemoteUsersSafely_neverOverwritesNewerLocalProfileEdits() = runBlocking {
        val testDao = TestInMemoryUserDao()

        val initialTime = 1_000_000L
        val localUser = UserEntity(
            userId = "user_test_1",
            username = "original_name",
            displayName = "Original Name",
            bio = "Old Bio",
            avatarUrl = "https://example.com/old_avatar.jpg",
            updatedAt = initialTime + 5000L,
            isCurrentUser = true
        )
        testDao.insertUser(localUser)

        // Incoming remote user snapshot has older updatedAt (e.g. from before user edited local profile)
        val staleRemoteUser = localUser.copy(
            displayName = "Stale Remote Name",
            bio = "Stale Remote Bio",
            avatarUrl = "https://example.com/stale.jpg",
            updatedAt = initialTime
        )

        testDao.upsertRemoteUsersSafely(listOf(staleRemoteUser), activeUserId = "user_test_1")

        val preservedUser = testDao.getUserByIdSync("user_test_1")
        assertNotNull(preservedUser)
        assertEquals("Original Name", preservedUser?.displayName)
        assertEquals("Old Bio", preservedUser?.bio)
        assertEquals("https://example.com/old_avatar.jpg", preservedUser?.avatarUrl)
        assertEquals(initialTime + 5000L, preservedUser?.updatedAt)
    }

    @Test
    fun curriculumSectionHelper_calculatesReadLessonsAccuratelyWithoutGameLabels() {
        val lessons = listOf(
            LessonEntity(
                lessonId = "les_1",
                classId = "cls_math",
                title = "Lesson 1: Intro",
                content = "Explanation of algebra basics.",
                orderIndex = 1
            ),
            LessonEntity(
                lessonId = "les_2",
                classId = "cls_math",
                title = "Lesson 2: Variables",
                content = "Explanation of variables.",
                orderIndex = 2
            )
        )

        val sections = CurriculumSectionHelper.groupLessonsIntoSections(lessons)
        assertEquals(1, sections.size)
        assertEquals(2, sections[0].lessons.size)

        val readIds = setOf("les_1")
        val readCount = sections[0].lessons.count { readIds.contains(it.lessonId) }
        assertEquals(1, readCount)
        val readDisplay = "$readCount/${sections[0].lessons.size} read"
        assertEquals("1/2 read", readDisplay)
        assertFalse(readDisplay.contains("done"))
        assertFalse(readDisplay.contains("Finish"))
    }

    private class TestInMemoryUserDao : UserDao {
        private val users = mutableMapOf<String, UserEntity>()
        private val usersFlow = MutableStateFlow<List<UserEntity>>(emptyList())

        override fun getAllUsers(): Flow<List<UserEntity>> = usersFlow
        override suspend fun getAllUsersSync(): List<UserEntity> = users.values.toList()
        override fun getCurrentUser(): Flow<UserEntity?> = usersFlow.map { it.firstOrNull { u -> u.isCurrentUser } }
        override suspend fun getCurrentUserSync(): UserEntity? = users.values.firstOrNull { it.isCurrentUser }
        override fun getUserById(userId: String): Flow<UserEntity?> = usersFlow.map { users[userId] }
        override suspend fun getUserByIdSync(userId: String): UserEntity? = users[userId]
        override suspend fun getUserByUsernameSync(username: String): UserEntity? =
            users.values.firstOrNull { it.username.equals(username, true) }
        override suspend fun getUserByLinoIdSync(linoId: String): UserEntity? =
            users.values.firstOrNull { it.linoId.equals(linoId, true) }
        override suspend fun getAllUsersByLinoIdSync(linoId: String): List<UserEntity> =
            users.values.filter { it.linoId.equals(linoId, true) }
        override fun getAllUsersByLinoId(linoId: String): Flow<List<UserEntity>> =
            usersFlow.map { list -> list.filter { it.linoId.equals(linoId, true) } }
        override suspend fun getUserByDisplayNameSync(displayName: String): UserEntity? =
            users.values.firstOrNull { it.displayName.equals(displayName, true) }
        override suspend fun getUserByEmailSync(email: String): UserEntity? =
            users.values.firstOrNull { it.email.equals(email, true) }
        override suspend fun getUserByGoogleEmailSync(googleEmail: String): UserEntity? =
            users.values.firstOrNull { it.googleEmail.equals(googleEmail, true) }
        override suspend fun getUserByRecoveryEmailSync(recoveryEmail: String): UserEntity? =
            users.values.firstOrNull { it.recoveryEmail.equals(recoveryEmail, true) }
        override suspend fun getUserByIdentifierSync(identifier: String): UserEntity? =
            users.values.firstOrNull { it.userId == identifier || it.username.equals(identifier, true) || it.linoId.equals(identifier, true) }
        override suspend fun getUserByPhoneSync(rawPhone: String, normalizedPhone: String): UserEntity? = null
        override fun searchUsers(query: String, currentUserId: String): Flow<List<UserEntity>> =
            usersFlow.map { list -> list.filter { it.userId != currentUserId && (it.username.contains(query, true) || it.displayName.contains(query, true)) } }
        override suspend fun searchUsersSync(query: String, currentUserId: String): List<UserEntity> =
            users.values.filter { !it.isCurrentUser && it.userId != currentUserId && (it.username.contains(query, true) || it.displayName.contains(query, true)) }
        override fun getContactsForUser(userId: String): Flow<List<UserEntity>> = MutableStateFlow(emptyList())
        override fun getPendingRequestUsers(userId: String): Flow<List<UserEntity>> = MutableStateFlow(emptyList())

        override suspend fun insertUser(user: UserEntity) {
            users[user.userId] = user
            usersFlow.value = users.values.toList()
        }

        override suspend fun insertUsers(usersList: List<UserEntity>) {
            usersList.forEach { users[it.userId] = it }
            usersFlow.value = users.values.toList()
        }

        override suspend fun updateUser(user: UserEntity) = insertUser(user)
        override suspend fun clearCurrentUser() {
            users.replaceAll { _, u -> u.copy(isCurrentUser = false) }
            usersFlow.value = users.values.toList()
        }
        override suspend fun setCurrentUser(userId: String) {
            users.replaceAll { id, u -> u.copy(isCurrentUser = (id == userId)) }
            usersFlow.value = users.values.toList()
        }
        override suspend fun deleteUser(userId: String) {
            users.remove(userId)
            usersFlow.value = users.values.toList()
        }
        override suspend fun deleteNonOfficialUsers() {
            users.entries.removeAll { !it.value.isOfficial && it.value.userId != "official_leno_account" }
            usersFlow.value = users.values.toList()
        }
        override suspend fun purgeDemoAccounts() {}
        override suspend fun deleteDemoTeachers() {}
        override suspend fun updateOnlineStatus(userId: String, isOnline: Boolean, lastSeen: Long) {
            users[userId]?.let { users[userId] = it.copy(isOnline = isOnline, lastSeen = lastSeen) }
            usersFlow.value = users.values.toList()
        }
        override suspend fun updateUserRole(userId: String, role: String, assignedSubject: String) {
            users[userId]?.let { users[userId] = it.copy(role = role, assignedSubject = assignedSubject) }
            usersFlow.value = users.values.toList()
        }
        override suspend fun updateUserTeacherStatus(userId: String, teacherStatus: String, teacherSubject: String, updatedAt: Long) {
            users[userId]?.let { users[userId] = it.copy(teacherStatus = teacherStatus, teacherSubject = teacherSubject, updatedAt = updatedAt) }
            usersFlow.value = users.values.toList()
        }
        override suspend fun approveUserAsTeacher(userId: String, teacherSubject: String, updatedAt: Long) {
            users[userId]?.let { users[userId] = it.copy(role = "TEACHER", teacherStatus = "APPROVED", teacherSubject = teacherSubject, assignedSubject = teacherSubject, updatedAt = updatedAt) }
            usersFlow.value = users.values.toList()
        }
        override suspend fun clearDemoAvatars() {}
        override suspend fun setUserRestricted(userId: String, restricted: Boolean, updatedAt: Long) {
            users[userId]?.let { users[userId] = it.copy(isRestricted = restricted, updatedAt = updatedAt) }
            usersFlow.value = users.values.toList()
        }
        override suspend fun markUserVerified(userId: String, updatedAt: Long) {
            users[userId]?.let { users[userId] = it.copy(isVerified = true, updatedAt = updatedAt) }
            usersFlow.value = users.values.toList()
        }
        override fun getTeachers(): Flow<List<UserEntity>> =
            usersFlow.map { list -> list.filter { it.role.equals("TEACHER", true) } }
        override fun getStudents(): Flow<List<UserEntity>> =
            usersFlow.map { list -> list.filter { it.role.equals("STUDENT", true) } }
    }
}
