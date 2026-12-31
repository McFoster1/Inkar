package com.mcfoster.inkar

import androidx.compose.ui.unit.sp
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
fun GoalRing(percent: Int) {
    val track = InkEl
    val fill = InkBlue
    Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(6.dp)) {
            val line = Stroke(9.dp.toPx(), cap = StrokeCap.Round)
            drawArc(track, 0f, 360f, false, style = line)
            wavyArc(fill, percent, size.minDimension / 2f, 9.dp.toPx())
        }
        Txt("$percent%", 16f, InkText, FontWeight.ExtraBold)
    }
}

@Composable
fun ProfileHeader(name: String, editing: Boolean, onEdit: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(name)
        Txt(name, 20f, InkText, FontWeight.ExtraBold, modifier = Modifier.padding(vertical = 10.dp))
        Box(
            Modifier.clip(CircleShape).background(InkBlue.copy(alpha = 0.16f)).clickable(onClick = onEdit)
                .padding(horizontal = 18.dp, vertical = 8.dp),
        ) { Txt("Edit profile", 14f, InkBlue, FontWeight.Bold) }
    }
}

/** The last 20 weeks of writing, one column per week (Monday first). */
@Composable
fun Heatmap(repo: Repo, goal: Int) {
    val today = LocalDate.now()
    val start = today.minusDays((today.dayOfWeek.value - 1).toLong()).minusWeeks(19)
    HCard {
        Txt("Writing heatmap", 16f, InkText, FontWeight.Bold)
        Txt("Last 20 weeks", 12f, InkDim, modifier = Modifier.padding(bottom = 10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (w in 0 until 20) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (day in 0 until 7) {
                        val date = start.plusDays((w * 7 + day).toLong())
                        val words = if (date.isAfter(today)) 0 else repo.wordsOn(date)
                        val color = if (words == 0) InkEl else InkBlue.copy(alpha = (0.3f + 0.7f * words / goal.coerceAtLeast(1)).coerceAtMost(1f))
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(3.dp)).background(color))
                    }
                }
            }
        }
    }
}

/** Separate rounded filter chips. */
@Composable
fun HChips(options: List<String>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEach { o ->
            val on = o == selected
            Box(
                Modifier.clip(RoundedCornerShape(14.dp)).background(if (on) InkBlue else InkEl)
                    .clickable { onSelect(o) }.padding(horizontal = 18.dp, vertical = 10.dp),
            ) { Txt(o, 14f, if (on) InkOnAccent else InkMuted, FontWeight.Bold) }
        }
    }
}

/** Fades and lifts the page in whenever [key] changes. */
@Composable
fun Modifier.pageEnter(key: Any?): Modifier {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(key) {
        if (!Theme.anim) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, tween(220))
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 16.dp.toPx()
    }
}

val NavSpace: androidx.compose.ui.unit.Dp get() = Theme.navSpace.dp

/** Progress arc with a wavy edge, clockwise from the top. */
fun androidx.compose.ui.graphics.drawscope.DrawScope.wavyArc(color: androidx.compose.ui.graphics.Color, percent: Int, radius: Float, width: Float) {
    val sweep = percent.coerceIn(0, 100) * 3.6f
    if (sweep <= 0f) return
    val path = androidx.compose.ui.graphics.Path()
    var a = 0f
    while (a <= sweep) {
        val r = radius + width * 0.28f * kotlin.math.sin(Math.toRadians(a * 12.0)).toFloat()
        val t = Math.toRadians(a - 90.0)
        val x = center.x + r * kotlin.math.cos(t).toFloat()
        val y = center.y + r * kotlin.math.sin(t).toFloat()
        if (a == 0f) path.moveTo(x, y) else path.lineTo(x, y)
        a += 2f
    }
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
}

/** Full-width segmented pill with equal segments. */
@Composable
fun SegmentBar(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(InkEl).padding(4.dp)) {
        options.forEach { o ->
            val on = o == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (on) InkBlue else InkEl)
                    .clickable { onSelect(o) }.padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Txt(o, 13f, if (on) InkOnAccent else InkMuted, FontWeight.Bold, maxLines = 1) }
        }
    }
}

/** Fades content out under the status bar so there is no hard edge. */
fun Modifier.fadeTop(): Modifier = if (!Theme.glass) this else
    graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        drawRect(
            androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color.Black), 0f, 24.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(size.width, 24.dp.toPx()),
            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
        )
    }

object NoIndication : androidx.compose.foundation.IndicationNodeFactory {
    override fun create(interactionSource: androidx.compose.foundation.interaction.InteractionSource): androidx.compose.ui.node.DelegatableNode = object : Modifier.Node() {}
    override fun hashCode() = -1
    override fun equals(other: Any?) = other === this
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun NoTapFlash(content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.foundation.LocalIndication provides NoIndication,
        androidx.compose.material3.LocalRippleConfiguration provides null,
        content = content,
    )
}

/** A description that opens and closes on tap. */
@Composable
fun Synopsis(text: String) {
    var open by androidx.compose.runtime.saveable.rememberSaveable(text) { androidx.compose.runtime.mutableStateOf(false) }
    var long by remember(text) { androidx.compose.runtime.mutableStateOf(false) }
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.padding(top = 14.dp).fillMaxWidth().clip(shape).background(InkCard).clickable { open = !open }
            .then(if (Theme.anim) Modifier.animateContentSize() else Modifier).padding(18.dp),
    ) {
        Box(Modifier.clip(RoundedCornerShape(8.dp)).background(InkBlue.copy(alpha = 0.18f)).padding(horizontal = 12.dp, vertical = 5.dp)) {
            Txt("Synopsis", 13f, InkBlue, FontWeight.Bold)
        }
        androidx.compose.material3.Text(
            text, color = InkMuted, fontSize = 15.sp, lineHeight = 22.sp,
            maxLines = if (open) Int.MAX_VALUE else 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            onTextLayout = { if (!open) long = it.hasVisualOverflow }, modifier = Modifier.padding(top = 10.dp),
        )
        if (long || open) Txt(if (open) "Tap to show less" else "Tap to read more...", 13f, InkBlue, FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
    }
}

/** Fades the bottom of the editor into the page, so no line is sliced in half. */
fun Modifier.fadeBottom(): Modifier =
    graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val fade = 56.dp.toPx()
        drawRect(
            androidx.compose.ui.graphics.Brush.verticalGradient(
                listOf(androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.Transparent),
                size.height - fade, size.height,
            ),
            topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - fade),
            size = androidx.compose.ui.geometry.Size(size.width, fade),
            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
        )
    }
