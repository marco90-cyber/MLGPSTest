package com.marco90.mlgpstest

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.marco.mltheme.MLTheme
import com.marco90.mlgpstest.data.*
import com.marco90.mlgpstest.ui.*
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w384dp-h1050dp-xhdpi")
class ScreensTest(private val mode: String) {
    companion object {
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun modes() = listOf("light", "dark")
    }
    private val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val sats = Random(4).let { r ->
        listOf(1 to 9, 3 to 6, 6 to 7, 5 to 8, 2 to 2).flatMap { (c, n) -> List(n) { i ->
            val cn = if (r.nextInt(5) == 0) 0f else 14f + r.nextFloat() * 32
            GnssSat(1 + i * 3 + r.nextInt(3), c, cn, 5f + r.nextFloat() * 80, r.nextFloat() * 360, true, r.nextBoolean(), cn > 24 && c != 2, null)
        } }.let { l -> l + l.take(3).map { it.copy(carrierHz = 1176.45e6f, cn0 = 28f) } }
    }
    private val full = GnssState(true, true, true,
        FixInfo(41.902782, 12.496366, 98.0, 3.4f, 0.4f, 137f, 12f, 3.2f, 1798628400000L), sats, 12300, 1.4, 0.8, 1.1, 3, 52.3, 48.1)

    private fun shot(name: String, c: @Composable () -> Unit) = captureRoboImage("/tmp/shots/$name-$mode.png") {
        MLTheme(mode = mode, accent = "blue") { Surface(Modifier.fillMaxSize()) { c() } }
    }
    @Test fun stato() = shot("stato") { StatusScreen(full, AppSettings(ctx).apply { updateCoordFormat(CoordFormat.DMS) }) }
    @Test fun vuoto() = shot("vuoto") { StatusScreen(GnssState(true), AppSettings(ctx)) }
    @Test fun satelliti() = shot("satelliti") { SatellitesScreen(full) }
    @Test fun cielo() = shot("cielo") { SkyScreen(full, mutableStateOf(40f)) }
    @Test fun registro() = shot("registro") {
        val d = File("/tmp/logs").apply { mkdirs() }
        val f = listOf("a.gpx", "a.csv", "a.nmea").map { File(d, it).apply { writeText("x".repeat(3000)) } }
        LogScreen(RecState(files = f), setOf(LogFormat.GPX), {}, {}, {}, {})
    }
    @Test fun registra() = shot("registra") { LogScreen(RecState(true, 0, 124, 3400), setOf(LogFormat.GPX), {}, {}, {}, {}) }
    @Test @Config(sdk = [34], qualifiers = "it-w360dp-h1050dp-xhdpi", fontScale = 1.3f)
    fun stretto() = shot("stretto") { StatusScreen(full, AppSettings(ctx)) }
    @Test @Config(sdk = [34], qualifiers = "it-w360dp-h1050dp-xhdpi", fontScale = 1.3f)
    fun satstretto() = shot("satstretto") { SatellitesScreen(full) }
    @Test fun logica() {
        java.util.Locale.setDefault(java.util.Locale.ITALY)
        assertEquals("12° 0′ 0,00″ N", fmtCoord(11.9999999999, true, CoordFormat.DMS))
        assertEquals("33° 51′ 31,99″ S", fmtCoord(-33.858886, true, CoordFormat.DMS))
        assertEquals("0° N", fmtHeading(359.8f)); assertEquals("315° NO", fmtHeading(-45f))
        assertEquals("1:02:05", fmtDuration(3725000)); assertEquals("02:05", fmtDuration(125000))
        assertEquals(sats.size - 3, full.inView)
        assertEquals(SignalLevel.WEAK, SignalLevel.of(0f)); assertEquals(SignalLevel.GOOD, SignalLevel.of(39.9f)); assertEquals(SignalLevel.BEST, SignalLevel.of(40f))
    }
}
