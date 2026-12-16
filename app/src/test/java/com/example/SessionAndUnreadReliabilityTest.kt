package com.example

import android.content.SharedPreferences
import androidx.room.InvalidationTracker
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.example.data.AppDatabase
import com.example.data.LenoRepository
import com.example.data.dao.BlockReportDao
import com.example.data.dao.ClassDao
import com.example.data.dao.ClassQuestionDao
import com.example.data.dao.EnrollmentDao
import com.example.data.dao.FriendshipDao
import com.example.data.dao.LessonDao
import com.example.data.dao.MessageDao
import com.example.data.dao.NotificationDao
import com.example.data.dao.TeacherRoleDao
import com.example.data.dao.UserDao
import com.example.data.dao.UserSettingsDao
import com.example.data.entity.ClassEntity
import com.example.data.entity.MessageEntity
import com.example.data.entity.UserEntity
import com.example.data.model.SchoolShareHelper
import com.example.data.service.CommunityService
import com.example.data.service.RemoteAccountService
import com.example.data.service.SchoolService
import com.example.util.LessonProgressManager
import com.example.util.SessionManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class SessionAndUnreadReliabilityTest {

    @Test
    fun sessionManager_preservesDeviceOwnedAccountsAcrossLogoutAndExcludesStrangers() {
        val prefs = InMemorySharedPreferences()
        val session = SessionManager(prefs)

        session.saveActiveUserId("uid_device_owner_1")
        session.saveActiveUserId("uid_device_owner_2")
        session.saveAuthCredentials("owner2@leno.chat", "secret123")

        val ownedBeforeLogout = session.getDeviceAccountIds()
        assertTrue(ownedBeforeLogout.contains("uid_device_owner_1"))
        assertTrue(ownedBeforeLogout.contains("uid_device_owner_2"))
        assertFalse(ownedBeforeLogout.contains("uid_remote_stranger"))

        // Logout clears active session & auth credentials, NOT device ownership list
        session.clearSession()
        assertNull(session.getActiveUserId())
        assertNull(session.getAuthEmail())

        val ownedAfterLogout = session.getDeviceAccountIds()
        assertEquals(setOf("uid_device_owner_1", "uid_device_owner_2"), ownedAfterLogout)

        session.removeDeviceAccountId("uid_device_owner_1")
        assertEquals(setOf("uid_device_owner_2"), session.getDeviceAccountIds())
    }

    @Test
    fun sessionManager_neverPersistsPlaintextPassword_andPurgesLegacyEntry() {
        val prefs = InMemorySharedPreferences()
        // Seed a legacy plaintext password entry
        prefs.edit().putString("active_auth_pass", "legacy_plaintext_pw").commit()

        val session = SessionManager(prefs)
        session.saveAuthCredentials("user@leno.chat", "new_plaintext_pw")

        assertEquals("user@leno.chat", session.getAuthEmail())
        assertNull("getAuthPass must always return null", session.getAuthPass())
        assertFalse("active_auth_pass must never remain in SharedPreferences", prefs.contains("active_auth_pass"))
    }

    @Test
    fun userDao_switchActiveUserAtomic_keepsSingleActiveSession() = runBlocking {
        val dao = InMemoryUserDao()
        val user1 = UserEntity(
            userId = "uid_1",
            username = "alice",
            displayName = "Alice",
            linoId = "LEN-11111111",
            isCurrentUser = true
        )
        val user2 = UserEntity(
            userId = "uid_2",
            username = "bob",
            displayName = "Bob",
            linoId = "LEN-22222222",
            isCurrentUser = false
        )
        dao.insertUsers(listOf(user1, user2))

        dao.switchActiveUserAtomic(user2)

        val current = dao.getCurrentUserSync()
        assertNotNull(current)
        assertEquals("uid_2", current?.userId)
        val all = dao.getAllUsersSync()
        assertEquals(1, all.count { it.isCurrentUser })
        assertFalse(all.first { it.userId == "uid_1" }.isCurrentUser)
        assertTrue(all.first { it.userId == "uid_2" }.isCurrentUser)
    }

    @Test
    fun userDao_upsertRemoteUsersSafely_preservesCurrentUserAndLocalSecrets() = runBlocking {
        val dao = InMemoryUserDao()
        val localActive = UserEntity(
            userId = "uid_me",
            username = "me_user",
            displayName = "Me",
            linoId = "LEN-10101010",
            isCurrentUser = true,
            passwordHash = "local_hash_abc",
            passwordSalt = "local_salt_xyz",
            recoveryCode = "REC-1234-5678"
        )
        dao.insertUser(localActive)

        // Simulated remote sync containing our profile (without isCurrentUser or local secrets)
        // plus a user created on another APK device (mistakenly marked isCurrentUser=true if raw)
        val remoteMe = UserEntity(
            userId = "uid_me",
            username = "me_user",
            displayName = "Me Updated",
            linoId = "LEN-10101010",
            isCurrentUser = false,
            password = "should_be_stripped"
        )
        val remoteOtherApkUser = UserEntity(
            userId = "uid_other_device",
            username = "friend_remote",
            displayName = "Friend On Other Phone",
            linoId = "LEN-99998888",
            isCurrentUser = true,
            password = "should_be_stripped"
        )

        dao.upsertRemoteUsersSafely(listOf(remoteMe, remoteOtherApkUser), activeUserId = "uid_me")

        val meAfter = dao.getUserByIdSync("uid_me")
        val otherAfter = dao.getUserByIdSync("uid_other_device")
        assertNotNull(meAfter)
        assertNotNull(otherAfter)
        assertTrue("Active local user must remain current after remote sync", meAfter!!.isCurrentUser)
        assertEquals("Me Updated", meAfter.displayName)
        assertEquals("local_hash_abc", meAfter.passwordHash)
        assertEquals("local_salt_xyz", meAfter.passwordSalt)
        assertEquals("REC-1234-5678", meAfter.recoveryCode)
        assertEquals("", meAfter.password)

        assertFalse("Remote user must never become active local user", otherAfter!!.isCurrentUser)
        assertEquals("", otherAfter.password)
    }

    @Test
    fun repository_insertMessagesMonotonic_neverDowngradesReadOrDeliveredState() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val repo = LenoRepository(database = FakeAppDatabase(userDao, messageDao), context = null)

        val initiallyRead = MessageEntity(
            messageId = "msg_1",
            senderId = "uid_partner",
            receiverId = "uid_me",
            text = "Hello",
            timestamp = 1000L,
            status = "READ",
            read = true
        )
        val initiallyDelivered = MessageEntity(
            messageId = "msg_2",
            senderId = "uid_me",
            receiverId = "uid_partner",
            text = "How are you?",
            timestamp = 2000L,
            status = "DELIVERED",
            read = false
        )
        repo.insertMessagesMonotonic(listOf(initiallyRead, initiallyDelivered))

        // Stale Firestore snapshot arrives claiming msg_1 is SENT/unread and msg_2 is SENT,
        // plus msg_3 arrives with lowercase "read"
        val staleRemote1 = initiallyRead.copy(status = "SENT", read = false)
        val staleRemote2 = initiallyDelivered.copy(status = "SENT", read = false)
        val lowercaseRead3 = MessageEntity(
            messageId = "msg_3",
            senderId = "uid_partner",
            receiverId = "uid_me",
            text = "Ping",
            timestamp = 3000L,
            status = "read",
            read = false
        )
        repo.insertMessagesMonotonic(listOf(staleRemote1, staleRemote2, lowercaseRead3))

        val stored1 = messageDao.getMessageByIdSync("msg_1")!!
        val stored2 = messageDao.getMessageByIdSync("msg_2")!!
        val stored3 = messageDao.getMessageByIdSync("msg_3")!!

        assertEquals("READ", stored1.status)
        assertTrue(stored1.read)

        assertEquals("DELIVERED", stored2.status)
        assertFalse(stored2.read)

        assertEquals("READ", stored3.status)
        assertTrue(stored3.read)
    }

    @Test
    fun repository_unreadCountsAndSenderIds_suppressFlickerWhenChatIsOpen() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val me = UserEntity(userId = "uid_me", username = "me", displayName = "Me", linoId = "LEN-10000001", isCurrentUser = true)
        val p1 = UserEntity(userId = "uid_p1", username = "p1", displayName = "Partner One", linoId = "LEN-10000002")
        val p2 = UserEntity(userId = "uid_p2", username = "p2", displayName = "Partner Two", linoId = "LEN-10000003")
        userDao.insertUsers(listOf(me, p1, p2))

        val repo = LenoRepository(database = FakeAppDatabase(userDao, messageDao), context = null)

        repo.insertMessagesMonotonic(
            listOf(
                MessageEntity("m1", senderId = "uid_p1", receiverId = "uid_me", text = "Hi 1", timestamp = 100L, status = "SENT", read = false),
                MessageEntity("m2", senderId = "uid_p1", receiverId = "uid_me", text = "Hi 2", timestamp = 200L, status = "DELIVERED", read = false),
                MessageEntity("m3", senderId = "uid_p2", receiverId = "uid_me", text = "Yo", timestamp = 300L, status = "SENT", read = false)
            )
        )

        assertEquals(2, repo.getUnreadCount("uid_me", "uid_p1").first())
        assertEquals(1, repo.getUnreadCount("uid_me", "uid_p2").first())
        assertEquals(setOf("uid_p1", "uid_p2"), repo.getUnreadSenderIds("uid_me").first())

        // Opening chat with p1 must immediately suppress p1's unread badge & filter ID while keeping p2's
        repo.setActiveChatPartnerId("uid_p1")
        assertEquals(0, repo.getUnreadCount("uid_me", "uid_p1").first())
        assertEquals(0, repo.getCachedUnreadCount("uid_p1"))
        assertEquals(setOf("uid_p2"), repo.getUnreadSenderIds("uid_me").first())

        // Marking as read and closing chat keeps count at 0 without re-appearing
        messageDao.markMessagesAsReadWithAliases(listOf("uid_me", "me", "LEN-10000001"), listOf("uid_p1", "p1", "LEN-10000002"))
        repo.setActiveChatPartnerId(null)
        assertEquals(0, repo.getUnreadCount("uid_me", "uid_p1").first())
        assertEquals(setOf("uid_p2"), repo.getUnreadSenderIds("uid_me").first())
    }

    @Test
    fun repository_pinChatOutcome_enforcesMax3WithoutEvictingExistingPins() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val repo = LenoRepository(database = FakeAppDatabase(userDao, messageDao), context = null)

        assertEquals(com.example.data.PinChatOutcome.PINNED, repo.togglePinChatOutcome("p1"))
        assertEquals(com.example.data.PinChatOutcome.PINNED, repo.togglePinChatOutcome("p2"))
        assertEquals(com.example.data.PinChatOutcome.PINNED, repo.togglePinChatOutcome("p3"))

        // 4th pin must return LIMIT_REACHED and keep all 3 existing pinned chats intact
        assertEquals(com.example.data.PinChatOutcome.LIMIT_REACHED, repo.togglePinChatOutcome("p4"))
        assertEquals(setOf("p1", "p2", "p3"), repo.pinnedChatIds.value)
        assertFalse(repo.isChatPinned("p4"))

        // Unpinning frees a slot cleanly
        assertEquals(com.example.data.PinChatOutcome.UNPINNED, repo.togglePinChatOutcome("p2"))
        assertEquals(com.example.data.PinChatOutcome.PINNED, repo.togglePinChatOutcome("p4"))
        assertEquals(setOf("p1", "p3", "p4"), repo.pinnedChatIds.value)
    }

    @Test
    fun remoteAccountService_crossDeviceDocParsingAndDeduplicationWorksForOtherApkUsers() {
        val service = RemoteAccountService()
        val remoteDoc = service.docToUser(
            data = mapOf(
                "uid" to "firebase_uid_other_device_99",
                "username" to "khadija_other_apk",
                "displayName" to "Khadija Other Device",
                "lenId" to "LEN-77665544",
                "searchable" to true,
                "updatedAt" to 1700000500000L
            ),
            docId = "firebase_uid_other_device_99"
        )
        assertNotNull(remoteDoc)
        val deduped = service.deduplicateCanonicalUsers(listOf("firebase_uid_other_device_99" to remoteDoc!!))
        assertEquals(1, deduped.size)
        assertEquals("khadija_other_apk", deduped.first().username)
        assertEquals("LEN-77665544", deduped.first().linoId)
    }

    @Test
    fun repository_registerWithLino_succeedsWithoutGoogleOrFirebaseSession() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val nonGoogleRemoteService = object : RemoteAccountService() {
            override fun isRunningInTestMode(): Boolean = false
        }
        val repo = LenoRepository(
            database = FakeAppDatabase(userDao, messageDao),
            context = null,
            remoteAccountService = nonGoogleRemoteService
        )

        val regResult = repo.registerWithLino(
            fullName = "Amina Bello",
            username = "amina_bello",
            password = "LenoTestPass!2026"
        )
        assertTrue("Registration without Google should succeed: ${regResult.exceptionOrNull()}", regResult.isSuccess)
        val created = regResult.getOrNull()!!
        assertTrue("Local account ID should start with usr_", created.userId.startsWith("usr_"))
        assertEquals("amina_bello", created.username)
        assertEquals("Amina Bello", created.displayName)
        assertEquals("", created.googleEmail)
        assertTrue(created.isCurrentUser)
        assertTrue(created.passwordHash.isNotBlank())
        assertTrue(created.passwordSalt.isNotBlank())

        // Logging in again with the same username and password succeeds locally
        val loginOk = repo.loginWithLino("amina_bello", "LenoTestPass!2026")
        assertTrue("Login with newly registered credentials must succeed", loginOk.isSuccess)
        assertEquals(created.userId, loginOk.getOrNull()?.userId)

        // Wrong password is rejected
        val loginBad = repo.loginWithLino("amina_bello", "WrongPassword123")
        assertTrue("Wrong password must fail", loginBad.isFailure)
    }

    @Test
    fun repository_ensureOfficialAccounts_seedsAndPreservesOwnerPasswordHash() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        // Seed a legacy owner record with blank passwordHash/passwordSalt
        userDao.insertUser(
            UserEntity(
                userId = "usr_officialjaiby_2026",
                username = "officialjaiby",
                displayName = "Jibril",
                linoId = "LEN-50638964",
                email = "officialjaiby@gmail.com",
                role = "OWNER",
                passwordHash = "",
                passwordSalt = ""
            )
        )
        val nonGoogleRemoteService = object : RemoteAccountService() {
            override fun isRunningInTestMode(): Boolean = false
        }
        val repo = LenoRepository(
            database = FakeAppDatabase(userDao, messageDao),
            context = null,
            remoteAccountService = nonGoogleRemoteService
        )

        repo.ensureOfficialLenoAccountCreated()

        val patchedOwner = userDao.getUserByIdSync("usr_officialjaiby_2026")!!
        assertTrue("Seeded owner must have non-blank passwordHash", patchedOwner.passwordHash.isNotBlank())
        assertTrue("Seeded owner must have non-blank passwordSalt", patchedOwner.passwordSalt.isNotBlank())
        assertEquals("officialjaiby@gmail.com", patchedOwner.googleEmail)
        assertEquals("Jibril", patchedOwner.displayName)
        assertTrue(patchedOwner.isOwner)

        // If owner later changes their password, ensureOfficialLenoAccountCreated must NOT overwrite it
        val customSalt = com.example.util.AuthSecurity.generateSalt()
        val customHash = com.example.util.AuthSecurity.hashPassword("CustomOwnerPass#99", customSalt)
        userDao.insertUser(patchedOwner.copy(passwordHash = customHash, passwordSalt = customSalt))

        repo.ensureOfficialLenoAccountCreated()

        val preservedOwner = userDao.getUserByIdSync("usr_officialjaiby_2026")!!
        assertEquals(customHash, preservedOwner.passwordHash)
        assertEquals(customSalt, preservedOwner.passwordSalt)
    }

    @Test
    fun repository_officialMessageUsesGreenBadgeCopy_andCloudAuthReflectsAuthSession() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val nonGoogleRemoteService = object : RemoteAccountService() {
            override fun isRunningInTestMode(): Boolean = false
        }
        val repo = LenoRepository(
            database = FakeAppDatabase(userDao, messageDao),
            context = null,
            remoteAccountService = nonGoogleRemoteService
        )

        assertFalse("Unauthenticated local-only session should not report cloud authenticated", repo.isCloudAuthenticated())

        repo.ensureInitialOfficialMessageForUser("usr_local_123")
        val officialMsg = messageDao.getLastMessageBetweenSync(LenoRepository.OFFICIAL_LENO_ID, "usr_local_123")
        assertNotNull(officialMsg)
        assertTrue(officialMsg!!.text.contains("green verified badge", ignoreCase = true))
        assertFalse(officialMsg.text.contains("orange verified badge", ignoreCase = true))
    }

    @Test
    fun repository_upsertRemoteUsersSafely_consolidatesLocalDuplicates() = runBlocking {
        val userDao = InMemoryUserDao()
        // Stale legacy local record before canonical Firebase UID synced
        userDao.insertUser(
            UserEntity(
                userId = "usr_amina_stale",
                username = "amina_kano",
                displayName = "Amina Old",
                linoId = "LEN-55443322",
                googleEmail = "amina@gmail.com"
            )
        )
        val canonicalRemote = UserEntity(
            userId = "firebase_uid_amina_99",
            username = "amina_kano",
            displayName = "Amina Kano",
            linoId = "LEN-55443322",
            googleEmail = "amina@gmail.com"
        )

        userDao.upsertRemoteUsersSafely(listOf(canonicalRemote), activeUserId = "firebase_uid_musa_01")

        val all = userDao.getAllUsersSync()
        assertEquals(1, all.size)
        assertEquals("firebase_uid_amina_99", all.first().userId)
        assertEquals("Amina Kano", all.first().displayName)
    }

    @Test
    fun repository_twoCloudUsers_discoverEachOtherWithoutDuplicates() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val cloudUsers = linkedMapOf<String, UserEntity>()
        val testCloudService = object : RemoteAccountService() {
            override fun isRunningInTestMode(): Boolean = true
            override suspend fun saveUserToRemote(user: UserEntity): Result<Unit> {
                cloudUsers[user.userId] = user
                return Result.success(Unit)
            }
            override suspend fun findRemoteUserById(userId: String): UserEntity? = cloudUsers[userId]
            override suspend fun findRemoteUser(identifier: String): UserEntity? {
                val clean = identifier.trim().removePrefix("@")
                return cloudUsers.values.firstOrNull {
                    it.userId.equals(clean, ignoreCase = true) ||
                        it.username.equals(clean, ignoreCase = true) ||
                        it.linoId.equals(clean, ignoreCase = true) ||
                        it.displayName.equals(clean, ignoreCase = true)
                }
            }
            override suspend fun fetchAllRemoteUsers(limit: Int): List<UserEntity> = cloudUsers.values.toList()
        }
        val repo = LenoRepository(
            database = FakeAppDatabase(userDao, messageDao),
            context = null,
            remoteAccountService = testCloudService
        )

        val userA = UserEntity(
            userId = "uid_user_a_lagos",
            username = "amina_lagos",
            displayName = "Amina Yusuf",
            linoId = "LEN-11112222",
            googleEmail = "amina.yusuf@gmail.com",
            stateLocation = "Lagos"
        )
        val userB = UserEntity(
            userId = "uid_user_b_abuja",
            username = "musa_abuja",
            displayName = "Musa Ibrahim",
            linoId = "LEN-33334444",
            googleEmail = "musa.ibrahim@gmail.com",
            stateLocation = "FCT Abuja"
        )
        testCloudService.saveUserToRemote(userA)
        testCloudService.saveUserToRemote(userB)
        userDao.switchActiveUserAtomic(userA)

        // Sync remote users into Room as User A and verify User B is discoverable by search and ID/username
        repo.syncAllRemoteUsersIntoRoom()
        val foundB = repo.searchUserByLinoOrUsername("musa_abuja")
        assertTrue("User A must find User B across cloud service", foundB.isSuccess)
        assertEquals("uid_user_b_abuja", foundB.getOrNull()?.userId)

        val searchResults = repo.searchUsers("musa", userA.userId).first()
        assertEquals(1, searchResults.count { it.userId == "uid_user_b_abuja" })

        val deduped = repo.deduplicateCanonicalUsersList(
            listOf(
                userB.copy(userId = "usr_musa_legacy"),
                userB
            )
        )
        assertEquals(1, deduped.size)
        assertEquals("uid_user_b_abuja", deduped.first().userId)
    }

    @Test
    fun userDao_upsertRemoteUsersSafely_preservesGoogleEmailAndProfileMetadata() = runBlocking {
        val dao = InMemoryUserDao()
        val existingUser = UserEntity(
            userId = "firebase_uid_musa",
            username = "musa_kano",
            displayName = "Musa Kano",
            linoId = "LEN-77889900",
            email = "musa.linked@gmail.com",
            googleEmail = "musa.linked@gmail.com",
            recoveryEmail = "musa.backup@yahoo.com",
            stateLocation = "Kano",
            studyTrack = "Science",
            isCurrentUser = false
        )
        val staleDuplicate = UserEntity(
            userId = "usr_musa_old",
            username = "musa_kano",
            displayName = "Musa Kano",
            linoId = "LEN-77889900",
            googleEmail = "musa.linked@gmail.com",
            recoveryEmail = "musa.backup@yahoo.com"
        )
        dao.insertUsers(listOf(existingUser, staleDuplicate))

        // Partial snapshot arrives with blank googleEmail, recoveryEmail, stateLocation, studyTrack, and synthetic email
        val partialRemoteSnapshot = UserEntity(
            userId = "firebase_uid_musa",
            username = "musa_kano",
            displayName = "Musa Updated",
            linoId = "LEN-77889900",
            email = "musa_kano@leno.chat",
            googleEmail = "",
            recoveryEmail = "",
            stateLocation = "",
            studyTrack = ""
        )

        dao.upsertRemoteUsersSafely(listOf(partialRemoteSnapshot), activeUserId = "other_active_uid")

        val merged = dao.getUserByIdSync("firebase_uid_musa")
        assertNotNull(merged)
        assertEquals("Musa Updated", merged!!.displayName)
        assertEquals("musa.linked@gmail.com", merged.googleEmail)
        assertEquals("musa.backup@yahoo.com", merged.recoveryEmail)
        assertEquals("musa.linked@gmail.com", merged.email)
        assertEquals("Kano", merged.stateLocation)
        assertEquals("Science", merged.studyTrack)
        assertNull("Duplicate row must be consolidated", dao.getUserByIdSync("usr_musa_old"))
    }

    @Test
    fun repository_connectGoogle_requiresCloudSave_andPersistsAcrossLogoutAndPasswordRelogin() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val cloudUsers = linkedMapOf<String, UserEntity>()
        var failCloudSave = false

        val testCloudService = object : RemoteAccountService() {
            override fun isRunningInTestMode(): Boolean = true
            override suspend fun signUpWithFirebaseAuth(
                email: String,
                password: String,
                username: String,
                displayName: String,
                lenId: String
            ): Result<String> = Result.success("usr_zainab_local")

            override suspend fun signInWithFirebaseAuth(email: String, password: String): Result<String> {
                val matched = cloudUsers.values.firstOrNull {
                    it.email.equals(email, true) || it.googleEmail.equals(email, true)
                }
                return if (matched != null) Result.success(matched.userId)
                else Result.failure(Exception("User not found"))
            }

            override suspend fun writeRegisteredUserToFirestore(
                uid: String,
                username: String,
                lenId: String,
                displayName: String,
                email: String,
                extraFields: Map<String, Any>
            ): Result<Unit> = Result.success(Unit)

            override suspend fun claimUsernameAtomic(uid: String, newUsername: String, oldUsername: String?): Result<Unit> =
                Result.success(Unit)

            override suspend fun claimLenoIdAtomic(uid: String, newLenoId: String, oldLenoId: String?): Result<Unit> =
                Result.success(Unit)

            override suspend fun saveUserToRemote(user: UserEntity): Result<Unit> {
                if (failCloudSave) {
                    return Result.failure(Exception("Simulated network timeout"))
                }
                cloudUsers[user.userId] = user
                return Result.success(Unit)
            }
            override suspend fun findRemoteUserById(userId: String): UserEntity? = cloudUsers[userId]
            override suspend fun findRemoteUser(identifier: String): UserEntity? {
                val clean = identifier.trim().removePrefix("@")
                return cloudUsers.values.firstOrNull {
                    it.userId.equals(clean, ignoreCase = true) ||
                        it.username.equals(clean, ignoreCase = true) ||
                        it.linoId.equals(clean, ignoreCase = true) ||
                        it.googleEmail.equals(clean, ignoreCase = true)
                }
            }
            override suspend fun fetchAllRemoteUsers(limit: Int): List<UserEntity> = cloudUsers.values.toList()
        }

        val repo = LenoRepository(
            database = FakeAppDatabase(userDao, messageDao),
            context = null,
            remoteAccountService = testCloudService
        )

        val regRes = repo.registerWithLino("Zainab Bello", "zainab_bello", "ZainabPass#2026")
        assertTrue("Registration should succeed: ${regRes.exceptionOrNull()}", regRes.isSuccess)
        val initialUser = regRes.getOrThrow()

        // 1. If cloud save fails, connectGoogleAccount must fail rather than creating an unsynced local-only state
        failCloudSave = true
        val failedLink = repo.connectVerifiedGoogleIdentity(
            userId = initialUser.userId,
            verifiedGoogleUid = "firebase_uid_zainab",
            verifiedGoogleEmail = "zainab.bello@gmail.com"
        )
        assertTrue("Connect Google must fail when Cloud Firestore write fails", failedLink.isFailure)
        assertNotNull("Local user must remain intact when cloud write fails", userDao.getUserByIdSync(initialUser.userId))
        assertEquals("", userDao.getUserByIdSync(initialUser.userId)?.googleEmail)

        // 2. When cloud save succeeds, Google link is persisted locally and remotely
        failCloudSave = false
        val linkedRes = repo.connectVerifiedGoogleIdentity(
            userId = initialUser.userId,
            verifiedGoogleUid = "firebase_uid_zainab",
            verifiedGoogleEmail = "zainab.bello@gmail.com"
        )
        assertTrue("Connect Google should succeed when cloud write succeeds: ${linkedRes.exceptionOrNull()}", linkedRes.isSuccess)
        val linkedUser = linkedRes.getOrThrow()
        assertEquals("firebase_uid_zainab", linkedUser.userId)
        assertEquals("zainab.bello@gmail.com", linkedUser.googleEmail)
        assertEquals("zainab.bello@gmail.com", cloudUsers["firebase_uid_zainab"]?.googleEmail)

        // 3. Logging out clears active session, NEVER disconnects Google
        repo.logout("firebase_uid_zainab")
        assertNull(userDao.getCurrentUserSync())
        assertEquals("zainab.bello@gmail.com", userDao.getUserByIdSync("firebase_uid_zainab")?.googleEmail)
        assertEquals("zainab.bello@gmail.com", cloudUsers["firebase_uid_zainab"]?.googleEmail)

        // 4. Returning via username & password keeps Google permanently connected
        val reloginRes = repo.loginWithLino("zainab_bello", "ZainabPass#2026")
        assertTrue("Re-login with username/password should succeed: ${reloginRes.exceptionOrNull()}", reloginRes.isSuccess)
        val restoredUser = reloginRes.getOrThrow()
        assertEquals("firebase_uid_zainab", restoredUser.userId)
        assertEquals("zainab.bello@gmail.com", restoredUser.googleEmail)
        assertTrue(restoredUser.isAccountProtected)
    }

    @Test
    fun repository_staleOldUidWithBlankGoogleEmail_doesNotShadowLinkedAccountAcrossLogoutAndRelogin() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val salt = com.example.util.AuthSecurity.generateSalt()
        val hash = com.example.util.AuthSecurity.hashPassword("PassWord#2026", salt)

        val staleOldUser = UserEntity(
            userId = "legacy_uid_umar",
            username = "umar_kano",
            displayName = "Umar Kano",
            linoId = "LEN-77889900",
            googleEmail = "",
            passwordHash = hash,
            passwordSalt = salt,
            isCurrentUser = false,
            updatedAt = 9_999_999L
        )
        val linkedCanonicalUser = UserEntity(
            userId = "firebase_uid_umar",
            username = "umar_kano",
            displayName = "Umar Kano",
            linoId = "LEN-77889900",
            googleEmail = "umar.kano@gmail.com",
            passwordHash = hash,
            passwordSalt = salt,
            isCurrentUser = true,
            updatedAt = 5_000_000L
        )
        userDao.insertUser(staleOldUser)
        userDao.insertUser(linkedCanonicalUser)

        val cloudUsers = linkedMapOf(
            staleOldUser.userId to staleOldUser,
            linkedCanonicalUser.userId to linkedCanonicalUser
        )

        val testCloudService = object : RemoteAccountService() {
            override fun isRunningInTestMode(): Boolean = true
            override suspend fun findRemoteUserById(userId: String): UserEntity? = cloudUsers[userId]
            override suspend fun findRemoteUser(identifier: String): UserEntity? {
                val clean = identifier.trim().removePrefix("@")
                val matches = cloudUsers.entries.filter { (_, u) ->
                    u.userId.equals(clean, true) || u.username.equals(clean, true) ||
                        u.linoId.equals(clean, true) || u.googleEmail.equals(clean, true)
                }.map { it.key to it.value }
                return deduplicateCanonicalUsers(matches).firstOrNull()
            }
            override suspend fun fetchAllRemoteUsers(limit: Int): List<UserEntity> =
                deduplicateCanonicalUsers(cloudUsers.entries.map { it.key to it.value })
            override suspend fun saveUserToRemote(user: UserEntity): Result<Unit> {
                val existing = cloudUsers[user.userId]
                cloudUsers[user.userId] = if (existing != null) {
                    user.copy(googleEmail = user.googleEmail.ifBlank { existing.googleEmail })
                } else user
                return Result.success(Unit)
            }
        }

        val repo = LenoRepository(
            database = FakeAppDatabase(userDao, messageDao),
            context = null,
            remoteAccountService = testCloudService
        )

        repo.logout("firebase_uid_umar")
        assertNull(userDao.getCurrentUserSync())

        val reloginRes = repo.loginWithLino("umar_kano", "PassWord#2026")
        assertTrue("Re-login should succeed: ${reloginRes.exceptionOrNull()}", reloginRes.isSuccess)
        val restored = reloginRes.getOrThrow()
        assertEquals("umar.kano@gmail.com", restored.googleEmail)
        assertTrue(restored.isAccountProtected)

        val dedupedRemote = testCloudService.fetchAllRemoteUsers()
        assertEquals(1, dedupedRemote.size)
        assertEquals("umar.kano@gmail.com", dedupedRemote.first().googleEmail)
    }

    @Test
    fun remoteAccountService_partialSaveDoesNotWipeGoogleEmail_unlessExplicitlyDisconnected() = runBlocking {
        val service = object : RemoteAccountService() {
            override fun isRunningInTestMode(): Boolean = true
        }
        val initial = UserEntity(
            userId = "firebase_uid_sadiq",
            username = "sadiq_dev",
            displayName = "Sadiq",
            linoId = "LEN-11223344",
            googleEmail = "sadiq@gmail.com",
            recoveryEmail = "sadiq.backup@gmail.com"
        )
        assertTrue(service.saveUserToRemote(initial).isSuccess)

        // Simulate partial update missing googleEmail
        val partialWrite = initial.copy(displayName = "Sadiq Pro", googleEmail = "", recoveryEmail = "")
        assertTrue(service.saveUserToRemote(partialWrite).isSuccess)

        val afterPartial = service.findRemoteUserById("firebase_uid_sadiq")!!
        assertEquals("Sadiq Pro", afterPartial.displayName)
        assertEquals("sadiq@gmail.com", afterPartial.googleEmail)
        assertEquals("sadiq.backup@gmail.com", afterPartial.recoveryEmail)

        // Explicit disconnect clears googleEmail while preserving recoveryEmail
        assertTrue(service.clearRecoveryMethodInRemote(afterPartial.copy(googleEmail = ""), "GOOGLE").isSuccess)
        val afterDisconnect = service.findRemoteUserById("firebase_uid_sadiq")!!
        assertEquals("", afterDisconnect.googleEmail)
        assertEquals("sadiq.backup@gmail.com", afterDisconnect.recoveryEmail)
    }

    @Test
    fun repository_handleRemoteUserDocumentUpdate_preservesLinkedGoogleEmail() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val repo = LenoRepository(database = FakeAppDatabase(userDao, messageDao), context = null)

        val localUser = UserEntity(
            userId = "firebase_uid_aisha",
            username = "aisha_abuja",
            displayName = "Aisha",
            linoId = "LEN-22446688",
            googleEmail = "aisha@gmail.com",
            recoveryEmail = "aisha.backup@gmail.com",
            stateLocation = "FCT Abuja",
            isCurrentUser = true,
            updatedAt = 1000L
        )
        userDao.insertUser(localUser)

        val partialRemoteUpdate = UserEntity(
            userId = "firebase_uid_aisha",
            username = "aisha_abuja",
            displayName = "Aisha Musa",
            linoId = "LEN-22446688",
            googleEmail = "",
            recoveryEmail = "",
            stateLocation = "",
            updatedAt = 2000L
        )
        repo.handleRemoteUserDocumentUpdate(partialRemoteUpdate)

        val after = userDao.getUserByIdSync("firebase_uid_aisha")!!
        assertEquals("Aisha Musa", after.displayName)
        assertEquals("aisha@gmail.com", after.googleEmail)
        assertEquals("aisha.backup@gmail.com", after.recoveryEmail)
        assertEquals("FCT Abuja", after.stateLocation)
    }

    @Test
    fun repository_muteChatAndSavedPostsLessons_toggleCorrectly() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val repo = LenoRepository(database = FakeAppDatabase(userDao, messageDao), context = null)

        // Mute chat toggle
        assertFalse(repo.isChatMuted("partner_1"))
        repo.toggleMuteChat("partner_1")
        assertTrue(repo.isChatMuted("partner_1"))
        assertEquals(setOf("partner_1"), repo.mutedChatIds.value)
        repo.toggleMuteChat("partner_1")
        assertFalse(repo.isChatMuted("partner_1"))

        // Saved community post toggle
        assertFalse(repo.savedPostIds.value.contains("post_99"))
        repo.toggleSaveCommunityPost("post_99")
        assertTrue(repo.savedPostIds.value.contains("post_99"))
        repo.toggleSaveCommunityPost("post_99")
        assertFalse(repo.savedPostIds.value.contains("post_99"))

        // Saved lesson toggle
        assertFalse(repo.savedLessonIds.value.contains("lesson_42"))
        repo.toggleSaveLesson("lesson_42")
        assertTrue(repo.savedLessonIds.value.contains("lesson_42"))
        repo.toggleSaveLesson("lesson_42")
        assertFalse(repo.savedLessonIds.value.contains("lesson_42"))
    }

    @Test
    fun repository_updateClassPinnedAnnouncement_enforcesOwnershipAndSyncsToRemote() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val classDao = InMemoryClassDao()
        val savedRemoteClasses = linkedMapOf<String, ClassEntity>()
        val testCloudService = object : RemoteAccountService() {
            override fun isRunningInTestMode(): Boolean = true
            override suspend fun saveClassToRemote(classEntity: ClassEntity): Result<Unit> {
                savedRemoteClasses[classEntity.classId] = classEntity
                return Result.success(Unit)
            }
        }
        val repo = LenoRepository(
            database = FakeAppDatabase(userDao, messageDao, classDao),
            context = null,
            remoteAccountService = testCloudService
        )

        val teacher = UserEntity(
            userId = "uid_teacher_1",
            username = "mallam_isa",
            displayName = "Mallam Isa",
            linoId = "LEN-44445555",
            role = "TEACHER",
            teacherStatus = "APPROVED"
        )
        val student = UserEntity(
            userId = "uid_student_1",
            username = "student_ali",
            displayName = "Ali",
            linoId = "LEN-66667777"
        )
        userDao.insertUsers(listOf(teacher, student))

        val classEntity = ClassEntity(
            classId = "cls_math_101",
            title = "JAMB Mathematics Intensive",
            subject = "Mathematics",
            shortDescription = "Daily algebra and geometry drills.",
            instructorUserId = teacher.userId,
            instructorName = teacher.displayName,
            instructorUsername = teacher.username,
            instructorLinoId = teacher.linoId
        )
        classDao.insertClass(classEntity)

        // Student cannot update pinned notice
        val denied = repo.updateClassPinnedAnnouncement(classEntity.classId, student.userId, "Unauthorized edit")
        assertTrue(denied.isFailure)
        assertEquals("", classDao.getClassByIdSync(classEntity.classId)?.pinnedAnnouncement)

        // Teacher can pin and sync notice
        val pinned = repo.updateClassPinnedAnnouncement(classEntity.classId, teacher.userId, "  Revision quiz on Friday 4 PM!  ")
        assertTrue(pinned.isSuccess)
        val stored = classDao.getClassByIdSync(classEntity.classId)!!
        assertEquals("Revision quiz on Friday 4 PM!", stored.pinnedAnnouncement)
        assertTrue(stored.pinnedAnnouncementAt > 0L)
        assertEquals("Revision quiz on Friday 4 PM!", savedRemoteClasses[classEntity.classId]?.pinnedAnnouncement)

        // Teacher can clear notice
        val cleared = repo.updateClassPinnedAnnouncement(classEntity.classId, teacher.userId, "   ")
        assertTrue(cleared.isSuccess)
        assertEquals("", classDao.getClassByIdSync(classEntity.classId)?.pinnedAnnouncement)
        assertEquals(0L, classDao.getClassByIdSync(classEntity.classId)?.pinnedAnnouncementAt)
    }

    @Test
    fun lessonProgressManager_buildClassInviteText_includesClassCodeAndMetadata() {
        val sampleClass = ClassEntity(
            classId = "cls_ab12cd34",
            title = "Quran Tajweed Mastery",
            subject = "Quran",
            level = "Intermediate",
            shortDescription = "Learn rules of Tajweed.",
            isPaid = false,
            price = "Free",
            instructorUserId = "uid_t1",
            instructorName = "Ustadh Ahmad",
            instructorUsername = "ustadh_ahmad",
            instructorLinoId = "LEN-88990011"
        )
        val invite = LessonProgressManager.buildClassInviteText(sampleClass)
        assertTrue(invite.contains("Quran Tajweed Mastery"))
        assertTrue(invite.contains("Ustadh Ahmad"))
        assertTrue(invite.contains("LEN-AB12CD"))
        assertTrue(invite.contains("LEN-88990011"))
        assertTrue(invite.contains("Free"))
    }

    @Test
    fun schoolService_enforcesOwnerStaffGuardsFollowsUpdatesAndComments() = runBlocking {
        val testRemote = object : RemoteAccountService() {
            override fun isRunningInTestMode(): Boolean = true
        }
        val schoolService = SchoolService(testRemote)
        val owner = UserEntity(userId = "uid_owner", username = "malam_musa", displayName = "Malam Musa", linoId = "LEN-10000001")
        val teacher = UserEntity(userId = "uid_teacher", username = "aunty_zainab", displayName = "Aunty Zainab", linoId = "LEN-10000002", role = "TEACHER", teacherStatus = "APPROVED")
        val student = UserEntity(userId = "uid_student", username = "ibrahim_s", displayName = "Ibrahim Sani", linoId = "LEN-10000003")

        val createdRes = schoolService.createSchool(
            owner = owner,
            name = "Kano Science Academy",
            description = "Preparing students for WAEC & JAMB",
            category = "Secondary School",
            stateLocation = "Kano",
            city = "Nassarawa",
            avatarUrl = "school_stem",
            pinnedNotice = "Term starts Monday"
        )
        assertTrue(createdRes.isSuccess)
        val school = createdRes.getOrThrow()
        assertTrue(school.schoolCode.startsWith("SCH-"))
        assertEquals("Nassarawa, Kano", school.locationLabel())

        // Student cannot post updates before being added as teacher
        val unauthorizedPost = schoolService.createSchoolPost(school, student, "Fake news")
        assertTrue(unauthorizedPost.isFailure)

        // Non-owner cannot add teachers
        val unauthorizedTeacherAdd = schoolService.updateSchoolTeachers(school, student.userId, isAdmin = false, teacherIds = listOf(student.userId))
        assertTrue(unauthorizedTeacherAdd.isFailure)

        // Owner assigns teacher
        val updatedSchool = schoolService.updateSchoolTeachers(school, owner.userId, isAdmin = false, teacherIds = listOf(teacher.userId)).getOrThrow()
        assertTrue(updatedSchool.isStaff(teacher.userId))

        // Assigned teacher posts update
        val post = schoolService.createSchoolPost(updatedSchool, teacher, "Physics practical starts 10 AM.").getOrThrow()
        assertEquals("School Teacher", post.authorRole)

        // Student follows school, likes update, and comments
        assertTrue(schoolService.toggleFollowSchool(student, updatedSchool).getOrThrow())
        assertTrue(schoolService.toggleSchoolPostLike(updatedSchool.schoolId, post, student).getOrThrow())
        val comment = schoolService.addSchoolComment(updatedSchool, post, student, "Noted ma!").getOrThrow()
        assertEquals("Student", comment.authorRole)

        val invite = SchoolShareHelper.buildSchoolInviteText(updatedSchool.copy(followerCount = 1L))
        assertTrue(invite.contains("Kano Science Academy"))
        assertTrue(invite.contains(school.schoolCode))
        assertTrue(invite.contains("Nassarawa, Kano"))

        // Reporting public school rejects empty/too-short reason and accepts valid report
        assertTrue(schoolService.reportSchool(updatedSchool, student, " ").isFailure)
        assertTrue(schoolService.reportSchool(updatedSchool, student, "Spam or misleading promotion").isSuccess)
    }

    @Test
    fun ownerRole_lockedStrictlyToOfficialjaiby_preservesGoogleUsersAndBlocksSpoofs() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val nonGoogleRemoteService = object : RemoteAccountService() {
            override fun isRunningInTestMode(): Boolean = false
        }
        val repo = LenoRepository(
            database = FakeAppDatabase(userDao, messageDao),
            context = null,
            remoteAccountService = nonGoogleRemoteService
        )

        val iliyasuGoogleUser = UserEntity(
            userId = "firebase_uid_iliyasu_730",
            username = "iliasu_usman",
            displayName = "Iliasu Usman",
            email = "iliyasuusman730@gmail.com",
            googleEmail = "iliyasuusman730@gmail.com",
            role = "OWNER",
            isOfficial = true
        )
        assertFalse("Non-officialjaiby account must NEVER be treated as owner", iliyasuGoogleUser.isOwner)
        assertFalse("Non-officialjaiby account must NEVER be treated as admin", iliyasuGoogleUser.isAdmin)

        val spoofedAlias = UserEntity(
            userId = "usr_officialjaiby_2026",
            username = "spoof_owner",
            displayName = "Spoof Owner",
            email = "fake@gmail.com",
            googleEmail = "fake@gmail.com",
            role = "OWNER"
        )

        userDao.insertUser(iliyasuGoogleUser)
        userDao.insertUser(spoofedAlias)
        repo.ensureOfficialLenoAccountCreated()

        assertNotNull("Connected Google account iliyasuusman730@gmail.com must NOT be purged", userDao.getUserByIdSync("firebase_uid_iliyasu_730"))
        val officialAliasAfterCleanup = userDao.getUserByIdSync("usr_officialjaiby_2026")
        assertTrue(
            "Invalid spoofed usr_officialjaiby_2026 alias must be replaced or removed",
            officialAliasAfterCleanup == null || officialAliasAfterCleanup.googleEmail.equals("officialjaiby@gmail.com", ignoreCase = true)
        )

        val reservedCheck = repo.registerWithLino(
            fullName = "Fake Owner",
            username = "officialjaiby",
            password = "SomePassword123!"
        )
        assertTrue("Non-owner cannot register @officialjaiby", reservedCheck.isFailure)

        val jibrilRegularRes = repo.registerWithLino(
            fullName = "Jibril Abdurrahman",
            username = "jibril_abdurrahman",
            password = "RegularUserPass!1"
        )
        assertTrue("Regular user named Jibril Abdurrahman can register", jibrilRegularRes.isSuccess)
        val jibrilRegular = jibrilRegularRes.getOrThrow()
        assertEquals("USER", jibrilRegular.role)
        assertFalse("Display name Jibril Abdurrahman must NEVER grant owner", jibrilRegular.isOwner)
        assertFalse("Display name Jibril Abdurrahman must NEVER grant admin", jibrilRegular.isAdmin)

        // Spoofed role/linoId must not escalate a non-officialjaiby account
        val spoofed = jibrilRegular.copy(role = "OWNER", linoId = "LEN-50638964", isOfficial = true)
        assertFalse(spoofed.isOwner)
        assertFalse(spoofed.isAdmin)

        // Official owner strictly via officialjaiby@gmail.com IS recognized
        val trueOwner = UserEntity(
            userId = "firebase_uid_jibril_owner",
            username = "officialjaiby",
            displayName = "Jibril",
            linoId = "LEN-50638964",
            email = "officialjaiby@gmail.com",
            googleEmail = "officialjaiby@gmail.com",
            role = "OWNER",
            isOfficial = true,
            isVerified = true
        )
        assertTrue(trueOwner.isOwner)
        assertTrue(trueOwner.isAdmin)
    }

    @Test
    fun connectedGoogleUser_survivesStartupCleanupAndAppReopen() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val nonTestRemoteService = object : RemoteAccountService() {
            override fun isRunningInTestMode(): Boolean = false
        }
        val repo = LenoRepository(
            database = FakeAppDatabase(userDao, messageDao),
            context = null,
            remoteAccountService = nonTestRemoteService
        )

        val googleUser = UserEntity(
            userId = "firebase_uid_iliyasu_730",
            username = "iliyasu_usman",
            displayName = "Iliasu Usman",
            linoId = "LEN-73000730",
            email = "iliyasuusman730@gmail.com",
            googleEmail = "iliyasuusman730@gmail.com",
            role = "USER",
            isCurrentUser = true
        )
        userDao.insertUser(googleUser)

        // Simulate app restart cleanup + sync
        repo.ensureOfficialLenoAccountCreated()
        repo.syncCurrentUserFromFirebase()

        val restored = userDao.getCurrentUserSync()
        assertNotNull("Connected Google account must stay active after cleanup/reopen", restored)
        assertEquals("firebase_uid_iliyasu_730", restored!!.userId)
        assertEquals("iliyasuusman730@gmail.com", restored.googleEmail)
        assertTrue(repo.isSessionActive())
    }

    @Test
    fun subjectMatchingAndPrivateClassUpdate_workReliably() = runBlocking {
        assertTrue(LenoRepository.subjectsMatch("Maths", "Mathematics"))
        assertTrue(LenoRepository.subjectsMatch("Mathematics", "maths"))
        assertFalse(LenoRepository.subjectsMatch("Maths", "English"))

        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val classDao = InMemoryClassDao()
        val testCloudService = object : RemoteAccountService() {
            override fun isRunningInTestMode(): Boolean = true
        }
        val repo = LenoRepository(
            database = FakeAppDatabase(userDao, messageDao, classDao),
            context = null,
            remoteAccountService = testCloudService
        )

        val teacher = UserEntity(
            userId = "uid_teacher_math",
            username = "math_teacher",
            displayName = "Math Teacher",
            role = "TEACHER",
            assignedSubject = "Maths",
            isCurrentUser = true
        )
        userDao.insertUser(teacher)
        classDao.insertClass(
            ClassEntity(
                classId = "cls_math_1",
                title = "Algebra 101",
                subject = "Maths",
                shortDescription = "Foundations",
                level = "Beginner",
                instructorUserId = teacher.userId,
                instructorName = teacher.displayName,
                instructorUsername = teacher.username,
                instructorLinoId = "LEN-88990011",
                status = "PUBLISHED",
                price = "Free"
            )
        )

        val updated = repo.updateClassDetails(
            classId = "cls_math_1",
            callerUserId = teacher.userId,
            title = "Algebra 101 Private",
            shortDescription = "Invite only",
            level = "Intermediate",
            isPaid = true,
            price = "₦₦2,500",
            schedule = "Mon & Wed",
            lessonType = "LIVE_GROUP",
            status = "PRIVATE"
        ).getOrThrow()

        assertEquals("PRIVATE", updated.status)
        assertEquals("₦2,500", updated.price)
    }

    @Test
    fun googleConnection_persistsAcrossLogoutAndPasswordRelogin() = runBlocking {
        val userDao = InMemoryUserDao()
        val messageDao = InMemoryMessageDao()
        val testCloudService = object : RemoteAccountService() {
            override fun isRunningInTestMode(): Boolean = true
        }
        val repo = LenoRepository(
            database = FakeAppDatabase(userDao, messageDao),
            context = null,
            remoteAccountService = testCloudService
        )

        val regRes = repo.registerWithLino(
            fullName = "Jibril",
            username = "musa_test",
            password = "StrongPass!2026"
        )
        assertTrue(regRes.isSuccess)
        val initial = regRes.getOrThrow()

        val linkedRes = repo.connectVerifiedGoogleIdentity(
            userId = initial.userId,
            verifiedGoogleUid = "google_uid_musa_777",
            verifiedGoogleEmail = "musa.test@gmail.com"
        )
        assertTrue("Connecting Google must succeed: ${linkedRes.exceptionOrNull()}", linkedRes.isSuccess)
        val linked = linkedRes.getOrThrow()
        assertEquals("google_uid_musa_777", linked.userId)
        assertEquals("musa.test@gmail.com", linked.googleEmail)

        // Logout clears active session flag & Firebase auth, but MUST preserve Google link
        repo.logout(linked.userId)
        assertNull("No active user after logout", userDao.getCurrentUserSync())
        val storedAfterLogout = userDao.getUserByIdSync("google_uid_musa_777")
        assertNotNull(storedAfterLogout)
        assertEquals("musa.test@gmail.com", storedAfterLogout!!.googleEmail)

        // Logging back in with password preserves googleEmail without needing to re-link
        val reloginRes = repo.loginWithLino("musa_test", "StrongPass!2026")
        assertTrue("Re-login with password must succeed: ${reloginRes.exceptionOrNull()}", reloginRes.isSuccess)
        val relogged = reloginRes.getOrThrow()
        assertEquals("google_uid_musa_777", relogged.userId)
        assertEquals("musa.test@gmail.com", relogged.googleEmail)
        assertTrue(relogged.isCurrentUser)
    }

    @Test
    fun schoolAndCommunityServices_displayResumeSyncWhenGoogleConnectedButCloudSessionPaused() = runBlocking {
        val offlineService = object : RemoteAccountService() {
            override fun isRunningInTestMode(): Boolean = false
        }
        val schoolService = SchoolService(offlineService)
        val communityService = CommunityService(offlineService)
        val linkedUser = UserEntity(
            userId = "uid_linked_1",
            username = "officialjaiby",
            displayName = "Jibril",
            googleEmail = "officialjaiby@gmail.com"
        )
        val unlinkedUser = UserEntity(
            userId = "uid_unlinked_1",
            username = "local_only",
            displayName = "Local Only",
            googleEmail = ""
        )

        val schoolErrLinked = schoolService.createSchool(linkedUser, "Leno Academy", "Desc", "STEM", "Kano", "Kano")
            .exceptionOrNull()?.message.orEmpty()
        assertTrue(schoolErrLinked.contains("officialjaiby@gmail.com"))
        assertTrue(schoolErrLinked.contains("Resume Sync"))

        val schoolErrUnlinked = schoolService.createSchool(unlinkedUser, "Leno Academy", "Desc", "STEM", "Kano", "Kano")
            .exceptionOrNull()?.message.orEmpty()
        assertTrue(schoolErrUnlinked.contains("Connect Google"))

        val postErrLinked = communityService.createPost(linkedUser, "Hello!", "", emptyList())
            .exceptionOrNull()?.message.orEmpty()
        assertTrue(postErrLinked.contains("officialjaiby@gmail.com"))
        assertTrue(postErrLinked.contains("Resume Sync"))
    }

    private class FakeAppDatabase(
        private val fakeUserDao: UserDao,
        private val fakeMessageDao: MessageDao,
        private val fakeClassDao: ClassDao? = null
    ) : AppDatabase() {
        override fun userDao(): UserDao = fakeUserDao
        override fun messageDao(): MessageDao = fakeMessageDao
        override fun friendshipDao(): FriendshipDao = stubDao()
        override fun blockReportDao(): BlockReportDao = stubDao()
        override fun userSettingsDao(): UserSettingsDao = stubDao()
        override fun notificationDao(): NotificationDao = stubDao()
        override fun classDao(): ClassDao = fakeClassDao ?: stubDao()
        override fun enrollmentDao(): EnrollmentDao = stubDao()
        override fun teacherRoleDao(): TeacherRoleDao = stubDao()
        override fun lessonDao(): LessonDao = stubDao()
        override fun classQuestionDao(): ClassQuestionDao = stubDao()
        @Deprecated("Deprecated in RoomDatabase")
        override fun clearAllTables() {}
        override fun createInvalidationTracker(): InvalidationTracker {
            throw UnsupportedOperationException("Not needed in unit test")
        }
        override fun createOpenHelper(config: androidx.room.DatabaseConfiguration): SupportSQLiteOpenHelper {
            throw UnsupportedOperationException("Not needed in unit test")
        }

        private inline fun <reified T : Any> stubDao(): T {
            @Suppress("UNCHECKED_CAST")
            return Proxy.newProxyInstance(
                T::class.java.classLoader,
                arrayOf(T::class.java)
            ) { _, method, _ ->
                when (method.returnType) {
                    Flow::class.java -> MutableStateFlow(emptyList<Any>())
                    java.lang.Integer.TYPE, java.lang.Integer::class.java -> 0
                    java.lang.Long.TYPE, java.lang.Long::class.java -> 0L
                    java.lang.Boolean.TYPE, java.lang.Boolean::class.java -> false
                    List::class.java -> emptyList<Any>()
                    else -> null
                }
            } as T
        }
    }

    private class InMemoryUserDao : UserDao {
        private val lock = Any()
        private val usersFlow = MutableStateFlow<List<UserEntity>>(emptyList())

        override fun getAllUsers(): Flow<List<UserEntity>> = usersFlow
        override suspend fun getAllUsersSync(): List<UserEntity> = usersFlow.value
        override fun getCurrentUser(): Flow<UserEntity?> = usersFlow.map { it.firstOrNull { u -> u.isCurrentUser } }
        override suspend fun getCurrentUserSync(): UserEntity? = usersFlow.value.firstOrNull { it.isCurrentUser }
        override fun getUserById(userId: String): Flow<UserEntity?> = usersFlow.map { it.firstOrNull { u -> u.userId == userId } }
        override suspend fun getUserByIdSync(userId: String): UserEntity? = usersFlow.value.firstOrNull { it.userId == userId }
        override suspend fun getUserByUsernameSync(username: String): UserEntity? = usersFlow.value.firstOrNull { it.username.equals(username, ignoreCase = true) }
        override suspend fun getUserByLinoIdSync(linoId: String): UserEntity? = usersFlow.value.firstOrNull { it.linoId.equals(linoId, ignoreCase = true) }
        override suspend fun getAllUsersByLinoIdSync(linoId: String): List<UserEntity> = usersFlow.value.filter { it.linoId.equals(linoId, ignoreCase = true) }
        override fun getAllUsersByLinoId(linoId: String): Flow<List<UserEntity>> = usersFlow.map { list -> list.filter { it.linoId.equals(linoId, ignoreCase = true) } }
        override suspend fun getUserByDisplayNameSync(displayName: String): UserEntity? = usersFlow.value.firstOrNull { it.displayName.equals(displayName, ignoreCase = true) }
        override suspend fun getUserByEmailSync(email: String): UserEntity? = usersFlow.value.firstOrNull { it.email.equals(email, ignoreCase = true) }
        override suspend fun getUserByGoogleEmailSync(googleEmail: String): UserEntity? = usersFlow.value.firstOrNull { it.googleEmail.equals(googleEmail, ignoreCase = true) }
        override suspend fun getUserByRecoveryEmailSync(recoveryEmail: String): UserEntity? = usersFlow.value.firstOrNull { it.recoveryEmail.equals(recoveryEmail, ignoreCase = true) }
        override suspend fun getUserByIdentifierSync(identifier: String): UserEntity? = usersFlow.value.firstOrNull {
            it.userId == identifier || it.username.equals(identifier, true) || it.linoId.equals(identifier, true)
        }
        override suspend fun getUserByPhoneSync(rawPhone: String, normalizedPhone: String): UserEntity? = null
        override fun searchUsers(query: String, currentUserId: String): Flow<List<UserEntity>> = usersFlow.map { list ->
            list.filter { it.userId != currentUserId && (it.username.contains(query, true) || it.displayName.contains(query, true) || it.linoId.contains(query, true)) }
        }
        override suspend fun searchUsersSync(query: String, currentUserId: String): List<UserEntity> =
            usersFlow.value.filter { !it.isCurrentUser && it.userId != currentUserId && (it.username.contains(query, true) || it.displayName.contains(query, true) || it.linoId.contains(query, true)) }
        override fun getContactsForUser(userId: String): Flow<List<UserEntity>> = MutableStateFlow(emptyList())
        override fun getPendingRequestUsers(userId: String): Flow<List<UserEntity>> = MutableStateFlow(emptyList())
        override suspend fun insertUser(user: UserEntity) {
            synchronized(lock) {
                val map = usersFlow.value.associateBy { it.userId }.toMutableMap()
                map[user.userId] = user
                usersFlow.value = map.values.toList()
            }
        }
        override suspend fun insertUsers(users: List<UserEntity>) {
            synchronized(lock) {
                val map = usersFlow.value.associateBy { it.userId }.toMutableMap()
                users.forEach { map[it.userId] = it }
                usersFlow.value = map.values.toList()
            }
        }
        override suspend fun updateUser(user: UserEntity) = insertUser(user)
        override suspend fun clearCurrentUser() {
            synchronized(lock) {
                usersFlow.value = usersFlow.value.map { it.copy(isCurrentUser = false) }
            }
        }
        override suspend fun setCurrentUser(userId: String) {
            synchronized(lock) {
                usersFlow.value = usersFlow.value.map { it.copy(isCurrentUser = it.userId == userId) }
            }
        }
        override suspend fun updateOnlineStatus(userId: String, isOnline: Boolean, lastSeen: Long) {
            synchronized(lock) {
                usersFlow.value = usersFlow.value.map { if (it.userId == userId) it.copy(isOnline = isOnline, lastSeen = lastSeen) else it }
            }
        }
        override suspend fun deleteUser(userId: String) {
            synchronized(lock) {
                usersFlow.value = usersFlow.value.filterNot { it.userId == userId }
            }
        }
        override suspend fun deleteNonOfficialUsers() {}
        override suspend fun purgeDemoAccounts() {
            synchronized(lock) {
                usersFlow.value = usersFlow.value.filterNot { u ->
                    (u.userId == "usr_officialjaiby_2026" && !u.googleEmail.equals("officialjaiby@gmail.com", ignoreCase = true))
                }
            }
        }
        override suspend fun deleteDemoTeachers() {}
        override suspend fun updateUserRole(userId: String, role: String, assignedSubject: String) {}
        override suspend fun updateUserTeacherStatus(userId: String, teacherStatus: String, teacherSubject: String, updatedAt: Long) {}
        override suspend fun approveUserAsTeacher(userId: String, teacherSubject: String, updatedAt: Long) {}
        override suspend fun clearDemoAvatars() {}
        override suspend fun setUserRestricted(userId: String, restricted: Boolean, updatedAt: Long) {}
        override suspend fun markUserVerified(userId: String, updatedAt: Long) {}
        override fun getTeachers(): Flow<List<UserEntity>> = MutableStateFlow(emptyList())
        override fun getStudents(): Flow<List<UserEntity>> = MutableStateFlow(emptyList())
    }

    private class InMemoryMessageDao : MessageDao {
        private val messagesFlow = MutableStateFlow<List<MessageEntity>>(emptyList())

        override fun getMessagesBetweenUsers(user1Id: String, user2Id: String): Flow<List<MessageEntity>> =
            messagesFlow.map { list -> list.filter { (it.senderId == user1Id && it.receiverId == user2Id) || (it.senderId == user2Id && it.receiverId == user1Id) } }
        override fun getMessagesBetweenUserAliases(user1Ids: List<String>, user2Ids: List<String>): Flow<List<MessageEntity>> =
            messagesFlow.map { list -> list.filter { (it.senderId in user1Ids && it.receiverId in user2Ids) || (it.senderId in user2Ids && it.receiverId in user1Ids) } }
        override suspend fun getMessagesBetweenUserAliasesSync(user1Ids: List<String>, user2Ids: List<String>): List<MessageEntity> =
            messagesFlow.value.filter { (it.senderId in user1Ids && it.receiverId in user2Ids) || (it.senderId in user2Ids && it.receiverId in user1Ids) }
        override suspend fun getMessagesBetweenUsersSync(user1Id: String, user2Id: String): List<MessageEntity> =
            messagesFlow.value.filter { (it.senderId == user1Id && it.receiverId == user2Id) || (it.senderId == user2Id && it.receiverId == user1Id) }
        override fun getAllMessagesForUser(currentUserId: String): Flow<List<MessageEntity>> =
            messagesFlow.map { list -> list.filter { it.senderId == currentUserId || it.receiverId == currentUserId } }
        override suspend fun getAllMessagesForUserSync(currentUserId: String): List<MessageEntity> =
            messagesFlow.value.filter { it.senderId == currentUserId || it.receiverId == currentUserId }
        override suspend fun getAllMessagesForUserAliasesSync(userAliases: List<String>): List<MessageEntity> =
            messagesFlow.value.filter { it.senderId in userAliases || it.receiverId in userAliases }
        override fun getChatPartnersForUserAliases(userAliases: List<String>): Flow<List<UserEntity>> = MutableStateFlow(emptyList())
        override fun getChatPartnerIdsForUserAliases(userAliases: List<String>): Flow<List<String>> = MutableStateFlow(emptyList())
        override suspend fun getChatPartnerIdsForUserAliasesSync(userAliases: List<String>): List<String> = emptyList()
        override fun getLastMessageBetweenAliases(user1Ids: List<String>, user2Ids: List<String>): Flow<MessageEntity?> =
            messagesFlow.map { list ->
                list.filter { (it.senderId in user1Ids && it.receiverId in user2Ids) || (it.senderId in user2Ids && it.receiverId in user1Ids) }
                    .maxByOrNull { it.timestamp }
            }
        override suspend fun getLastMessageBetweenAliasesSync(user1Ids: List<String>, user2Ids: List<String>): MessageEntity? =
            messagesFlow.value.filter { (it.senderId in user1Ids && it.receiverId in user2Ids) || (it.senderId in user2Ids && it.receiverId in user1Ids) }
                .maxByOrNull { it.timestamp }
        override fun getUnreadCountFromUser(currentUserId: String, otherUserId: String): Flow<Int> =
            getUnreadCountFromUserAliases(listOf(currentUserId), listOf(otherUserId))
        override fun getUnreadCountFromUserAliases(currentUserIds: List<String>, otherUserIds: List<String>): Flow<Int> =
            messagesFlow.map { list ->
                list.count { it.receiverId in currentUserIds && it.senderId in otherUserIds && !it.status.equals("READ", true) && !it.read }
            }
        override fun getTotalUnreadCountForUserAliases(currentUserIds: List<String>): Flow<Int> =
            messagesFlow.map { list ->
                list.count { it.receiverId in currentUserIds && it.senderId !in currentUserIds && !it.status.equals("READ", true) && !it.read }
            }
        override fun getUnreadSenderIdsForUserAliases(currentUserIds: List<String>): Flow<List<String>> =
            messagesFlow.map { list ->
                list.filter { it.receiverId in currentUserIds && it.senderId !in currentUserIds && !it.status.equals("READ", true) && !it.read }
                    .map { it.senderId }
                    .distinct()
            }
        override suspend fun insertMessage(message: MessageEntity) {
            val map = messagesFlow.value.associateBy { it.messageId }.toMutableMap()
            map[message.messageId] = message
            messagesFlow.value = map.values.toList()
        }
        override suspend fun insertMessages(messages: List<MessageEntity>) {
            val map = messagesFlow.value.associateBy { it.messageId }.toMutableMap()
            messages.forEach { map[it.messageId] = it }
            messagesFlow.value = map.values.toList()
        }
        override suspend fun markMessagesAsRead(currentUserId: String, otherUserId: String) =
            markMessagesAsReadWithAliases(listOf(currentUserId), listOf(otherUserId))
        override suspend fun markSentMessagesAsRead(senderId: String, receiverId: String) {}
        override suspend fun markMessagesAsReadWithAliases(currentUserIds: List<String>, otherUserIds: List<String>) {
            messagesFlow.value = messagesFlow.value.map {
                if (it.receiverId in currentUserIds && it.senderId in otherUserIds) it.copy(status = "READ", read = true) else it
            }
        }
        override suspend fun getMessageByIdSync(messageId: String): MessageEntity? = messagesFlow.value.firstOrNull { it.messageId == messageId }
        override suspend fun getMessagesByIdsSync(ids: List<String>): List<MessageEntity> = messagesFlow.value.filter { it.messageId in ids }
        override suspend fun getPendingMessagesForUserSync(currentUserId: String): List<MessageEntity> = emptyList()
        override suspend fun updateMessageStatus(messageId: String, status: String) {
            messagesFlow.value = messagesFlow.value.map {
                if (it.messageId == messageId) it.copy(status = if (status.equals("READ", true)) "READ" else status, read = it.read || status.equals("READ", true)) else it
            }
        }
        override suspend fun updateMessageReadStatus(messageId: String, read: Boolean) {
            messagesFlow.value = messagesFlow.value.map {
                if (it.messageId == messageId) it.copy(read = read, status = if (read) "READ" else it.status) else it
            }
        }
        override suspend fun updateMessageReaction(messageId: String, reaction: String?) {
            messagesFlow.value = messagesFlow.value.map {
                if (it.messageId == messageId) it.copy(reaction = reaction) else it
            }
        }
        override suspend fun editMessageText(messageId: String, newText: String, editedAt: Long) {
            messagesFlow.value = messagesFlow.value.map {
                if (it.messageId == messageId) it.copy(text = newText, editedAt = editedAt) else it
            }
        }
        override suspend fun migrateSenderId(oldUid: String, newUid: String) {}
        override suspend fun migrateReceiverId(oldUid: String, newUid: String) {}
        override suspend fun deleteConversation(user1Id: String, user2Id: String) {}
        override suspend fun deleteMessageById(messageId: String) {}
        override suspend fun clearMessagesForUser(userId: String) {}
        override suspend fun deleteCorruptedSelfMessages() {}
        override suspend fun deleteAllMessages() { messagesFlow.value = emptyList() }
    }

    private class InMemoryClassDao : ClassDao {
        private val classesFlow = MutableStateFlow<List<ClassEntity>>(emptyList())

        override fun getPublishedClasses(): Flow<List<ClassEntity>> =
            classesFlow.map { it.filter { c -> c.status == "PUBLISHED" } }
        override fun getAllClasses(): Flow<List<ClassEntity>> = classesFlow
        override fun getPublishedClassesBySubject(subject: String): Flow<List<ClassEntity>> =
            classesFlow.map { it.filter { c -> c.subject == subject && c.status == "PUBLISHED" } }
        override fun getClassesBySubject(subject: String): Flow<List<ClassEntity>> =
            classesFlow.map { it.filter { c -> c.subject == subject } }
        override fun getClassesByInstructor(instructorUserId: String): Flow<List<ClassEntity>> =
            classesFlow.map { it.filter { c -> c.instructorUserId == instructorUserId } }
        override fun getClassById(classId: String): Flow<ClassEntity?> =
            classesFlow.map { it.firstOrNull { c -> c.classId == classId } }
        override suspend fun getClassByIdSync(classId: String): ClassEntity? =
            classesFlow.value.firstOrNull { it.classId == classId }
        override suspend fun getClassCount(): Int = classesFlow.value.size
        override suspend fun insertClass(classEntity: ClassEntity) {
            val map = classesFlow.value.associateBy { it.classId }.toMutableMap()
            map[classEntity.classId] = classEntity
            classesFlow.value = map.values.toList()
        }
        override suspend fun insertClasses(classes: List<ClassEntity>) {
            val map = classesFlow.value.associateBy { it.classId }.toMutableMap()
            classes.forEach { map[it.classId] = it }
            classesFlow.value = map.values.toList()
        }
        override suspend fun updateClass(classEntity: ClassEntity) = insertClass(classEntity)
        override suspend fun updateClassStatus(classId: String, status: String) {
            classesFlow.value = classesFlow.value.map { if (it.classId == classId) it.copy(status = status) else it }
        }
        override suspend fun updateLessonCount(classId: String, count: Int) {
            classesFlow.value = classesFlow.value.map { if (it.classId == classId) it.copy(lessonCount = count) else it }
        }
        override suspend fun updatePinnedAnnouncement(classId: String, announcement: String, updatedAt: Long) {
            classesFlow.value = classesFlow.value.map {
                if (it.classId == classId) it.copy(pinnedAnnouncement = announcement, pinnedAnnouncementAt = updatedAt) else it
            }
        }
        override suspend fun deleteClassById(classId: String) {
            classesFlow.value = classesFlow.value.filterNot { it.classId == classId }
        }
        override suspend fun deleteDemoClasses() {}
        override suspend fun deleteClassesByIds(classIds: List<String>) {
            classesFlow.value = classesFlow.value.filterNot { it.classId in classIds }
        }
        override suspend fun incrementEnrolledStudents(classId: String) {
            classesFlow.value = classesFlow.value.map {
                if (it.classId == classId) it.copy(enrolledStudentsCount = it.enrolledStudentsCount + 1) else it
            }
        }
        override suspend fun decrementEnrolledStudents(classId: String) {
            classesFlow.value = classesFlow.value.map {
                if (it.classId == classId) it.copy(enrolledStudentsCount = (it.enrolledStudentsCount - 1).coerceAtLeast(0)) else it
            }
        }
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val map = linkedMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = map.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = (map[key] as? String) ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (map[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = (map[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (map[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (map[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (map[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = map.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = linkedMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values?.toSet() }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
            override fun clear() = apply { clearAll = true }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (clearAll) map.clear()
                for ((k, v) in pending) {
                    if (v == null) map.remove(k) else map[k] = v
                }
            }
        }
    }
}
