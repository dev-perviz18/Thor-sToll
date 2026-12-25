package com.thorstoll.app.ui.screens

import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thorstoll.app.tools.Store
import com.thorstoll.app.tools.TikTok
import com.thorstoll.app.ui.components.GlassCard
import com.thorstoll.app.ui.components.GlassField
import com.thorstoll.app.ui.components.GoldButton
import com.thorstoll.app.ui.components.Muted
import com.thorstoll.app.ui.components.SoftButton
import com.thorstoll.app.ui.theme.LocalCopy
import com.thorstoll.app.ui.theme.LocalPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun VideoScreen() {
    val copy = LocalCopy.current
    val pal = LocalPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf<String?>(null) }
    var author by remember { mutableStateOf<String?>(null) }
    var file by remember { mutableStateOf<File?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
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
            Muted(copy.ttBlurb)
            Muted(copy.ttNote, Modifier.padding(top = 8.dp))
        }
        GlassField(url, { url = it }, copy.ttHint, KeyboardType.Uri)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SoftButton(copy.paste) { url = clipboard.getText()?.text.orEmpty() }
            if (busy) {
                SoftButton(copy.cancel) {
                    job?.cancel()
                    busy = false
                }
            }
        }
        GoldButton(
            text = if (busy) copy.working else copy.ttGo,
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
        ) {
            if (url.isBlank()) {
                note = copy.ttEmpty
                return@GoldButton
            }
            if (Store.needsLegacyWrite(context)) {
                writeLaunch.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                note = copy.needPerm
                return@GoldButton
            }
            note = null
            title = null
            author = null
            file = null
            busy = true
            job = scope.launch {
                try {
                    val saved = withContext(Dispatchers.IO) { TikTok.fetch(context.applicationContext, url) }
                    val uri = withContext(Dispatchers.IO) {
                        Store.save(
                            context,
                            saved.file.name,
                            "video/mp4",
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                            "Movies/ThorsToll",
                        ) { out -> saved.file.inputStream().use { it.copyTo(out) } }
                    }
                    file = saved.file
                    title = saved.title
                    author = saved.author
                    note = copy.saved
                    Store.view(context, uri, "video/mp4")
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (e: Exception) {
                    note = when (e.message) {
                        "nourl" -> copy.ttEmpty
                        "large" -> copy.ttLarge
                        else -> copy.ttFail
                    }
                } finally {
                    busy = false
                }
            }
        }
        if (title != null || author != null || file != null) {
            GlassCard {
                if (!author.isNullOrBlank()) {
                    Text(copy.ttBy, color = pal.muted, fontSize = 12.sp)
                    Text(author.orEmpty(), color = pal.ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
                if (!title.isNullOrBlank()) {
                    Text(title.orEmpty(), color = pal.ink, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
                }
                if (file != null) {
                    SoftButton(copy.share, Modifier.padding(top = 12.dp)) {
                        file?.let { Store.share(context, it, "video/mp4") }
                    }
                }
            }
        }
        if (note != null) Muted(note.orEmpty())
    }
}
