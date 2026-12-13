package com.metots.feature.chat.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metots.core.ui.R as CoreR
import com.metots.feature.chat.data.MetotsLocalRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MetotsStoryViewerScreen(
    initialGroupIndex: Int,
    onAddStoryClick: () -> Unit,
    onClose: () -> Unit,
) {
    val groups = MetotsLocalRepository.storyGroups
    var groupIdx by remember(initialGroupIndex) {
        mutableIntStateOf(initialGroupIndex.coerceIn(0, (groups.size - 1).coerceAtLeast(0)))
    }
    var slideIdx by remember(groupIdx) { mutableIntStateOf(0) }
    var isHolding by remember { mutableStateOf(false) }
    var replyText by remember(groupIdx, slideIdx) { mutableStateOf("") }
    var sentBanner by remember { mutableStateOf(false) }

    val currentGroup = groups.getOrNull(groupIdx) ?: run { onClose(); return }
    val slides = currentGroup.slides
    val currentSlide = slides.getOrNull(slideIdx) ?: run { onClose(); return }
    val paused = isHolding || replyText.isNotEmpty()

    // Smooth GPU-driven progress animation (zero frame drops)
    val progressAnim = remember(groupIdx, slideIdx, currentSlide.id) { Animatable(0f) }
    val heartScale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    fun goNext() {
        if (slideIdx + 1 < slides.size) {
            slideIdx++
        } else if (groupIdx + 1 < groups.size) {
            groupIdx++
            slideIdx = 0
        } else {
            onClose()
        }
    }

    fun goPrev() {
        if (slideIdx > 0) {
            slideIdx--
        } else if (groupIdx > 0) {
            groupIdx--
            slideIdx = 0
        } else {
            scope.launch { progressAnim.snapTo(0f) }
        }
    }

    LaunchedEffect(groupIdx, slideIdx, currentSlide.id, paused) {
        if (paused) {
            progressAnim.stop()
        } else {
            val remainingFraction = (1f - progressAnim.value).coerceIn(0f, 1f)
            val duration = (4500 * remainingFraction).toInt().coerceAtLeast(50)
            val result = progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = duration, easing = LinearEasing),
            )
            if (result.endReason == AnimationEndReason.Finished) {
                goNext()
            }
        }
    }

    LaunchedEffect(sentBanner) {
        if (sentBanner) {
            delay(1600L)
            sentBanner = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(groupIdx, slideIdx, slides.size) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        tryAwaitRelease()
                        isHolding = false
                    },
                    onDoubleTap = {
                        if (!currentSlide.liked) {
                            slides[slideIdx] = currentSlide.copy(liked = true)
                        }
                        scope.launch {
                            heartScale.animateTo(1.4f, tween(110))
                            heartScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 450f))
                        }
                    },
                    onTap = { offset ->
                        if (offset.x < size.width * 0.33f) goPrev() else goNext()
                    },
                )
            },
    ) {
        // Animated Slide Transition
        AnimatedContent(
            targetState = currentSlide,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220))) togetherWith
                    fadeOut(tween(180))
            },
            label = "storySlideFade",
            modifier = Modifier.fillMaxSize(),
        ) { slide ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(slide.gradientStart, slide.gradientEnd))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = slide.caption,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 32.sp,
                    modifier = Modifier.padding(horizontal = 28.dp),
                )
            }
        }

        // Top Segmented Progress Bars + Header (auto-hides on long press)
        AnimatedVisibility(
            visible = !isHolding,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent)))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    slides.forEachIndexed { idx, _ ->
                        val fill = when {
                            idx < slideIdx -> 1f
                            idx == slideIdx -> progressAnim.value
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0x55FFFFFF)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fill)
                                    .background(Color.White),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(currentGroup.avatarColor)
                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(currentGroup.username.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(currentGroup.username, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                        Text(currentSlide.timeLabel, color = Color(0xFFCCCCCC), fontSize = 11.5.sp)
                    }
                    if (currentGroup.isSelf) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0x66000000))
                                .tgBounceClick { onAddStoryClick() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text("+ Add", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(
                        painter = painterResource(CoreR.drawable.ic_metots_close),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp).tgBounceClick { onClose() }.padding(4.dp),
                    )
                }
            }
        }

        // Reply Confirmation Pill
        AnimatedVisibility(
            visible = sentBanner,
            enter = slideInVertically { it } + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xDD17212B))
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                Text("Reply sent to ${currentGroup.username}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Bottom Reply Input + Animated Heart Reaction
        if (!isHolding && !currentGroup.isSelf) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xBB000000))))
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                        .background(Color(0x55000000))
                        .padding(start = 16.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) {
                        if (replyText.isEmpty()) {
                            Text("Reply to ${currentGroup.username}...", color = Color(0xFFE5E5EA), fontSize = 14.sp)
                        }
                        BasicTextField(
                            value = replyText,
                            onValueChange = { replyText = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                            cursorBrush = SolidColor(Color.White),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (replyText.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(TgAccent)
                                .tgBounceClick {
                                    val clean = replyText.trim()
                                    if (clean.isNotEmpty()) {
                                        MetotsLocalRepository.sendStoryReplyToChat(currentGroup.username, currentSlide.caption, clean)
                                        replyText = ""
                                        sentBanner = true
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(painterResource(CoreR.drawable.ic_metots_send), null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Spacer(Modifier.width(12.dp))

                Icon(
                    painter = painterResource(
                        if (currentSlide.liked) CoreR.drawable.ic_metots_heart_filled else CoreR.drawable.ic_metots_heart_outline
                    ),
                    contentDescription = null,
                    tint = if (currentSlide.liked) Color(0xFFFF3040) else Color.White,
                    modifier = Modifier
                        .size(30.dp)
                        .graphicsLayer {
                            scaleX = heartScale.value
                            scaleY = heartScale.value
                        }
                        .clickable {
                            slides[slideIdx] = currentSlide.copy(liked = !currentSlide.liked)
                            scope.launch {
                                heartScale.animateTo(1.38f, tween(110))
                                heartScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 450f))
                            }
                        },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStorySheet(onDismiss: () -> Unit) {
    var caption by remember { mutableStateOf("") }
    var selectedPalette by remember { mutableIntStateOf(0) }
    val palettes = listOf(
        Color(0xFF1D2B64) to Color(0xFF5288C1),
        Color(0xFFFF512F) to Color(0xFFDD2476),
        Color(0xFF134E5E) to Color(0xFF71B280),
        Color(0xFF4A00E0) to Color(0xFF8E2DE2),
    )

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TgHeader) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Post to Your Story", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(palettes[selectedPalette].first, palettes[selectedPalette].second)))
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (caption.isEmpty()) Text("Write your story update...", color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp)
                BasicTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 120) caption = it },
                    textStyle = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                palettes.forEachIndexed { idx, pair ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(pair.first, pair.second)))
                            .border(if (selectedPalette == idx) 2.5.dp else 0.dp, Color.White, CircleShape)
                            .clickable { selectedPalette = idx },
                    )
                }
            }
            Button(
                onClick = {
                    val text = caption.trim().ifEmpty { "Sharing a moment on Metots!" }
                    MetotsLocalRepository.postSelfStory(text, palettes[selectedPalette].first, palettes[selectedPalette].second)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = TgAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp),
            ) {
                Text("Share Story", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
