package com.mcfoster.inkar

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.math.*

private fun hsv(h: Float, s: Float, v: Float) = Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)))

/** Hue ring around a saturation and brightness square, with a hex field. */
@Composable
fun ColorWheel(start: Color, onPick: (Color) -> Unit) {
    val init = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(start.toArgb(), it) } }
    var h by remember { mutableStateOf(init[0]) }
    var s by remember { mutableStateOf(init[1]) }
    var v by remember { mutableStateOf(init[2]) }
    var hex by remember { mutableStateOf("#%06X".format(start.toArgb() and 0xFFFFFF)) }
    fun done() {
        hex = "#%06X".format(hsv(h, s, v).toArgb() and 0xFFFFFF)
        onPick(hsv(h, s, v))
    }
    Canvas(
        Modifier.fillMaxWidth().aspectRatio(1f).padding(20.dp).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val mid = Offset(size.width / 2f, size.height / 2f)
                val half = size.width * 0.29f
                val ring = (down.position - mid).getDistance() > size.width * 0.40f
                var p = down.position
                while (true) {
                    if (ring) h = ((atan2(p.y - mid.y, p.x - mid.x) * 180f / PI.toFloat()) + 360f) % 360f
                    else {
                        s = ((p.x - mid.x + half) / (2 * half)).coerceIn(0f, 1f)
                        v = 1f - ((p.y - mid.y + half) / (2 * half)).coerceIn(0f, 1f)
                    }
                    val c = awaitPointerEvent().changes.first()
                    if (!c.pressed) break
                    c.consume()
                    p = c.position
                }
                done()
            }
        },
    ) {
        val w = size.width * 0.08f
        val r = size.width / 2f - w / 2f
        drawCircle(Brush.sweepGradient((0..6).map { hsv(it * 60f % 360f, 1f, 1f) }), r, style = Stroke(w))
        val half = size.width * 0.29f
        val at = center - Offset(half, half)
        val box = Size(half * 2, half * 2)
        drawRect(Brush.horizontalGradient(listOf(Color.White, hsv(h, 1f, 1f)), at.x, at.x + box.width), at, box)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), at.y, at.y + box.height), at, box)
        drawCircle(Color.White, w * 0.45f, at + Offset(s * box.width, (1 - v) * box.height), style = Stroke(3.dp.toPx()))
        val a = h * PI.toFloat() / 180f
        drawCircle(Color.White, w * 0.6f, center + Offset(cos(a) * r, sin(a) * r), style = Stroke(4.dp.toPx()))
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Box(Modifier.size(56.dp).clip(CircleShape).background(hsv(h, s, v)))
        HField(hex, { t ->
            hex = t.take(7)
            val n = t.removePrefix("#").takeIf { it.length == 6 }?.toIntOrNull(16)
            if (n != null) {
                val f = FloatArray(3).also { android.graphics.Color.colorToHSV(n or 0xFF000000.toInt(), it) }
                h = f[0]; s = f[1]; v = f[2]
                onPick(Color(n or 0xFF000000.toInt()))
            }
        }, label = "Hex")
    }
}

private var avatarVersion by mutableStateOf(0)

@Composable
fun Avatar(name: String) {
    val ctx = LocalContext.current
    val bmp = remember(avatarVersion) {
        val f = File(ctx.filesDir, "avatar")
        if (!f.exists()) null else {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, o)
            o.inSampleSize = (minOf(o.outWidth, o.outHeight) / 300).coerceAtLeast(1)
            o.inJustDecodeBounds = false
            BitmapFactory.decodeFile(f.path, o)?.asImageBitmap()
        }
    }
    Box(Modifier.size(92.dp).clip(CircleShape).background(InkBlue), contentAlignment = Alignment.Center) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Txt(name.take(1).uppercase(), 36f, InkOnAccent, FontWeight.ExtraBold)
    }
}

@Composable
fun ProfileSheet(repo: Repo, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var step by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) runCatching {
            ctx.contentResolver.openInputStream(uri)!!.use { i -> File(ctx.filesDir, "avatar").outputStream().use { i.copyTo(it) } }
            avatarVersion++
        }
        onDismiss()
    }
    HDialog(onDismiss) {
        Txt(if (step.isEmpty()) "Edit profile" else step, 22f, InkText, FontWeight.ExtraBold)
        if (step.isEmpty()) {
            SettingRow(R.drawable.ic_image, "Change Photo", { pick.launch("image/*") }) {}
            SettingRow(R.drawable.ic_pen, "Edit Name", { value = repo.name(); step = "Edit Name" }) {}
            SettingRow(R.drawable.ic_stats_outline, "Edit Daily Word Goal", { value = repo.goal().toString(); step = "Edit Daily Word Goal" }) {}
        } else {
            val isName = step == "Edit Name"
            HField(value, { value = if (isName) it.take(60) else it.filter(Char::isDigit).take(6) }, label = "")
            Spacer(Modifier.height(14.dp))
            Btn("Save", {
                if (isName) repo.setProfile(value, repo.goal()) else repo.setProfile(repo.name(), value.toIntOrNull() ?: repo.goal())
                onDismiss()
            }, Modifier.fillMaxWidth(), primary = true)
        }
    }
}
