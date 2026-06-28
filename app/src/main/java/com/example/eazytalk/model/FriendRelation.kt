package com.example.eazytalk.model

import kotlinx.serialization.Serializable

@Serializable
data class FriendRelation(
    val id: Long? = null,
    val sender_id: String,
    val receiver_id: String,
    val status: String,
    val created_at: String? = null
)
