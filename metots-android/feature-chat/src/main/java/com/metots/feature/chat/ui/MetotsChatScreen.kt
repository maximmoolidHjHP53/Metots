package com.metots.feature.chat.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metots.core.ui.R as CoreR
import com.metots.feature.chat.data.MetotsLocalRepository
import com.metots.feature.chat.model.ChatMessageUi
import com.metots.feature.chat.model.ChatThreadUi
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    val context = LocalContext.current
    val msgs = remember(thread.id) { MetotsLocalRepository.messagesFor(thread.id) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<ChatMessageUi?>(null) }
    val selectedIds = remember { mutableStateListOf<String>() }
    var attachSheetOpen by remember { mutableStateOf(false) }

    val selectionActive = selectedIds.isNotEmpty()
    val showScrollDown by remember {
        derivedStateOf { listState.canScrollForward }
    }

    Box(Modifier.fillMaxSize()) {
        // Single-Path Cached Metots Doodle Wallpaper (1 GPU draw call = 120 FPS)
        val doodlePath = remember { Path() }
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
            // Morphing Floating Glass Top Bar: Normal Chat Pill <-> Long-Press Multi-Select Pill ("1 Selected")
            AnimatedContent(
                targetState = selectionActive,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180))) togetherWith
                        fadeOut(tween(140))
                },
                label = "chatHeaderMorph",
            ) { isSelecting ->
                if (isSelecting) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(0xEE17212B))
                                .tgBounceClick { selectedIds.clear() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(painterResource(CoreR.drawable.ic_metots_close), null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(Color(0xEE17212B))
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${selectedIds.size} Selected", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(Color(0xEE17212B))
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(CoreR.drawable.ic_metots_copy),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp).tgBounceClick {
                                    val copied = msgs.filter { it.id in selectedIds }.joinToString("\n") { it.text }
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Metots Message", copied))
                                    Toast.makeText(context, "Copied!", Toast.LENGTH_SHORT).show()
                                    selectedIds.clear()
                                }.padding(6.dp),
                            )
                            Icon(
                                painter = painterResource(CoreR.drawable.ic_metots_forward),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp).tgBounceClick {
                                    Toast.makeText(context, "Ready to forward ${selectedIds.size} message(s)", Toast.LENGTH_SHORT).show()
                                    selectedIds.clear()
                                }.padding(6.dp),
                            )
                        }
                    }
                } else {
                    Column(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xEE17212B))
                                    .tgBounceClick(onBack),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(painterResource(CoreR.drawable.ic_metots_back), null, tint = Color.White, modifier = Modifier.size(21.dp))
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xEE17212B))
                                    .tgBounceClick { onOpenProfile(thread) }
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.size(34.dp).clip(CircleShape).background(thread.avatarColor),
                                    contentAlignment = Alignment.Center,
                                ) { Text(thread.peerName.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(thread.peerName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (thread.isVerified) { Spacer(Modifier.width(4.dp)); MetotsVerifiedBadge() }
                                    }
                                    Text(
                                        text = if (thread.isOnline) "online" else "last seen recently",
                                        color = if (thread.isOnline) Color(0xFF5288C1) else Color(0xFF7F91A4),
                                        fontSize = 11.5.sp,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xEE17212B))
                                    .tgBounceClick {},
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(painterResource(CoreR.drawable.ic_metots_calls), null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }

                        // Pinned Message Banner
                        msgs.firstOrNull()?.let { firstMsg ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xE617212B))
                                    .tgBounceClick { scope.launch { listState.animateScrollToItem(0) } }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.width(3.dp).height(26.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF5288C1)))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Pinned Message", color = Color(0xFF5288C1), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(firstMsg.text.ifBlank { "Media attachment" }, color = Color.White, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(painterResource(CoreR.drawable.ic_metots_pin), null, tint = Color(0xFF7F91A4), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Floating Reaction Bar when exactly 1 message is selected via Long-Press
            AnimatedVisibility(
                visible = selectedIds.size == 1,
                enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.9f, animationSpec = tween(160)),
                exit = fadeOut(tween(120)),
            ) {
                val targetId = selectedIds.firstOrNull()
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(CircleShape)
                        .background(Color(0xF21E2C3A))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    listOf("❤️", "👍", "🔥", "😂", "😮", "😢").forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 22.sp,
                            modifier = Modifier.tgBounceClick {
                                val idx = msgs.indexOfFirst { it.id == targetId }
                                if (idx >= 0) msgs[idx] = msgs[idx].copy(reaction = emoji)
                                selectedIds.clear()
                            },
                        )
                    }
                }
            }

            // Messages Feed with Swipe-Right to Reply & Long-Press Multi-Select
            Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item(key = "unread_divider") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(CircleShape)
                                .background(Color(0x8817212B))
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Unread Messages", color = Color(0xFF8FA8C2), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    items(msgs, key = { it.id }) { m ->
                        val isSelected = m.id in selectedIds
                        SwipeableMessageRow(
                            message = m,
                            isSelected = isSelected,
                            selectionActive = selectionActive,
                            onSwipeReply = { replyingTo = m },
                            onToggleSelect = {
                                if (m.id in selectedIds) selectedIds.remove(m.id) else selectedIds.add(m.id)
                            },
                        )
                    }
                }

                // Floating Scroll-to-Bottom Button with Unread Count Badge
                if (showScrollDown) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 10.dp)
                            .size(42.dp)
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color(0xEE17212B))
                            .tgBounceClick {
                                scope.launch {
                                    if (msgs.isNotEmpty()) listState.animateScrollToItem(msgs.size)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(CoreR.drawable.ic_metots_chevron_down), null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Reply Banner
            replyingTo?.let { target ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xEE17212B))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(3.dp).height(28.dp).background(Color(0xFF5288C1)))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Reply to ${target.senderName}", color = Color(0xFF5288C1), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(target.text.ifBlank { "[${target.kind}]" }, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(painterResource(CoreR.drawable.ic_metots_close), null, tint = Color(0xFF7F91A4), modifier = Modifier.size(28.dp).tgBounceClick { replyingTo = null }.padding(5.dp))
                }
            }

            // Morphing Floating Glass Bottom Bar: Composer Pill <-> "Reply" & "Forward" Glass Action Pills
            AnimatedContent(
                targetState = selectionActive,
                transitionSpec = {
                    (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 2 }) togetherWith
                        fadeOut(tween(120))
                },
                label = "bottomComposerMorph",
            ) { isSelecting ->
                if (isSelecting) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(CircleShape)
                                .background(Color(0xEE17212B))
                                .tgBounceClick {
                                    val first = msgs.firstOrNull { it.id in selectedIds }
                                    if (first != null) replyingTo = first
                                    selectedIds.clear()
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Reply", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(8.dp))
                            Icon(painterResource(CoreR.drawable.ic_metots_reply), null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(CircleShape)
                                .background(Color(0xEE17212B))
                                .tgBounceClick {
                                    Toast.makeText(context, "Forwarding ${selectedIds.size} selected", Toast.LENGTH_SHORT).show()
                                    selectedIds.clear()
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(painterResource(CoreR.drawable.ic_metots_forward), null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Forward", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(CircleShape)
                                .background(Color(0xEE17212B))
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.weight(1f).padding(start = 8.dp)) {
                                if (draft.isEmpty()) Text(stringResource(CoreR.string.msg_hint), color = Color(0xFF708499), fontSize = 15.sp)
                                BasicTextField(
                                    value = draft,
                                    onValueChange = { draft = it },
                                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                                    cursorBrush = SolidColor(Color.White),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Icon(
                                painter = painterResource(CoreR.drawable.ic_metots_attach),
                                contentDescription = null,
                                tint = Color(0xFF7F91A4),
                                modifier = Modifier.size(34.dp).tgBounceClick { attachSheetOpen = true }.padding(6.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        if (draft.isBlank()) {
                            Box(
                                modifier = Modifier.size(46.dp).clip(CircleShape).background(Color(0xFF5288C1)).tgBounceClick {
                                    msgs.add(ChatMessageUi("v_${System.nanoTime()}", "You", "", true, "now", kind = "voice", voiceSeconds = 8))
                                },
                                contentAlignment = Alignment.Center,
                            ) { Icon(painterResource(CoreR.drawable.ic_metots_mic), null, tint = Color.White, modifier = Modifier.size(20.dp)) }
                        } else {
                            Box(
                                modifier = Modifier.size(46.dp).clip(CircleShape).background(Color(0xFF5288C1)).tgBounceClick {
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SwipeableMessageRow(
    message: ChatMessageUi,
    isSelected: Boolean,
    selectionActive: Boolean,
    onSwipeReply: () -> Unit,
    onToggleSelect: () -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dragOffset = remember { Animatable(0f) }
    val triggerPx = with(density) { 58.dp.toPx() }
    var triggered by remember { mutableStateOf(false) }

    val rowHighlight by animateColorAsState(
        targetValue = if (isSelected) Color(0x335288C1) else Color.Transparent,
        animationSpec = tween(160),
        label = "rowSelectBg",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(rowHighlight)
            .pointerInput(message.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragOffset.value >= triggerPx) {
                            onSwipeReply()
                        }
                        triggered = false
                        scope.launch {
                            dragOffset.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = 500f))
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val next = (dragOffset.value + dragAmount).coerceIn(0f, triggerPx * 1.35f)
                        if (next >= triggerPx && !triggered) {
                            triggered = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        scope.launch { dragOffset.snapTo(next) }
                    },
                )
            }
            .combinedClickable(
                onClick = { if (selectionActive) onToggleSelect() },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleSelect()
                },
            )
            .padding(vertical = 2.dp, horizontal = 2.dp),
    ) {
        // Reply Circle Icon revealed behind message bubble on horizontal drag
        val progress = (dragOffset.value / triggerPx).coerceIn(0f, 1f)
        if (progress > 0.05f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp)
                    .size(32.dp)
                    .graphicsLayer {
                        alpha = progress
                        scaleX = 0.6f + 0.4f * progress
                        scaleY = 0.6f + 0.4f * progress
                    }
                    .clip(CircleShape)
                    .background(Color(0xAA17212B)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(CoreR.drawable.ic_metots_reply), null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(dragOffset.value.roundToInt(), 0) },
            horizontalArrangement = if (message.mine) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selectionActive && !message.mine) {
                SelectionCircle(isSelected)
                Spacer(Modifier.width(8.dp))
            }

            val shape = if (message.mine) {
                RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
            } else {
                RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
            }
            Column(
                modifier = Modifier
                    .widthIn(max = 285.dp)
                    .clip(shape)
                    .background(if (message.mine) Color(0xFF2B5278) else Color(0xFF182533))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                message.replyToQuote?.let { quote ->
                    Row(Modifier.padding(bottom = 5.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x33000000)).padding(6.dp)) {
                        Box(Modifier.width(3.dp).height(26.dp).background(Color(0xFF5288C1)))
                        Spacer(Modifier.width(6.dp))
                        Text(quote, color = Color(0xFFB8D4F0), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                when (message.kind) {
                    "collage" -> AutoCollageBlock(message.mediaColors)
                    "voice" -> VoiceNotePlayerBlock(message.voiceSeconds)
                }

                if (message.text.isNotBlank()) {
                    if (message.kind != "text") Spacer(Modifier.height(6.dp))
                    Text(message.text, color = Color.White, fontSize = 15.sp, lineHeight = 20.sp)
                }

                Row(Modifier.align(Alignment.End).padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    message.reaction?.let { Text("$it ", fontSize = 12.sp) }
                    Text(message.timestamp, color = Color(0xFF8FA8C2), fontSize = 10.5.sp)
                    if (message.mine) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            painter = painterResource(if (message.isRead) CoreR.drawable.ic_metots_ticks_double else CoreR.drawable.ic_metots_ticks_single),
                            contentDescription = null,
                            tint = Color(0xFF64B5F6),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            if (selectionActive && message.mine) {
                Spacer(Modifier.width(8.dp))
                SelectionCircle(isSelected)
            }
        }
    }
}

@Composable
private fun SelectionCircle(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (selected) Color(0xFF5288C1) else Color.Transparent)
            .border(1.5.dp, if (selected) Color(0xFF5288C1) else Color(0xFF7F91A4), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(painterResource(CoreR.drawable.ic_metots_check), null, tint = Color.White, modifier = Modifier.size(13.dp))
        }
    }
}

@Composable
private fun AttachOption(iconRes: Int, label: String, bg: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.tgBounceClick(onClick)) {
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
            modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF5288C1)).tgBounceClick { playing = !playing },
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
