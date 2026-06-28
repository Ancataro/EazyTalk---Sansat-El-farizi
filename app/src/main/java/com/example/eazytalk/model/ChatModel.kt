package com.example.eazytalk.model

data class ChatModel(
    val name: String,
    val lastMessage: String,
    val time: String,
    val unreadCount: Int = 0,
    val isOnline: Boolean = false,
    val avatarUrl: String? = null
)
