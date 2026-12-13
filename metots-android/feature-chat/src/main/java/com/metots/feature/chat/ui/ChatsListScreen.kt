package com.metots.feature.chat.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metots.core.ui.R as CoreR
import com.metots.feature.chat.data.MetotsLocalRepository
import com.metots.feature.chat.model.ChatThreadUi

val TgBg = Color(0xFF0E1621)
val TgHeader = Color(0xFF17212B)
val TgAccent = Color(0xFF5288C1)
val TgMuted = Color(0xFF7F91A4)
val TgDivider = Color(0xFF101923)

@Composable
fun ChatsListScreen(
    onOpenChat: (ChatThreadUi) -> Unit,
    onOpenProfile: (ChatThreadUi) -> Unit,
    onOpenStory: (Int) -> Unit = {},
    onAddStory: () -> Unit = {},
) {
    var query by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableIntStateOf(0) }
    val threads = MetotsLocalRepository.threads

    val filtered = remember(threads.size, query, selectedFolder) {
        threads.filter { t ->
            val matchQuery = query.isBlank() || t.peerName.contains(query, true) || t.lastMessage.contains(query, true)
            val matchFolder = when (selectedFolder) {
                1 -> t.unreadCount > 0
                2 -> t.folder == "personal"
                else -> true
            }
            matchQuery && matchFolder
        }.sortedByDescending { it.pinned }
    }

    Box(modifier = Modifier.fillMaxSize().background(TgBg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar + Search Pill
            Column(modifier = Modifier.fillMaxWidth().background(TgHeader).statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(CoreR.string.app_name), color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    MetotsVerifiedBadge()
                    Spacer(Modifier.weight(1f))
                    Text("${threads.sumOf { it.unreadCount }} unread", color = TgAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(19.dp)).background(Color(0xFF242F3D)).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(CoreR.drawable.ic_metots_search), null, tint = TgMuted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text(stringResource(CoreR.string.search_hint), color = TgMuted, fontSize = 14.sp)
                        BasicTextField(
                            value = query, onValueChange = { query = it }, singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                            cursorBrush = SolidColor(TgAccent), modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                // Metots Folder Tabs
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    listOf(
                        stringResource(CoreR.string.folder_all),
                        stringResource(CoreR.string.folder_unread),
                        stringResource(CoreR.string.folder_personal),
                    ).forEachIndexed { idx, label ->
                        val active = selectedFolder == idx
                        Column(
                            modifier = Modifier.clickable { selectedFolder = idx }.padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(label, color = if (active) TgAccent else TgMuted, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.width(36.dp).height(2.5.dp).clip(RoundedCornerShape(2.dp)).background(if (active) TgAccent else Color.Transparent))
                        }
                    }
                }
            }

            // Interactive 120-FPS Story Rings Row
            val storyGroups = MetotsLocalRepository.storyGroups
            LazyRow(
                modifier = Modifier.fillMaxWidth().background(Color(0xFF131C27)).padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(storyGroups.size, key = { "sg_${storyGroups[it].userId}" }) { idx ->
                    val group = storyGroups[idx]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(64.dp).tgBounceClick { onOpenStory(idx) },
                    ) {
                        Box(Modifier.size(58.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .border(2.dp, Brush.linearGradient(listOf(Color(0xFF00C6FF), Color(0xFF8B7CFF))), CircleShape)
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(group.avatarColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(group.username.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                            if (group.isSelf) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(TgBg)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(TgAccent)
                                        .clickable { onAddStory() },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(painterResource(CoreR.drawable.ic_metots_plus), null, tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (group.isSelf) "Your story" else group.username.substringBefore(" "),
                            color = Color.White,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Chat Threads List
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(filtered, key = { it.id }) { chat ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenChat(chat) }.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(54.dp)) {
                            Box(
                                modifier = Modifier.size(52.dp).clip(CircleShape).background(chat.avatarColor).clickable { onOpenProfile(chat) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(chat.peerName.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            }
                            if (chat.isOnline) {
                                Box(Modifier.align(Alignment.BottomEnd).size(14.dp).clip(CircleShape).background(TgBg).padding(2.dp).clip(CircleShape).background(Color(0xFF30D158)))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(chat.peerName, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (chat.isVerified) {
                                    Spacer(Modifier.width(5.dp))
                                    MetotsVerifiedBadge()
                                }
                                if (chat.muted) { Spacer(Modifier.width(5.dp)); Icon(painterResource(CoreR.drawable.ic_metots_mute), null, tint = TgMuted, modifier = Modifier.size(14.dp)) }
                                Spacer(Modifier.weight(1f))
                                Text(chat.timestamp, color = if (chat.unreadCount > 0) TgAccent else TgMuted, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(chat.lastMessage, color = TgMuted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (chat.pinned && chat.unreadCount == 0) Icon(painterResource(CoreR.drawable.ic_metots_pin), null, tint = TgMuted, modifier = Modifier.size(15.dp))
                                if (chat.unreadCount > 0) {
                                    Box(
                                        modifier = Modifier.clip(CircleShape).background(if (chat.muted) TgMuted else TgAccent).padding(horizontal = 7.dp, vertical = 2.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("${chat.unreadCount}", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = TgDivider, modifier = Modifier.padding(start = 80.dp))
                }
            }
        }
    }
}
