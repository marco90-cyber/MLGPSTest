package com.marco90.mlgpstest.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.marco90.mlgpstest.data.Constellations
import com.marco90.mlgpstest.data.GnssState

/** Il cielo; [magnetic] è la direzione del telefono letta dalla bussola. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkyScreen(state: GnssState, magnetic: State<Float?> = rememberMagneticHeading()) {
    // la declinazione cambia pochissimo: basta ricalcolarla quando ci si sposta di circa 10 km
    val declination = remember(state.fix?.lat?.times(10)?.toInt(), state.fix?.lon?.times(10)?.toInt()) {
        declination(state.fix)
    }
    val headingText by remember(declination) {
        derivedStateOf { magnetic.value?.let { fmtHeading(it + declination) } }
    }

    ScreenList {
        item {
            SectionCard(
                "Cielo",
                subtitle = if (headingText != null) "La freccia è dove punti il telefono" else "Nord in alto: bussola non disponibile",
                trailing = {
                    headingText?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.headlineSmall.tabular(),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                },
            ) {
                SkyPlot(state.satellites, Modifier.fillMaxWidth().aspectRatio(1f)) {
                    magnetic.value?.plus(declination)
                }
            }
        }
        item {
            SectionCard("Legenda") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val tint = MaterialTheme.colorScheme.primary
                    for (c in Constellations.order) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Canvas(Modifier.size(16.dp)) { drawSatShape(c, center, 6.dp.toPx(), tint) }
                            Text(Constellations.name(c), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                SignalScale()
                Note("I colori indicano il segnale in dB-Hz. Con l'alone sono i satelliti usati per la posizione. Il centro è sopra la tua testa, il bordo è l'orizzonte.")
            }
        }
    }
}
