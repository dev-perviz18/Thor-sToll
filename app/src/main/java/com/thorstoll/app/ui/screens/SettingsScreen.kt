package com.thorstoll.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thorstoll.app.model.Accent
import com.thorstoll.app.model.AppModel
import com.thorstoll.app.model.ThemeMode
import com.thorstoll.app.ui.components.ChoiceChip
import com.thorstoll.app.ui.components.GlassCard
import com.thorstoll.app.ui.components.Muted
import com.thorstoll.app.ui.components.pressable
import com.thorstoll.app.ui.theme.LocalCopy
import com.thorstoll.app.ui.theme.LocalPalette

@Composable
fun SettingsScreen(model: AppModel) {
    val copy = LocalCopy.current
    val pal = LocalPalette.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GlassCard {
            Text(copy.language, color = pal.ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Az", model.lang == "az") { model.setLang("az") }
                ChoiceChip("Tr", model.lang == "tr") { model.setLang("tr") }
                ChoiceChip("Eng", model.lang == "en") { model.setLang("en") }
            }
        }
        GlassCard {
            Text(copy.theme, color = pal.ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip(copy.dark, model.theme == ThemeMode.Dark) { model.setTheme(ThemeMode.Dark) }
                ChoiceChip(copy.light, model.theme == ThemeMode.Light) { model.setTheme(ThemeMode.Light) }
                ChoiceChip(copy.custom, model.theme == ThemeMode.Custom) { model.setTheme(ThemeMode.Custom) }
            }
            if (model.theme == ThemeMode.Custom) {
                Spacer(Modifier.height(16.dp))
                Text(copy.accentLabel, color = pal.muted, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Accent.entries.forEach { accent ->
                        val on = accent == model.accent
                        Box(
                            Modifier
                                .size(if (on) 36.dp else 30.dp)
                                .clip(CircleShape)
                                .background(accent.color)
                                .border(2.dp, if (on) pal.ink else Color.Transparent, CircleShape)
                                .pressable { model.setAccent(accent) },
                        )
                    }
                }
            }
        }
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(copy.lite, color = pal.ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Muted(copy.liteHint)
                }
                Switch(
                    checked = model.lite,
                    onCheckedChange = model::setLite,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = pal.accentInk,
                        checkedTrackColor = pal.accent,
                        uncheckedThumbColor = pal.ink,
                        uncheckedTrackColor = pal.field,
                    ),
                )
            }
        }
        Muted("${copy.version} 1.0.0", Modifier.fillMaxWidth())
    }
}
