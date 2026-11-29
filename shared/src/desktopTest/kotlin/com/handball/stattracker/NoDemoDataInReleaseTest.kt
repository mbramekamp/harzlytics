package com.handball.stattracker

import com.handball.stattracker.model.DEFAULT_CLUB_NAME
import com.handball.stattracker.repository.DefaultClubData
import com.handball.stattracker.repository.DemoDataSeed
import com.handball.stattracker.repository.HandballRepository
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Demodaten gehören nur in die Tests: ein neuer Verein startet leer, und kein App-Quellcode
 * (alles außer den Test-Ordnern) verweist auf die Demodaten oder deren Namen.
 */
class NoDemoDataInReleaseTest {

    @Test
    fun newClubStartsEmpty() {
        val empty = DefaultClubData.emptySnapshot()
        assertEquals(DEFAULT_CLUB_NAME, empty.ownClubName)
        assertTrue(empty.players.isEmpty() && empty.games.isEmpty() && empty.seasons.isEmpty() && empty.opponentTeams.isEmpty())
        assertTrue(empty.playerGames.isEmpty() && empty.gameLogs.isEmpty())
        assertEquals(7, empty.positions.size, "nur die 7 Handball-Positionen")

        val repo = HandballRepository(persistLocally = false)
        assertTrue(repo.snapshot.value.players.isEmpty() && repo.snapshot.value.games.isEmpty())
    }

    @Test
    fun appSourcesDoNotContainDemoData() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }
        val demo = DemoDataSeed.createDemoSnapshot()
        // Markante Demo-Namen (Spieler-Nachnamen, Gegner, Verein) dürfen in keinem App-Quellcode stehen
        val markers = (demo.players.map { it.lastName } + demo.opponentTeams.map { it.opponentName } + demo.ownClubName + "DemoDataSeed")
            .filter { it.length >= 6 }
            .distinct()
        val appSources = listOf("shared/src", "composeApp/src")
            .flatMap { File(root, it).walkTopDown().filter { f -> f.isFile && (f.extension == "kt" || f.extension == "js" || f.extension == "html") }.toList() }
            .filterNot { f -> f.invariantSeparatorsPath.split('/').any { part -> part.endsWith("Test") } }
        assertTrue(appSources.size > 20, "App-Quellcode nicht gefunden (${appSources.size} Dateien)")

        val hits = appSources.flatMap { f ->
            val text = f.readText()
            markers.filter { it in text }.map { "${f.relativeTo(root)}: $it" }
        }
        assertTrue(hits.isEmpty(), "Demodaten im App-Code:\n" + hits.joinToString("\n"))
    }
}
