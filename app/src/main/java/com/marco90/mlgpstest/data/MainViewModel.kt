package com.marco90.mlgpstest.data

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel

class MainViewModel(app: Application) : AndroidViewModel(app) {

    val settings = AppSettings(app)
    val repo = GnssRepository(app)
    val recorder = LogRecorder(app)

    /** Formati scelti per la registrazione. */
    var formats by mutableStateOf(setOf(LogFormat.GPX))
        private set

    init {
        repo.onLocation = recorder::onLocation
        repo.onNmea = recorder::onNmea
        repo.onSatellites = recorder::onSatellites
    }

    fun start() = repo.start()

    fun stop() {
        // Durante la registrazione il GNSS resta attivo.
        if (!recorder.state.value.recording) repo.stop()
    }

    fun toggleFormat(f: LogFormat) {
        formats = if (f in formats) formats - f else formats + f
    }

    /**
     * Comandi A-GPS: [clear] cancella i dati ausiliari memorizzati, [update] riscarica tempo e dati XTRA.
     * Restituisce true se il telefono ne ha accettato almeno uno.
     */
    fun agps(clear: Boolean, update: Boolean): Boolean {
        var ok = false
        if (clear) {
            ok = repo.sendExtra("delete_aiding_data")
            repo.resetTtff()
        }
        if (update) {
            val time = repo.sendExtra("force_time_injection")
            val xtra = repo.sendExtra("force_xtra_injection")
            ok = ok || time || xtra
        }
        return ok
    }

    override fun onCleared() {
        recorder.stop()
        repo.stop()
    }
}
