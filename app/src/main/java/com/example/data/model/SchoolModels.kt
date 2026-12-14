package com.example.data.model

import android.content.Context
import android.content.Intent
import androidx.annotation.Keep
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

@Keep
@IgnoreExtraProperties
data class School(
    val schoolId: String = "",
    val schoolCode: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "",
    val stateLocation: String = "",
    val city: String = "",
    val avatarUrl: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerUsername: String = "",
    val teacherIds: List<String> = emptyList(),
    val pinnedNotice: String = "",
    @get:PropertyName("isVerified")
    @set:PropertyName("isVerified")
    @PropertyName("isVerified")
    var isVerified: Boolean = false,
    val followerCount: Long = 0L,
    val postCount: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    fun isStaff(userId: String?): Boolean {
        if (userId.isNullOrBlank()) return false
        return ownerId == userId || teacherIds.contains(userId)
    }

    fun locationLabel(): String {
        val cleanCity = city.trim()
        val cleanState = stateLocation.trim()
        return when {
            cleanCity.isNotBlank() && cleanState.isNotBlank() -> "$cleanCity, $cleanState"
            cleanState.isNotBlank() -> cleanState
            cleanCity.isNotBlank() -> cleanCity
            else -> "Nigeria"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class SchoolPost(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String = "",
    val authorRole: String = "Teacher",
    val text: String = "",
    val imageUrl: String = "",
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class SchoolComment(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String = "",
    val authorRole: String = "Student",
    val text: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class SchoolFollowRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val userName: String = "",
    val userUsername: String = "",
    val createdAt: Long = 0L
)

object SchoolOptions {
    val CATEGORIES = listOf(
        "Secondary School",
        "Islamiyyah & Quran",
        "JAMB / WAEC Center",
        "Tech & Coding",
        "Vocational & Skills",
        "University / Study Group",
        "Primary School",
        "Tutoring Academy"
    )

    val PRESET_BADGE_KEYS = listOf(
        "school_emerald",
        "school_academy",
        "school_stem",
        "school_crescent",
        "school_campus"
    )
}

object SchoolShareHelper {
    fun formatSchoolCode(schoolId: String): String {
        val clean = schoolId.trim()
            .removePrefix("sch_")
            .uppercase()
            .filter { it.isLetterOrDigit() }
        val token = clean.takeLast(6).ifBlank { "LENO01" }.padStart(6, '0')
        return "SCH-$token"
    }

    fun buildSchoolInviteText(school: School): String {
        val code = school.schoolCode.ifBlank { formatSchoolCode(school.schoolId) }
        val categoryPart = if (school.category.isNotBlank()) " (${school.category})" else ""
        val locationPart = school.locationLabel()
        val teacherCount = (school.teacherIds.distinct().size + 1)
        return buildString {
            append("Join ${school.name}$categoryPart on Leno!\n")
            append("Location: $locationPart\n")
            append("School Code: $code\n")
            append("Teachers: $teacherCount • Followers: ${school.followerCount}\n")
            if (school.description.isNotBlank()) {
                append("\n${school.description.take(180)}\n")
            }
            append("\nOpen Leno -> Community -> Schools and search \"$code\" or \"${school.name}\" to follow and view updates & classes.")
        }
    }

    fun shareSchoolInvite(context: Context, school: School) {
        val text = buildSchoolInviteText(school)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Join ${school.name} on Leno")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share School Invite"))
    }
}
