package com.mcfoster.inkar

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
            drawArc(fill, -90f, percent.coerceIn(0, 100) * 3.6f, false, style = line)
        }
        Txt("$percent%", 16f, InkText, FontWeight.ExtraBold)
    }
}

@Composable
fun ProfileHeader(name: String, editing: Boolean, onEdit: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(92.dp).clip(CircleShape).background(InkBlue), contentAlignment = Alignment.Center) {
            Txt(name.take(1).uppercase(), 36f, InkOnAccent, FontWeight.ExtraBold)
        }
        Txt(name, 20f, InkText, FontWeight.ExtraBold, modifier = Modifier.padding(vertical = 10.dp))
        Box(
            Modifier.clip(CircleShape).background(InkBlue.copy(alpha = 0.16f)).clickable(onClick = onEdit)
                .padding(horizontal = 18.dp, vertical = 8.dp),
        ) { Txt(if (editing) "Close" else "Edit profile", 14f, InkBlue, FontWeight.Bold) }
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
