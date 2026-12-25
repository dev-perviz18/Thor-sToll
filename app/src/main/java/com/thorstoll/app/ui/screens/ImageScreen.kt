package com.thorstoll.app.ui.screens

import android.graphics.Bitmap
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thorstoll.app.tools.CropBox
import com.thorstoll.app.tools.ImageOut
import com.thorstoll.app.tools.ImagePipe
import com.thorstoll.app.tools.Store
import com.thorstoll.app.tools.formatBytes
import com.thorstoll.app.ui.components.ChoiceChip
import com.thorstoll.app.ui.components.GlassCard
import com.thorstoll.app.ui.components.GoldButton
import com.thorstoll.app.ui.components.Muted
import com.thorstoll.app.ui.components.SoftButton
import com.thorstoll.app.ui.theme.LocalCopy
import com.thorstoll.app.ui.theme.LocalPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.min

@Composable
fun ImageScreen() {
    val copy = LocalCopy.current
    val pal = LocalPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var before by remember { mutableLongStateOf(-1L) }
    var crop by remember { mutableStateOf(CropBox(0.08f, 0.08f, 0.92f, 0.92f)) }
    var quality by remember { mutableFloatStateOf(82f) }
    var edge by remember { mutableFloatStateOf(1600f) }
    var format by remember { mutableStateOf("jpg") }
    var result by remember { mutableStateOf<ImageOut?>(null) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    ImagePipe.fileSize(context.contentResolver, uri) to ImagePipe.decode(context.contentResolver, uri)
                }.getOrNull()
            }
            if (loaded == null) {
                note = copy.fail
            } else {
                before = loaded.first
                bitmap = loaded.second
                crop = CropBox(0.08f, 0.08f, 0.92f, 0.92f)
                result = null
                note = null
            }
        }
    }
    val writeLaunch = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GlassCard { Muted(copy.imgBlurb) }
        GoldButton(copy.imgPick, Modifier.fillMaxWidth()) { pick.launch("image/*") }
        val current = bitmap
        if (current == null) {
            Muted(copy.imgEmpty)
        } else {
            CropStage(current, crop) { crop = it }
            Muted(copy.imgDrag)
            GlassCard {
                Text("${copy.imgQuality}  ${quality.toInt()}", color = pal.ink, fontWeight = FontWeight.Medium)
                Slider(
                    value = quality,
                    onValueChange = { quality = it },
                    valueRange = 40f..100f,
                    colors = SliderDefaults.colors(thumbColor = pal.accent, activeTrackColor = pal.accent),
                )
                Text("${copy.imgEdge}  ${edge.toInt()} px", color = pal.ink, fontWeight = FontWeight.Medium)
                Slider(
                    value = edge,
                    onValueChange = { edge = it },
                    valueRange = 480f..2400f,
                    colors = SliderDefaults.colors(thumbColor = pal.accent, activeTrackColor = pal.accent),
                )
                Text(copy.imgFormat, color = pal.ink, fontWeight = FontWeight.Medium)
                Row(
                    Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("jpg", "png", "webp").forEach { item ->
                        ChoiceChip(item.uppercase(), format == item) { format = item }
                    }
                }
            }
            GoldButton(if (busy) copy.working else copy.prepare, Modifier.fillMaxWidth(), enabled = !busy) {
                busy = true
                scope.launch {
                    val made = withContext(Dispatchers.Default) {
                        runCatching { ImagePipe.render(current, crop, edge.toInt(), quality.toInt(), format) }.getOrNull()
                    }
                    result = made
                    note = if (made == null) copy.fail else null
                    busy = false
                }
            }
            val made = result
            if (made != null) {
                GlassCard {
                    Text(
                        "${copy.imgBefore}  ${formatBytes(before)}",
                        color = pal.muted,
                        fontSize = 14.sp,
                    )
                    Text(
                        "${copy.imgAfter}  ${formatBytes(made.bytes.size.toLong())}",
                        color = pal.ink,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldButton(copy.save, Modifier.weight(1f)) {
                        if (Store.needsLegacyWrite(context)) {
                            writeLaunch.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            note = copy.needPerm
                        } else {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    runCatching {
                                        Store.save(
                                            context,
                                            "thor-${System.currentTimeMillis()}.${made.ext}",
                                            made.mime,
                                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                                            "Pictures/ThorsToll",
                                        ) { it.write(made.bytes) }
                                    }.isSuccess
                                }
                                note = if (ok) copy.saved else copy.fail
                            }
                        }
                    }
                    SoftButton(copy.share, Modifier.weight(1f)) {
                        val out = File(context.cacheDir, "thor-image.${made.ext}")
                        out.writeBytes(made.bytes)
                        Store.share(context, out, made.mime)
                    }
                }
            }
        }
        if (note != null) Muted(note.orEmpty())
    }
}

