package com.mcfoster.inkar

import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.imePadding
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

class NavDef(val short: String, val long: String, @DrawableRes val outline: Int, @DrawableRes val solid: Int)

val NAV_DEFS = listOf(
    NavDef("Home", "Home", R.drawable.ic_home_outline, R.drawable.ic_home_solid),
    NavDef("Projects", "Projects", R.drawable.ic_stories_outline, R.drawable.ic_stories_solid),
    NavDef("Write", "Writing Studio", R.drawable.ic_write_outline, R.drawable.ic_write_solid),
    NavDef("Insights", "Insights", R.drawable.ic_stats_outline, R.drawable.ic_stats_solid),
    NavDef("Settings", "Settings", R.drawable.ic_menu_outline, R.drawable.ic_menu_solid),
)

/** Top bar shown on every tab: logo, search and theme buttons, plus the main navigation on wide screens. */
@Composable
fun AppTopBar(repo: Repo, showNav: Boolean, selected: Int, onSelect: (Int) -> Unit, onSearch: () -> Unit) {
    val ctx = LocalContext.current
    Column {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showNav) Brand(18)
            if (showNav) {
                Spacer(Modifier.width(20.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NAV_DEFS.forEachIndexed { i, d ->
                        val on = i == selected
                        Row(
                            Modifier.clip(RoundedCornerShape(10.dp))
                                .background(if (on) InkEl else Color.Transparent)
                                .clickable { onSelect(i) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VecIcon(if (on) d.solid else d.outline, if (on) InkText else InkMuted, 22.dp)
                            Spacer(Modifier.width(8.dp))
                            Txt(d.long, 15f, if (on) InkText else InkMuted, FontWeight.Medium, lh = 1.3f, maxLines = 1)
                        }
                    }
                }
                }
                Spacer(Modifier.width(12.dp))
            } else {
                Spacer(Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundBtn(R.drawable.ic_search) { onSearch() }
                RoundBtn(R.drawable.ic_sunmoon) { repo.setTheme(when (repo.theme()) { "system" -> "light"; "light" -> "dark"; else -> "system" }) }
            }
        }
    }
}

@Composable
private fun RoundBtn(icon: Int, onClick: () -> Unit) {
    Box(
        Modifier.size(46.dp).clip(CircleShape).background(InkEl).border(1.dp, InkBorder, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { VecIcon(icon, InkText, 22.dp) }
}

@Composable
fun Fab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(58.dp)
            .shadow(14.dp, RoundedCornerShape(18.dp), ambientColor = InkBlue, spotColor = InkBlue)
            .clip(RoundedCornerShape(18.dp))
            .background(InkBlue)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { VecIcon(R.drawable.ic_plus, InkOnAccent, 26.dp) }
}

/** Segmented control. accent = blue active segment (chart), otherwise card-coloured (filters). */
@Composable
fun HSeg(options: List<String>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier, accent: Boolean = false) {
    Row(modifier.clip(RoundedCornerShape(16.dp)).background(InkEl).padding(4.dp)) {
        for (o in options) {
            val on = o == selected
            Box(
                Modifier.clip(RoundedCornerShape(12.dp))
                    .background(if (on) InkBlue else Color.Transparent)
                    .clickable { onSelect(o) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) { Txt(o, 13f, if (on) InkOnAccent else InkMuted, lh = 1.3f) }
        }
    }
}

@Composable
fun HField(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    minLines: Int = 1,
    maxLen: Int = 5000,
    error: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    if (label != null) Txt(label, 12f, InkMuted, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp), lh = 1.2f)
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    BasicTextField(
        value = value,
        onValueChange = { if (it.length <= maxLen) onChange(it) },
        textStyle = TextStyle(color = InkText, fontSize = 15.sp, lineHeight = 22.sp),
        cursorBrush = SolidColor(InkBlue),
        singleLine = minLines == 1,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().heightIn(min = 42.dp).clip(shape).background(InkEl)
                    .border(
                        if (focused || error) 2.dp else 1.dp,
                        if (error) InkBad else if (focused) InkBlue else InkBorder,
                        shape,
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) Txt(placeholder, 15f, InkDim)
                inner()
            }
        },
    )
}

@Composable
fun HSelect(label: String, value: String, options: List<String>, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    Column(modifier) {
        Txt(label, 12f, InkMuted, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp), lh = 1.2f)
        Box {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 42.dp).clip(shape).background(InkEl)
                    .border(1.dp, InkBorder, shape)
                    .clickable { open = true }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Txt(value, 15f, InkText, modifier = Modifier.weight(1f))
                VecIcon(R.drawable.ic_down, InkMuted, 18.dp)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.background(InkEl)) {
                for (o in options) {
                    DropdownMenuItem(text = { Txt(o, 15f, InkText) }, onClick = {
                        onSelect(o)
                        open = false
                    })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = InkCard,
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, bottom = 24.dp),
            content = content,
        )
    }
}

@Composable
fun DialogActions(cancel: String = "Cancel", onCancel: () -> Unit, actions: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Btn(cancel, onCancel)
        actions()
    }
}

@Composable
fun ConfirmModal(title: String, message: String, confirm: String, onDismiss: () -> Unit, danger: Boolean = true, onConfirm: () -> Unit) {
    HDialog(onDismiss) {
        Txt(title, 20f, InkText, FontWeight.SemiBold)
        Txt(message, 15f, InkMuted, modifier = Modifier.padding(top = 8.dp))
        DialogActions(onCancel = onDismiss) { Btn(confirm, onConfirm, danger = danger, primary = !danger) }
    }
}

@Composable
fun NameDialog(heading: String, label: String, initial: String, confirm: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var t by remember { mutableStateOf(initial) }
    HDialog(onDismiss) {
        Txt(heading, 20f, InkText, FontWeight.SemiBold)
        HField(t, { t = it }, label = label, maxLen = 120)
        DialogActions(onCancel = onDismiss) { Btn(confirm, { onConfirm(t.trim().ifEmpty { "Untitled" }) }, primary = true) }
    }
}

/** Full-screen cover viewer: tap to close, pinch to zoom, double-tap to reset. */
@Composable
fun CoverViewer(cover: String, onDismiss: () -> Unit) {
    val bmp = remember(cover) { coverBitmap(cover) }
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(Color(0xF2000000))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            if (scale > 1f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                onDismiss()
                            }
                        },
                        onDoubleTap = {
                            scale = 1f
                            offset = Offset.Zero
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        offset = if (scale > 1f) offset + pan else Offset.Zero
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().padding(24.dp).graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
                )
            }
        }
    }
}
