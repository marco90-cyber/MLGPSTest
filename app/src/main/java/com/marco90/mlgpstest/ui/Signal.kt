package com.marco90.mlgpstest.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marco90.mlgpstest.data.GnssSat
import com.marco90.mlgpstest.data.carrierLabel

/**
 * Livelli del segnale (C/N0 in dB-Hz): un'unica scala per grafico, cielo, tabella e legende.
 * Ogni livello ha un colore leggibile su sfondo chiaro e uno su sfondo scuro.
 */
enum class SignalLevel(val from: Int, val label: String, private val light: Color, private val dark: Color) {
    WEAK(0, "Debole", Color(0xFFD5382F), Color(0xFFFF8076)),
    FAIR(20, "Discreto", Color(0xFFD97E00), Color(0xFFFFBC5C)),
    GOOD(30, "Buono", Color(0xFF6A9A1F), Color(0xFFBFDC6B)),
    BEST(40, "Ottimo", Color(0xFF0E8544), Color(0xFF55D98D));

    val color: Color
        @Composable @ReadOnlyComposable
        get() = if (isDarkScheme()) dark else light

    companion object {
        fun of(cn0: Float): SignalLevel = entries.last { cn0 >= it.from || it == WEAK }
    }
}

@Composable
@ReadOnlyComposable
fun isDarkScheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

/** Colore di ogni livello, da usare dentro i Canvas; chi non riceve segnale resta grigio. */
@Composable
fun signalPalette(): (Float) -> Color {
    val colors = SignalLevel.entries.map { it.color }
    val none = MaterialTheme.colorScheme.outline
    return { cn0 -> if (cn0 <= 0f) none else colors[SignalLevel.of(cn0).ordinal] }
}

private const val CHART_MAX = 50f

/** Grafico a barre del C/N0 di ogni segnale: pieni quelli usati nel fix, tenui gli altri. */
@Composable
fun SignalChart(sats: List<GnssSat>, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val palette = signalPalette()
    val tm = rememberTextMeasurer(cacheSize = 256)
    val sorted = remember(sats) {
        sats.sortedWith(compareByDescending<GnssSat> { it.used }.thenByDescending { it.cn0 })
    }
    val slot = 36.dp
    val axis = 24.dp
    val scale = TextStyle(color = cs.onSurfaceVariant, fontSize = 11.sp)
    val value = TextStyle(color = cs.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    val band = TextStyle(color = cs.onSurfaceVariant, fontSize = 10.sp)
    val topPad = 18.dp
    val labels = 58.dp

    Box(modifier.fillMaxWidth().height(230.dp)) {
        // scala fissa: resta ferma mentre le barre scorrono
        Canvas(Modifier.matchParentSize()) {
            val chartH = size.height - labels.toPx() - topPad.toPx()
            val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
            for (v in listOf(0, 20, 40)) {
                val y = topPad.toPx() + chartH * (1f - v / CHART_MAX)
                drawLine(
                    cs.outlineVariant, Offset(axis.toPx(), y), Offset(size.width, y), 1.dp.toPx(),
                    pathEffect = if (v == 0) null else dash,
                )
                val l = tm.measure("$v", scale)
                drawText(l, topLeft = Offset(0f, y - l.size.height / 2f))
            }
        }
        BoxWithConstraints(Modifier.padding(start = axis)) {
            val chartW = maxOf(slot * sorted.size, maxWidth)
            Box(Modifier.horizontalScroll(rememberScrollState())) {
                Canvas(Modifier.width(chartW).height(230.dp)) {
                    val baseY = size.height - labels.toPx()
                    val chartH = baseY - topPad.toPx()
                    sorted.forEachIndexed { i, s ->
                        val cx = slot.toPx() * (i + 0.5f)
                        val barW = 20.dp.toPx()
                        val barH = maxOf(chartH * s.cn0.coerceIn(0f, CHART_MAX) / CHART_MAX, 4.dp.toPx())
                        val color = palette(s.cn0)
                        drawRoundRect(
                            color = if (s.used) color else color.copy(alpha = 0.35f),
                            topLeft = Offset(cx - barW / 2, baseY - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(minOf(8.dp.toPx(), barH / 2)),
                        )
                        if (s.cn0 > 0f) {
                            val v = tm.measure("${Math.round(s.cn0)}", value)
                            drawText(v, topLeft = Offset(cx - v.size.width / 2f, baseY - barH - v.size.height - 1.dp.toPx()))
                        }
                        drawSatShape(
                            s.constellation, Offset(cx, baseY + 12.dp.toPx()), 4.5.dp.toPx(),
                            if (s.used) cs.primary else cs.outline,
                        )
                        val id = tm.measure(
                            "${s.svid}",
                            TextStyle(
                                color = if (s.used) cs.onSurface else cs.onSurfaceVariant,
                                fontSize = 13.sp,
                                fontWeight = if (s.used) FontWeight.Bold else FontWeight.Normal,
                            ),
                        )
                        drawText(id, topLeft = Offset(cx - id.size.width / 2f, baseY + 21.dp.toPx()))
                        val b = tm.measure(carrierLabel(s.constellation, s.carrierHz), band)
                        drawText(b, topLeft = Offset(cx - b.size.width / 2f, baseY + 40.dp.toPx()), alpha = 0.9f)
                    }
                }
            }
        }
    }
}

/** Scala dei livelli con i nomi; se c'è una media, il suo livello è evidenziato e gli altri attenuati. */
@Composable
fun SignalScale(modifier: Modifier = Modifier, highlight: Float? = null) {
    val current = highlight?.let(SignalLevel::of)
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((i, level) in SignalLevel.entries.withIndex()) {
            val active = current == null || current == level
            val next = SignalLevel.entries.getOrNull(i + 1)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    Modifier.fillMaxWidth().height(8.dp)
                        .background(if (active) level.color else level.color.copy(alpha = 0.3f), CircleShape),
                )
                Text(
                    level.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (current == level) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
                Text(
                    if (next == null) "da ${level.from}" else "${level.from}–${next.from}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
