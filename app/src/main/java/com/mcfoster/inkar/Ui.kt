package com.mcfoster.inkar

import androidx.compose.ui.text.font.Font
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.LruCache
import android.widget.Toast
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** One colour palette. Dark ones use white text, light ones use [ink] as the text colour. */
class Pal(
    val key: String,
    val label: String,
    val light: Boolean,
    val bg: Color,
    val card: Color,
    val el: Color,
    val ink: Color,
    val accent: Color,
)

val STREAK_LIGHT = Pal("streak", "Streak Red", true, Color(0xFFF7F3F2), Color(0xFFFFFFFF), Color(0xFFEEE7E6), Color(0xFF231716), Color(0xFF2563EB))

val PALS = listOf(
    Pal("streak", "Streak Red", false, Color(0xFF0F0F0F), Color(0xFF1B1B1B), Color(0xFF242426), Color(0xFFF2DEDC), Color(0xFF2563EB)),
    Pal("obsidian", "Obsidian Blue", false, Color(0xFF0A0E17), Color(0xFF111723), Color(0xFF192131), Color(0xFFFFFFFF), Color(0xFF2563EB)),
    Pal("violet", "Midnight Violet", false, Color(0xFF0D0B18), Color(0xFF151229), Color(0xFF1E1A38), Color(0xFFFFFFFF), Color(0xFF7C5CFA)),
    Pal("graphite", "Graphite", false, Color(0xFF141619), Color(0xFF1C1F24), Color(0xFF262A31), Color(0xFFFFFFFF), Color(0xFF3B6BD0)),
    Pal("paper", "Paper", true, Color(0xFFF4F3EF), Color(0xFFFFFFFF), Color(0xFFEAE9E4), Color(0xFF14171C), Color(0xFF2B57A8)),
    Pal("sepia", "Sepia", true, Color(0xFFE9DFC9), Color(0xFFF4EBD9), Color(0xFFDED0B4), Color(0xFF2E2418), Color(0xFF7A5A36)),
)

/** "system" follows the phone: Obsidian Blue when it is dark, Paper when it is light. */
fun palFor(key: String, sysDark: Boolean): Pal {
    val k = if (key == "system") (if (sysDark) "obsidian" else "paper") else key
    return PALS.firstOrNull { it.key == k } ?: PALS[0]
}

fun paletteLabel(key: String): String =
    if (key == "system") "System" else (PALS.firstOrNull { it.key == key }?.label ?: PALS[0].label)

fun paletteKey(label: String): String =
    if (label == "System") "system" else (PALS.firstOrNull { it.label == label }?.key ?: "obsidian")

fun nextPalette(cur: String): String {
    val i = PALS.indexOfFirst { it.key == cur }
    return PALS[(i + 1) % PALS.size].key
}

/** Palette choice ("system" or a [PALS] key). Colours below follow it, so every screen restyles at once. */
object Theme {
    var mode by mutableStateOf("dark")
    var palette by mutableStateOf("obsidian")
    var sysDark by mutableStateOf(true)
    var amoled by mutableStateOf(false)
    /** ARGB accent chosen by the user; 0 keeps the theme's own accent. */
    var accent by mutableStateOf(0)
    var look by mutableStateOf("dark")
    var gradient by mutableStateOf(true)
    var font by mutableStateOf("Default")
    var dots by mutableStateOf(false)
    var glass by mutableStateOf(true)
    var anim by mutableStateOf(true)
    /** Room the floating bottom bar covers, in dp. */
    var navSpace by mutableStateOf(0)
    val pal: Pal get() = if (mode == "light" || (mode == "system" && !sysDark)) STREAK_LIGHT else PALS[0]
    val isLight: Boolean get() = pal.light
}

