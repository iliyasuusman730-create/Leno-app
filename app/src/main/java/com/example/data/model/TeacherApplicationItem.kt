package com.example.data.model

data class TeacherApplicationItem(
    val applicationId: String = "",
    val applicantUid: String = "",
    val lenoId: String = "",
    val fullName: String = "",
    val username: String = "",
    val subject: String = "",
    val qualification: String = "",
    val experience: String = "",
    val status: String = "PENDING", // "NOT_APPLIED", "PENDING", "APPROVED", "REJECTED"
    val submittedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long = 0L,
    val reviewedBy: String = "",
    val rejectionReason: String = "",
    // Compatibility fields with existing UI
    val userId: String = applicantUid,
    val applicantName: String = fullName,
    val applicantUsername: String = username,
    val applicantEmail: String = "",
    val applicantAvatarUrl: String = "",
    val approvedSubject: String = subject,
    val teachingLevel: String = "All Levels",
    val educationQualification: String = qualification,
    val teachingExperience: String = experience,
    val teacherIntro: String = "",
    val certificateDocumentName: String = ""
) {
    val isPending: Boolean
        get() = status.equals("PENDING", ignoreCase = true)

    val isApproved: Boolean
        get() = status.equals("APPROVED", ignoreCase = true)

    val isRejected: Boolean
        get() = status.equals("REJECTED", ignoreCase = true)

    val effectiveSubject: String
        get() = approvedSubject.ifBlank { subject.split(",").firstOrNull()?.trim() ?: "Mathematics" }

    val credentialLabel: String
        get() = certificateDocumentName
            .replace(PHOTO_TAG_REGEX, "")
            .replace(FILE_TAG_REGEX, "")
            .replace(Regex("\\s{2,}"), " ")
            .trim()

    val credentialPhotoUrl: String?
        get() = PHOTO_TAG_REGEX.find(certificateDocumentName)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.takeIf { it.isNotBlank() }

    val credentialFileName: String?
        get() = FILE_TAG_REGEX.find(certificateDocumentName)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.takeIf { it.isNotBlank() }

    val credentialFileUrl: String?
        get() = FILE_TAG_REGEX.find(certificateDocumentName)
            ?.groupValues
            ?.getOrNull(2)
            ?.trim()
            ?.takeIf { it.isNotBlank() }

    val hasCredentialAttachments: Boolean
        get() = credentialLabel.isNotBlank() || credentialPhotoUrl != null || credentialFileUrl != null

    companion object {
        private val PHOTO_TAG_REGEX = Regex("""\[Photo:\s*([^\]]+)\]""", RegexOption.IGNORE_CASE)
        private val FILE_TAG_REGEX = Regex("""\[File:\s*([^\]|]+?)\s*\|\s*([^\]]+)\]""", RegexOption.IGNORE_CASE)
    }
}
