package com.example

import com.example.data.entity.LenoBadgeTier
import com.example.data.entity.NotificationEntity
import com.example.data.entity.UserEntity
import com.example.data.model.CommunityNotificationType
import com.example.data.model.CommunityParser
import com.example.util.TimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityFeatureTest {

    private val studentUser = UserEntity(
        userId = "usr_student_1",
        username = "amira_student",
        displayName = "Amira Bello",
        role = "USER",
        teacherStatus = "NOT_APPLIED",
        googleEmail = "amira@gmail.com",
        isVerified = true // Even with legacy flag or Google protection, students do not get a badge
    )

    private val officialLenoUser = UserEntity(
        userId = "official_leno_account",
        username = "leno",
        displayName = "Official Leno",
        role = "OFFICIAL",
        isOfficial = true,
        isVerified = true
    )

    private val teacherUser = UserEntity(
        userId = "usr_teacher_1",
        username = "prof_kemi",
        displayName = "Kemi Adeyemi",
        role = "TEACHER",
        teacherStatus = "APPROVED",
        isVerified = true
    )

    private val adminUser = UserEntity(
        userId = "usr_admin_1",
        username = "leno_admin",
        displayName = "Leno Admin",
        role = "ADMIN"
    )

    private val ownerUser = UserEntity(
        userId = "usr_officialjaiby_2026",
        username = "officialjaiby",
        displayName = "Jaiby Official",
        role = "OWNER",
        isOfficial = true,
        isVerified = true
    )

    private val allUsers = listOf(studentUser, teacherUser, adminUser, ownerUser)

    @Test
    fun `extractHashtags accepts arbitrary tags and deduplicates case-insensitively`() {
        val text = "Building #Leno for #Education and #Future! #leno #LENO #Students #Teachers #SchoolLife #MyCustomTag_2026"
        val normalized = CommunityParser.extractHashtags(text)

        assertEquals(
            listOf(
                "leno",
                "education",
                "future",
                "students",
                "teachers",
                "schoollife",
                "mycustomtag_2026"
            ),
            normalized
        )

        val pairs = CommunityParser.extractHashtagPairs(text)
        assertEquals("leno" to "Leno", pairs.first())
        assertEquals(7, pairs.size)
    }

    @Test
    fun `extractHashtags enforces boundary and max cap`() {
        val manyTags = (1..20).joinToString(" ") { "#Topic$it" }
        val extracted = CommunityParser.extractHashtags(manyTags)
        assertEquals(15, extracted.size)

        val embedded = "Check email#notATag but read #ValidTag and (#Another_Tag)."
        assertEquals(listOf("validtag", "another_tag"), CommunityParser.extractHashtags(embedded))
    }

    @Test
    fun `resolveVerifiedMentions resolves real users across roles and blocks fake mentions`() {
        val text = "Shoutout to @Prof_Kemi, @amira_student, @leno_admin, @officialjaiby, and @fake_ghost_user!"
        val resolved = CommunityParser.resolveVerifiedMentions(text, allUsers)

        val resolvedIds = resolved.map { it.userId }
        assertEquals(
            listOf("usr_teacher_1", "usr_student_1", "usr_admin_1", "usr_officialjaiby_2026"),
            resolvedIds
        )
        assertFalse(resolved.any { it.username.equals("fake_ghost_user", ignoreCase = true) })
    }

    @Test
    fun `findActiveMentionQuery and insertMention handle autocomplete accurately`() {
        val draft = "Ask @prof"
        val queryState = CommunityParser.findActiveMentionQuery(draft, draft.length)
        assertNotNull(queryState)
        assertEquals(4, queryState!!.startIndex)
        assertEquals(9, queryState.endIndex)
        assertEquals("prof", queryState.query)

        val (updatedText, nextCursor) = CommunityParser.insertMention(draft, queryState, "prof_kemi")
        assertEquals("Ask @prof_kemi ", updatedText)
        assertEquals(updatedText.length, nextCursor)

        // Email address without whitespace boundary before @ must NOT trigger mention popup
        val emailDraft = "contact@leno"
        assertNull(CommunityParser.findActiveMentionQuery(emailDraft, emailDraft.length))
    }

    @Test
    fun `searchMentionCandidates matches name or username and excludes caller`() {
        val byName = CommunityParser.searchMentionCandidates(
            query = "Adeyemi",
            registeredUsers = allUsers,
            excludeUserId = studentUser.userId
        )
        assertEquals(listOf(teacherUser), byName)

        val emptyQuery = CommunityParser.searchMentionCandidates(
            query = "",
            registeredUsers = allUsers,
            excludeUserId = studentUser.userId
        )
        assertFalse(emptyQuery.any { it.userId == studentUser.userId })
        assertEquals(3, emptyQuery.size)
    }

    @Test
    fun `resolveAuthorRole maps each Leno account tier cleanly`() {
        assertEquals("Owner", CommunityParser.resolveAuthorRole(ownerUser))
        assertEquals("Official", CommunityParser.resolveAuthorRole(officialLenoUser))
        assertEquals("Admin", CommunityParser.resolveAuthorRole(adminUser))
        assertEquals("Teacher", CommunityParser.resolveAuthorRole(teacherUser))
        assertEquals("Student", CommunityParser.resolveAuthorRole(studentUser))
    }

    @Test
    fun `badge tiers assign Gold to Owner and Official Leno, Green to Teachers, and None to Students`() {
        assertEquals(LenoBadgeTier.GOLD_OFFICIAL, ownerUser.badgeTier)
        assertTrue(ownerUser.hasGoldBadge)
        assertTrue(ownerUser.hasVerifiedBadge)

        assertEquals(LenoBadgeTier.GOLD_OFFICIAL, officialLenoUser.badgeTier)
        assertTrue(officialLenoUser.hasGoldBadge)
        assertTrue(officialLenoUser.hasVerifiedBadge)

        assertEquals(LenoBadgeTier.GREEN_TEACHER, teacherUser.badgeTier)
        assertFalse(teacherUser.hasGoldBadge)
        assertTrue(teacherUser.hasGreenBadge)
        assertTrue(teacherUser.hasVerifiedBadge)

        assertEquals(LenoBadgeTier.NONE, studentUser.badgeTier)
        assertFalse(studentUser.hasGoldBadge)
        assertFalse(studentUser.hasGreenBadge)
        assertFalse(studentUser.hasVerifiedBadge)

        // Resolve fallback when live author is not yet cached locally
        assertEquals(
            LenoBadgeTier.GOLD_OFFICIAL,
            CommunityParser.resolveBadgeTier(null, "Owner", false, ownerUser.userId, ownerUser.username)
        )
        assertEquals(
            LenoBadgeTier.GOLD_OFFICIAL,
            CommunityParser.resolveBadgeTier(null, "Official", true, officialLenoUser.userId, officialLenoUser.username)
        )
        assertEquals(
            LenoBadgeTier.GREEN_TEACHER,
            CommunityParser.resolveBadgeTier(null, "Teacher", false, teacherUser.userId, teacherUser.username)
        )
        assertEquals(
            LenoBadgeTier.NONE,
            CommunityParser.resolveBadgeTier(null, "Student", false, studentUser.userId, studentUser.username)
        )
    }

    @Test
    fun `community notifications remain distinct from private chat and system alerts`() {
        assertTrue(CommunityNotificationType.isCommunityType(CommunityNotificationType.LIKE))
        assertTrue(CommunityNotificationType.isCommunityType(CommunityNotificationType.COMMENT))
        assertTrue(CommunityNotificationType.isCommunityType(CommunityNotificationType.REPLY))
        assertTrue(CommunityNotificationType.isCommunityType(CommunityNotificationType.MENTION))
        assertTrue(CommunityNotificationType.isCommunityType(CommunityNotificationType.FOLLOW))

        assertFalse(CommunityNotificationType.isCommunityType("MESSAGE"))
        assertFalse(CommunityNotificationType.isCommunityType("FRIEND_REQUEST"))
        assertFalse(CommunityNotificationType.isCommunityType("SYSTEM"))

        val notif = NotificationEntity(
            id = "notif_1",
            userId = studentUser.userId,
            senderId = teacherUser.userId,
            title = "Kemi Adeyemi mentioned you",
            body = "Great question on #Education!",
            type = CommunityNotificationType.MENTION,
            targetId = "post_abc123"
        )
        assertEquals("post_abc123", notif.targetId)
    }

    @Test
    fun `follow doc id and UserFollowRecord serialize cleanly`() {
        val docId = com.example.data.service.CommunityService.buildFollowDocId(" user_a ", " user_b ")
        assertEquals("user_a_user_b", docId)

        val record = com.example.data.model.UserFollowRecord(
            id = docId,
            followerId = studentUser.userId,
            followedId = teacherUser.userId,
            followerName = studentUser.displayName,
            followerUsername = studentUser.username,
            followedName = teacherUser.displayName,
            followedUsername = teacherUser.username,
            followedIsVerified = true,
            createdAt = 12345L
        )
        assertEquals("usr_student_1", record.followerId)
        assertEquals("usr_teacher_1", record.followedId)
        assertTrue(record.followedIsVerified)
    }

    @Test
    fun `formatTimeAgo formats recent and past timestamps cleanly`() {
        val now = System.currentTimeMillis()
        assertEquals("Just now", TimeUtils.formatTimeAgo(now - 5_000L))
        assertEquals("5m ago", TimeUtils.formatTimeAgo(now - 5 * 60_000L))
        assertEquals("2h ago", TimeUtils.formatTimeAgo(now - 2 * 3_600_000L))
        assertEquals("3d ago", TimeUtils.formatTimeAgo(now - 3 * 86_400_000L))
    }

    @Test
    fun `edited post preserves createdAt while updating editedAt and newly added tags`() {
        val original = com.example.data.model.CommunityPost(
            id = "post_edit_1",
            authorId = teacherUser.userId,
            authorName = teacherUser.displayName,
            authorUsername = teacherUser.username,
            text = "Initial note #Leno",
            hashtags = listOf("leno"),
            createdAt = 1_700_000_000_000L,
            updatedAt = 1_700_000_000_000L,
            editedAt = 0L
        )
        assertFalse(original.editedAt > original.createdAt)

        val editedText = "Updated note with @amira_student and #Physics #Leno"
        val editedTags = CommunityParser.extractHashtags(editedText)
        val newlyAddedTags = editedTags.filterNot { it in original.hashtags }
        val editedMentions = CommunityParser.resolveVerifiedMentions(editedText, allUsers)

        val updated = original.copy(
            text = editedText,
            hashtags = editedTags,
            mentionUids = editedMentions.map { it.userId },
            mentionUsernames = editedMentions.map { it.username.lowercase() },
            updatedAt = original.createdAt + 60_000L,
            editedAt = original.createdAt + 60_000L
        )

        assertTrue(updated.editedAt > updated.createdAt)
        assertEquals(listOf("physics"), newlyAddedTags)
        assertEquals(listOf("usr_student_1"), updated.mentionUids)
    }

    @Test
    fun `searchPeopleDirectory matches username, displayName, and Leno ID while excluding caller`() {
        val teacherWithId = teacherUser.copy(linoId = "LEN-99887766")
        val users = listOf(studentUser, teacherWithId, adminUser, ownerUser, officialLenoUser)

        // Search by @username
        val byUsername = CommunityParser.searchPeopleDirectory("@prof_kemi", users, excludeUserId = studentUser.userId)
        assertEquals(listOf(teacherWithId), byUsername)

        // Search by Leno ID (full or numeric suffix)
        val byLenoId = CommunityParser.searchPeopleDirectory("99887766", users, excludeUserId = studentUser.userId)
        assertEquals(listOf(teacherWithId), byLenoId)

        // Self is excluded even when query matches
        val selfExcluded = CommunityParser.searchPeopleDirectory("amira", users, excludeUserId = studentUser.userId)
        assertTrue(selfExcluded.isEmpty())
    }

    @Test
    fun `suggestPeopleToFollow prioritizes Gold and Green badge accounts and filters already followed`() {
        val users = listOf(studentUser, teacherUser, adminUser, ownerUser, officialLenoUser)
        val suggested = CommunityParser.suggestPeopleToFollow(
            registeredUsers = users,
            excludeUserId = studentUser.userId,
            alreadyFollowingIds = setOf(ownerUser.userId)
        )

        assertFalse(suggested.any { it.userId == studentUser.userId })
        assertFalse(suggested.any { it.userId == ownerUser.userId })
        assertEquals(officialLenoUser.userId, suggested.first().userId)
        assertEquals(teacherUser.userId, suggested[1].userId)
    }

    @Test
    fun `CommunityPost defaults viewCount to 0 and formatCompactCount formats compact metrics`() {
        val post = com.example.data.model.CommunityPost(
            id = "post_views_1",
            authorId = studentUser.userId,
            text = "Hello #Leno"
        )
        assertEquals(0L, post.viewCount)
        assertEquals("0", CommunityParser.formatCompactCount(-5L))
        assertEquals("0", CommunityParser.formatCompactCount(0L))
        assertEquals("999", CommunityParser.formatCompactCount(999L))
        assertEquals("1.2K", CommunityParser.formatCompactCount(1_200L))
        assertEquals("10K", CommunityParser.formatCompactCount(10_000L))
        assertEquals("1.5M", CommunityParser.formatCompactCount(1_500_000L))
    }

    @Test
    fun `CommunityRepost, repostCount default, doc id builder, and REPOST notification work cleanly`() {
        val post = com.example.data.model.CommunityPost(
            id = "post_repost_1",
            authorId = teacherUser.userId,
            text = "Study tip #Leno"
        )
        assertEquals(0L, post.repostCount)

        val docId = com.example.data.service.CommunityService.buildRepostDocId(" usr_student_1 ", " post_repost_1 ")
        assertEquals("usr_student_1_post_repost_1", docId)

        val repost = com.example.data.model.CommunityRepost(
            id = docId,
            postId = post.id,
            reposterId = studentUser.userId,
            reposterName = studentUser.displayName,
            reposterUsername = studentUser.username,
            originalAuthorId = teacherUser.userId,
            createdAt = 99999L
        )
        assertEquals(post.id, repost.postId)
        assertEquals(studentUser.userId, repost.reposterId)
        assertEquals(teacherUser.userId, repost.originalAuthorId)
        assertTrue(CommunityNotificationType.isCommunityType(CommunityNotificationType.REPOST))
    }

    @Test
    fun `profile editing guard excludes only automated official leno channel and not owner or other users`() {
        val canEditOwner = ownerUser.userId != com.example.data.LenoRepository.OFFICIAL_LENO_ID
        val canEditStudent = studentUser.userId != com.example.data.LenoRepository.OFFICIAL_LENO_ID
        val canEditTeacher = teacherUser.userId != com.example.data.LenoRepository.OFFICIAL_LENO_ID
        val canEditSystemBot = officialLenoUser.userId != com.example.data.LenoRepository.OFFICIAL_LENO_ID

        assertTrue(canEditOwner)
        assertTrue(canEditStudent)
        assertTrue(canEditTeacher)
        assertFalse(canEditSystemBot)
    }

    @Test
    fun `NigeriaProfileOptions includes all 36 states plus FCT Abuja and study tracks`() {
        val states = com.example.data.model.NigeriaProfileOptions.NIGERIAN_STATES
        assertEquals(37, states.size)
        assertTrue(states.contains("FCT Abuja"))
        assertTrue(states.contains("Lagos"))
        assertTrue(states.contains("Kano"))
        assertTrue(states.contains("Rivers"))

        val tracks = com.example.data.model.NigeriaProfileOptions.STUDY_TRACKS
        assertTrue(tracks.contains("JAMB / UTME"))
        assertTrue(tracks.contains("WAEC / NECO"))

        val profiledStudent = studentUser.copy(stateLocation = "Kano", studyTrack = "JAMB / UTME")
        assertEquals("Kano", profiledStudent.stateLocation)
        assertEquals("JAMB / UTME", profiledStudent.studyTrack)
    }

    @Test
    fun `Ask and Solve normalization, status flags, solution counting, and helper badges work cleanly`() {
        assertEquals(
            com.example.data.model.CommunityPost.POST_TYPE_HELP,
            CommunityParser.normalizePostType("help")
        )
        assertEquals(
            com.example.data.model.CommunityPost.POST_TYPE_STANDARD,
            CommunityParser.normalizePostType("unknown")
        )
        assertEquals("General", CommunityParser.normalizeHelpTopic("   "))
        assertEquals("Maths", CommunityParser.normalizeHelpTopic("  Maths  "))

        val openHelp = com.example.data.model.CommunityPost(
            id = "help_1",
            authorId = studentUser.userId,
            postType = com.example.data.model.CommunityPost.POST_TYPE_HELP,
            helpTopic = "Maths",
            helpStatus = com.example.data.model.CommunityPost.HELP_STATUS_OPEN
        )
        assertTrue(openHelp.isHelpRequest)
        assertFalse(openHelp.isSolvedHelp)

        val incompleteSolved = openHelp.copy(
            helpStatus = com.example.data.model.CommunityPost.HELP_STATUS_SOLVED,
            acceptedCommentId = ""
        )
        assertFalse(incompleteSolved.isSolvedHelp)

        val solvedHelp = openHelp.copy(
            helpStatus = com.example.data.model.CommunityPost.HELP_STATUS_SOLVED,
            acceptedCommentId = "cmt_1",
            acceptedSolverId = teacherUser.userId,
            acceptedSolverName = teacherUser.displayName,
            acceptedSolverUsername = teacherUser.username
        )
        assertTrue(solvedHelp.isHelpRequest)
        assertTrue(solvedHelp.isSolvedHelp)

        val standardPost = com.example.data.model.CommunityPost(
            id = "std_1",
            authorId = teacherUser.userId
        )
        assertFalse(standardPost.isHelpRequest)
        assertFalse(standardPost.isSolvedHelp)

        val posts = listOf(
            openHelp,
            solvedHelp,
            solvedHelp.copy(id = "help_2", acceptedSolverId = teacherUser.userId),
            solvedHelp.copy(id = "help_3", acceptedSolverId = adminUser.userId)
        )
        val counts = CommunityParser.countHelpfulSolutionsBySolver(posts)
        assertEquals(2, counts[teacherUser.userId])
        assertEquals(1, counts[adminUser.userId])
        assertNull(counts[studentUser.userId])

        assertEquals(CommunityParser.HelperRankBadge.NONE, CommunityParser.resolveHelperBadge(0))
        assertEquals(CommunityParser.HelperRankBadge.VERIFIED_HELPER, CommunityParser.resolveHelperBadge(1))
        assertEquals(CommunityParser.HelperRankBadge.VERIFIED_HELPER, CommunityParser.resolveHelperBadge(4))
        assertEquals(CommunityParser.HelperRankBadge.TOP_SOLVER, CommunityParser.resolveHelperBadge(5))
        assertEquals(CommunityParser.HelperRankBadge.TOP_SOLVER, CommunityParser.resolveHelperBadge(14))
        assertEquals(CommunityParser.HelperRankBadge.MASTER_SOLVER, CommunityParser.resolveHelperBadge(15))

        assertTrue(CommunityNotificationType.isCommunityType(CommunityNotificationType.SOLUTION))
    }

    @Test
    fun `TeacherApplicationItem parses both credential photo and document file tags cleanly`() {
        val item = com.example.data.model.TeacherApplicationItem(
            userId = "u_apply_1",
            certificateDocumentName = "B.Sc Certificate [Photo: data:image/jpeg;base64,/9j/4AAQ] [File: transcript.pdf | data:application/pdf;base64,JVBERi0x]"
        )

        assertTrue(item.hasCredentialAttachments)
        assertEquals("B.Sc Certificate", item.credentialLabel)
        assertEquals("data:image/jpeg;base64,/9j/4AAQ", item.credentialPhotoUrl)
        assertEquals("transcript.pdf", item.credentialFileName)
        assertEquals("data:application/pdf;base64,JVBERi0x", item.credentialFileUrl)

        val emptyItem = com.example.data.model.TeacherApplicationItem(userId = "u_apply_2", certificateDocumentName = "")
        assertFalse(emptyItem.hasCredentialAttachments)
        assertNull(emptyItem.credentialPhotoUrl)
        assertNull(emptyItem.credentialFileName)
        assertNull(emptyItem.credentialFileUrl)
    }

    @Test
    fun `mergeTeacherApplicationSources preserves credential files across legacy and pending user sources`() {
        val svc = com.example.data.service.RemoteAccountService()
        val primaryNoFile = com.example.data.model.TeacherApplicationItem(
            userId = "u_merge_1",
            applicantName = "Zainab Musa",
            subject = "Physics",
            status = "PENDING",
            submittedAt = 2000L,
            certificateDocumentName = ""
        )
        val roleWithFile = com.example.data.model.TeacherApplicationItem(
            userId = "u_merge_1",
            subject = "Physics",
            status = "PENDING",
            submittedAt = 1900L,
            certificateDocumentName = "NCE Diploma [File: degree.pdf | data:application/pdf;base64,JVBERi0x]"
        )
        val pendingUserInfo = com.example.data.model.TeacherApplicationItem(
            userId = "u_merge_1",
            applicantName = "Zainab Musa",
            applicantUsername = "zainab_m",
            lenoId = "LEN-12345678",
            status = "PENDING",
            submittedAt = 2100L
        )

        val merged = svc.mergeTeacherApplicationSources(
            primary = listOf(primaryNoFile),
            legacy = listOf(roleWithFile),
            pendingUsers = listOf(pendingUserInfo)
        )
        assertEquals(1, merged.size)
        val result = merged.first()
        assertEquals("degree.pdf", result.credentialFileName)
        assertEquals("data:application/pdf;base64,JVBERi0x", result.credentialFileUrl)
        assertEquals("LEN-12345678", result.lenoId)
        assertEquals("zainab_m", result.applicantUsername)
    }

    @Test
    fun `discoverUnconnectedPopularPeople excludes self following and followers and ranks popular users first`() {
        val currentUser = studentUser
        val followingUser = UserEntity(userId = "usr_following", username = "followed_peer", displayName = "Followed Peer")
        val followerUser = UserEntity(userId = "usr_follower", username = "my_follower", displayName = "Follower Peer")
        val popularStudent = UserEntity(
            userId = "usr_pop_student",
            username = "popular_learner",
            displayName = "Popular Learner",
            bio = "Top contributor"
        )
        val quietStudent = UserEntity(
            userId = "usr_quiet_student",
            username = "quiet_learner",
            displayName = "Quiet Learner"
        )
        val extraPeers = (1..10).map { idx ->
            UserEntity(userId = "usr_extra_$idx", username = "peer_$idx", displayName = "Peer $idx")
        }

        val posts = listOf(
            com.example.data.model.CommunityPost(
                id = "p_pop",
                authorId = popularStudent.userId,
                likeCount = 120L,
                commentCount = 25L,
                repostCount = 10L,
                viewCount = 900L
            )
        )

        val result = CommunityParser.discoverUnconnectedPopularPeople(
            registeredUsers = listOf(
                currentUser,
                followingUser,
                followerUser,
                quietStudent,
                popularStudent,
                teacherUser,
                officialLenoUser
            ) + extraPeers,
            excludeUserId = currentUser.userId,
            alreadyFollowingIds = setOf(followingUser.userId),
            followerIds = setOf(followerUser.userId),
            posts = posts,
            helpfulSolutionsCounts = mapOf(popularStudent.userId to 12),
            publishedClassCounts = mapOf(teacherUser.userId to 3)
        )

        val resultIds = result.map { it.userId }
        assertFalse(resultIds.contains(currentUser.userId))
        assertFalse(resultIds.contains(followingUser.userId))
        assertFalse(resultIds.contains(followerUser.userId))

        // Full list returned without artificial 6-item cap
        assertEquals(14, result.size)

        // Most popular / verified / official appear at the top ahead of quiet peers
        assertEquals(officialLenoUser.userId, result[0].userId)
        assertEquals(teacherUser.userId, result[1].userId)
        assertEquals(popularStudent.userId, result[2].userId)
    }
}

