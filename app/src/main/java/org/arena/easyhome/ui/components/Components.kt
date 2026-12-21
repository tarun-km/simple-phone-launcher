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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.arena.easyhome.core.time.DayPhase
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

/** The peach gradient card that opens each carer page, as in the reference design. */
@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val sky = LocalEasyColors.current.sky(DayPhase.MORNING)
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(sky.top, sky.bottom), Offset.Zero, Offset.Infinite)).padding(20.dp),
        content = content,
    )
}

/** Card header: badge plus title, as in "Upcoming distance" / "People" in the reference. */
@Composable
fun CardHeader(icon: ImageVector, title: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, size = 44.dp)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = LocalEasyColors.current.ink)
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
 * The sky in the today card: the sun climbs and sinks along its arc, clouds drift in for the
 * afternoon, and a crescent moon with stars means night. It never moves on its own, because
 * movement pulls attention away from the words.
 */
@Composable
fun SkyArt(progress: Float?, phase: DayPhase, modifier: Modifier = Modifier) {
    val c = LocalEasyColors.current
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (progress != null) {
            val r = minOf(w, h) * 0.2f
            val cx = w * (0.2f + 0.6f * progress)
            val cy = h * (0.62f - 0.24f * sin(PI * progress).toFloat())
            val sun = Offset(cx, cy)
            val glow = if (phase == DayPhase.EVENING && !c.isDark) Color(0xFFFF8A2B) else c.sun
            if (!c.isDark) drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .75f), Color.Transparent), sun, r * 3.4f), r * 3.4f, sun)
            for (i in 0 until 12) {
                val a = 2 * PI * i / 12
                val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
                drawLine(glow, sun + dir * (r * 1.42f), sun + dir * (r * 1.74f), r * 0.26f, StrokeCap.Round)
            }
            drawCircle(glow, r, sun)
            if (phase == DayPhase.AFTERNOON && !c.isDark) {
                cloud(Offset(cx - r * 1.5f, cy + r * 1.0f), r * 1.15f)
                cloud(Offset(cx + r * 1.2f, cy + r * 1.35f), r * 0.8f)
            }
        } else {
            val r = minOf(w, h) * 0.3f
            val m = Offset(w * 0.5f, h * 0.48f)
            val full = Path().apply { addOval(Rect(m, r)) }
            val bite = Path().apply { addOval(Rect(Offset(m.x + r * 0.5f, m.y - r * 0.28f), r * 0.92f)) }
            drawPath(Path.combine(PathOperation.Difference, full, bite), if (c.isDark) c.moon else Color(0xFFFFE9A8))
            val star = if (c.isDark) c.moon else Color.White
            listOf(Triple(.14f, .26f, 3f), Triple(.82f, .18f, 2.4f), Triple(.88f, .62f, 3f), Triple(.62f, .3f, 2f), Triple(.2f, .78f, 2f), Triple(.7f, .86f, 2.4f)).forEach { (x, y, s) ->
                drawCircle(star, s.dp.toPx(), Offset(w * x, h * y))
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.cloud(at: Offset, u: Float) {
    val white = Color.White
    drawCircle(white, u * .52f, at + Offset(-u * .55f, 0f))
    drawCircle(white, u * .72f, at + Offset(u * .05f, -u * .22f))
    drawCircle(white, u * .48f, at + Offset(u * .66f, u * .04f))
    drawRoundRect(white, at + Offset(-u * 1.05f, u * .02f), Size(u * 2.18f, u * .5f), CornerRadius(u * .25f))
}

/** One line of text that shrinks to fit, so a long name or a longer language is never cut off with dots. */
@Composable
fun FitText(
    text: String,
    size: Float,
    color: Color,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Medium,
    align: TextAlign = TextAlign.Start,
    lines: Int = 1,
    minSize: Float = 14f,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodyLarge.copy(color = color, fontWeight = weight, textAlign = align, lineHeight = 1.08.em),
        maxLines = lines,
        softWrap = lines > 1,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = minOf(minSize, size).sp, maxFontSize = size.sp, stepSize = 1.sp),
    )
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
                    l, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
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
