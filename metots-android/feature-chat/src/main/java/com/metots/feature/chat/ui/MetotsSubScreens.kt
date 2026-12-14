package com.metots.feature.chat.ui

import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metots.core.sys.NativeMediaBridge
import com.metots.core.sys.RustEngineBridge
import com.metots.core.ui.R as CoreR
import com.metots.feature.chat.data.MetotsLocalRepository
import com.metots.feature.chat.model.ChatThreadUi

/** Telegram-style spring press animation for buttons, rows, and tabs (GPU-accelerated graphicsLayer). */
fun Modifier.tgBounceClick(onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 550f),
        label = "tgBounce",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

@Composable
fun ContactsScreen(onOpenChat: (ChatThreadUi) -> Unit) {
    val contacts = MetotsLocalRepository.threads
    Column(Modifier.fillMaxSize().background(TgBg)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(TgHeader).statusBarsPadding().height(56.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(CoreR.string.tab_people), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(contacts, key = { "ct_${it.id}" }) { person ->
                Row(
                    modifier = Modifier.fillMaxWidth().tgBounceClick { onOpenChat(person) }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(person.avatarColor), contentAlignment = Alignment.Center) {
                        Text(person.peerName.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(person.peerName, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                            if (person.isVerified) { Spacer(Modifier.width(5.dp)); MetotsVerifiedBadge() }
                        }
                        Text(
                            text = if (person.isOnline) "online" else "last seen recently",
                            color = if (person.isOnline) TgAccent else TgMuted,
                            fontSize = 12.5.sp,
                        )
                    }
                }
                HorizontalDivider(thickness = 0.6.dp, color = TgDivider, modifier = Modifier.padding(start = 74.dp))
            }
        }
    }
}

