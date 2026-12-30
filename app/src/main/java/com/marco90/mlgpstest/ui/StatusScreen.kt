package com.marco90.mlgpstest.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsNotFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.marco90.mlgpstest.data.AppSettings
import com.marco90.mlgpstest.data.GnssState

@Composable
fun StatusScreen(state: GnssState, settings: AppSettings) {
    ScreenList {
        item { FixCard(state) }
        item { SignalCard(state) }
        item { PositionCard(state, settings) }
    }
}

/** Stato del fix: precisione in grande e satelliti in uso su quelli in vista. */
@Composable
private fun FixCard(state: GnssState) {
    val cs = MaterialTheme.colorScheme
    val off = !state.hasPermission || !state.providerEnabled
    val bg by animateColorAsState(
        when {
            off -> cs.errorContainer
            state.hasFix -> cs.primaryContainer
            else -> cs.secondaryContainer
        },
        label = "sfondo stato",
    )
    val fg = when {
        off -> cs.onErrorContainer
        state.hasFix -> cs.onPrimaryContainer
        else -> cs.onSecondaryContainer
    }
    val accuracy = state.fix?.accuracy?.takeIf { state.hasFix }

    Surface(shape = CardShape, color = bg, contentColor = fg, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        when {
                            off -> Icons.Filled.GpsOff
                            state.hasFix -> Icons.Filled.GpsFixed
                            else -> Icons.Filled.GpsNotFixed
                        },
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            !state.hasPermission -> "Permesso mancante"
                            !state.providerEnabled -> "GPS spento"
                            !state.hasFix -> "Cerco la posizione"
                            state.fixType == 3 -> "Fix 3D"
                            state.fixType == 2 -> "Fix 2D"
                            else -> "Fix"
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text("Precisione", style = MaterialTheme.typography.labelLarge, color = fg.copy(alpha = 0.75f))
                Row {
                    Text(
                        fmtNum(accuracy, if (accuracy != null && accuracy >= 10f) 0 else 1),
                        style = MaterialTheme.typography.displayMedium.tabular(),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline(),
                    )
                    if (accuracy != null) {
                        Text(" m", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.alignByBaseline())
                    }
                }
                Text(
                    state.ttffMs?.let { "Primo fix in ${fmtNum(it / 1000.0)} s" } ?: "Primo fix $DASH",
                    style = MaterialTheme.typography.bodySmall,
                    color = fg.copy(alpha = 0.75f),
                )
            }
            Spacer(Modifier.width(16.dp))
            SatRing(state.inUse, state.inView, fg)
        }
    }
}

@Composable
private fun SatRing(inUse: Int, inView: Int, color: Color) {
    val part by animateFloatAsState(if (inView == 0) 0f else inUse.toFloat() / inView, label = "satelliti in uso")
    Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = 10.dp.toPx()
            val stroke = Stroke(w, cap = StrokeCap.Round)
            val topLeft = Offset(w / 2, w / 2)
            val arc = Size(size.width - w, size.height - w)
            drawArc(color.copy(alpha = 0.18f), 0f, 360f, false, topLeft, arc, style = stroke)
            if (part > 0f) drawArc(color, -90f, 360f * part, false, topLeft, arc, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$inUse", style = MaterialTheme.typography.headlineMedium.tabular(), fontWeight = FontWeight.SemiBold)
            Text("in uso", style = MaterialTheme.typography.labelMedium)
            Text(
                "$inView in vista",
                style = MaterialTheme.typography.labelSmall,
                color = LocalContentColor.current.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
private fun SignalCard(state: GnssState) {
    val avg = state.avgSnr
    SectionCard(
        "Segnale",
        subtitle = if (state.withSignal == 1) "1 satellite ricevuto" else "${state.withSignal} satelliti ricevuti",
        trailing = {
            if (avg != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        fmtNum(avg),
                        style = MaterialTheme.typography.headlineSmall.tabular(),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "media dB-Hz",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    ) {
        if (state.sats.isEmpty()) {
            Note("Ancora nessun satellite. All'aperto, con il cielo libero, ne arrivano molti di più.")
        } else {
            SignalChart(state.sats)
            SignalScale(highlight = avg)
        }
    }
}

@Composable
private fun PositionCard(state: GnssState, settings: AppSettings) {
    val f = state.fix
    // velocità e direzione valgono solo adesso; le coordinate restano quelle dell'ultima posizione
    val live = f?.takeIf { state.hasFix }
    val msl = state.mslAltitude
    val ellipsoid = if (msl != null && state.geoidSeparation != null) msl + state.geoidSeparation else f?.altitude

    SectionCard("Posizione", subtitle = if (f != null && live == null) "Ultima ricevuta" else null) {
        CellRow {
            ValueCell("Latitudine", f?.let { fmtCoord(it.lat, true, settings.coordFormat) } ?: DASH, Modifier.weight(1f))
            ValueCell("Longitudine", f?.let { fmtCoord(it.lon, false, settings.coordFormat) } ?: DASH, Modifier.weight(1f))
        }
        CellRow {
            ValueCell("Altitudine sul mare", fmtMeters(msl), Modifier.weight(1f))
            ValueCell("Altitudine ellissoide", fmtMeters(ellipsoid), Modifier.weight(1f))
        }
        CellRow {
            ValueCell(
                "Velocità", fmtSpeed(live?.speed, settings.speedUnit), Modifier.weight(1f),
                note = live?.speedAcc?.let { "± ${fmtSpeed(it, settings.speedUnit)}" },
            )
            ValueCell(
                "Direzione", live?.bearing?.let(::fmtHeading) ?: DASH, Modifier.weight(1f),
                note = live?.bearingAcc?.let { "± ${fmtNum(it, 0)}°" },
            )
        }
        CellRow {
            ValueCell(
                "DOP", fmtNum(state.pdop), Modifier.weight(1f),
                note = if (state.hdop != null || state.vdop != null) "orizz. ${fmtNum(state.hdop)} · vert. ${fmtNum(state.vdop)}" else null,
            )
            ValueCell("Ora GPS", fmtTime(f?.timeMs), Modifier.weight(1f))
        }
    }
}

@Composable
private fun CellRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), content = content)
}