val ACCENTS = listOf(0xFFFF3B30, 0xFFF59E0B, 0xFF22C55E, 0xFF2563EB, 0xFF7C5CFA, 0xFFEC4899).map { it.toInt() }
val InkBlue: Color get() = if (Theme.accent != 0) Color(Theme.accent) else Theme.pal.accent
val InkOk = Color(0xFF22C55E)
val InkBad = Color(0xFFEF4444)
val InkBg: Color get() = if (!Theme.isLight && Theme.amoled) Color(0xFF000000) else Theme.pal.bg
val InkCard: Color get() = if (!Theme.isLight && Theme.amoled) Color(0xFF0D0F12) else Theme.pal.card
val InkNav: Color get() = InkCard
val InkEl: Color get() = if (!Theme.isLight && Theme.amoled) Color(0xFF16191E) else Theme.pal.el
val InkBorder: Color get() = Theme.pal.ink.copy(alpha = if (Theme.isLight) 0.09f else 0.08f)
val InkText: Color get() = Theme.pal.ink.copy(alpha = 0.95f)
val InkMuted: Color get() = Theme.pal.ink.copy(alpha = 0.65f)
val InkDim: Color get() = Theme.pal.ink.copy(alpha = if (Theme.isLight) 0.42f else 0.38f)
val InkOnAccent: Color get() = if (InkBlue.luminance() > 0.6f) Color.Black else Color.White
val InkGlow: Color get() = InkBlue.copy(alpha = if (Theme.isLight) 0.08f else 0.18f)
val InkGlow2: Color get() = InkBlue.copy(alpha = if (Theme.isLight) 0.30f else 0.45f)
val InkPop: Color get() = if (Theme.isLight) Theme.pal.card.copy(alpha = 0.92f) else Theme.pal.el.copy(alpha = 0.90f)

val APP_FONTS = listOf("Default", "Serif", "Monospace")
fun appFamily(): FontFamily = when (Theme.font) {
    "Serif" -> FontFamily.Serif
    "Monospace" -> FontFamily.Monospace
    else -> FontFamily(
        Font(R.font.gsr_regular, FontWeight.Normal), Font(R.font.gsr_medium, FontWeight.Medium),
        Font(R.font.gsr_semibold, FontWeight.SemiBold), Font(R.font.gsr_bold, FontWeight.Bold),
        Font(R.font.gsr_extrabold, FontWeight.ExtraBold),
    )
}

fun Modifier.inkBackground(): Modifier =
    when {
        Theme.gradient -> background(Brush.verticalGradient(listOf(InkEl, InkBg)))
        Theme.dots -> background(InkBg).drawBehind {
            val step = 18.dp.toPx()
            var y = step / 2
            while (y < size.height) {
                var x = step / 2
                while (x < size.width) { drawCircle(InkBorder, 1.5.dp.toPx(), Offset(x, y)); x += step }
                y += step
            }
        }
        else -> background(InkBg)
    }

fun inkColorScheme() = if (Theme.isLight) {
    lightColorScheme(primary = InkBlue, background = InkBg, surface = InkBg, onBackground = InkText, onSurface = InkText)
} else {
    darkColorScheme(primary = InkBlue, background = InkBg, surface = InkBg, onBackground = InkText, onSurface = InkText)
}

fun onMain(block: () -> Unit) {
    Handler(Looper.getMainLooper()).post(block)
}

fun toast(ctx: android.content.Context, msg: String) {
    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}

// ---------- icons (drawn on a 24 x 24 grid) ----------

enum class Ic { Home, Book, Pen, Bars, Gear, Plus, Back, Trash, Search, Up, Down, Swap, Download, Upload }

private fun poly(vararg p: Float, shut: Boolean = false): Path = Path().apply {
    moveTo(p[0], p[1])
    var i = 2
    while (i + 1 < p.size) {
        lineTo(p[i], p[i + 1])
        i += 2
    }
    if (shut) close()
}

