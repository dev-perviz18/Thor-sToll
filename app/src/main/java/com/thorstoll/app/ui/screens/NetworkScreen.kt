package com.thorstoll.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.thorstoll.app.tools.NetInfo
import com.thorstoll.app.tools.NetProbe
import com.thorstoll.app.ui.components.GlassCard
import com.thorstoll.app.ui.components.GoldButton
import com.thorstoll.app.ui.components.Muted
import com.thorstoll.app.ui.theme.LocalCopy
import com.thorstoll.app.ui.theme.LocalPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun NetworkScreen() {
    val copy = LocalCopy.current
    val pal = LocalPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<NetInfo?>(null) }
    var busy by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    var locate by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        locate = granted
        tick++
    }
    LaunchedEffect(tick) {
        busy = true
        info = withContext(Dispatchers.IO) { runCatching { NetProbe.probe(context.applicationContext) }.getOrNull() }
        busy = false
    }
    val data = info
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GlassCard { Muted(copy.netBlurb) }
        GoldButton(if (busy) copy.working else copy.netRefresh, Modifier.fillMaxWidth(), enabled = !busy) { tick++ }
        if (!locate) {
            Muted(copy.netNoWifi)
            GoldButton(copy.grant, Modifier.fillMaxWidth()) { ask.launch(Manifest.permission.ACCESS_FINE_LOCATION) }
        }
        if (data == null && !busy) {
            Muted(copy.offline)
        }
        if (data != null) {
            GlassCard {
                Line(copy.netType, typeName(copy, data.type))
                Line(copy.netPublic, data.publicIp ?: "—")
                Line(copy.netLocal, data.localIp ?: "—")
                Line(copy.netSsid, data.ssid ?: if (locate) copy.netHidden else copy.netNoWifi)
                Line(copy.netLink, data.linkMbps?.let { "$it Mb/s" } ?: "—")
                Line(copy.netFreq, data.freqMhz?.let { "$it MHz" } ?: "—")
                Line(copy.netPing, data.pingMs?.let { "$it ms" } ?: "—")
                Line(copy.netDown, data.downMbps?.let { String.format(Locale.US, "%.1f Mb/s", it) } ?: "—")
                Line(copy.netGw, data.gateway ?: "—")
                Line(copy.netDns, data.dns ?: "—")
                Line(copy.netIsp, data.isp ?: "—")
                Line(copy.netPlace, data.place ?: "—")
            }
            Muted(copy.netSample)
            if (!data.online) Muted(copy.offline)
        }
    }
}

@Composable
private fun Line(label: String, value: String) {
    val pal = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(label, color = pal.muted, fontSize = 13.sp, modifier = Modifier.weight(0.9f))
        Text(
            value,
            color = pal.ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.1f),
        )
    }
}

private fun typeName(copy: com.thorstoll.app.i18n.Copy, type: String): String = when (type) {
    "wifi" -> copy.typeWifi
    "cell" -> copy.typeCell
    "offline" -> copy.offline
    else -> copy.typeOther
}
