package com.example.voidapp

import java.util.Date
import java.util.UUID

sealed class MessageType {
    data object Text : MessageType()
    data object Voice : MessageType()
    data class Image(val data: ByteArray) : MessageType() {
        override fun equals(other: Any?): Boolean =
            other is Image && data.contentEquals(other.data)
        override fun hashCode(): Int = data.contentHashCode()
    }
    data class Video(val uri: String) : MessageType()
}

data class Message(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isMe: Boolean,
    val timestamp: Date = Date(),
    val type: MessageType = MessageType.Text,
    val isRead: Boolean = false
)

data class Chat(
    val id: String = UUID.randomUUID().toString(),
    var name: String,
    var lastMessage: String,
    var time: String,
    var avatarColor: String = "39FF14",
    var avatarData: ByteArray? = null,
    var isOnline: Boolean = false,
    var bio: String = "",
    var birthday: String = ""
)
