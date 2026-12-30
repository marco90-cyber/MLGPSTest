package com.marco90.mlgpstest.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marco90.mlgpstest.data.Constellations
import com.marco90.mlgpstest.data.GnssSat
import kotlin.math.cos
import kotlin.math.sin

/** Punto a distanza [r] da [c], in gradi bussola (0 = alto, in senso orario). */
private fun polar(c: Offset, r: Float, deg: Float): Offset {
    val a = Math.toRadians(deg.toDouble())
    return Offset(c.x + r * sin(a).toFloat(), c.y - r * cos(a).toFloat())
}

/** Poligono regolare; con [inner] < 1 un vertice ogni due rientra e diventa una stella. */
private fun polygon(c: Offset, r: Float, points: Int, startDeg: Float = 0f, inner: Float = 1f) = Path().apply {
    for (i in 0 until points) {
        val p = polar(c, if (i % 2 == 0) r else r * inner, startDeg + 360f * i / points)
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

/**
 * Forma per costellazione: GPS cerchio, GLONASS triangolo, Galileo pentagono,
 * BeiDou stella, QZSS quadrato, NavIC rombo, SBAS esagono.
 */
fun DrawScope.drawSatShape(constellation: Int, c: Offset, r: Float, color: Color) {
    val path = when (constellation) {
        Constellations.GLONASS -> polygon(c, r * 1.25f, 3)
        Constellations.GALILEO -> polygon(c, r * 1.15f, 5)
        Constellations.BEIDOU -> polygon(c, r * 1.4f, 8, inner = 0.45f)
        Constellations.QZSS -> polygon(c, r * 1.25f, 4, startDeg = 45f)
        Constellations.NAVIC -> polygon(c, r * 1.25f, 4)
        Constellations.SBAS -> polygon(c, r * 1.15f, 6, startDeg = 30f)
        else -> null
    }
    if (path == null) drawCircle(color, r, c) else drawPath(path, color)
}

/**
 * Cielo sopra di te: centro = zenit, bordo = orizzonte.
 * [heading] ruota il cielo con la bussola e viene letto solo mentre si disegna,
 * così ogni movimento ridisegna il Canvas e non ricompone la schermata.
 */
@Composable
fun SkyPlot(sats: List<GnssSat>, modifier: Modifier = Modifier, heading: () -> Float?) {
    val cs = MaterialTheme.colorScheme
    val palette = signalPalette()
    val tm = rememberTextMeasurer(cacheSize = 128)
    Canvas(modifier) {
        val h = heading()
        val rot = h ?: 0f
        val c = center
        val radius = size.minDimension / 2f - 26.dp.toPx()
        val thin = Stroke(1.dp.toPx())
        val dashed = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))

        // fasce di elevazione: più in alto nel cielo, più chiaro
        drawCircle(cs.surfaceContainerHighest, radius, c)
        drawCircle(cs.primary.copy(alpha = 0.07f), radius * 2 / 3, c)
        drawCircle(cs.primary.copy(alpha = 0.07f), radius / 3, c)
        drawCircle(cs.outlineVariant, radius * 2 / 3, c, style = dashed)
        drawCircle(cs.outlineVariant, radius / 3, c, style = dashed)
        for (az in 0 until 180 step 45) {
            drawLine(cs.outlineVariant, polar(c, radius, az - rot), polar(c, -radius, az - rot), 1.dp.toPx())
        }
        drawCircle(cs.outline, radius, c, style = thin)
        // tacche ogni 15° sul bordo
        for (az in 0 until 360 step 15) {
            val len = if (az % 45 == 0) 8.dp.toPx() else 4.dp.toPx()
            drawLine(cs.outline, polar(c, radius, az - rot), polar(c, radius - len, az - rot), 1.5.dp.toPx())
        }

        val small = TextStyle(color = cs.onSurfaceVariant, fontSize = 10.sp)
        for ((el, r) in listOf("60°" to radius / 3, "30°" to radius * 2 / 3)) {
            drawText(tm.measure(el, small), topLeft = Offset(c.x + 3.dp.toPx(), c.y - r + 1.dp.toPx()))
        }

        for ((txt, az) in listOf("N" to 0f, "E" to 90f, "S" to 180f, "O" to 270f)) {
            val l = tm.measure(
                txt,
                TextStyle(
                    color = if (txt == "N") cs.primary else cs.onSurfaceVariant,
                    fontSize = if (txt == "N") 17.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            val p = polar(c, radius + 14.dp.toPx(), az - rot)
            drawText(l, topLeft = Offset(p.x - l.size.width / 2f, p.y - l.size.height / 2f))
        }

        // freccia fissa in alto: dove punta il telefono
        if (h != null) {
            drawPath(polygon(Offset(c.x, c.y - radius + 9.dp.toPx()), 9.dp.toPx(), 3), cs.tertiary)
        }

        // prima quelli non usati, così quelli in uso restano sopra
        val r = 7.dp.toPx()
        for (s in sats.sortedBy { it.used }) {
            val pos = polar(c, radius * (1f - s.elevation.coerceIn(0f, 90f) / 90f), s.azimuth - rot)
            val color = palette(s.cn0)
            if (s.used) drawCircle(color.copy(alpha = 0.28f), r * 1.75f, pos)
            drawSatShape(s.constellation, pos, r, if (s.used) color else color.copy(alpha = 0.6f))
            val l = tm.measure(
                "${s.svid}",
                TextStyle(
                    color = if (s.used) cs.onSurface else cs.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = if (s.used) FontWeight.Bold else FontWeight.Normal,
                ),
            )
            drawText(l, topLeft = Offset(pos.x - l.size.width / 2f, pos.y + r * 1.4f))
        }
    }
}