@Composable
fun CallsScreen() {
    val calls = MetotsLocalRepository.callLogs
    Column(Modifier.fillMaxSize().background(TgBg)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(TgHeader).statusBarsPadding().height(56.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(CoreR.string.tab_calls), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(calls, key = { it.id }) { call ->
                Row(
                    modifier = Modifier.fillMaxWidth().tgBounceClick {}.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF242F3D)), contentAlignment = Alignment.Center) {
                        Text(call.peerName.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = call.peerName,
                            color = if (call.isMissed) Color(0xFFFF453A) else Color.White,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = (if (call.isIncoming) "Incoming · " else "Outgoing · ") + call.timestamp,
                            color = TgMuted,
                            fontSize = 12.5.sp,
                        )
                    }
                    Icon(painterResource(CoreR.drawable.ic_metots_calls), null, tint = TgAccent, modifier = Modifier.size(21.dp))
                }
                HorizontalDivider(thickness = 0.6.dp, color = TgDivider, modifier = Modifier.padding(start = 72.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    var langOpen by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(TgBg)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(TgHeader).statusBarsPadding().height(56.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(CoreR.string.tab_settings), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(TgHeader).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(62.dp).clip(CircleShape).background(TgAccent), contentAlignment = Alignment.Center) {
                    Text("M", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Metots User", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        MetotsVerifiedBadge()
                    }
                    Text("@metots_user · online", color = TgAccent, fontSize = 13.sp)
                }
            }

            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(TgHeader).padding(14.dp)) {
                Text("Native Multi-Language Engines", color = TgAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Rust Core (JNI): ${if (RustEngineBridge.isActive()) "ACTIVE (.so)" else "JVM Fallback"}", color = Color.White, fontSize = 14.sp)
                Text("C++20 NDK Media: ${if (NativeMediaBridge.isActive()) "ACTIVE (.so)" else "Ready"}", color = Color.White, fontSize = 14.sp)
                Text("Backend: Supabase Schema Ready (Offline-First)", color = TgMuted, fontSize = 13.sp)
            }

            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(TgHeader).tgBounceClick { langOpen = true }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("App Language (6 Locales)", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("EN · ES · AR · FR · JA · TL", color = TgAccent, fontSize = 12.sp)
            }
        }
    }

    if (langOpen) {
        val locales = listOf("en" to "English", "es" to "Español", "ar" to "العربية", "fr" to "Français", "ja" to "日本語", "tl" to "Tagalog")
        ModalBottomSheet(onDismissRequest = { langOpen = false }, containerColor = TgHeader) {
            Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                locales.forEach { (tag, label) ->
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 16.sp,
                        modifier = Modifier.fillMaxWidth().tgBounceClick {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                context.getSystemService(LocaleManager::class.java)?.applicationLocales = LocaleList.forLanguageTags(tag)
                            }
                            langOpen = false
                        }.padding(horizontal = 20.dp, vertical = 14.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetotsUserProfileSheet(user: ChatThreadUi, onDismiss: () -> Unit, onMessage: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TgHeader) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(82.dp).clip(CircleShape).background(user.avatarColor), contentAlignment = Alignment.Center) {
                Text(user.peerName.take(1), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(user.peerName, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                if (user.isVerified) { Spacer(Modifier.width(6.dp)); MetotsVerifiedBadge() }
            }
            Text("@${user.peerUsername} · ${if (user.isOnline) "online" else "last seen recently"}", color = TgAccent, fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onMessage,
                colors = ButtonDefaults.buttonColors(containerColor = TgAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(44.dp),
            ) {
                Icon(painterResource(CoreR.drawable.ic_metots_chats), null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Send Message", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("Media", "Files", "Voice", "Links").forEachIndexed { idx, t ->
                    Text(
                        text = t,
                        color = if (selectedTab == idx) TgAccent else TgMuted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        modifier = Modifier.tgBounceClick { selectedTab = idx }.padding(8.dp),
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(110.dp), contentAlignment = Alignment.Center) {
                Text("Shared ${listOf("Media", "Files", "Voice Notes", "Links")[selectedTab]} with ${user.peerName}", color = TgMuted, fontSize = 13.sp)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun MetotsAppRoot() {
    var activeTab by remember { mutableIntStateOf(0) }
    var activeChat by remember { mutableStateOf<ChatThreadUi?>(null) }
    var profileSheetUser by remember { mutableStateOf<ChatThreadUi?>(null) }
    var viewingStoryIdx by remember { mutableStateOf<Int?>(null) }
    var addStoryOpen by remember { mutableStateOf(false) }

    // Smooth Telegram Slide + Parallax Screen Transition
    AnimatedContent(
        targetState = activeChat,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 4 } + fadeOut(tween(220)))
            } else {
                (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(220)))
            }
        },
        label = "metotsScreenSlide",
        modifier = Modifier.fillMaxSize().background(TgBg),
    ) { openedChat ->
        if (openedChat != null) {
            MetotsChatScreen(
                thread = openedChat,
                onBack = { activeChat = null },
                onOpenProfile = { profileSheetUser = it },
            )
        } else {
            Box(Modifier.fillMaxSize().background(TgBg)) {
                when (activeTab) {
                    0 -> ChatsListScreen(onOpenChat = { activeChat = it }, onOpenProfile = { profileSheetUser = it }, onOpenStory = { viewingStoryIdx = it }, onAddStory = { addStoryOpen = true })
                    1 -> ContactsScreen(onOpenChat = { activeChat = it })
                    2 -> SettingsScreen()
                    3 -> CallsScreen()
                }

                // Floating Glass Bottom Navigation Capsule (matching Telegram's translucent pill bar)
                val unreadTotal = MetotsLocalRepository.threads.sumOf { it.unreadCount }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(Color(0xEB17212B))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val items = listOf(
                        Triple(CoreR.drawable.ic_metots_chats, stringResource(CoreR.string.tab_chats), 0),
                        Triple(CoreR.drawable.ic_metots_contacts, stringResource(CoreR.string.tab_people), 1),
                        Triple(CoreR.drawable.ic_metots_settings, stringResource(CoreR.string.tab_settings), 2),
                        Triple(CoreR.drawable.ic_metots_profile, "Profile", 3),
                    )
                    items.forEach { (iconRes, label, index) ->
                        val selected = activeTab == index
                        val tint by animateColorAsState(if (selected) Color(0xFF64B5F6) else TgMuted, tween(180), label = "tabTint")
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) TgAccent.copy(alpha = 0.20f) else Color.Transparent)
                                .tgBounceClick { activeTab = index }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box {
                                    Icon(painterResource(iconRes), contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
                                    if (index == 0 && unreadTotal > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 8.dp, y = (-3).dp)
                                                .clip(CircleShape)
                                                .background(TgAccent)
                                                .padding(horizontal = 4.dp),
                                        ) {
                                            Text("$unreadTotal", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(label, color = tint, fontSize = 10.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }

    viewingStoryIdx?.let { idx ->
        MetotsStoryViewerScreen(
            initialGroupIndex = idx,
            onAddStoryClick = { viewingStoryIdx = null; addStoryOpen = true },
            onClose = { viewingStoryIdx = null },
        )
    }

    if (addStoryOpen) {
        AddStorySheet(onDismiss = { addStoryOpen = false })
    }

    profileSheetUser?.let { target ->
        MetotsUserProfileSheet(
            user = target,
            onDismiss = { profileSheetUser = null },
            onMessage = {
                profileSheetUser = null
                activeChat = target
            },
        )
    }
}
