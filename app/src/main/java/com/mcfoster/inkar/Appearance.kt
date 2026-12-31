package com.mcfoster.inkar

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val SWATCHES = listOf(
    0xFFFF3B30, 0xFFFF6B6B, 0xFFC0392B, 0xFFFF375F, 0xFFFF2D92, 0xFFFF9500, 0xFFFF6D00, 0xFFFF8C42, 0xFFE67E22, 0xFFFFCC00, 0xFFFFD60A, 0xFFF4D03F, 0xFFA8E063, 0xFF7ED321, 0xFF30D158, 0xFF34C759, 0xFF00C853, 0xFF2ECC71, 0xFF1ABC9C, 0xFF4ECDC4, 0xFF006689, 0xFF26C6DA, 0xFF00BCD4, 0xFF5AC8FA, 0xFF0A84FF, 0xFF007AFF, 0xFF2196F3, 0xFF3498DB, 0xFF5856D6, 0xFF7C3AED, 0xFF9B59B6, 0xFF6C3483, 0xFFBF5AF2, 0xFFE91E8C, 0xFFFF6EB4, 0xFFA0522D, 0xFF8B6914, 0xFF8E8E93, 0xFF636366, 0xFF48484A, 0xFFFFFFFF, 0xFF1C1C1E, 0xFF2563EB,
).map { Color(it) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearancePage(repo: Repo, onBack: () -> Unit) {
    var sheet by remember { mutableStateOf("") }
    var widgets by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    if (widgets) {
        WidgetsPage { widgets = false }
        return
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + NavSpace),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(CircleShape).clickable(onClick = onBack).padding(8.dp)) { VecIcon(R.drawable.ic_back, InkText, 24.dp) }
            Txt("Appearance", 30f, InkText, FontWeight.ExtraBold, modifier = Modifier.padding(start = 16.dp))
        }
        Txt("THEME, ACCENT AND BACKGROUND", 12f, InkMuted, FontWeight.Bold, spacing = 1.5f)
        HCard {
            SettingRow(R.drawable.ic_sunmoon, "Theme") {
                HSeg(listOf("System", "Light", "Dark"), repo.theme().replaceFirstChar { it.uppercase() }, { repo.setTheme(it.lowercase()) })
            }
            SettingRow(R.drawable.ic_palette, "Accent color", { sheet = "accent" }) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(InkBlue))
            }
            SettingRow(R.drawable.ic_image, "Background", { sheet = "bg" }) { Txt(repo.background(), 15f, InkMuted) }
            SettingRow(R.drawable.ic_stats_outline, "Glass effects") {
                HSeg(listOf("Off", "On"), if (repo.glass()) "On" else "Off", { repo.setGlass(it == "On") })
            }
            SettingRow(R.drawable.ic_sunmoon, "Animations") {
                HSeg(listOf("Off", "On"), if (repo.anim()) "On" else "Off", { repo.setAnim(it == "On") })
            }
            SettingRow(R.drawable.ic_stats_outline, "Widgets", { widgets = true }) {}
            SettingRow(R.drawable.ic_type, "Font", { sheet = "font" }) { Txt(repo.font(), 15f, InkMuted) }
        }
    }
    if (sheet.isNotEmpty()) {
        ModalBottomSheet(onDismissRequest = { sheet = "" }, containerColor = InkCard) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (sheet) {
                    "accent" -> AccentPicker(repo)
                    "bg" -> {
                        Txt("Background", 22f, InkText, FontWeight.ExtraBold)
                        Txt("What you see behind the cards", 14f, InkMuted)
                        HSeg(listOf("Solid", "Gradient", "Dots", "OLED"), repo.background(), { repo.setBackground(it) })
                        if (Theme.isLight) Txt("OLED applies in the dark theme.", 13f, InkDim)
                    }
                    else -> {
                        Txt("Font", 22f, InkText, FontWeight.ExtraBold)
                        HSeg(APP_FONTS, repo.font(), { repo.setFont(it) })
                    }
                }
            }
        }
    }
}

@Composable
fun SettingRow(icon: Int, label: String, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(InkEl), contentAlignment = Alignment.Center) {
            VecIcon(icon, InkText, 20.dp)
        }
        Txt(label, 16f, InkText, FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        trailing()
        if (onClick != null) Box(Modifier.padding(start = 8.dp)) { VecIcon(R.drawable.ic_chevron, InkMuted, 16.dp) }
    }
}

@Composable
private fun AccentPicker(repo: Repo) {
    var tab by remember { mutableStateOf("Colors") }
    val custom = InkBlue
    Txt("Accent color", 22f, InkText, FontWeight.ExtraBold)
    Txt("Used on buttons and highlights", 14f, InkMuted)
    HSeg(listOf("Colors", "Custom"), tab, { tab = it })
    if (tab == "Colors") {
        SWATCHES.chunked(8).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { c ->
                    val on = InkBlue == c
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(c)
                            .border(if (on) 3.dp else 0.dp, if (on) InkText else Color.Transparent, RoundedCornerShape(12.dp))
                            .clickable { repo.setAccent(c.toArgb()) },
                    )
                }
                repeat(8 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    } else {
        ColorWheel(custom) { repo.setAccent(it.toArgb()) }
    }
}
