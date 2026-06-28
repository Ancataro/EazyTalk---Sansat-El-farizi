package com.example.eazytalk.model

import kotlinx.serialization.Serializable

@Serializable
data class ChatMember(
    val id: Long,
    val chat_id: String,
    val user_id: String
)

@Serializable
data class ChatMemberInsert(
    val chat_id: String,
    val user_id: String
)
