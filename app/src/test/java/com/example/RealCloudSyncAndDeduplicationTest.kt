package com.example

import com.example.data.entity.UserEntity
import com.example.data.model.TeacherApplicationItem
import com.example.data.service.RemoteAccountService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RealCloudSyncAndDeduplicationTest {

    private val service = RemoteAccountService()

    @Test
    fun deduplicateCanonicalUsers_prefersCanonicalUidDocOverAliasAndStripsInvalidEntries() {
        val staleAliasDoc = "LEN-12345678" to UserEntity(
            userId = "usr_alice_1",
            username = "alice",
            displayName = "Alice Old",
            linoId = "LEN-12345678",
            role = "USER",
            teacherStatus = "PENDING",
            updatedAt = 2_000_000L
        )
        val canonicalDoc = "usr_alice_1" to UserEntity(
            userId = "usr_alice_1",
            username = "alice",
            displayName = "Alice Canonical",
            linoId = "LEN-12345678",
            role = "TEACHER",
            assignedSubject = "Mathematics",
            teacherStatus = "APPROVED",
            updatedAt = 1_000_000L
        )
        val demoTeacher = "usr_1_teacher" to UserEntity(
            userId = "usr_1_teacher",
            username = "fake_teacher",
            displayName = "Fake Teacher"
        )
        val legacyOwnerDuplicate = "user_len_50638964" to UserEntity(
            userId = "user_len_50638964",
            username = "officialjaiby",
            displayName = "Dup Owner"
        )
        val dummyUser = "test_dummy_user_to_purge" to UserEntity(
            userId = "test_dummy_user_to_purge",
            username = "dummy",
            displayName = "Dummy"
        )
        val demoSeedUser = "usr_demo_bello" to UserEntity(
            userId = "usr_demo_bello",
            username = "bello_maths",
            displayName = "Bello"
        )

        val result = service.deduplicateCanonicalUsers(
            listOf(
                staleAliasDoc,
                canonicalDoc,
                demoTeacher,
                legacyOwnerDuplicate,
                dummyUser,
                demoSeedUser
            )
        )

        assertEquals(1, result.size)
        val alice = result.first()
        assertEquals("usr_alice_1", alice.userId)
        assertEquals("Alice Canonical", alice.displayName)
        assertEquals("TEACHER", alice.role)
        assertEquals("APPROVED", alice.teacherStatus)
        assertEquals("Mathematics", alice.assignedSubject)
    }

    @Test
    fun deduplicateCanonicalUsers_prefersHigherUpdatedAtWhenNoDocMatchesUid() {
        val older = "alias_1" to UserEntity(
            userId = "usr_bob",
            username = "bob",
            displayName = "Bob Old",
            updatedAt = 100L
        )
        val newer = "alias_2" to UserEntity(
            userId = "usr_bob",
            username = "bob",
            displayName = "Bob New",
            updatedAt = 500L
        )

        val result = service.deduplicateCanonicalUsers(listOf(older, newer))

        assertEquals(1, result.size)
        assertEquals("Bob New", result.first().displayName)
    }

    @Test
    fun docToUser_parsesCanonicalFieldsAndNumericTimestamps() {
        val parsed = service.docToUser(
            data = mapOf(
                "userId" to "usr_musa_42",
                "username" to "musa42",
                "displayName" to "Musa Ibrahim",
                "lenId" to "LEN-42424242",
                "role" to "teacher",
                "teacherStatus" to "APPROVED",
                "approvedSubject" to "Physics",
                "createdAt" to 1700000100000L,
                "updatedAt" to 1700000200000L,
                "lastSeen" to 1700000300000L
            ),
            docId = "usr_musa_42"
        )

        assertNotNull(parsed)
        assertEquals("usr_musa_42", parsed?.userId)
        assertEquals("musa42", parsed?.username)
        assertEquals("Musa Ibrahim", parsed?.displayName)
        assertEquals("LEN-42424242", parsed?.linoId)
        assertEquals("TEACHER", parsed?.role)
        assertEquals("APPROVED", parsed?.teacherStatus)
        assertEquals("Physics", parsed?.assignedSubject)
        assertEquals(1700000100000L, parsed?.createdAt)
        assertEquals(1700000200000L, parsed?.updatedAt)
        assertEquals(1700000300000L, parsed?.lastSeen)
    }

    @Test
    fun mergeTeacherApplicationSources_combinesAllCollectionsPrefersReviewedAndSortsDescending() {
        val primaryApp = TeacherApplicationItem(
            applicationId = "usr_amina",
            applicantUid = "usr_amina",
            userId = "usr_amina",
            fullName = "Amina Yusuf",
            subject = "Chemistry",
            qualification = "B.Sc. Chemistry",
            experience = "4 years",
            status = "PENDING",
            submittedAt = 2000L
        )
        val legacyReviewedApp = TeacherApplicationItem(
            applicationId = "usr_amina",
            applicantUid = "usr_amina",
            userId = "usr_amina",
            fullName = "Amina Yusuf",
            subject = "Chemistry",
            qualification = "B.Sc. Chemistry",
            experience = "4 years",
            status = "APPROVED",
            submittedAt = 2000L,
            reviewedAt = 3000L,
            reviewedBy = "usr_officialjaiby_2026"
        )
        val legacyOnlyApp = TeacherApplicationItem(
            applicationId = "usr_sadiq",
            applicantUid = "usr_sadiq",
            userId = "usr_sadiq",
            fullName = "Sadiq Bello",
            subject = "English",
            qualification = "B.A. English",
            experience = "3 years",
            status = "PENDING",
            submittedAt = 5000L
        )
        val fallbackPendingUser = TeacherApplicationItem(
            applicationId = "usr_zainab",
            applicantUid = "usr_zainab",
            userId = "usr_zainab",
            fullName = "Zainab Musa",
            subject = "Biology",
            status = "PENDING",
            submittedAt = 4000L
        )
        // Duplicate synthesized user record must NOT overwrite detailed primary/legacy item
        val duplicateFallbackForAmina = TeacherApplicationItem(
            applicationId = "usr_amina",
            applicantUid = "usr_amina",
            userId = "usr_amina",
            fullName = "Amina Minimal",
            subject = "Chemistry",
            status = "PENDING",
            submittedAt = 2000L
        )

        val merged = service.mergeTeacherApplicationSources(
            primary = listOf(primaryApp),
            legacy = listOf(legacyReviewedApp, legacyOnlyApp),
            pendingUsers = listOf(fallbackPendingUser, duplicateFallbackForAmina)
        )

        assertEquals(3, merged.size)
        // Sorted descending by submittedAt: usr_sadiq (5000), usr_zainab (4000), usr_amina (2000)
        assertEquals(listOf("usr_sadiq", "usr_zainab", "usr_amina"), merged.map { it.userId })

        val amina = merged.first { it.userId == "usr_amina" }
        assertTrue("Reviewed record from legacy/primary must win over pending record", amina.isApproved)
        assertEquals("B.Sc. Chemistry", amina.qualification)
        assertEquals(3000L, amina.reviewedAt)
    }

    @Test
    fun deduplicateCanonicalUsers_collapsesCrossIdDuplicatesPreferringFirebaseAuthUid() {
        val legacyFounder = "usr_officialjaiby_2026" to UserEntity(
            userId = "usr_officialjaiby_2026",
            username = "officialjaiby",
            displayName = "Jibril",
            linoId = "LEN-50638964",
            googleEmail = "officialjaiby@gmail.com",
            role = "OWNER",
            updatedAt = 9_000_000L
        )
        val canonicalFounder = "firebase_uid_founder_01" to UserEntity(
            userId = "firebase_uid_founder_01",
            username = "officialjaiby",
            displayName = "Jibril",
            linoId = "LEN-50638964",
            googleEmail = "officialjaiby@gmail.com",
            role = "OWNER",
            updatedAt = 5_000_000L
        )
        val legacyUserA = "usr_amina_old" to UserEntity(
            userId = "usr_amina_old",
            username = "amina_kano",
            displayName = "Amina Old",
            linoId = "LEN-11223344",
            googleEmail = "amina@gmail.com",
            updatedAt = 8_000_000L
        )
        val canonicalUserA = "firebase_uid_amina_99" to UserEntity(
            userId = "firebase_uid_amina_99",
            username = "amina_kano",
            displayName = "Amina Kano",
            linoId = "LEN-11223344",
            googleEmail = "amina@gmail.com",
            updatedAt = 6_000_000L
        )

        val result = service.deduplicateCanonicalUsers(
            listOf(legacyFounder, canonicalFounder, legacyUserA, canonicalUserA)
        )

        assertEquals(2, result.size)
        assertEquals(setOf("firebase_uid_founder_01", "firebase_uid_amina_99"), result.map { it.userId }.toSet())
    }

    @Test
    fun deduplicateCanonicalUsers_keepsMultipleDistinctCloudUsersDiscoverable_andKeepsJibrilAbdurrahmanRegular() {
        val userA = "uid_lagos_student_1" to UserEntity(
            userId = "uid_lagos_student_1",
            username = "chidi_lagos",
            displayName = "Chidi Okafor",
            linoId = "LEN-10101010",
            googleEmail = "chidi@gmail.com",
            stateLocation = "Lagos",
            updatedAt = 1_000_000L
        )
        val userB = "uid_kano_student_2" to UserEntity(
            userId = "uid_kano_student_2",
            username = "jibril_abdurrahman",
            displayName = "Jibril Abdurrahman",
            linoId = "LEN-20202020",
            googleEmail = "jibril.abdurrahman@gmail.com",
            stateLocation = "Kano",
            updatedAt = 1_000_500L
        )
        val iliyasuGoogleUser = "uid_iliyasu_730" to UserEntity(
            userId = "uid_iliyasu_730",
            username = "iliasu_usman",
            displayName = "Iliasu Usman",
            linoId = "LEN-50638964",
            googleEmail = "iliyasuusman730@gmail.com",
            role = "OWNER",
            updatedAt = 9_999_999L
        )
        val spoofedAlias = "usr_officialjaiby_2026" to UserEntity(
            userId = "usr_officialjaiby_2026",
            username = "spoof",
            displayName = "Spoof",
            googleEmail = "fake@gmail.com",
            role = "OWNER",
            updatedAt = 9_999_999L
        )

        val result = service.deduplicateCanonicalUsers(listOf(userA, userB, iliyasuGoogleUser, spoofedAlias))

        assertEquals(3, result.size)
        assertEquals(
            setOf("uid_lagos_student_1", "uid_kano_student_2", "uid_iliyasu_730"),
            result.map { it.userId }.toSet()
        )
        val jibrilRegular = result.first { it.userId == "uid_kano_student_2" }
        assertFalse(jibrilRegular.isOwner)
        assertFalse(jibrilRegular.isAdmin)
        val iliyasuPreserved = result.first { it.userId == "uid_iliyasu_730" }
        assertFalse(iliyasuPreserved.isOwner)
        assertFalse(iliyasuPreserved.isAdmin)
    }
}

