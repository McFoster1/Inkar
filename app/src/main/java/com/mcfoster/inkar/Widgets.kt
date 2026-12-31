package com.mcfoster.inkar

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.widget.RemoteViews
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as UiColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate

private fun prefs(c: Context) = c.getSharedPreferences("widgets", Context.MODE_PRIVATE)
private val WIDGET_COLORS = listOf("121216", "1C1C22", "3A3A44", "F2F2F5", "7C5CFF", "2196F3", "00BCD4", "009688", "4CAF50", "FFC107", "FF9800", "F44336", "E91E63", "607D8B").map { Color.parseColor("#$it") }

private fun accentOf(repo: Repo): Int = repo.accent().takeIf { it != 0 } ?: Color.parseColor("#2563EB")

fun drawWidget(c: Context, kind: String): Bitmap {
    val p = prefs(c)
    val repo = Repo.get(c)
    val heat = kind == "heatmap"
    val w = if (heat) 800 else 420
    val h = 420
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val bg = p.getInt("$kind.bg", WIDGET_COLORS[0])
    val ink = if (Color.luminance(bg) > 0.4f) Color.BLACK else Color.WHITE
    val box = RectF(3f, 3f, w - 3f, h - 3f)
    paint.color = bg
    paint.alpha = p.getInt("$kind.opacity", 100) * 255 / 100
    cv.drawRoundRect(box, 56f, 56f, paint)
    if (p.getBoolean("$kind.border", false)) {
        paint.color = ink
        paint.alpha = 70
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f
        cv.drawRoundRect(box, 56f, 56f, paint)
        paint.style = Paint.Style.FILL
    }
    fun text(t: String, x: Float, y: Float, size: Float) {
        paint.color = ink
        paint.textSize = size
        paint.typeface = c.resources.getFont(R.font.gsr_bold)
        cv.drawText(t, x, y, paint)
    }
    if (!heat) {
        val today = p.getBoolean("summary.today", false)
        if (p.getBoolean("summary.art", true)) {
            val art = BitmapFactory.decodeResource(c.resources, R.drawable.widget_streak_flame)
            val aw = 220f
            val ah = aw * art.height / art.width
            cv.drawBitmap(art, null, RectF(w - aw - 6f, h - ah - 6f, w - 6f, h - 6f), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        text(fmt(if (today) repo.todayWords() else repo.streak()), 44f, 150f, 120f)
        text(if (today) "Words today" else "Streak days", 44f, 215f, 44f)
    } else {
        val card = p.getBoolean("heatmap.card", false)
        paint.textAlign = if (card) Paint.Align.LEFT else Paint.Align.CENTER
        text(if (card) "${fmt(repo.weekWords())} words this week" else "Activity", if (card) 36f else w / 2f, 70f, 40f)
        val dot = p.getInt("heatmap.dot", accentOf(repo))
        val now = LocalDate.now()
        val start = now.minusDays(now.dayOfWeek.value - 1L).minusWeeks(21)
        val step = (w - 64) / 22f
        val goal = repo.goal().coerceAtLeast(1)
        for (i in 0 until 154) {
            val date = start.plusDays(i.toLong())
            if (date.isAfter(now)) break
            val n = repo.wordsOn(date)
            paint.color = if (n == 0) ink else dot
            paint.alpha = if (n == 0) 35 else (90 + 165 * n / goal).coerceAtMost(255)
            val x = 32 + (i / 7) * step
            val y = 100 + (i % 7) * 43f
            cv.drawRoundRect(RectF(x, y, x + step - 6, y + 36), 8f, 8f, paint)
        }
    }
    return bmp
}

private fun push(c: Context, m: AppWidgetManager, cls: Class<*>, kind: String) {
    val ids = m.getAppWidgetIds(ComponentName(c, cls))
    if (ids.isEmpty()) return
    val views = RemoteViews(c.packageName, R.layout.widget_image)
    views.setImageViewBitmap(R.id.widget_image, drawWidget(c, kind))
    val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
    views.setOnClickPendingIntent(R.id.widget_image, open)
    m.updateAppWidget(ids, views)
}

fun refreshWidgets(c: Context) {
    val m = AppWidgetManager.getInstance(c)
    runCatching {
        push(c, m, SummaryWidget::class.java, "summary")
        push(c, m, HeatmapWidget::class.java, "heatmap")
    }
}

class SummaryWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, m: AppWidgetManager, ids: IntArray) = refreshWidgets(context)
}

class HeatmapWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, m: AppWidgetManager, ids: IntArray) = refreshWidgets(context)
}

@Composable
private fun Swatches(selected: Int, onPick: (Int) -> Unit) {
    WIDGET_COLORS.chunked(7).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
            row.forEach {
                Box(
                    Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).background(UiColor(it))
                        .border(if (it == selected) 3.dp else 1.dp, if (it == selected) InkText else InkBorder, CircleShape)
                        .clickable { onPick(it) },
                )
            }
        }
    }
}

@Composable
fun WidgetsPage(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val p = remember { prefs(ctx) }
    var editing by remember { mutableStateOf("") }
    var version by remember { mutableStateOf(0) }
    fun change(edit: android.content.SharedPreferences.Editor.() -> Unit) {
        p.edit().apply(edit).apply()
        version++
        refreshWidgets(ctx)
    }
    androidx.activity.compose.BackHandler { if (editing.isEmpty()) onBack() else editing = "" }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp + NavSpace),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clickable { if (editing.isEmpty()) onBack() else editing = "" }.padding(8.dp)) { VecIcon(R.drawable.ic_back, InkText, 24.dp) }
            Txt(if (editing.isEmpty()) "Widgets" else "Customize widget", 28f, InkText, FontWeight.ExtraBold, modifier = Modifier.padding(start = 12.dp))
        }
        if (editing.isEmpty()) Txt("Add these from your home screen's widget list. Style them here.", 14f, InkMuted)
        listOf("summary" to "Summary", "heatmap" to "Heatmap").filter { editing.isEmpty() || editing == it.first }.forEach { (kind, label) ->
            HCard {
                val preview = remember(version, kind) { drawWidget(ctx, kind).asImageBitmap() }
                Image(preview, label, Modifier.fillMaxWidth().height(if (kind == "summary") 170.dp else 160.dp))
                if (editing.isEmpty()) Row(Modifier.fillMaxWidth().padding(top = 10.dp).clickable { editing = kind }, horizontalArrangement = Arrangement.SpaceBetween) {
                    Txt(label, 16f, InkText, FontWeight.SemiBold)
                    VecIcon(R.drawable.ic_pencil, InkBlue, 20.dp)
                }
            }
        }
        val kind = editing
        if (kind.isNotEmpty()) key(version) {
            HCard {
                if (kind == "summary") {
                    SegmentBar(listOf("Streak days", "Today"), if (p.getBoolean("summary.today", false)) "Today" else "Streak days") { change { putBoolean("summary.today", it == "Today") } }
                    Txt("Illustration", 15f, InkText, FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp))
                    SegmentBar(listOf("Show", "Hide"), if (p.getBoolean("summary.art", true)) "Show" else "Hide") { change { putBoolean("summary.art", it == "Show") } }
                } else {
                    SegmentBar(listOf("Classic", "Card"), if (p.getBoolean("heatmap.card", false)) "Card" else "Classic") { change { putBoolean("heatmap.card", it == "Card") } }
                    Txt("Dot color", 15f, InkText, FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp))
                    Swatches(p.getInt("heatmap.dot", accentOf(Repo.get(ctx)))) { change { putInt("heatmap.dot", it) } }
                }
            }
            HCard {
                Txt("Background", 15f, InkText, FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
                Swatches(p.getInt("$kind.bg", WIDGET_COLORS[0])) { change { putInt("$kind.bg", it) } }
                var opacity by remember { mutableStateOf(p.getInt("$kind.opacity", 100).toFloat()) }
                Txt("Opacity ${opacity.toInt()}%", 15f, InkText, modifier = Modifier.padding(top = 8.dp))
                Slider(opacity, { opacity = it }, valueRange = 0f..100f, onValueChangeFinished = { change { putInt("$kind.opacity", opacity.toInt()) } })
                Txt("Border", 15f, InkText, modifier = Modifier.padding(bottom = 8.dp))
                SegmentBar(listOf("Off", "On"), if (p.getBoolean("$kind.border", false)) "On" else "Off") { change { putBoolean("$kind.border", it == "On") } }
            }
            Btn("Reset to default", { change { p.all.keys.filter { it.startsWith("$kind.") }.forEach { remove(it) } } }, Modifier.fillMaxWidth())
        }
    }
}
