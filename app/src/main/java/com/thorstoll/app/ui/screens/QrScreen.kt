package com.thorstoll.app.ui.screens

import android.graphics.Bitmap
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.thorstoll.app.tools.QrCodes
import com.thorstoll.app.tools.Store
import com.thorstoll.app.ui.components.ChoiceChip
import com.thorstoll.app.ui.components.GlassCard
import com.thorstoll.app.ui.components.GlassField
import com.thorstoll.app.ui.components.GoldButton
import com.thorstoll.app.ui.components.Muted
import com.thorstoll.app.ui.components.SoftButton
import com.thorstoll.app.ui.theme.LocalCopy
import com.thorstoll.app.ui.theme.LocalPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun QrScreen() {
    val copy = LocalCopy.current
    val pal = LocalPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var linkMode by remember { mutableStateOf(true) }
    var text by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    val payload = if (text.isBlank()) {
        null
    } else if (linkMode) {
        QrCodes.normalizeLink(text)
    } else {
        text.trim().take(1500)
    }
    val bitmap = remember(payload) { payload?.let { runCatching { QrCodes.bitmap(it) }.getOrNull() } }
    val writeLaunch = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GlassCard {
            Muted(copy.qrBlurb)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                ChoiceChip(copy.qrLink, linkMode) { linkMode = true }
                ChoiceChip(copy.qrText, !linkMode) { linkMode = false }
            }
        }
        GlassField(
            value = text,
            onValue = { text = it },
            hint = if (linkMode) copy.qrLinkHint else copy.qrHint,
            keyboard = if (linkMode) KeyboardType.Uri else KeyboardType.Text,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SoftButton(copy.paste) {
                text = clipboard.getText()?.text.orEmpty()
            }
        }
        if (text.isNotBlank() && linkMode && payload == null) {
            Muted(copy.qrBad)
        }
        if (bitmap != null) {
            GlassCard {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(androidx.compose.ui.graphics.Color.White)
                        .border(1.dp, pal.accent, RoundedCornerShape(20.dp))
                        .padding(12.dp),
                ) {
                    Image(
                        bitmap.asImageBitmap(),
                        contentDescription = copy.qrTitle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .size(240.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GoldButton(copy.save, Modifier.weight(1f)) {
                    if (Store.needsLegacyWrite(context)) {
                        writeLaunch.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        note = copy.needPerm
                    } else {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { saveQr(context, bitmap) }
                            note = if (ok) copy.saved else copy.fail
                        }
                    }
                }
                SoftButton(copy.share, Modifier.weight(1f)) {
                    scope.launch {
                        val file = withContext(Dispatchers.IO) {
                            val out = File(context.cacheDir, "thor-qr.png")
                            out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                            out
                        }
                        Store.share(context, file, "image/png")
                    }
                }
            }
        }
        if (note != null) Muted(note.orEmpty())
    }
}

private fun saveQr(context: android.content.Context, bitmap: Bitmap): Boolean {
    return try {
        Store.save(
            context,
            "thor-qr-${System.currentTimeMillis()}.png",
            "image/png",
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            "Pictures/ThorsToll",
        ) { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        true
    } catch (_: Exception) {
        false
    }
}
