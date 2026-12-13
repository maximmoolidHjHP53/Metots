package com.metots.feature.chat.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class ChatThreadUi(
    val id: String,
    val peerId: String,
    val peerName: String,
    val peerUsername: String,
    val avatarColor: Color,
    val lastMessage: String,
    val timestamp: String,
    val unreadCount: Int = 0,
    val pinned: Boolean = false,
    val muted: Boolean = false,
    val isOnline: Boolean = false,
    val isVerified: Boolean = false,
    val folder: String = "personal",
)

@Immutable
data class ChatMessageUi(
    val id: String,
    val senderName: String,
    val text: String,
    val mine: Boolean,
    val timestamp: String,
    val isRead: Boolean = true,
    val kind: String = "text",
    val mediaColors: List<Color> = emptyList(),
    val voiceSeconds: Int = 0,
    val replyToQuote: String? = null,
    val reaction: String? = null,
)

@Immutable
data class CallLogUi(
    val id: String,
    val peerName: String,
    val isVideo: Boolean,
    val isIncoming: Boolean,
    val isMissed: Boolean,
    val timestamp: String,
)
