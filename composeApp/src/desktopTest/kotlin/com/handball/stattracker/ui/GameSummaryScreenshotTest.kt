package com.handball.stattracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.handball.stattracker.repository.DemoDataSeed
import com.handball.stattracker.model.FieldPlayerGameStats
import com.handball.stattracker.ui.screens.FaultTypePicker
import com.handball.stattracker.ui.screens.GameSummarySection
import com.handball.stattracker.ui.theme.HandballTheme
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Spiel-Tab "Statistik" mit Demo-Spiel 1. */
@OptIn(ExperimentalComposeUiApi::class)
class GameSummaryScreenshotTest {
    private val outDir = File(System.getProperty("screenshot.dir") ?: "build/screenshots").apply { mkdirs() }
    private val density = 2f
    private val snapshot = DemoDataSeed.createDemoSnapshot()

    private fun shot(name: String, width: Int, height: Int, dark: Boolean, content: @Composable () -> Unit) {
        val scene = ImageComposeScene((width * density).toInt(), (height * density).toInt(), Density(density)) {
            HandballTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(10.dp)) { content() }
            }
        }
        try {
            var image = scene.render(0)
            for (i in 1..4) image = scene.render(i * 100_000_000L)
            val f = File(outDir, "$name.png").also { it.writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes) }
            assertTrue(f.length() > 5_000, "$name ist (fast) leer")
        } finally {
            scene.close()
        }
    }

    @Test
    fun mobile() {
        shot("spiel-statistik-mobil-hell", 380, 420, dark = false) { GameSummarySection(snapshot, 1, isWide = false) }
        shot("spiel-statistik-mobil-dunkel", 380, 420, dark = true) { GameSummarySection(snapshot, 1, isWide = false) }
    }

    @Test
    fun desktop() {
        shot("spiel-statistik-desktop-hell", 900, 300, dark = false) { GameSummarySection(snapshot, 1, isWide = true) }
        shot("spiel-statistik-desktop-dunkel", 900, 300, dark = true) { GameSummarySection(snapshot, 1, isWide = true) }
    }

    @Test
    fun faultPicker() {
        val stats = FieldPlayerGameStats(1, 1, technicalMistakes = 3, passMistakes = 1)
        shot("fehlerart-mobil-hell", 380, 420, dark = false) {
            FaultTypePicker(title = "#7 Uscins", stats = stats, onPick = {}, onDismiss = {})
        }
        shot("fehlerart-desktop-dunkel", 700, 420, dark = true) {
            FaultTypePicker(title = "#7 Uscins", stats = stats, onPick = {}, onDismiss = {})
        }
    }
}
