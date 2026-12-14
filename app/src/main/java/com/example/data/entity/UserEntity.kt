package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val userId: String,
    val username: String,
    val displayName: String = "",
    val bio: String = "Connecting on Leno ✨",
    val avatarUrl: String = "",
    val isOnline: Boolean = true,
    val lastSeen: Long = System.currentTimeMillis(),
    val statusMessage: String = "Hey there! I am using Leno.",
    val isCurrentUser: Boolean = false,
    val email: String = "",
    val password: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val recoveryCode: String = "",
    val phoneNumber: String = "",
    val normalizedPhoneNumber: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isOfficial: Boolean = false,
    val linoId: String = "",
    val googleEmail: String = "",
    val recoveryEmail: String = "",
    val role: String = "USER", // "USER", "OWNER", "ADMIN", or "TEACHER"
    val assignedSubject: String = "", // Legacy field kept for backward compatibility
    val teacherStatus: String = "NOT_APPLIED", // "NOT_APPLIED", "PENDING", "APPROVED", "REJECTED"
    val teacherSubject: String = "", // Approved single subject
    val creatorStatus: String = "INACTIVE",
    val isRestricted: Boolean = false,
    val isVerified: Boolean = false,
    val stateLocation: String = "",
    val studyTrack: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val firebaseAuthUid: String get() = userId
    val fullName: String get() = displayName
    val profilePhoto: String get() = avatarUrl

    val isAccountProtected: Boolean
        get() = googleEmail.isNotBlank() || recoveryEmail.isNotBlank()

    val isTeacher: Boolean
        get() = teacherStatus.equals("APPROVED", ignoreCase = true) ||
                role.equals("TEACHER", ignoreCase = true) ||
                role.equals("teacher", ignoreCase = true)

    val isApprovedTeacher: Boolean
        get() = isTeacher

    val isPendingTeacher: Boolean
        get() = teacherStatus.equals("PENDING", ignoreCase = true)

    val isRejectedTeacher: Boolean
        get() = teacherStatus.equals("REJECTED", ignoreCase = true)

    val isStudent: Boolean
        get() = !isTeacher && !isAdmin && !isOwner

    // Platform Access Roles — locked exclusively to officialjaiby / officialjaiby@gmail.com
    val isOwner: Boolean
        get() {
            val cleanEmail = email.trim().lowercase()
            val cleanGoogle = googleEmail.trim().lowercase()
            val cleanUsername = username.trim().lowercase()
            return cleanEmail == "officialjaiby@gmail.com" ||
                cleanGoogle == "officialjaiby@gmail.com" ||
                (role.equals("OWNER", ignoreCase = true) && cleanUsername == "officialjaiby")
        }

    val isCoFounder: Boolean
        get() = isOwner

    val isPlatformOwner: Boolean
        get() = isOwner

    val hasGoldBadge: Boolean
        get() = isOwner ||
                isOfficial ||
                role.equals("OFFICIAL", ignoreCase = true) ||
                userId == "official_leno_account" ||
                username.equals("leno", ignoreCase = true)

    val hasGreenBadge: Boolean
        get() = !hasGoldBadge && (
            (isTeacher && !isPendingTeacher && !isRejectedTeacher) ||
            role.equals("ADMIN", ignoreCase = true)
        )

    val badgeTier: LenoBadgeTier
        get() = when {
            hasGoldBadge -> LenoBadgeTier.GOLD_OFFICIAL
            hasGreenBadge -> LenoBadgeTier.GREEN_TEACHER
            else -> LenoBadgeTier.NONE
        }

    val hasVerifiedBadge: Boolean
        get() = hasGoldBadge || hasGreenBadge

    val isVerifiedUser: Boolean
        get() = hasVerifiedBadge

    val isAdmin: Boolean
        get() = isOwner || role.equals("ADMIN", ignoreCase = true)

    val effectiveSubject: String
        get() = if (isTeacher) (teacherSubject.ifBlank { assignedSubject }).trim().split(",").firstOrNull()?.trim().orEmpty() else ""
}

enum class LenoBadgeTier {
    NONE,
    GREEN_TEACHER,
    GOLD_OFFICIAL
}
