package com.marco90.mlgpstest.ui

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.automirrored.filled.Subject
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.marco.mltheme.MLDivider
import com.marco.mltheme.MLRowIcon
import com.marco90.mlgpstest.data.LogFormat
import com.marco90.mlgpstest.data.RecState
import kotlinx.coroutines.delay
import java.io.File
import java.text.DateFormat
import java.util.Date

@Composable
fun LogScreen(
    rec: RecState,
    formats: Set<LogFormat>,
    onToggleFormat: (LogFormat) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onDelete: (File) -> Unit,
) {
    val ctx = LocalContext.current
    var toDelete by remember { mutableStateOf<File?>(null) }

    ScreenList {
        item {
            if (rec.recording) RecordingCard(rec, onStop) else NewRecordingCard(formats, onToggleFormat, onStart)
        }
        item {
            SectionCard("File salvati") {
                if (rec.files.isEmpty()) {
                    Note("Qui trovi le registrazioni, pronte da condividere.")
                } else {
                    Column {
                        rec.files.forEachIndexed { i, file ->
                            if (i > 0) MLDivider()
                            FileRow(file, canDelete = !rec.recording, onShare = { shareFile(ctx, file) }, onDelete = { toDelete = file })
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { file ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Eliminare la registrazione?") },
            text = { Text("${file.name} verrà eliminato dal telefono.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(file)
                    toDelete = null
                }) { Text("Elimina") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Annulla") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewRecordingCard(formats: Set<LogFormat>, onToggleFormat: (LogFormat) -> Unit, onStart: () -> Unit) {
    SectionCard("Nuova registrazione", subtitle = "Scegli cosa salvare") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (f in LogFormat.entries) {
                FilterChip(selected = f in formats, onClick = { onToggleFormat(f) }, label = { Text(f.label) })
            }
        }
        BigButton("Registra", Icons.Filled.FiberManualRecord, enabled = formats.isNotEmpty(), onClick = onStart)
        Note("Tieni l'app aperta mentre registra. Per tracce lunghe attiva «Schermo sempre acceso» nelle impostazioni.")
    }
}

@Composable
private fun RecordingCard(rec: RecState, onStop: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val elapsed by produceState(0L, rec.startedAt) {
        while (true) {
            value = SystemClock.elapsedRealtime() - rec.startedAt
            delay(500)
        }
    }
    Surface(shape = CardShape, color = cs.errorContainer, contentColor = cs.onErrorContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp)) {
            Text("Registrazione in corso", style = MaterialTheme.typography.titleMedium)
            Text(
                fmtDuration(elapsed),
                style = MaterialTheme.typography.displayMedium.tabular(),
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "${rec.points} punti · ${rec.sampleRows} righe satelliti",
                style = MaterialTheme.typography.bodyMedium.tabular(),
            )
            Spacer(Modifier.height(20.dp))
            BigButton(
                "Ferma", Icons.Filled.Stop, onClick = onStop,
                colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError),
            )
        }
    }
}

@Composable
private fun BigButton(
    text: String,
    icon: ImageVector,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    onClick: () -> Unit,
) {
    Button(onClick, Modifier.fillMaxWidth().height(56.dp), enabled = enabled, colors = colors) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun FileRow(file: File, canDelete: Boolean, onShare: () -> Unit, onDelete: () -> Unit) {
    val date = remember(file) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(file.lastModified()))
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        MLRowIcon(
            when (logFormat(file)) {
                LogFormat.GPX -> Icons.Filled.Route
                LogFormat.CSV -> Icons.Filled.SatelliteAlt
                else -> Icons.AutoMirrored.Filled.Subject
            },
        )
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(date, style = MaterialTheme.typography.bodyLarge)
            Note("${file.extension.uppercase()} · ${fmtSize(file.length())}")
        }
        IconButton(onClick = onShare) { Icon(Icons.Filled.Share, contentDescription = "Condividi") }
        IconButton(onClick = onDelete, enabled = canDelete) { Icon(Icons.Filled.Delete, contentDescription = "Elimina") }
    }
}

private fun logFormat(file: File): LogFormat? = LogFormat.entries.firstOrNull { it.extension == file.extension }

private fun shareFile(ctx: Context, file: File) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = logFormat(file)?.mime ?: "text/plain"
        putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(Intent.createChooser(intent, "Condividi registrazione"))
}
