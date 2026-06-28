package com.example.eazytalk.model

import kotlinx.serialization.Serializable

@Serializable
data class ChatRoom(
    val id: String? = null,
    val created_at: String? = null
)

@Serializable
data class ChatRoomInsert(
    val id: String
)