private data class Fit(val x: Float, val y: Float, val w: Float, val h: Float)

private enum class Handle { Move, TL, TR, BL, BR }

@Composable
private fun CropStage(bitmap: Bitmap, crop: CropBox, onCrop: (CropBox) -> Unit) {
    val pal = LocalPalette.current
    val latest = rememberUpdatedState(crop)
    Box(
        Modifier
            .fillMaxWidth()
            .height(320.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color.Black.copy(alpha = 0.28f)),
    ) {
        Image(
            bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(bitmap) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val fit = fitOf(size.width.toFloat(), size.height.toFloat(), bitmap.width.toFloat(), bitmap.height.toFloat())
                        val start = latest.value
                        val handle = hit(down.position, start, fit)
                        down.consume()
                        val origin = down.position
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) break
                            change.consume()
                            val dx = (change.position.x - origin.x) / fit.w
                            val dy = (change.position.y - origin.y) / fit.h
                            onCrop(drag(start, handle, dx, dy))
                        }
                    }
                },
        ) {
            val fit = fitOf(size.width, size.height, bitmap.width.toFloat(), bitmap.height.toFloat())
            val left = fit.x + crop.l * fit.w
            val top = fit.y + crop.t * fit.h
            val right = fit.x + crop.r * fit.w
            val bottom = fit.y + crop.b * fit.h
            val shade = Color.Black.copy(alpha = 0.45f)
            drawRect(shade, Offset(0f, 0f), Size(size.width, top.coerceAtLeast(0f)))
            drawRect(shade, Offset(0f, bottom), Size(size.width, (size.height - bottom).coerceAtLeast(0f)))
            drawRect(shade, Offset(0f, top), Size(left.coerceAtLeast(0f), (bottom - top).coerceAtLeast(0f)))
            drawRect(shade, Offset(right, top), Size((size.width - right).coerceAtLeast(0f), (bottom - top).coerceAtLeast(0f)))
            drawRect(
                pal.accent,
                topLeft = Offset(left, top),
                size = Size(right - left, bottom - top),
                style = Stroke(3f),
            )
            listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom)).forEach { point ->
                drawRect(pal.accent, topLeft = point - Offset(8f, 8f), size = Size(16f, 16f))
            }
        }
    }
}

private fun fitOf(vw: Float, vh: Float, iw: Float, ih: Float): Fit {
    if (vw <= 0f || vh <= 0f || iw <= 0f || ih <= 0f) return Fit(0f, 0f, 1f, 1f)
    val scale = min(vw / iw, vh / ih)
    val w = iw * scale
    val h = ih * scale
    return Fit((vw - w) / 2f, (vh - h) / 2f, w, h)
}

private fun hit(pos: Offset, crop: CropBox, fit: Fit): Handle {
    val left = fit.x + crop.l * fit.w
    val top = fit.y + crop.t * fit.h
    val right = fit.x + crop.r * fit.w
    val bottom = fit.y + crop.b * fit.h
    val slop = 56f
    val nearL = abs(pos.x - left) < slop
    val nearR = abs(pos.x - right) < slop
    val nearT = abs(pos.y - top) < slop
    val nearB = abs(pos.y - bottom) < slop
    return when {
        nearL && nearT -> Handle.TL
        nearR && nearT -> Handle.TR
        nearL && nearB -> Handle.BL
        nearR && nearB -> Handle.BR
        else -> Handle.Move
    }
}

private fun drag(start: CropBox, handle: Handle, dx: Float, dy: Float): CropBox {
    if (handle == Handle.Move) return start.moved(dx, dy)
    var l = start.l
    var t = start.t
    var r = start.r
    var b = start.b
    when (handle) {
        Handle.TL -> {
            l += dx
            t += dy
        }
        Handle.TR -> {
            r += dx
            t += dy
        }
        Handle.BL -> {
            l += dx
            b += dy
        }
        Handle.BR -> {
            r += dx
            b += dy
        }
        Handle.Move -> Unit
    }
    l = l.coerceIn(0f, 0.86f)
    t = t.coerceIn(0f, 0.86f)
    r = r.coerceIn(0.14f, 1f)
    b = b.coerceIn(0.14f, 1f)
    if (r - l < 0.14f) {
        if (handle == Handle.TL || handle == Handle.BL) l = r - 0.14f else r = l + 0.14f
    }
    if (b - t < 0.14f) {
        if (handle == Handle.TL || handle == Handle.TR) t = b - 0.14f else b = t + 0.14f
    }
    return CropBox(l.coerceIn(0f, 0.86f), t.coerceIn(0f, 0.86f), r.coerceIn(0.14f, 1f), b.coerceIn(0.14f, 1f))
}
