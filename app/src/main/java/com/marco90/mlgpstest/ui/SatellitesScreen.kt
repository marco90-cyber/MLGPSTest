package com.marco90.mlgpstest.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marco.mltheme.MLDivider
import com.marco90.mlgpstest.data.Constellations
import com.marco90.mlgpstest.data.GnssSat
import com.marco90.mlgpstest.data.GnssState
import com.marco90.mlgpstest.data.carrierLabel

private enum class SortBy(val label: String, val order: Comparator<GnssSat>) {
    CONSTELLATION("Costellazione", compareBy({ Constellations.orderIndex(it.constellation) }, { it.svid })),
    ID("Numero", compareBy { it.svid }),
    CN0("Segnale", compareByDescending { it.cn0 }),
    ELEVATION("Elevazione", compareByDescending { it.elevation }),
}

/** Tabella dei satelliti usati per la posizione, filtrabile per costellazione. */
@Composable
fun SatellitesScreen(state: GnssState) {
    var sortBy by rememberSaveable { mutableStateOf(SortBy.CONSTELLATION) }
    var hidden by rememberSaveable { mutableStateOf(setOf<Int>()) }

    val groups = state.satellites.groupBy { it.constellation }.toSortedMap(compareBy { Constellations.orderIndex(it) })
    val shown = state.sats.filter { it.used && it.constellation !in hidden }.sortedWith(sortBy.order)

    ScreenList {
        item {
            SectionCard(
                "Satelliti in uso",
                subtitle = "${state.inUse} su ${state.inView} in vista · per ${sortBy.label.lowercase()}",
                trailing = { SortMenu(sortBy) { sortBy = it } },
            ) {
                if (groups.isNotEmpty()) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for ((c, list) in groups) {
                            FilterChip(
                                selected = c !in hidden,
                                onClick = { hidden = if (c in hidden) hidden - c else hidden + c },
                                label = { Text("${Constellations.name(c)} ${list.count { it.used }}/${list.size}") },
                                leadingIcon = { Text(Constellations.flag(c)) },
                            )
                        }
                    }
                }
                Column {
                    TableHeader()
                    if (shown.isEmpty()) {
                        Note(
                            if (state.inUse == 0) "Nessun satellite in uso per ora" else "Tutte le costellazioni in uso sono nascoste",
                            Modifier.padding(vertical = 24.dp),
                        )
                    }
                    for (s in shown) {
                        MLDivider()
                        SatRow(s)
                    }
                }
                Note(if (state.sbasCount > 0) "Satelliti SBAS in vista: ${state.sbasCount}" else "Nessun satellite SBAS in vista")
            }
        }
    }
}

@Composable
private fun SortMenu(current: SortBy, onSelect: (SortBy) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Ordina per")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (o in SortBy.entries) {
                DropdownMenuItem(
                    text = { Text(o.label) },
                    leadingIcon = { RadioButton(selected = current == o, onClick = null) },
                    onClick = {
                        onSelect(o)
                        open = false
                    },
                )
            }
        }
    }
}

/** Colonne di elevazione e azimut: seguono la dimensione dei caratteri scelta nel telefono. */
@Composable
private fun angleWidth(): Dp = with(LocalDensity.current) { 36.sp.toDp() }

@Composable
private fun TableHeader() {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HeaderText("Satellite", Modifier.weight(1.5f))
        HeaderText("Segnale", Modifier.weight(1f))
        HeaderText("Elev.", Modifier.width(angleWidth()), TextAlign.End)
        HeaderText("Azim.", Modifier.width(angleWidth()), TextAlign.End)
    }
}

@Composable
private fun HeaderText(text: String, modifier: Modifier, align: TextAlign = TextAlign.Start) {
    Text(
        text, modifier,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = align,
    )
}

@Composable
private fun SatRow(s: GnssSat) {
    val level = SignalLevel.of(s.cn0)
    val numbers = MaterialTheme.typography.bodyMedium.tabular()
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1.5f)) {
            Text(
                "${Constellations.name(s.constellation)} ${s.svid}",
                style = MaterialTheme.typography.bodyLarge.tabular(),
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                listOfNotNull(
                    carrierLabel(s.constellation, s.carrierHz),
                    "A".takeIf { s.hasAlmanac },
                    "E".takeIf { s.hasEphemeris },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (s.cn0 > 0f) fmtNum(s.cn0) else DASH, style = numbers)
            Box(
                Modifier.fillMaxWidth().height(6.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
            ) {
                Box(
                    Modifier.fillMaxWidth((s.cn0 / 50f).coerceIn(0f, 1f)).height(6.dp)
                        .background(level.color, CircleShape),
                )
            }
        }
        Text("${s.elevation.toInt()}°", Modifier.width(angleWidth()), style = numbers, textAlign = TextAlign.End)
        Text("${s.azimuth.toInt()}°", Modifier.width(angleWidth()), style = numbers, textAlign = TextAlign.End)
    }
}
