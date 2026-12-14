package com.metots.feature.chat.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.delay
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metots.core.ui.R as CoreR
import com.metots.feature.chat.data.MetotsLocalRepository
import com.metots.feature.chat.model.ChatThreadUi
import kotlinx.coroutines.launch

val TgBg = Color(0xFF0E1621)
val TgHeader = Color(0xFF17212B)
val TgAccent = Color(0xFF5288C1)
val TgMuted = Color(0xFF7F91A4)
val TgDivider = Color(0xFF101923)

@OptIn(ExperimentalFoundationApi::class)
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
    val storyGroups = MetotsLocalRepository.storyGroups
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Gesture-driven Story Expansion (0f = Collapsed stacked avatars next to title, 1f = Full Story Row expanded)
    val storyExpand = remember { Animatable(0f) }
    var isSyncing by remember { mutableStateOf(true) }
    val syncBlurAlpha by animateFloatAsState(
        targetValue = if (isSyncing) 1f else 0f,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "syncBlur",
    )

    // Smooth startup sync animation: blurs avatars briefly, reorders updated chats smoothly, then sharpens
    LaunchedEffect(Unit) {
        delay(650L)
        if (threads.size > 1) {
            val bumped = threads.removeAt(1)
            threads.add(0, bumped.copy(timestamp = "Just now", unreadCount = bumped.unreadCount + 1))
        }
        delay(220L)
        isSyncing = false
    }
    val maxPullPx = with(density) { 120.dp.toPx() }

    val nestedScrollConnection = remember(maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Scrolling up collapses the expanded Story Row smoothly first
                if (available.y < 0f && storyExpand.value > 0f) {
                    val delta = available.y / maxPullPx
                    val next = (storyExpand.value + delta).coerceIn(0f, 1f)
                    val consumedY = (next - storyExpand.value) * maxPullPx
                    scope.launch { storyExpand.snapTo(next) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // Pulling down at the top of the list expands the Story Rings tray smoothly
                if (available.y > 0f && listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
                    val delta = available.y / maxPullPx
                    val next = (storyExpand.value + delta).coerceIn(0f, 1f)
                    scope.launch { storyExpand.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                // Snap cleanly to either fully expanded (1f) or fully collapsed (0f)
                val target = if (storyExpand.value >= 0.42f) 1f else 0f
                storyExpand.animateTo(target, spring(dampingRatio = 0.82f, stiffness = 420f))
                return Velocity.Zero
            }
        }
    }

    val filtered = remember(threads.size, query, selectedFolder) {
        threads.filter { t ->
            val matchQuery = query.isBlank() || t.peerName.contains(query, true) || t.lastMessage.contains(query, true)
            val matchFolder = when (selectedFolder) {
                1 -> t.folder == "personal"
                2 -> t.unreadCount > 0
                else -> true
            }
            matchQuery && matchFolder
        }.sortedByDescending { it.pinned }
    }

    val expandProgress = storyExpand.value

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TgBg)
            .nestedScroll(nestedScrollConnection),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header with Morphing Stacked Mini-Avatars -> Full Story Rings
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TgHeader)
                    .statusBarsPadding()
                    .padding(top = 8.dp, bottom = 8.dp),
            ) {
                // Title Bar Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Collapsed Stacked Overlapping Story Circles (fades out as Story Row expands)
                    val stackAlpha = (1f - expandProgress * 1.6f).coerceIn(0f, 1f)
                    if (stackAlpha > 0.02f) {
                        Row(
                            modifier = Modifier
                                .graphicsLayer {
                                    alpha = stackAlpha
                                    scaleX = 0.85f + 0.15f * stackAlpha
                                    scaleY = 0.85f + 0.15f * stackAlpha
                                }
                                .clickable {
                                    scope.launch {
                                        storyExpand.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 400f))
                                    }
                                }
                                .padding(end = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy((-10).dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            storyGroups.take(3).forEach { g ->
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .border(1.5.dp, TgHeader, CircleShape)
                                        .border(1.5.dp, Brush.linearGradient(listOf(Color(0xFF00C6FF), Color(0xFF8B7CFF))), CircleShape)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(g.avatarColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(g.username.take(1), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Text(
                        text = if (isSyncing) "Updating..." else stringResource(CoreR.string.app_name),
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(6.dp))
                    MetotsVerifiedBadge()
                    Spacer(Modifier.weight(1f))

                    Icon(
                        painter = painterResource(CoreR.drawable.ic_metots_search),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(34.dp)
                            .tgBounceClick {
                                scope.launch {
                                    val next = if (storyExpand.value > 0.5f) 0f else 1f
                                    storyExpand.animateTo(next, spring(dampingRatio = 0.82f, stiffness = 420f))
                                }
                            }
                            .padding(6.dp),
                    )
                    Icon(
                        painter = painterResource(CoreR.drawable.ic_metots_more),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp).padding(6.dp),
                    )
                }

                // Smoothly Expanding Story Rings Section (0dp -> 96dp height driven by pull-down gesture)
                if (expandProgress > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((96 * expandProgress).dp)
                            .graphicsLayer {
                                alpha = expandProgress
                                translationY = -(1f - expandProgress) * 18.dp.toPx()
                            },
                    ) {
                        LazyRow(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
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
                                                    .background(TgHeader)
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
                                        text = if (group.isSelf) "My Story" else group.username.substringBefore(" "),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Search Pill (expands into view smoothly when pulling down or typing)
                val searchProgress = (expandProgress * 1.2f).coerceIn(if (query.isNotEmpty()) 1f else 0f, 1f)
                if (searchProgress > 0.02f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((44 * searchProgress).dp)
                            .alpha(searchProgress)
                            .padding(horizontal = 14.dp, vertical = 3.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(19.dp))
                                .background(Color(0xFF242F3D))
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(painterResource(CoreR.drawable.ic_metots_search), null, tint = TgMuted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.weight(1f)) {
                                if (query.isEmpty()) Text("Search Chats", color = TgMuted, fontSize = 14.sp)
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                                    cursorBrush = SolidColor(TgAccent),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Telegram-style Capsule Folder Pills with Unread Counters
                val folders = listOf(
                    Triple(stringResource(CoreR.string.folder_all), threads.sumOf { it.unreadCount }, 0),
                    Triple(stringResource(CoreR.string.folder_personal), threads.filter { it.folder == "personal" }.sumOf { it.unreadCount }, 1),
                    Triple(stringResource(CoreR.string.folder_unread), threads.count { it.unreadCount > 0 }, 2),
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(folders, key = { it.third }) { (label, badge, idx) ->
                        val active = selectedFolder == idx
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) TgAccent.copy(alpha = 0.22f) else Color(0xFF242F3D))
                                .tgBounceClick { selectedFolder = idx }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color(0xFF64B5F6) else TgMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            if (badge > 0) {
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) TgAccent else Color(0xFF3A495C))
                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("$badge", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Chat Threads List (Scrollable underneath floating capsule bar)
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 92.dp),
            ) {
                // Archived Chats Row
                item(key = "archived_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tgBounceClick {}
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(52.dp).clip(CircleShape).background(Color(0xFF242F3D)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(painterResource(CoreR.drawable.ic_metots_archive), null, tint = TgMuted, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Archived Chats", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                            Text("Metots Community · 1 archived", color = TgMuted, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(
                            modifier = Modifier.clip(CircleShape).background(Color(0xFF242F3D)).padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text("1", color = TgMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = TgDivider, modifier = Modifier.padding(start = 80.dp))
                }

                items(filtered, key = { it.id }) { chat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(tween(340, easing = FastOutSlowInEasing))
                            .tgBounceClick { onOpenChat(chat) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(54.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(chat.avatarColor)
                                    .clickable { onOpenProfile(chat) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = chat.peerName.take(1),
                                    color = Color.White.copy(alpha = 1f - 0.7f * syncBlurAlpha),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                )
                                if (syncBlurAlpha > 0.02f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer { alpha = syncBlurAlpha }
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(Color.White.copy(alpha = 0.35f), chat.avatarColor.copy(alpha = 0.85f), Color(0xFF0E1621))
                                                )
                                            )
                                    )
                                }
                            }
                            if (chat.isOnline) {
                                Box(
                                    Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(TgBg)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF30D158))
                                )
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
                                if (chat.muted) {
                                    Spacer(Modifier.width(5.dp))
                                    Icon(painterResource(CoreR.drawable.ic_metots_mute), null, tint = TgMuted, modifier = Modifier.size(14.dp))
                                }
                                Spacer(Modifier.weight(1f))
                                Text(chat.timestamp, color = if (chat.unreadCount > 0) TgAccent else TgMuted, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(chat.lastMessage, color = TgMuted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (chat.pinned && chat.unreadCount == 0) {
                                    Icon(painterResource(CoreR.drawable.ic_metots_pin), null, tint = TgMuted, modifier = Modifier.size(15.dp))
                                }
                                if (chat.unreadCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (chat.muted) TgMuted else TgAccent)
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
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

        // Dual Floating Action Buttons (Camera for Story + Compose Pencil) above Floating Nav Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 84.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color(0xFF242F3D))
                    .tgBounceClick { onAddStory() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(CoreR.drawable.ic_metots_camera), contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(TgAccent)
                    .tgBounceClick { onOpenChat(threads.first()) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(CoreR.drawable.ic_metots_edit), contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
    }
}