@Composable
fun InkIcon(ic: Ic, tint: Color, size: Dp = 24.dp, filled: Boolean = false, cut: Color = InkNav) {
    Canvas(Modifier.size(size)) {
        val sc = this.size.minDimension / 24f
        val line = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val body: DrawStyle = if (filled) Fill else line
        val inner = if (filled) cut else tint
        scale(sc, Offset.Zero) {
            when (ic) {
                Ic.Home -> {
                    drawPath(path = poly(12f, 3.5f, 21f, 11f, 18.5f, 11f, 18.5f, 20f, 5.5f, 20f, 5.5f, 11f, 3f, 11f, shut = true), color = tint, style = body)
                    drawPath(path = poly(10f, 20f, 10f, 14.5f, 14f, 14.5f, 14f, 20f), color = inner, style = line)
                }
                Ic.Book -> {
                    drawRoundRect(color = tint, topLeft = Offset(5f, 3f), size = Size(14f, 18f), cornerRadius = CornerRadius(2.5f, 2.5f), style = body)
                    drawPath(path = poly(9.5f, 3f, 9.5f, 21f), color = inner, style = line)
                    drawPath(path = poly(12.5f, 8f, 16f, 8f), color = inner, style = line)
                    drawPath(path = poly(12.5f, 12f, 16f, 12f), color = inner, style = line)
                }
                Ic.Pen -> {
                    drawPath(path = poly(4f, 20f, 5f, 15f, 16f, 4f, 20f, 8f, 9f, 19f, shut = true), color = tint, style = body)
                    drawPath(path = poly(13.5f, 6.5f, 17.5f, 10.5f), color = inner, style = line)
                }
                Ic.Bars -> {
                    drawRoundRect(color = tint, topLeft = Offset(4f, 12f), size = Size(4f, 8f), cornerRadius = CornerRadius(1.2f, 1.2f), style = body)
                    drawRoundRect(color = tint, topLeft = Offset(10f, 5f), size = Size(4f, 15f), cornerRadius = CornerRadius(1.2f, 1.2f), style = body)
                    drawRoundRect(color = tint, topLeft = Offset(16f, 9f), size = Size(4f, 11f), cornerRadius = CornerRadius(1.2f, 1.2f), style = body)
                }
                Ic.Gear -> {
                    drawPath(path = poly(4f, 6f, 20f, 6f), color = tint, style = line)
                    drawPath(path = poly(4f, 12f, 20f, 12f), color = tint, style = line)
                    drawPath(path = poly(4f, 18f, 20f, 18f), color = tint, style = line)
                    for ((cx, cy) in listOf(9f to 6f, 15f to 12f, 8f to 18f)) {
                        drawCircle(color = cut, radius = 2.4f, center = Offset(cx, cy))
                        drawCircle(color = tint, radius = 2.4f, center = Offset(cx, cy), style = body)
                    }
                }
                Ic.Plus -> {
                    drawPath(path = poly(12f, 5f, 12f, 19f), color = tint, style = line)
                    drawPath(path = poly(5f, 12f, 19f, 12f), color = tint, style = line)
                }
                Ic.Back -> drawPath(path = poly(15f, 5f, 8f, 12f, 15f, 19f), color = tint, style = line)
                Ic.Trash -> {
                    drawPath(path = poly(5f, 7f, 19f, 7f), color = tint, style = line)
                    drawPath(path = poly(10f, 7f, 10f, 4f, 14f, 4f, 14f, 7f), color = tint, style = line)
                    drawPath(path = poly(7f, 7f, 8f, 20f, 16f, 20f, 17f, 7f), color = tint, style = line)
                }
                Ic.Search -> {
                    drawCircle(color = tint, radius = 6.5f, center = Offset(10.5f, 10.5f), style = line)
                    drawPath(path = poly(15.5f, 15.5f, 20f, 20f), color = tint, style = line)
                }
                Ic.Up -> drawPath(path = poly(6f, 15f, 12f, 9f, 18f, 15f), color = tint, style = line)
                Ic.Down -> drawPath(path = poly(6f, 9f, 12f, 15f, 18f, 9f), color = tint, style = line)
                Ic.Swap -> {
                    drawPath(path = poly(8f, 20f, 8f, 5f), color = tint, style = line)
                    drawPath(path = poly(5f, 8f, 8f, 5f, 11f, 8f), color = tint, style = line)
                    drawPath(path = poly(16f, 4f, 16f, 19f), color = tint, style = line)
                    drawPath(path = poly(13f, 16f, 16f, 19f, 19f, 16f), color = tint, style = line)
                }
                Ic.Download -> {
                    drawPath(path = poly(12f, 4f, 12f, 15f), color = tint, style = line)
                    drawPath(path = poly(8f, 11f, 12f, 15f, 16f, 11f), color = tint, style = line)
                    drawPath(path = poly(5f, 20f, 19f, 20f), color = tint, style = line)
                }
                Ic.Upload -> {
                    drawPath(path = poly(12f, 15f, 12f, 4f), color = tint, style = line)
                    drawPath(path = poly(8f, 8f, 12f, 4f, 16f, 8f), color = tint, style = line)
                    drawPath(path = poly(5f, 20f, 19f, 20f), color = tint, style = line)
                }
            }
        }
    }
}

