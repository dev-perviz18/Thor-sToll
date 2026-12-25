package com.thorstoll.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thorstoll.app.R
import com.thorstoll.app.i18n.title
import com.thorstoll.app.model.Dest
import com.thorstoll.app.ui.theme.LocalCopy
import com.thorstoll.app.ui.theme.LocalLite
import com.thorstoll.app.ui.theme.LocalPalette
import kotlin.math.sin

@Composable
fun WaterBackdrop() {
    val pal = LocalPalette.current
    val lite = LocalLite.current
    if (lite) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(pal.bgTop, pal.bgBottom)))
            drawCircle(pal.accent.copy(alpha = 0.10f), size.minDimension * 0.42f, Offset(size.width * 0.85f, size.height * 0.08f))
        }
        return
    }
    val transition = rememberInfiniteTransition(label = "water")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(pal.bgTop, pal.bgBottom)))
        drawCircle(
            pal.accent.copy(alpha = 0.16f),
            radius = size.minDimension * 0.48f,
            center = Offset(size.width * 0.88f, size.height * 0.08f + sin(t) * 16f),
        )
        drawCircle(
            Color(0xFF3CC7E8).copy(alpha = if (pal.dark) 0.16f else 0.22f),
            radius = size.minDimension * 0.55f,
            center = Offset(size.width * 0.05f, size.height * 0.78f + sin(t + 1.2f) * 12f),
        )
        for (i in 0 until 4) {
            val path = androidx.compose.ui.graphics.Path()
            val y0 = size.height * (0.18f + i * 0.18f)
            path.moveTo(0f, y0)
            val steps = 10
            for (s in 0..steps) {
                val x = size.width * s / steps
                val y = y0 + sin(t * 0.7f + s * 0.55f + i.toFloat()) * 16f
                path.lineTo(x, y)
            }
            drawPath(path, Color.White.copy(alpha = if (pal.dark) 0.06f else 0.18f), style = androidx.compose.ui.graphics.drawscope.Stroke(2.2f))
        }
        for (i in 0 until 12) {
            val phase = ((t / 6.283185f) + i * 0.083f) % 1f
            val x = size.width * ((i * 0.173f) % 1f)
            val y = size.height * (1.05f - phase)
            drawCircle(
                Color.White.copy(alpha = 0.04f + 0.07f * (1f - phase)),
                radius = 5f + (i % 4) * 4.5f,
                center = Offset(x, y),
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier
            .clip(shape)
            .background(pal.glass)
            .border(1.dp, pal.stroke, shape),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(Brush.verticalGradient(listOf(pal.sheen, Color.Transparent))),
        )
        Column(Modifier.padding(18.dp), content = content)
    }
}

@Composable
fun Modifier.pressable(onClick: () -> Unit): Modifier {
    val lite = LocalLite.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!lite && pressed) 0.975f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.72f),
        label = "press",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

@Composable
fun GoldButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val pal = LocalPalette.current
    val brush = Brush.horizontalGradient(listOf(Color(0xFFF6E7C2), pal.accent, Color(0xFFC6A15A)))
    Box(
        modifier
            .clip(RoundedCornerShape(100))
            .background(brush)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .then(if (enabled) Modifier.pressable(onClick) else Modifier)
            .padding(horizontal = 22.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = pal.accentInk, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val pal = LocalPalette.current
    Box(
        modifier
            .clip(RoundedCornerShape(100))
            .border(1.dp, pal.stroke, RoundedCornerShape(100))
            .pressable(onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = pal.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(100)
    Box(
        Modifier
            .clip(shape)
            .background(if (selected) pal.accent else Color.Transparent)
            .border(1.dp, if (selected) pal.accent else pal.stroke, shape)
            .pressable(onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text,
            color = if (selected) pal.accentInk else pal.ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun GlassField(
    value: String,
    onValue: (String) -> Unit,
    hint: String,
    keyboard: KeyboardType = KeyboardType.Text,
) {
    val pal = LocalPalette.current
    BasicTextField(
        value = value,
        onValueChange = onValue,
        textStyle = TextStyle(color = pal.ink, fontSize = 16.sp),
        cursorBrush = SolidColor(pal.accent),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(pal.field)
                    .border(1.dp, pal.stroke, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                if (value.isEmpty()) Text(hint, color = pal.muted, fontSize = 15.sp)
                inner()
            }
        },
    )
}

@Composable
fun AppBar(
    dest: Dest,
    menuOpen: Boolean,
    onMenu: () -> Unit,
    onBack: () -> Unit,
) {
    val pal = LocalPalette.current
    val copy = LocalCopy.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dest == Dest.Home) {
            Image(
                painterResource(R.drawable.logo),
                contentDescription = copy.appName,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(copy.appName, color = pal.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(copy.tagline, color = pal.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            SoftButton(copy.home, onClick = onBack)
            Spacer(Modifier.width(10.dp))
            Text(
                copy.title(dest),
                color = pal.ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(pal.glass)
                .border(1.dp, pal.stroke, CircleShape)
                .pressable(onMenu),
            contentAlignment = Alignment.Center,
        ) {
            MenuIcon(menuOpen, pal.ink, Modifier.size(22.dp))
        }
    }
}

@Composable
fun SideMenu(
    open: Boolean,
    current: Dest,
    onClose: () -> Unit,
    onPick: (Dest) -> Unit,
) {
    val pal = LocalPalette.current
    val copy = LocalCopy.current
    val lite = LocalLite.current
    val progress by animateFloatAsState(
        targetValue = if (open) 1f else 0f,
        animationSpec = if (lite) tween(1) else spring(dampingRatio = 0.86f, stiffness = 380f),
        label = "drawer",
    )
    if (!open && progress < 0.02f) return
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress }
                .background(Color.Black.copy(alpha = 0.46f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
        )
        Column(
            Modifier
                .fillMaxSize()
                .padding(end = 56.dp)
                .graphicsLayer { translationX = (progress - 1f) * size.width }
                .clip(RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp))
                .background(if (pal.dark) Color(0xF0142233) else Color(0xF2F7FBFE))
                .border(1.dp, pal.stroke, RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painterResource(R.drawable.logo),
                    contentDescription = null,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(copy.appName, color = pal.ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text(copy.tagline, color = pal.muted, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(22.dp))
            Dest.entries.forEach { dest ->
                val selected = dest == current
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) pal.accent.copy(alpha = 0.18f) else Color.Transparent)
                        .pressable {
                            onPick(dest)
                            onClose()
                        }
                        .padding(horizontal = 10.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Glyph(dest, if (selected) pal.accent else pal.ink, Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(copy.title(dest), color = pal.ink, fontSize = 16.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
            Spacer(Modifier.weight(1f))
            Text("${copy.version} 1.0.0", color = pal.muted, fontSize = 12.sp)
        }
    }
}

@Composable
fun Muted(text: String, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    Text(text, modifier = modifier, color = pal.muted, fontSize = 13.sp, lineHeight = 18.sp)
}

@Composable
fun Eyebrow(text: String) {
    val pal = LocalPalette.current
    Text(
        text.uppercase(),
        color = pal.accent,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.4.sp,
    )
}
