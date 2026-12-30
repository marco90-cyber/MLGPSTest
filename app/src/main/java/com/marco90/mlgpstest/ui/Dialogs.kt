package com.marco90.mlgpstest.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.marco.mltheme.MLChoiceRow
import com.marco.mltheme.MLGroup
import com.marco.mltheme.MLNavRow
import com.marco.mltheme.MLSettingsScaffold
import com.marco.mltheme.MLSwitchRow
import com.marco.mltheme.MLThemeSettingsGroup
import com.marco90.mlgpstest.AppUpdate
import com.marco90.mlgpstest.data.AppSettings
import com.marco90.mlgpstest.data.CoordFormat
import com.marco90.mlgpstest.data.SpeedUnit

/** Impostazioni a tutto schermo nello stile di MLauncher (MLTheme). */
@Composable
fun SettingsDialog(settings: AppSettings, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        MLSettingsScaffold("Impostazioni", onBack = onDismiss) {
            MLThemeSettingsGroup()
            MLGroup("Misure") {
                MLChoiceRow("Unità di velocità", SpeedUnit.entries.map { it.name to it.label }, settings.speedUnit.name) {
                    settings.updateSpeedUnit(SpeedUnit.valueOf(it))
                }
                MLChoiceRow("Formato coordinate", CoordFormat.entries.map { it.name to it.label }, settings.coordFormat.name) {
                    settings.updateCoordFormat(CoordFormat.valueOf(it))
                }
            }
            MLGroup("Schermo") {
                MLSwitchRow("Schermo sempre acceso", "Non si spegne mentre l'app è aperta", settings.keepScreenOn) {
                    settings.updateKeepScreenOn(it)
                }
            }
            MLGroup("Aggiornamenti") {
                MLNavRow(
                    "Cerca aggiornamenti", "Versione installata: ${AppUpdate.installedName(ctx)}",
                    icon = Icons.Filled.Refresh,
                ) { AppUpdate.open(ctx) }
            }
        }
    }
}

@Composable
fun AgpsDialog(onDismiss: () -> Unit, onSend: (clear: Boolean, update: Boolean) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
        title = { Text("Dati A-GPS") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Se il primo fix è lento, cancella i dati ausiliari e riscaricali. Alcuni telefoni ignorano questi comandi.")
                val wide = Modifier.fillMaxWidth()
                FilledTonalButton(onClick = { onSend(true, true) }, wide) { Text("Cancella e aggiorna") }
                FilledTonalButton(onClick = { onSend(true, false) }, wide) { Text("Solo cancella") }
                FilledTonalButton(onClick = { onSend(false, true) }, wide) { Text("Solo aggiorna") }
            }
        },
    )
}

private val HELP = listOf(
    "Fix" to "Il telefono ha ricevuto una posizione negli ultimi 5 secondi. 3D include l'altitudine, 2D no.",
    "Precisione" to "Errore orizzontale stimato, in metri.",
    "Segnale (C/N0)" to "Intensità in dB-Hz. " +
        SignalLevel.entries.joinToString(", ") { "${it.label.lowercase()} da ${it.from}" } + ".",
    "In uso / in vista" to "Satelliti che calcolano la posizione, sul totale di quelli sopra di te. Chi trasmette su due bande conta una volta sola.",
    "L1, L5, E1, E5a, B1I…" to "Banda del segnale.",
    "A ed E" to "Il telefono ha già l'almanacco (A) e le efemeridi (E) di quel satellite.",
    "DOP" to "Quanto è buona la disposizione dei satelliti nel cielo: sotto 2 è ottima.",
    "Primo fix" to "Tempo impiegato per trovare la posizione dopo l'avvio.",
    "Per provare bene il GPS" to "Vai all'aperto, con il cielo libero.",
)

@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Chiudi") } },
        title = { Text("Guida") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for ((title, text) in HELP) {
                    Column {
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(text)
                    }
                }
            }
        },
    )
}
