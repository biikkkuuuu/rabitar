package com.rabitar.app.data.model

enum class OutreachPersona(val label: String) {
    Recruiter("Recruiter"),
    HR("HR"),
    HiringManager("Hiring Manager"),
    Referral("Referral")
}

data class Job(
    val id: String,
    val title: String,
    val company: String,
    val level: String,
    val type: String,
    val location: String,
    val regionTag: String = "India", // India, Global
    val globalPerk: String = "", // Visa Sponsored, Relocation, Fellowship, Remote
    val countryFormat: String = "India", // India, US, UK, EU
    val salary: String,
    val source: String = "LinkedIn",
    val matchReason: String = "",
    val matchScore: Int = 85,
    val isHiddenJob: Boolean = false,
    val isFeatured: Boolean = false,
    val isSaved: Boolean = false,
    val totalQuestions: Int = 7,
    val sourceUrl: String = ""
)

data class ApplicationItem(
    val id: String,
    val jobId: String,
    val jobTitle: String,
    val company: String,
    val stage: String, // Filling, Ready, Applied, Interview, Task, Offer
    val date: String,
    val filledCount: Int = 0,
    val totalQuestions: Int = 7,
    val cvVersionTag: String = "v1.0 · Master",
    val emailSubject: String = "",
    val emailDraft: String = "",
    val recipientEmail: String = ""
)

data class ReferralDraft(
    val id: String,
    val company: String,
    val role: String,
    val recipientHint: String,
    val messagesByPersona: Map<OutreachPersona, String>,
    val isSent: Boolean = false,
    val contactSource: String = "",
    val contactConfidence: String = "",
    val warning: String = "",
    val linkedinUrl: String = ""
)

data class ResumeVersion(
    val id: String,
    val versionTag: String,
    val targetRole: String,
    val company: String,
    val countryFormat: String,
    val createdAt: String
)

data class UserProfile(
    val name: String = "",
    val role: String = "Android Developer",
    val phone: String = "",
    val location: String = "",
    val email: String = "",
    val college: String = "",
    val workType: String = "Full-time",
    val field: String = "",
    val preferredLocation: String = "",
    val stage: String = "Fresher",
    val availabilityStatus: String = "Actively looking",
    val gender: String = "",
    val dateOfBirth: String = "",
    val expectedAnnualPay: String = "",
    val expectedMonthlyStipend: String = "",
    val openToRelocate: String = "",
    val preferredJobSource: String = "",
    val targetRoles: List<String> = listOf("Software Engineering"),
    val targetLocations: List<String> = listOf("Bangalore", "Remote"),
    val preferredCvFormat: String = "India",
    val resumeName: String = "My resume",
    val skills: List<String> = listOf("kotlin", "python", "java", "html", "css"),
    val experience: List<String> = emptyList(),
    val education: List<String> = emptyList()
)

data class ChatMessage(
    val id: String,
    val text: String,
    val isUser: Boolean
)
