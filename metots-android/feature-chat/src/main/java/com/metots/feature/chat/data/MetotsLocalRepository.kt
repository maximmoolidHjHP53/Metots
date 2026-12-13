package com.metots.feature.chat.data

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.Color
import com.metots.feature.chat.model.CallLogUi
import com.metots.feature.chat.model.ChatMessageUi
import com.metots.feature.chat.model.ChatThreadUi

object MetotsLocalRepository {
    val threads = mutableStateListOf(
        ChatThreadUi(
            id = "chat_1", peerId = "u_1", peerName = "Metots Official", peerUsername = "metots",
            avatarColor = Color(0xFF2B5278), lastMessage = "Welcome to Metots! Native C++ & Rust active.",
            timestamp = "21:15", unreadCount = 2, pinned = true, isOnline = true, isVerified = true, folder = "personal"
        ),
        ChatThreadUi(
            id = "chat_2", peerId = "u_2", peerName = "Maria Santos", peerUsername = "mariasantos",
            avatarColor = Color(0xFFE1306C), lastMessage = "Sent 3 photos · Auto-collage ready",
            timestamp = "20:42", unreadCount = 1, isOnline = true, folder = "personal"
        ),
        ChatThreadUi(
            id = "chat_3", peerId = "u_3", peerName = "GenSan Developers", peerUsername = "gensandev",
            avatarColor = Color(0xFF0095F6), lastMessage = "Carlo: Testing 120 FPS Canvas chatroom!",
            timestamp = "19:10", muted = true, folder = "groups"
        ),
        ChatThreadUi(
            id = "chat_4", peerId = "u_4", peerName = "Alyssa Cruz", peerUsername = "alyssacruz",
            avatarColor = Color(0xFF30D158), lastMessage = "Voice message (0:14)",
            timestamp = "Yesterday", isVerified = true, folder = "personal"
        ),
    )

    val messagesByChat = mutableMapOf(
        "chat_1" to mutableStateListOf(
            ChatMessageUi("m1", "Metots Official", "Welcome to Metots! Built with C++, Rust, Java & Jetpack Compose.", false, "21:14"),
            ChatMessageUi("m2", "You", "Running smoothly at 120 FPS with zero frame drops!", true, "21:15", isRead = true),
        ),
        "chat_2" to mutableStateListOf(
            ChatMessageUi(
                "m20", "Maria Santos", "Look at the sunset in General Santos!", false, "20:42",
                kind = "collage", mediaColors = listOf(Color(0xFFFF6B6B), Color(0xFF4ECDC4), Color(0xFF556270))
            ),
        ),
        "chat_4" to mutableStateListOf(
            ChatMessageUi("m40", "Alyssa Cruz", "", false, "Yesterday", kind = "voice", voiceSeconds = 14),
        ),
    )

    val callLogs = mutableStateListOf(
        CallLogUi("c1", "Maria Santos", isVideo = true, isIncoming = true, isMissed = false, timestamp = "Today, 18:30"),
        CallLogUi("c2", "Alyssa Cruz", isVideo = false, isIncoming = false, isMissed = false, timestamp = "Yesterday, 14:15"),
        CallLogUi("c3", "Carlo Reyes", isVideo = false, isIncoming = true, isMissed = true, timestamp = "Dec 11, 09:20"),
    )

    fun messagesFor(chatId: String) = messagesByChat.getOrPut(chatId) {
        mutableStateListOf(ChatMessageUi("init_$chatId", "System", "End-to-end encrypted chat started.", false, "Now"))
    }
}
