package com.marco90.mlgpstest.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.marco.mltheme.MLThemeSettings

enum class SpeedUnit(val label: String, val factor: Double) {
    KMH("km/h", 3.6),
    MS("m/s", 1.0),
    MPH("mph", 2.236936),
    KN("nodi", 1.943844),
}

enum class CoordFormat(val label: String) {
    DECIMAL("Gradi decimali"),
    DMS("Gradi° min′ sec″"),
}

/** Impostazioni dell'app. Tema, colori e interruttori stanno in [MLThemeSettings]. */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var speedUnit by mutableStateOf(read("speed_unit", SpeedUnit.KMH))
        private set
    var coordFormat by mutableStateOf(read("coord_format", CoordFormat.DECIMAL))
        private set
    var keepScreenOn by mutableStateOf(prefs.getBoolean("keep_screen_on", false))
        private set

    init {
        // Fino alla 1.0.9 il tema era salvato qui: si porta una volta sola in MLTheme.
        prefs.getString("theme", null)?.let { old ->
            MLThemeSettings.get(context).theme = when (old) {
                "LIGHT" -> "light"
                "DARK" -> "dark"
                else -> "auto"
            }
            prefs.edit().remove("theme").remove("dynamic").apply()
        }
    }

    private inline fun <reified T : Enum<T>> read(key: String, default: T): T {
        val name = prefs.getString(key, null)
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }

    fun updateSpeedUnit(v: SpeedUnit) {
        speedUnit = v
        prefs.edit().putString("speed_unit", v.name).apply()
    }

    fun updateCoordFormat(v: CoordFormat) {
        coordFormat = v
        prefs.edit().putString("coord_format", v.name).apply()
    }

    fun updateKeepScreenOn(v: Boolean) {
        keepScreenOn = v
        prefs.edit().putBoolean("keep_screen_on", v).apply()
    }
}