// ---------- building blocks ----------

@Composable
fun Brand(sizeSp: Int = 18) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = InkText)) { append("INK") }
            withStyle(SpanStyle(color = InkBlue)) { append("AR") }
        },
        fontSize = sizeSp.sp,
        letterSpacing = 0.02.em,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
fun IconBtn(ic: Ic, onClick: () -> Unit, tint: Color = InkText, enabled: Boolean = true) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        InkIcon(ic, if (enabled) tint else InkDim.copy(alpha = 0.4f), 22.dp)
    }
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) IconBtn(Ic.Back, onBack) else Spacer(Modifier.width(14.dp))
        Text(
            title,
            color = InkText,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    var m = modifier.fillMaxWidth().clip(shape).background(InkCard).border(1.dp, InkBorder, shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(m.padding(padding), content = content)
}

@Composable
fun Tile(label: String, value: String, modifier: Modifier = Modifier) {
    Panel(modifier, padding = 14.dp) {
        Text(label, color = InkDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
        Spacer(Modifier.height(4.dp))
        Text(value, color = InkText, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun Bar(fraction: Float, color: Color = InkBlue) {
    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(InkBorder)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(color))
    }
}

@Composable
fun Pill(text: String) {
    Text(
        text,
        color = InkMuted,
        fontSize = 12.sp,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(InkEl).padding(horizontal = 9.dp, vertical = 1.dp),
    )
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.clip(shape)
            .background(if (selected) InkBlue else InkCard)
            .border(1.dp, if (selected) InkBlue else InkBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text, color = if (selected) Color.White else InkMuted, fontSize = 13.sp)
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = InkBlue,
            contentColor = Color.White,
            disabledContainerColor = InkBorder,
            disabledContentColor = InkDim,
        ),
    ) { Text(text, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, danger: Boolean = false) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, InkBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (danger) InkBad else InkText),
    ) { Text(text) }
}

@Composable
fun InkField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    isError: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = minLines == 1,
        minLines = minLines,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = InkText,
            unfocusedTextColor = InkText,
            errorTextColor = InkText,
            focusedBorderColor = InkBlue,
            unfocusedBorderColor = InkBorder,
            errorBorderColor = InkBad,
            focusedLabelColor = InkBlue,
            unfocusedLabelColor = InkMuted,
            errorLabelColor = InkBad,
            cursorColor = InkBlue,
        ),
    )
}

@Composable
fun TitleDialog(heading: String, label: String, initial: String, confirm: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var t by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = InkCard,
        title = { Text(heading, color = InkText) },
        text = { InkField(t, { t = it }, label) },
        confirmButton = { TextButton(onClick = { onConfirm(t.trim()) }) { Text(confirm, color = InkBlue) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = InkMuted) } },
    )
}

@Composable
fun ConfirmDialog(heading: String, message: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit, danger: Boolean = true) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = InkCard,
        title = { Text(heading, color = InkText) },
        text = { Text(message, color = InkMuted) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = if (danger) InkBad else InkBlue) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = InkMuted) } },
    )
}

// ---------- covers ----------

private val coverCache = LruCache<Int, ImageBitmap>(24)

private fun decodeCover(data: String): ImageBitmap? {
    val key = data.hashCode()
    coverCache.get(key)?.let { return it }
    return try {
        val bytes = Base64.decode(data.substringAfter("base64,"), Base64.DEFAULT)
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        if (bmp != null) coverCache.put(key, bmp)
        bmp
    } catch (e: Exception) {
        null
    }
}

@Composable
fun CoverImage(cover: String?, letter: String, colorHex: String, width: Dp, height: Dp) {
    val bmp = remember(cover) { cover?.let { decodeCover(it) } }
    val shape = RoundedCornerShape(8.dp)
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(width, height).clip(shape),
        )
    } else {
        Box(
            Modifier.size(width, height).clip(shape).background(InkEl).border(1.dp, InkBorder, shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                letter.trim().take(1).uppercase().ifEmpty { "?" },
                color = InkDim,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

fun coverBitmap(data: String): ImageBitmap? = decodeCover(data)
