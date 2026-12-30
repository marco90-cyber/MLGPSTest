package com.marco90.mlgpstest.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.marco.mltheme.MLTheme
import com.marco.mltheme.MLThemeSettings
import com.marco90.mlgpstest.AppUpdateHost
import com.marco90.mlgpstest.data.FixInfo
import com.marco90.mlgpstest.data.MainViewModel
import kotlinx.coroutines.launch
import java.util.Locale

private enum class Tab(val title: String, val icon: ImageVector) {
    STATUS("Stato", Icons.Filled.GpsFixed),
    SATELLITES("Satelliti", Icons.Filled.SatelliteAlt),
    SKY("Cielo", Icons.Filled.Explore),
    LOG("Registro", Icons.Filled.Timeline),
}

private enum class Panel { SETTINGS, AGPS, HELP }

private val LOCATION_PERMISSIONS =
    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

@Composable
fun AppRoot(vm: MainViewModel = viewModel()) {
    MLTheme {
        val dark = isDarkScheme()
        val view = LocalView.current
        // icone della barra di stato leggibili anche se il tema dell'app è diverso da quello del telefono
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
        val keepOn = vm.settings.keepScreenOn
        DisposableEffect(keepOn) {
            view.keepScreenOn = keepOn
            onDispose { view.keepScreenOn = false }
        }
        Box { AppContent(vm) }
        AppUpdateHost()
    }
}

@Composable
private fun AppContent(vm: MainViewModel) {
    val ctx = LocalContext.current
    val state by vm.repo.state.collectAsStateWithLifecycle()
    val rec by vm.recorder.state.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(Tab.STATUS) }
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun say(msg: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg)
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { vm.start() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (vm.repo.hasPermission()) vm.start() else permission.launch(LOCATION_PERMISSIONS)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.stop() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            AppBar(
                onShare = {
                    val fix = state.fix
                    if (fix != null && state.hasFix) sharePosition(ctx, fix) else say("Nessuna posizione da condividere")
                },
                onOpen = { panel = it },
            )
        },
        bottomBar = {
            NavigationBar {
                for (t in Tab.entries) {
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = {
                            BadgedBox(badge = { if (t == Tab.LOG && rec.recording) Badge() }) {
                                Icon(t.icon, contentDescription = null)
                            }
                        },
                        label = { Text(t.title) },
                    )
                }
            }
        },
    ) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            if (!state.hasPermission) {
                Banner("Serve il permesso di posizione per leggere il GPS.", "Concedi") {
                    permission.launch(LOCATION_PERMISSIONS)
                }
            } else if (!state.providerEnabled) {
                Banner("La posizione del telefono è disattivata.", "Attiva") {
                    ctx.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                }
            }
            // ogni scheda ricorda scorrimento, ordine e filtri
            val saved = rememberSaveableStateHolder()
            Crossfade(tab, Modifier.weight(1f), label = "schede") { t ->
                saved.SaveableStateProvider(t.name) {
                    when (t) {
                        Tab.STATUS -> StatusScreen(state, vm.settings)
                        Tab.SATELLITES -> SatellitesScreen(state)
                        Tab.SKY -> SkyScreen(state)
                        Tab.LOG -> LogScreen(
                            rec = rec,
                            formats = vm.formats,
                            onToggleFormat = vm::toggleFormat,
                            onStart = { vm.recorder.start(vm.formats) },
                            onStop = vm.recorder::stop,
                            onDelete = vm.recorder::delete,
                        )
                    }
                }
            }
        }
    }

    val close = { panel = null }
    when (panel) {
        Panel.HELP -> HelpDialog(close)
        Panel.AGPS -> AgpsDialog(close) { clear, update ->
            close()
            say(
                when {
                    !vm.agps(clear, update) -> "Comando non supportato da questo telefono"
                    clear && update -> "Dati A-GPS cancellati, aggiornamento richiesto"
                    clear -> "Dati A-GPS cancellati"
                    else -> "Aggiornamento A-GPS richiesto"
                },
            )
        }
        else -> Unit
    }
    AnimatedVisibility(
        visible = panel == Panel.SETTINGS,
        enter = slideInHorizontally { it / 4 } + fadeIn(),
        exit = slideOutHorizontally { it / 4 } + fadeOut(),
    ) {
        SettingsScreen(vm.settings, close)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppBar(onShare: () -> Unit, onOpen: (Panel) -> Unit) {
    val dark = isDarkScheme()
    val theme = MLThemeSettings.get(LocalContext.current)
    var menu by remember { mutableStateOf(false) }
    TopAppBar(
        title = { Text("MLGPSTest", fontWeight = FontWeight.SemiBold) },
        actions = {
            IconButton(onClick = { theme.theme = if (dark) "light" else "dark" }) {
                Icon(
                    if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = if (dark) "Passa al tema chiaro" else "Passa al tema scuro",
                )
            }
            IconButton(onClick = onShare) { Icon(Icons.Filled.Share, contentDescription = "Condividi posizione") }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Menu") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    for ((title, target) in listOf(
                        "Dati A-GPS" to Panel.AGPS,
                        "Impostazioni" to Panel.SETTINGS,
                        "Guida" to Panel.HELP,
                    )) {
                        DropdownMenuItem(text = { Text(title) }, onClick = {
                            menu = false
                            onOpen(target)
                        })
                    }
                }
            }
        },
    )
}

@Composable
private fun Banner(text: String, action: String, onAction: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CardShape,
        color = cs.errorContainer,
        contentColor = cs.onErrorContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onAction) { Text(action, color = cs.onErrorContainer, fontWeight = FontWeight.Bold) }
        }
    }
}

private fun sharePosition(ctx: Context, f: FixInfo) {
    val text = buildString {
        append(String.format(Locale.US, "Posizione: %.6f, %.6f", f.lat, f.lon))
        if (f.accuracy != null) append(String.format(Locale.US, " (± %.0f m)", f.accuracy))
        append(String.format(Locale.US, "\nhttps://maps.google.com/?q=%.6f,%.6f", f.lat, f.lon))
    }
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    ctx.startActivity(Intent.createChooser(send, "Condividi posizione"))
}
