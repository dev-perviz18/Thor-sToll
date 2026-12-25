package com.thorstoll.app.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thorstoll.app.i18n.blurb
import com.thorstoll.app.i18n.title
import com.thorstoll.app.model.Dest
import com.thorstoll.app.model.TOOLS
import com.thorstoll.app.ui.components.Eyebrow
import com.thorstoll.app.ui.components.GlassCard
import com.thorstoll.app.ui.components.Glyph
import com.thorstoll.app.ui.components.GoldButton
import com.thorstoll.app.ui.components.Muted
import com.thorstoll.app.ui.components.pressable
import com.thorstoll.app.ui.theme.LocalCopy
import com.thorstoll.app.ui.theme.LocalLite
import com.thorstoll.app.ui.theme.LocalPalette

@Composable
fun HomeScreen(spot: Dest, onOpen: (Dest) -> Unit) {
    val copy = LocalCopy.current
    val pal = LocalPalette.current
    val lite = LocalLite.current
    var shown by remember { mutableStateOf(lite) }
    LaunchedEffect(Unit) { shown = true }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(if (lite) 1 else 520), label = "in")
    val shift by animateDpAsState(if (shown) 0.dp else 24.dp, tween(if (lite) 1 else 520), label = "shift")
    Column(
        Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha }
            .offset(y = shift)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Dot(pal.accent)
                Spacer(Modifier.size(6.dp))
                Dot(pal.ok)
                Spacer(Modifier.size(6.dp))
                Dot(pal.ink.copy(alpha = 0.45f))
                Spacer(Modifier.weight(1f))
                Eyebrow(copy.thisVisit)
            }
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(pal.accent.copy(alpha = 0.16f))
                    .align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center,
            ) {
                Glyph(spot, pal.accent, Modifier.size(42.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(
                copy.title(spot),
                color = pal.ink,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                copy.blurb(spot),
                color = pal.muted,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(16.dp))
            GoldButton(copy.open, Modifier.fillMaxWidth()) { onOpen(spot) }
        }
        Text(copy.otherTools, color = pal.ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        val rest = TOOLS.filter { it != spot }
        rest.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { dest ->
                    MiniTile(dest, Modifier.weight(1f)) { onOpen(dest) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        GlassCard(Modifier.pressable { onOpen(Dest.Settings) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glyph(Dest.Settings, pal.accent, Modifier.size(28.dp))
                Spacer(Modifier.size(12.dp))
                Column {
                    Text(copy.settings, color = pal.ink, fontWeight = FontWeight.SemiBold)
                    Muted(copy.liteHint)
                }
            }
        }
        Muted(copy.about)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Dot(color: androidx.compose.ui.graphics.Color) {
    Box(
        Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
private fun MiniTile(dest: Dest, modifier: Modifier, onOpen: () -> Unit) {
    val copy = LocalCopy.current
    val pal = LocalPalette.current
    GlassCard(modifier.pressable(onOpen)) {
        Glyph(dest, pal.accent, Modifier.size(28.dp))
        Spacer(Modifier.height(10.dp))
        Text(copy.title(dest), color = pal.ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Spacer(Modifier.height(4.dp))
        Text(copy.blurb(dest), color = pal.muted, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 3)
    }
}
