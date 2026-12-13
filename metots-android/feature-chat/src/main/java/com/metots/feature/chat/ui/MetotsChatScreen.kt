package com.metots.feature.chat.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metots.core.sys.NativeMediaBridge
import com.metots.core.sys.RustEngineBridge
import com.metots.core.ui.R as CoreR
import com.metots.feature.chat.data.MetotsLocalRepository
import com.metots.feature.chat.model.ChatMessageUi
import com.metots.feature.chat.model.ChatThreadUi

@Composable
fun MetotsVerifiedBadge() {
    Box(
        modifier = Modifier.size(18.dp).clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF00C6FF), Color(0xFF0072FF)))),
        contentAlignment = Alignment.Center,
    ) { Icon(painterResource(CoreR.drawable.ic_metots_check), null, tint = Color.White, modifier = Modifier.size(11.dp)) }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MetotsChatScreen(
    thread: ChatThreadUi = MetotsLocalRepository.threads.first(),
    onBack: () -> Unit = {},
    onOpenProfile: (ChatThreadUi) -> Unit = {},
) {
    val msgs = remember(thread.id) { MetotsLocalRepository.messagesFor(thread.id) }
    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<ChatMessageUi?>(null) }
    var reactTarget by remember { mutableStateOf<ChatMessageUi?>(null) }
    var attachSheetOpen by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        // Single-Path Cached Metots Doodle Wallpaper (1 GPU draw call = 120 FPS)
        val doodlePath = remember { androidx.compose.ui.graphics.Path() }
        Canvas(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0D1117), Color(0xFF131B2E), Color(0xFF0B0E14))))) {
            if (doodlePath.isEmpty) {
                val step = 68.dp.toPx()
                val r = 9.dp.toPx()
                var y = step / 2f
                var row = 0
                while (y < size.height) {
                    var x = if (row % 2 == 0) step / 2f else step
                    while (x < size.width) {
                        doodlePath.addOval(androidx.compose.ui.geometry.Rect(x - r, y - r, x + r, y + r))
                        doodlePath.moveTo(x + 16.dp.toPx(), y - 7.dp.toPx())
                        doodlePath.lineTo(x + 26.dp.toPx(), y + 7.dp.toPx())
                        x += step
                    }
                    y += step
                    row++
                }
            }
            drawPath(doodlePath, Color.White.copy(alpha = 0.045f), style = Stroke(1.2.dp.toPx()))
        }

        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            // Metots Top Header
            Row(
                modifier = Modifier.fillMaxWidth().height(56.dp).background(Color(0xEE17212B)).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(CoreR.drawable.ic_metots_back), null, tint = Color.White, modifier = Modifier.size(36.dp).clickable(onClick = onBack).padding(6.dp))
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(thread.avatarColor).clickable { onOpenProfile(thread) },
                    contentAlignment = Alignment.Center,
                ) { Text(thread.peerName.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f).clickable { onOpenProfile(thread) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(thread.peerName, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (thread.isVerified) { Spacer(Modifier.width(5.dp)); MetotsVerifiedBadge() }
                    }
                    Text(
                        text = if (thread.isOnline) "online" else "last seen recently",
                        color = if (thread.isOnline) Color(0xFF5288C1) else Color(0xFF7F91A4),
                        fontSize = 12.sp,
                    )
                }
                Icon(painterResource(CoreR.drawable.ic_metots_calls), null, tint = Color.White, modifier = Modifier.size(22.dp).padding(end = 4.dp))
            }

            // Messages Feed
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(msgs, key = { it.id }) { m ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start) {
                        val shape = if (m.mine) RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp) else RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                        Column(
                            modifier = Modifier
                                .widthIn(max = 285.dp)
                                .clip(shape)
                                .background(if (m.mine) Color(0xFF2B5278) else Color(0xFF182533))
                                .combinedClickable(onClick = {}, onLongClick = { reactTarget = m })
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            m.replyToQuote?.let { quote ->
                                Row(Modifier.padding(bottom = 5.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x33000000)).padding(6.dp)) {
                                    Box(Modifier.width(3.dp).height(26.dp).background(Color(0xFF5288C1)))
                                    Spacer(Modifier.width(6.dp))
                                    Text(quote, color = Color(0xFFB8D4F0), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            when (m.kind) {
                                "collage" -> AutoCollageBlock(m.mediaColors)
                                "voice" -> VoiceNotePlayerBlock(m.voiceSeconds)
                            }

                            if (m.text.isNotBlank()) {
                                if (m.kind != "text") Spacer(Modifier.height(6.dp))
                                Text(m.text, color = Color.White, fontSize = 15.sp, lineHeight = 20.sp)
                            }

                            Row(Modifier.align(Alignment.End).padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                m.reaction?.let { Text("$it ", fontSize = 12.sp) }
                                Text(m.timestamp, color = Color(0xFF8FA8C2), fontSize = 10.5.sp)
                                if (m.mine) { Spacer(Modifier.width(4.dp)); Icon(painterResource(if (m.isRead) CoreR.drawable.ic_metots_ticks_double else CoreR.drawable.ic_metots_ticks_single), null, tint = Color(0xFF64B5F6), modifier = Modifier.size(14.dp)) }
                            }
                        }
                    }
                }
            }

            // Reply Banner
            replyingTo?.let { target ->
                Row(
                    modifier = Modifier.fillMaxWidth().background(Color(0xFF17212B)).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(3.dp).height(28.dp).background(Color(0xFF5288C1)))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Reply to ${target.senderName}", color = Color(0xFF5288C1), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(target.text.ifBlank { "[${target.kind}]" }, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(painterResource(CoreR.drawable.ic_metots_close), null, tint = Color(0xFF7F91A4), modifier = Modifier.size(28.dp).clickable { replyingTo = null }.padding(5.dp))
                }
            }

            // Metots Bottom Composer Bar
            Row(
                modifier = Modifier.fillMaxWidth().background(Color(0xFF17212B)).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF242F3D)).clickable { attachSheetOpen = true },
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(CoreR.drawable.ic_metots_attach), null, tint = Color(0xFF7F91A4), modifier = Modifier.size(20.dp)) }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(Color(0xFF242F3D)).padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    if (draft.isEmpty()) Text(stringResource(CoreR.string.msg_hint), color = Color(0xFF708499), fontSize = 15.sp)
                    BasicTextField(
                        value = draft, onValueChange = { draft = it },
                        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                        cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (draft.isBlank()) {
                    // Quick Voice Note Send
                    Box(
                        modifier = Modifier.size(42.dp).clip(CircleShape).background(Color(0xFF242F3D)).clickable {
                            msgs.add(ChatMessageUi("v_${System.nanoTime()}", "You", "", true, "now", kind = "voice", voiceSeconds = 8))
                        },
                        contentAlignment = Alignment.Center,
                    ) { Icon(painterResource(CoreR.drawable.ic_metots_mic), null, tint = Color.White, modifier = Modifier.size(20.dp)) }
                } else {
                    Box(
                        modifier = Modifier.size(42.dp).clip(CircleShape).background(Color(0xFF5288C1)).clickable {
                            val t = draft.trim()
                            if (t.isNotEmpty()) {
                                msgs.add(ChatMessageUi("m_${System.nanoTime()}", "You", t, true, "now", replyToQuote = replyingTo?.text))
                                draft = ""
                                replyingTo = null
                            }
                        },
                        contentAlignment = Alignment.Center,
                    ) { Icon(painterResource(CoreR.drawable.ic_metots_send), null, tint = Color.White, modifier = Modifier.size(19.dp)) }
                }
            }
        }
    }

    // Long-Press Emoji Reaction & Reply Sheet
    reactTarget?.let { target ->
        ModalBottomSheet(onDismissRequest = { reactTarget = null }, containerColor = Color(0xFF17212B)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("❤️", "👍", "🔥", "😂", "😮", "😢").forEach { emoji ->
                        Text(emoji, fontSize = 26.sp, modifier = Modifier.clickable {
                            val idx = msgs.indexOfFirst { it.id == target.id }
                            if (idx >= 0) msgs[idx] = msgs[idx].copy(reaction = emoji)
                            reactTarget = null
                        })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().clickable { replyingTo = target; reactTarget = null }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(painterResource(CoreR.drawable.ic_metots_reply), null, tint = Color.White, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)); Text("Reply", color = Color.White, fontSize = 16.sp) }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    // Metots Attachment Sheet (Auto-Collage, Gallery, Voice, Location)
    if (attachSheetOpen) {
        ModalBottomSheet(onDismissRequest = { attachSheetOpen = false }, containerColor = Color(0xFF17212B)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Share Media & Files", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    AttachOption(CoreR.drawable.ic_metots_gallery, "Auto-Collage", Color(0xFF0095F6)) {
                        msgs.add(ChatMessageUi("c_${System.nanoTime()}", "You", "Shared 3 photos", true, "now", kind = "collage", mediaColors = listOf(Color(0xFF8B7CFF), Color(0xFFFF6B9A), Color(0xFF00C6FF))))
                        attachSheetOpen = false
                    }
                    AttachOption(CoreR.drawable.ic_metots_mic, "Voice Note", Color(0xFF30D158)) {
                        msgs.add(ChatMessageUi("v_${System.nanoTime()}", "You", "", true, "now", kind = "voice", voiceSeconds = 12))
                        attachSheetOpen = false
                    }
                    AttachOption(CoreR.drawable.ic_metots_location, "Location", Color(0xFFFF9F0A)) {
                        msgs.add(ChatMessageUi("l_${System.nanoTime()}", "You", "Location: Fatima, General Santos City", true, "now"))
                        attachSheetOpen = false
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AttachOption(iconRes: Int, label: String, bg: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Box(Modifier.size(54.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) { Icon(painterResource(iconRes), null, tint = Color.White, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun AutoCollageBlock(colors: List<Color>) {
    val c = if (colors.size >= 3) colors else listOf(Color(0xFF2B5278), Color(0xFF5288C1), Color(0xFF182533))
    Row(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(Modifier.weight(1.3f).fillMaxHeight().background(c[0]))
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(Modifier.weight(1f).fillMaxWidth().background(c[1]))
            Box(Modifier.weight(1f).fillMaxWidth().background(c[2]))
        }
    }
}

@Composable
private fun VoiceNotePlayerBlock(seconds: Int) {
    var playing by remember { mutableStateOf(false) }
    val bars = remember { listOf(8, 16, 22, 12, 26, 18, 10, 24, 20, 14, 28, 16, 12, 20, 10) }
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF5288C1)).clickable { playing = !playing },
            contentAlignment = Alignment.Center,
        ) { Icon(painterResource(if (playing) CoreR.drawable.ic_metots_pause else CoreR.drawable.ic_metots_play), null, tint = Color.White, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            bars.forEachIndexed { idx, h ->
                Box(Modifier.width(3.dp).height(h.dp).clip(RoundedCornerShape(2.dp)).background(if (playing && idx < 8) Color.White else Color(0xFF8FA8C2)))
            }
        }
        Spacer(Modifier.width(8.dp))
        Text("0:${seconds.toString().padStart(2, '0')}", color = Color(0xFF8FA8C2), fontSize = 11.5.sp)
    }
}
