package com.rabitar.app.data.model

data class Job(
    val id: String,
    val title: String,
    val company: String,
    val level: String,
    val type: String,
    val location: String,
    val salary: String,
    val source: String = "LinkedIn",
    val matchReason: String = "",
    val matchScore: Int = 85,
    val isHiddenJob: Boolean = false,
    val isFeatured: Boolean = false,
    val isSaved: Boolean = false,
    val totalQuestions: Int = 7
)

data class ApplicationItem(
    val id: String,
    val jobId: String,
    val jobTitle: String,
    val company: String,
    val stage: String, // Filling, Applied, Interview, Task, Offer
    val date: String,
    val filledCount: Int = 0,
    val totalQuestions: Int = 7
)

data class ReferralDraft(
    val id: String,
    val company: String,
    val role: String,
    val recipientHint: String,
    val messagePreview: String,
    val isSent: Boolean = false
)

data class UserProfile(
    val name: String = "Vikash Rana",
    val role: String = "Android Developer",
    val phone: String = "",
    val location: String = "",
    val email: String = "vikash@rabitar.app",
    val workType: String = "",
    val field: String = "",
    val preferredLocation: String = "",
    val stage: String = "",
    val resumeName: String = "fresher_resume_template.pdf",
    val skills: List<String> = listOf("kotlin", "python", "java", "html", "css"),
    val experience: List<String> = emptyList(),
    val education: List<String> = emptyList()
)

data class ChatMessage(
    val id: String,
    val text: String,
    val isUser: Boolean
)
