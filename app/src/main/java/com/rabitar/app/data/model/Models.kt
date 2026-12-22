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
    val matchScore: Int = 85,
    val isFeatured: Boolean = false,
    val isSaved: Boolean = false
)

data class ApplicationItem(
    val id: String,
    val jobTitle: String,
    val company: String,
    val stage: String, // Applied, Interview, Task, Offer
    val date: String
)

data class UserProfile(
    val name: String = "Vikash Rana",
    val role: String = "Android Developer",
    val phone: String = "",
    val location: String = "",
    val email: String = "vikash@rabitar.app",
    val resumeName: String = "Here is my PDF",
    val skills: List<String> = emptyList(),
    val experience: List<String> = emptyList(),
    val education: List<String> = emptyList()
)
