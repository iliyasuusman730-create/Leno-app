package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY displayName ASC")
    fun getAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users ORDER BY displayName ASC")
    suspend fun getAllUsersSync(): List<UserEntity>

    @Query("SELECT * FROM users WHERE isCurrentUser = 1 LIMIT 1")
    fun getCurrentUser(): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE isCurrentUser = 1 LIMIT 1")
    suspend fun getCurrentUserSync(): UserEntity?

    @Query("SELECT * FROM users WHERE userId = :userId")
    fun getUserById(userId: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE userId = :userId")
    suspend fun getUserByIdSync(userId: String): UserEntity?

    @Query("""
        SELECT * FROM users
        WHERE LOWER(username) = LOWER(:username)
        ORDER BY isCurrentUser DESC,
            (CASE WHEN googleEmail != '' THEN 1 ELSE 0 END) DESC,
            updatedAt DESC
        LIMIT 1
    """)
    suspend fun getUserByUsernameSync(username: String): UserEntity?

    @Query("""
        SELECT * FROM users 
        WHERE UPPER(linoId) = UPPER(:linoId) 
           OR UPPER(linoId) = 'LEN-' || UPPER(:linoId)
           OR UPPER(linoId) = 'LEN' || UPPER(:linoId)
           OR UPPER(REPLACE(linoId, '-', '')) = UPPER(REPLACE(:linoId, '-', ''))
           OR UPPER(REPLACE(REPLACE(linoId, 'LEN-', ''), '-', '')) = UPPER(REPLACE(REPLACE(:linoId, 'LEN-', ''), '-', ''))
           OR linoId LIKE '%' || :linoId || '%'
        ORDER BY isCurrentUser DESC,
            (CASE WHEN googleEmail != '' THEN 1 ELSE 0 END) DESC,
            updatedAt DESC
        LIMIT 1
    """)
    suspend fun getUserByLinoIdSync(linoId: String): UserEntity?

    @Query("""
        SELECT * FROM users 
        WHERE UPPER(linoId) = UPPER(:linoId) 
           OR UPPER(linoId) = 'LEN-' || UPPER(:linoId)
           OR UPPER(linoId) = 'LEN' || UPPER(:linoId)
           OR UPPER(REPLACE(linoId, '-', '')) = UPPER(REPLACE(:linoId, '-', ''))
           OR UPPER(REPLACE(REPLACE(linoId, 'LEN-', ''), '-', '')) = UPPER(REPLACE(REPLACE(:linoId, 'LEN-', ''), '-', ''))
           OR linoId LIKE '%' || :linoId || '%'
    """)
    suspend fun getAllUsersByLinoIdSync(linoId: String): List<UserEntity>

    @Query("""
        SELECT * FROM users 
        WHERE UPPER(linoId) = UPPER(:linoId) 
           OR UPPER(linoId) = 'LEN-' || UPPER(:linoId)
           OR UPPER(linoId) = 'LEN' || UPPER(:linoId)
           OR UPPER(REPLACE(linoId, '-', '')) = UPPER(REPLACE(:linoId, '-', ''))
           OR UPPER(REPLACE(REPLACE(linoId, 'LEN-', ''), '-', '')) = UPPER(REPLACE(REPLACE(:linoId, 'LEN-', ''), '-', ''))
           OR linoId LIKE '%' || :linoId || '%'
    """)
    fun getAllUsersByLinoId(linoId: String): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE LOWER(displayName) = LOWER(:displayName) OR LOWER(displayName) LIKE '%' || LOWER(:displayName) || '%' LIMIT 1")
    suspend fun getUserByDisplayNameSync(displayName: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmailSync(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(googleEmail) = LOWER(:googleEmail) LIMIT 1")
    suspend fun getUserByGoogleEmailSync(googleEmail: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(recoveryEmail) = LOWER(:recoveryEmail) OR LOWER(email) = LOWER(:recoveryEmail) LIMIT 1")
    suspend fun getUserByRecoveryEmailSync(recoveryEmail: String): UserEntity?

    @Query("""
        SELECT * FROM users 
        WHERE LOWER(username) = LOWER(:identifier) 
           OR UPPER(linoId) = UPPER(:identifier) 
           OR UPPER(linoId) = 'LEN-' || UPPER(:identifier)
           OR UPPER(linoId) = 'LEN' || UPPER(:identifier)
           OR UPPER(REPLACE(linoId, '-', '')) = UPPER(REPLACE(:identifier, '-', '')) 
           OR UPPER(REPLACE(REPLACE(linoId, 'LEN-', ''), '-', '')) = UPPER(REPLACE(REPLACE(:identifier, 'LEN-', ''), '-', ''))
           OR LOWER(email) = LOWER(:identifier) 
           OR LOWER(googleEmail) = LOWER(:identifier) 
           OR LOWER(recoveryEmail) = LOWER(:identifier) 
           OR phoneNumber = :identifier 
           OR userId = :identifier
        ORDER BY 
           CASE 
               WHEN LOWER(username) = LOWER(:identifier) THEN 1
               WHEN UPPER(linoId) = UPPER(:identifier) OR UPPER(linoId) = 'LEN-' || UPPER(:identifier) THEN 2
               WHEN LOWER(email) = LOWER(:identifier) OR LOWER(googleEmail) = LOWER(:identifier) THEN 3
               WHEN userId = :identifier THEN 4
               ELSE 5 
           END
        LIMIT 1
    """)
    suspend fun getUserByIdentifierSync(identifier: String): UserEntity?

    @Query("SELECT * FROM users WHERE (normalizedPhoneNumber = :normalizedPhone AND normalizedPhoneNumber != '') OR (phoneNumber = :rawPhone AND phoneNumber != '') OR (normalizedPhoneNumber = :rawPhone AND normalizedPhoneNumber != '') OR (phoneNumber = :normalizedPhone AND phoneNumber != '') OR REPLACE(phoneNumber, ' ', '') = REPLACE(:rawPhone, ' ', '') OR REPLACE(phoneNumber, '-', '') = REPLACE(:rawPhone, '-', '') LIMIT 1")
    suspend fun getUserByPhoneSync(rawPhone: String, normalizedPhone: String = rawPhone): UserEntity?

    @Query("""
        SELECT * FROM users 
        WHERE userId != :currentUserId 
          AND (
            LOWER(username) LIKE '%' || LOWER(:query) || '%' 
            OR LOWER(displayName) LIKE '%' || LOWER(:query) || '%' 
            OR UPPER(linoId) LIKE '%' || UPPER(:query) || '%'
            OR UPPER(REPLACE(linoId, '-', '')) LIKE '%' || UPPER(REPLACE(:query, '-', '')) || '%'
            OR (phoneNumber != '' AND phoneNumber LIKE '%' || :query || '%')
            OR LOWER(userId) LIKE '%' || LOWER(:query) || '%'
            OR LOWER(email) LIKE '%' || LOWER(:query) || '%'
          )
        ORDER BY displayName ASC
    """)
    fun searchUsers(query: String, currentUserId: String): Flow<List<UserEntity>>

    @Query("""
        SELECT * FROM users 
        WHERE isCurrentUser = 0 AND userId != :currentUserId
          AND (
            LOWER(username) LIKE '%' || LOWER(:query) || '%' 
            OR LOWER(displayName) LIKE '%' || LOWER(:query) || '%' 
            OR UPPER(linoId) LIKE '%' || UPPER(:query) || '%' 
            OR UPPER(REPLACE(linoId, '-', '')) LIKE '%' || UPPER(REPLACE(:query, '-', '')) || '%'
            OR (phoneNumber != '' AND phoneNumber LIKE '%' || :query || '%')
            OR LOWER(userId) LIKE '%' || LOWER(:query) || '%' 
            OR LOWER(email) LIKE '%' || LOWER(:query) || '%'
          )
        ORDER BY displayName ASC
    """)
    suspend fun searchUsersSync(query: String, currentUserId: String): List<UserEntity>

    @Query("""
        SELECT u.* FROM users u
        INNER JOIN friendships f ON (
            (f.requesterId = :userId AND f.targetId = u.userId)
            OR (f.targetId = :userId AND f.requesterId = u.userId)
        )
        WHERE f.status = 'ACCEPTED' AND u.userId != :userId
        ORDER BY u.displayName ASC
    """)
    fun getContactsForUser(userId: String): Flow<List<UserEntity>>

    @Query("""
        SELECT u.* FROM users u
        INNER JOIN friendships f ON f.requesterId = u.userId
        WHERE f.targetId = :userId AND f.status = 'PENDING'
        ORDER BY f.createdAt DESC
    """)
    fun getPendingRequestUsers(userId: String): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserEntity>)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET isCurrentUser = 0")
    suspend fun clearCurrentUser()

    @Query("UPDATE users SET isCurrentUser = (CASE WHEN userId = :userId THEN 1 ELSE 0 END)")
    suspend fun setCurrentUser(userId: String)

    @Transaction
    suspend fun switchActiveUserAtomic(user: UserEntity) {
        clearCurrentUser()
        insertUser(user.copy(isCurrentUser = true))
        setCurrentUser(user.userId)
    }

    @Transaction
    suspend fun upsertRemoteUsersSafely(users: List<UserEntity>, activeUserId: String?) {
        if (users.isEmpty()) return
        val existingList = getAllUsersSync()
        val existingById = existingList.associateBy { it.userId }.toMutableMap()
        val toInsert = mutableListOf<UserEntity>()

        fun isCanonicalAccountId(id: String): Boolean =
            id.isNotBlank() &&
                id != "usr_officialjaiby_2026" &&
                !id.startsWith("usr_") &&
                !id.startsWith("user_len_") &&
                !id.startsWith("LEN-", ignoreCase = true)

        for (remote in users) {
            if (remote.userId.isBlank()) continue
            val normEmail = remote.email.trim().lowercase()
            val normUser = remote.username.trim().lowercase()
            val normLeno = remote.linoId.trim().uppercase()
            val normGoogle = remote.googleEmail.trim().lowercase()
            if (remote.userId == "usr_officialjaiby_2026" && normGoogle != "officialjaiby@gmail.com") {
                deleteUser(remote.userId)
                existingById.remove(remote.userId)
                continue
            }

            // Check if a different canonical row for the exact same person already exists locally
            val conflicting = existingById.values.filter { existing ->
                existing.userId != remote.userId &&
                    existing.userId != "official_leno_account" && (
                        (normUser.isNotBlank() && existing.username.trim().lowercase() == normUser) ||
                            (normLeno.isNotBlank() && existing.linoId.trim().uppercase() == normLeno) ||
                            (normGoogle.isNotBlank() && normGoogle.contains("@") && existing.googleEmail.trim().lowercase() == normGoogle)
                        )
            }

            // Never let a stale non-canonical or unlinked row overwrite an active, canonical, or Google-linked local account
            val blockedByCanonical = conflicting.any { existing ->
                existing.isCurrentUser ||
                    (!activeUserId.isNullOrBlank() && existing.userId == activeUserId) ||
                    (isCanonicalAccountId(existing.userId) && !isCanonicalAccountId(remote.userId)) ||
                    (isCanonicalAccountId(existing.userId) && existing.googleEmail.isNotBlank() && remote.googleEmail.isBlank())
            }
            if (blockedByCanonical) continue

            // Remove any stale duplicate rows now superseded by this canonical remote record
            var carriedHash = remote.passwordHash
            var carriedSalt = remote.passwordSalt
            var carriedRecovery = remote.recoveryCode
            var carriedGoogleEmail = remote.googleEmail.trim().lowercase()
            var carriedRecoveryEmail = remote.recoveryEmail.trim().lowercase()
            var carriedEmail = remote.email.trim().lowercase()
            var carriedStateLocation = remote.stateLocation.trim()
            var carriedStudyTrack = remote.studyTrack.trim()
            for (dup in conflicting) {
                if (carriedHash.isBlank()) carriedHash = dup.passwordHash
                if (carriedSalt.isBlank()) carriedSalt = dup.passwordSalt
                if (carriedRecovery.isBlank()) carriedRecovery = dup.recoveryCode
                if (carriedGoogleEmail.isBlank() && dup.googleEmail.isNotBlank()) {
                    carriedGoogleEmail = dup.googleEmail.trim().lowercase()
                }
                if (carriedRecoveryEmail.isBlank() && dup.recoveryEmail.isNotBlank()) {
                    carriedRecoveryEmail = dup.recoveryEmail.trim().lowercase()
                }
                if ((carriedEmail.isBlank() || carriedEmail.endsWith("@leno.chat")) &&
                    dup.email.isNotBlank() && !dup.email.trim().lowercase().endsWith("@leno.chat")
                ) {
                    carriedEmail = dup.email.trim().lowercase()
                } else if (carriedEmail.isBlank() && dup.email.isNotBlank()) {
                    carriedEmail = dup.email.trim().lowercase()
                }
                if (carriedStateLocation.isBlank() && dup.stateLocation.isNotBlank()) {
                    carriedStateLocation = dup.stateLocation.trim()
                }
                if (carriedStudyTrack.isBlank() && dup.studyTrack.isNotBlank()) {
                    carriedStudyTrack = dup.studyTrack.trim()
                }
                deleteUser(dup.userId)
                existingById.remove(dup.userId)
            }

            val existingSameId = existingById[remote.userId]
            val keepCurrent = existingSameId?.isCurrentUser == true ||
                (!activeUserId.isNullOrBlank() && remote.userId == activeUserId)
            val localIsNewer = existingSameId != null && existingSameId.updatedAt > remote.updatedAt
            val fallbackEmail = existingSameId?.email?.trim()?.lowercase().orEmpty()
            val resolvedEmail = when {
                carriedEmail.isNotBlank() && !carriedEmail.endsWith("@leno.chat") -> carriedEmail
                fallbackEmail.isNotBlank() && !fallbackEmail.endsWith("@leno.chat") -> fallbackEmail
                carriedEmail.isNotBlank() -> carriedEmail
                else -> fallbackEmail
            }
            val resolved = if (localIsNewer && existingSameId != null) {
                existingSameId.copy(
                    isCurrentUser = keepCurrent,
                    password = "",
                    passwordHash = existingSameId.passwordHash.ifBlank { carriedHash },
                    passwordSalt = existingSameId.passwordSalt.ifBlank { carriedSalt },
                    recoveryCode = existingSameId.recoveryCode.ifBlank { carriedRecovery },
                    googleEmail = existingSameId.googleEmail.trim().lowercase().ifBlank { carriedGoogleEmail },
                    recoveryEmail = existingSameId.recoveryEmail.trim().lowercase().ifBlank { carriedRecoveryEmail },
                    email = if (existingSameId.email.isNotBlank() && !existingSameId.email.endsWith("@leno.chat")) {
                        existingSameId.email.trim().lowercase()
                    } else {
                        resolvedEmail
                    },
                    isOnline = remote.isOnline,
                    lastSeen = maxOf(remote.lastSeen, existingSameId.lastSeen),
                    isVerified = remote.isVerified || existingSameId.isVerified,
                    isOfficial = remote.isOfficial || existingSameId.isOfficial,
                    isRestricted = remote.isRestricted
                )
            } else {
                remote.copy(
                    isCurrentUser = keepCurrent,
                    password = "",
                    passwordHash = carriedHash.ifBlank { existingSameId?.passwordHash ?: "" },
                    passwordSalt = carriedSalt.ifBlank { existingSameId?.passwordSalt ?: "" },
                    recoveryCode = carriedRecovery.ifBlank { existingSameId?.recoveryCode ?: "" },
                    googleEmail = carriedGoogleEmail.ifBlank { existingSameId?.googleEmail?.trim()?.lowercase() ?: "" },
                    recoveryEmail = carriedRecoveryEmail.ifBlank { existingSameId?.recoveryEmail?.trim()?.lowercase() ?: "" },
                    email = resolvedEmail,
                    stateLocation = carriedStateLocation.ifBlank { existingSameId?.stateLocation?.trim() ?: "" },
                    studyTrack = carriedStudyTrack.ifBlank { existingSameId?.studyTrack?.trim() ?: "" }
                )
            }
            existingById[resolved.userId] = resolved
            toInsert.add(resolved)
        }

        if (toInsert.isNotEmpty()) {
            insertUsers(toInsert)
        }
    }

    @Query("UPDATE users SET isOnline = :isOnline, lastSeen = :lastSeen WHERE userId = :userId")
    suspend fun updateOnlineStatus(userId: String, isOnline: Boolean, lastSeen: Long = System.currentTimeMillis())

    @Query("DELETE FROM users WHERE userId = :userId")
    suspend fun deleteUser(userId: String)

    @Query("DELETE FROM users WHERE isOfficial = 0 AND userId != 'official_leno_account'")
    suspend fun deleteNonOfficialUsers()

    @Query("""
        DELETE FROM users 
        WHERE userId != 'official_leno_account' 
          AND (
            (userId = 'usr_officialjaiby_2026' AND LOWER(googleEmail) != 'officialjaiby@gmail.com')
            OR (
                isCurrentUser = 0 AND (
                    userId LIKE 'user_len_%' 
                    OR userId LIKE 'applicant_%'
                    OR userId LIKE 'demo_%'
                    OR userId LIKE 'mock_%'
                    OR userId = 'test_dummy_user_to_purge'
                    OR username IN ('bello_maths', 'ibrahim_quran', 'fatima_english', 'usman_skills')
                    OR email LIKE 'demo%@leno.chat'
                    OR email LIKE 'instructor@%'
                    OR email LIKE 'quran@%'
                    OR email LIKE 'english@%'
                    OR email LIKE 'skills@%'
                )
            )
          )
    """)
    suspend fun purgeDemoAccounts()

    @Query("""
        DELETE FROM users 
        WHERE isCurrentUser = 0 
          AND userId != 'official_leno_account' 
          AND (
            userId LIKE 'user_len_%_teacher' 
            OR username IN ('bello_maths', 'ibrahim_quran', 'fatima_english', 'usman_skills')
          )
    """)
    suspend fun deleteDemoTeachers()

    @Query("UPDATE users SET role = :role, assignedSubject = :assignedSubject WHERE userId = :userId")
    suspend fun updateUserRole(userId: String, role: String, assignedSubject: String)

    @Query("UPDATE users SET teacherStatus = :teacherStatus, teacherSubject = :teacherSubject, updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun updateUserTeacherStatus(userId: String, teacherStatus: String, teacherSubject: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE users SET role = 'TEACHER', teacherStatus = 'APPROVED', teacherSubject = :teacherSubject, assignedSubject = :teacherSubject, updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun approveUserAsTeacher(userId: String, teacherSubject: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE users SET avatarUrl = '' WHERE avatarUrl LIKE '%picsum.photos%' OR avatarUrl LIKE '%demo%'")
    suspend fun clearDemoAvatars()

    @Query("UPDATE users SET isRestricted = :restricted, updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun setUserRestricted(userId: String, restricted: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE users SET isVerified = 1, updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun markUserVerified(userId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT * FROM users WHERE UPPER(role) = 'TEACHER' ORDER BY displayName ASC")
    fun getTeachers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE UPPER(role) = 'STUDENT' ORDER BY displayName ASC")
    fun getStudents(): Flow<List<UserEntity>>
}

