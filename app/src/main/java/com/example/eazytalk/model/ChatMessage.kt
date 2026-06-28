package com.example.eazytalk.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.SerialName
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Serializable
data class ChatMessageInsert(
    val id: String,
    val chat_id: String,
    val sender_id: String,
    @SerialName("original_text") val message: String,
    @SerialName("translated_text") val translated_message: String? = null,
    val original_language: String? = null,
    val translated_language: String? = null,
    val is_auto_translated: Boolean = false,
    val message_type: String = "text",
    val is_read: Boolean = false
)

@Serializable
data class ChatMessage(
    val id: String? = null,
    val chat_id: String,
    val sender_id: String,
    @SerialName("original_text") val message: String,
    @SerialName("translated_text") val translated_message: String? = null,
    val original_language: String? = null,
    val translated_language: String? = null,
    val is_auto_translated: Boolean = false,
    val message_type: String = "text",
    val is_read: Boolean = false,
    val created_at: String? = null,
    @Transient val is_outgoing: Boolean = false
) {
    val timestamp: String
        get() {
            if (created_at.isNullOrEmpty()) {
                val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
                return sdf.format(Date())
            }
            return try {
                val cleanTime = created_at.substringBefore("+").substringBefore("Z")
                val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
                inputFormat.timeZone = TimeZone.getTimeZone("UTC")
                val date = inputFormat.parse(cleanTime) ?: Date()
                val outputFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                outputFormat.timeZone = TimeZone.getDefault()
                outputFormat.format(date)
            } catch (e: Exception) {
                try {
                    val timePart = created_at.substringAfter("T").substringBefore(".")
                    val hour = timePart.substringBefore(":").toInt()
                    val min = timePart.substringAfter(":").substringBefore(":")
                    val ampm = if (hour >= 12) "PM" else "AM"
                    val displayHour = if (hour % 12 == 0) 12 else hour % 12
                    "$displayHour:$min $ampm"
                } catch (ex: Exception) {
                    created_at
                }
            }
        }
}
