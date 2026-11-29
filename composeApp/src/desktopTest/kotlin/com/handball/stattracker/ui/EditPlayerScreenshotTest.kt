package com.handball.stattracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import com.handball.stattracker.repository.DemoDataSeed
import com.handball.stattracker.repository.HandballRepository
import com.handball.stattracker.ui.screens.EditPlayerForm
import com.handball.stattracker.ui.theme.HandballTheme
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Kadereintrag bearbeiten: Handy (Vollbild) mit Spieler ohne Position, PC (Dialog). */
class EditPlayerScreenshotTest {
    private val outDir = File(System.getProperty("screenshot.dir") ?: "build/screenshots").apply { mkdirs() }

    private fun render(name: String, width: Int, height: Int, density: Float) {
        val repo = HandballRepository(persistLocally = false)
        repo.replaceSnapshot(DemoDataSeed.createDemoSnapshot())
        // wie nach dem nuLiga-Import: Spieler ohne Position, nicht auf dem Feld (#20, playerId 13)
        val p = repo.snapshot.value.players.first { it.playerId == 13 }
        repo.editPlayer(p.playerId, p.firstName, p.lastName, p.email, p.role, null, p.jerseyNumberHomeKit, p.jerseyNumberAwayKit)
        val player = repo.snapshot.value.players.first { it.playerId == 13 }
        val scene = ImageComposeScene((width * density).toInt(), (height * density).toInt(), Density(density)) {
            HandballTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                EditPlayerForm(repository = repo, snapshot = repo.snapshot.value, player = player, onDismiss = {})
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
    fun mobile() = render("formular-kadereintrag-mobil", 390, 800, 2f)

    @Test
    fun desktop() = render("formular-kadereintrag-desktop", 1180, 800, 1f)
}
