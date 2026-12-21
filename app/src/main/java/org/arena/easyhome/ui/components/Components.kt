package org.arena.easyhome.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.arena.easyhome.ui.theme.LocalEasyColors

/** Round ink badge with a white icon, the reference design's signature element. */
@Composable
fun IconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    background: Color = LocalEasyColors.current.badge,
    tint: Color = LocalEasyColors.current.onBadge,
) {
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** Soft rounded card on the grey canvas. */
@Composable
fun EasyCard(
    modifier: Modifier = Modifier,
    color: Color = LocalEasyColors.current.surface,
    padding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier = modifier, shape = RoundedCornerShape(28.dp), color = color) {
        Column(Modifier.padding(padding), content = content)
    }
}

/** Card header: badge plus title, as in "Upcoming distance" / "People" in the reference. */
@Composable
fun CardHeader(icon: ImageVector, title: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, size = 44.dp)
        Spacer(Modifier.width(12.dp))
        Text(title, style = androidx.compose.material3.MaterialTheme.typography.titleMedium, color = LocalEasyColors.current.ink)
    }
}

/** A big light number with a small unit beside it: "415 km", "38 s". */
@Composable
fun BigNumber(value: String, unit: String, modifier: Modifier = Modifier, size: TextUnit = 56.sp, color: Color = LocalEasyColors.current.ink) {
    Row(modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.Bottom) {
        Text(value, fontSize = size, fontWeight = FontWeight.Light, color = color, lineHeight = size)
        if (unit.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Text(unit, fontSize = (size.value * 0.32f).sp, color = color, modifier = Modifier.padding(bottom = (size.value * 0.14f).dp))
        }
    }
}

/**
 * Sun on an arc by day, a crescent moon at night. A calm picture of where the day is, readable
 * without numbers or words.
 */
@Composable
fun SunMoon(progress: Float?, modifier: Modifier = Modifier, description: String) {
    val c = LocalEasyColors.current
    Canvas(modifier.clearAndSetSemantics { contentDescription = description }) {
        val w = size.width
        val h = size.height
        val radius = w * 0.42f
        val center = Offset(w / 2, h * 0.86f)
        drawArc(
            color = c.outline,
            startAngle = 180f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius), size = Size(radius * 2, radius * 2),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 10f))),
        )
        if (progress != null) {
            val angle = PI * (1 - progress)
            val sun = Offset(center.x + (radius * cos(angle)).toFloat(), center.y - (radius * sin(angle)).toFloat())
            val r = w * 0.11f
            for (i in 0 until 12) {
                val a = 2 * PI * i / 12
                val start = Offset(sun.x + (r * 1.45f * cos(a)).toFloat(), sun.y + (r * 1.45f * sin(a)).toFloat())
                val end = Offset(sun.x + (r * 1.9f * cos(a)).toFloat(), sun.y + (r * 1.9f * sin(a)).toFloat())
                drawLine(c.sun, start, end, strokeWidth = r * 0.32f, cap = StrokeCap.Round)
            }
            drawCircle(c.sun, r, sun)
        } else {
            val r = w * 0.16f
            val moonCenter = Offset(w / 2, h * 0.45f)
            val full = Path().apply { addOval(androidx.compose.ui.geometry.Rect(moonCenter, r)) }
            val bite = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(moonCenter.x + r * 0.45f, moonCenter.y - r * 0.25f), r * 0.9f)) }
            drawPath(Path.combine(PathOperation.Difference, full, bite), c.moon)
            listOf(Offset(w * 0.2f, h * 0.25f), Offset(w * 0.8f, h * 0.2f), Offset(w * 0.75f, h * 0.6f)).forEach {
                drawCircle(c.moon, 3.dp.toPx(), it)
            }
        }
    }
}

/** Bars with one highlighted in green, the rest quiet grey ("Upcoming distance" in the reference). */
@Composable
fun BarChart(values: List<Int>, highlight: Int, labels: List<String>, modifier: Modifier = Modifier, height: Dp = 120.dp) {
    val c = LocalEasyColors.current
    val max = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val n = values.size.coerceAtLeast(1)
            val slot = size.width / n
            val barW = slot * 0.42f
            values.forEachIndexed { i, v ->
                val minH = 6.dp.toPx()
                val bh = (size.height * v / max).coerceAtLeast(minH)
                drawRoundRect(
                    color = if (i == highlight) c.accent else c.outline,
                    topLeft = Offset(slot * i + (slot - barW) / 2, size.height - bh),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(barW / 3),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, l ->
                Text(
                    l, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    fontSize = 13.sp, color = if (i == highlight) c.ink else c.inkMuted,
                    fontWeight = if (i == highlight) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

/** Filled pie with a green wedge ("Travel time" in the reference). */
@Composable
fun Pie(fraction: Float, modifier: Modifier = Modifier) {
    val c = LocalEasyColors.current
    Canvas(modifier) {
        drawCircle(c.outline)
        drawArc(c.accent, startAngle = -90f, sweepAngle = 360f * fraction.coerceIn(0f, 1f), useCenter = true)
    }
}

/** A row of person pictograms with some highlighted ("4/10" in the reference). */
@Composable
fun PictogramRow(total: Int, highlighted: Int, modifier: Modifier = Modifier, icon: ImageVector = Icons.Filled.Person, size: Dp = 28.dp) {
    val c = LocalEasyColors.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(total) { i ->
            Icon(icon, contentDescription = null, tint = if (i < highlighted) c.accent else c.outline, modifier = Modifier.size(size))
        }
    }
}

/** Small rounded label chip. */
@Composable
fun Chip(text: String, background: Color, foreground: Color, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(background).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Text(text, color = foreground, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
