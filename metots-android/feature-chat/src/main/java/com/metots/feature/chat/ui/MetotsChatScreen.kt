package com.metots.feature.chat.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.metots.core.sys.RustEngineBridge
import com.metots.core.ui.R as CoreR

data class Msg(val id: String, val text: String, val mine: Boolean)

@Composable
fun AnimatedVerifiedBadge() {
    val inf = rememberInfiniteTransition(label = "badge")
    val pulse by inf.animateFloat(0.92f, 1.12f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "s")
    Box(
        modifier = Modifier.size(18.dp).scale(pulse).clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF00C6FF), Color(0xFF0072FF)))),
        contentAlignment = Alignment.Center,
    ) { Text("✓", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun MetotsChatScreen() {
    var draft by remember { mutableStateOf("") }
    val msgs = remember { mutableStateListOf(Msg("1", "Welcome to Metots! Native C++/Rust active.", false)) }

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0D1117), Color(0xFF131B2E))))) {
            val step = 64.dp.toPx()
            val tint = Color.White.copy(alpha = 0.045f)
            var y = step / 2f
            while (y < size.height) {
                var x = step / 2f
                while (x < size.width) {
                    drawCircle(tint, 9.dp.toPx(), Offset(x, y), style = Stroke(1.2.dp.toPx()))
                    x += step
                }
                y += step
            }
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().height(56.dp).background(Color(0xCC17212B)).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(CoreR.string.app_name), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
                AnimatedVerifiedBadge()
                Spacer(Modifier.weight(1f))
                Text(if (RustEngineBridge.isActive()) "Rust:ON" else "JVM", color = Color(0xFF5288C1), fontSize = 11.sp)
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(msgs, key = { it.id }) { m ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start) {
                        Box(Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(18.dp)).background(if (m.mine) Color(0xFF2B5278) else Color(0xFF182533)).padding(12.dp, 8.dp)) {
                            Text(m.text, color = Color.White, fontSize = 15.sp)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().background(Color(0xFF17212B)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(Color(0xFF242F3D)).padding(14.dp, 10.dp)) {
                    if (draft.isEmpty()) Text(stringResource(CoreR.string.msg_hint), color = Color(0xFF708499), fontSize = 15.sp)
                    BasicTextField(draft, { draft = it }, textStyle = TextStyle(color = Color.White, fontSize = 15.sp), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0xFF5288C1)).clickable {
                    if (draft.isNotBlank()) { msgs.add(Msg("${System.nanoTime()}", draft.trim(), true)); draft = "" }
                }, contentAlignment = Alignment.Center) { Text("➤", color = Color.White) }
            }
        }
    }
}
