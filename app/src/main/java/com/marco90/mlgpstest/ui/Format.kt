package com.marco90.mlgpstest.ui

import com.marco90.mlgpstest.data.CoordFormat
import com.marco90.mlgpstest.data.SpeedUnit
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

const val DASH = "—"

private fun fmt(pattern: String, vararg args: Any?): String = String.format(Locale.getDefault(), pattern, *args)

fun fmtNum(v: Number?, decimals: Int = 1): String =
    if (v == null) DASH else fmt("%.${decimals}f", v.toDouble())

fun fmtCoord(value: Double, isLat: Boolean, format: CoordFormat): String {
    if (format == CoordFormat.DECIMAL) return fmt("%.6f°", value)
    // si arrotonda subito ai centesimi di secondo, così non esce mai 60″
    val total = Math.round(abs(value) * 360_000)
    val d = total / 360_000
    val m = total % 360_000 / 6_000
    val s = total % 6_000 / 100.0
    val hemi = if (isLat) (if (value >= 0) "N" else "S") else (if (value >= 0) "E" else "O")
    return fmt("%d° %d′ %.2f″ %s", d, m, s, hemi)
}

fun fmtMeters(v: Double?): String = if (v == null) DASH else "${fmtNum(v)} m"

fun fmtSpeed(mps: Float?, unit: SpeedUnit): String =
    if (mps == null) DASH else "${fmtNum(mps * unit.factor)} ${unit.label}"

fun fmtTime(ms: Long?): String =
    if (ms == null || ms == 0L) DASH else DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(ms))

/** Durata come 02:05 oppure 1:02:05. */
fun fmtDuration(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) fmt("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) else fmt("%02d:%02d", s / 60, s % 60)
}

fun fmtSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${fmtNum(bytes / 1024.0)} KB"
    else -> "${fmtNum(bytes / 1024.0 / 1024.0)} MB"
}

private val CARDINALS = listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")

/** Direzione in gradi e punto cardinale, es. "45° NE". */
fun fmtHeading(deg: Float): String {
    val norm = ((deg % 360f) + 360f) % 360f
    return "${Math.round(norm) % 360}° ${CARDINALS[(norm / 45f + 0.5f).toInt() % 8]}"
}
