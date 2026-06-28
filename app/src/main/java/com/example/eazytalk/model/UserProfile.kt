package com.example.eazytalk.model

import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: String,
    val username: String,
    val nickname: String,
    val email: String,
    val bio: String,
    val profile_image: String? = null,
    val language: String,
    val is_online: Boolean = true
)
