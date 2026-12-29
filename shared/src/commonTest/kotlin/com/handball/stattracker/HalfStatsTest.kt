package com.handball.stattracker

import com.handball.stattracker.model.DatabaseSnapshot
import com.handball.stattracker.model.FieldPlayerGameStats
import com.handball.stattracker.model.Game
import com.handball.stattracker.model.GameHalf
import com.handball.stattracker.model.GoalKeeperGameStats
import com.handball.stattracker.model.Player
import com.handball.stattracker.model.PlayerGame
import com.handball.stattracker.model.PlayerRole
import com.handball.stattracker.model.isPeriodEnd
import com.handball.stattracker.repository.HandballRepository
import com.handball.stattracker.repository.RatioValue
import com.handball.stattracker.repository.gameTeamSummary
import com.handball.stattracker.repository.hasHalfStats
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Trennung der Spielwerte nach Halbzeit: Feldspieler = playerGame 1, Torhüter = playerGame 2. */
class HalfStatsTest {

    private fun repo(
        field: FieldPlayerGameStats = FieldPlayerGameStats(1, 1),
        suspensions: Int = 0
    ) = HandballRepository(persistLocally = false).apply {
        replaceSnapshot(
            DatabaseSnapshot(
                players = listOf(
                    Player(playerId = 1, positionId = 2, firstName = "A", lastName = "Feld", role = PlayerRole.FIELD_PLAYER),
                    Player(playerId = 2, positionId = 1, firstName = "B", lastName = "Tor", role = PlayerRole.GOALKEEPER)
                ),
                games = listOf(Game(1, seasonId = 1, opponentId = 1, location = "Halle", gameDate = "2026-12-01")),
                playerGames = listOf(
                    PlayerGame(1, gameId = 1, playerId = 1, isOnCourt = true, twoMinuteSuspensions = suspensions),
                    PlayerGame(2, gameId = 1, playerId = 2, isOnCourt = true)
                ),
                fieldPlayerStats = listOf(field),
                goalKeeperStats = listOf(GoalKeeperGameStats(1, 2))
            )
        )
        setCanEdit(true)
    }

    private fun HandballRepository.goal() =
        updateFieldPlayerStats(1) { it.copy(goalsScored = it.goalsScored + 1, goalesAttempted = it.goalesAttempted + 1) }
    private fun HandballRepository.miss(delta: Int = 1) =
        updateFieldPlayerStats(1) { it.copy(goalesAttempted = it.goalesAttempted + delta) }
    private fun HandballRepository.suspend(count: Int) = updatePlayerDisciplinary(1, count, false, false, false)
    private fun HandballRepository.summary(half: GameHalf) = gameTeamSummary(snapshot.value, 1, half)

    @Test
    fun actionsCountForTheHalfOfTheClock() {
        val repo = repo()
        repo.setGameClockSeconds(1, 600)
        repo.goal()
        repo.setGameClockSeconds(1, 1800) // 30:00 gehört noch zur 1. Halbzeit
        repo.miss()
        repo.updateGoalKeeperStats(2) { it.copy(saves = 1, penaltiesSaved = 1) }
        repo.setGameClockSeconds(1, 1801)
        repo.goal()
        repo.updateFieldPlayerStats(1) { it.copy(technicalMistakes = 1, passMistakes = 1) }
        repo.updateGoalKeeperStats(2) { it.copy(goalesConceded = 1, penaltiesConceded = 1) }
        repo.suspend(1)

        assertTrue(hasHalfStats(repo.snapshot.value, 1))
        val first = repo.summary(GameHalf.FIRST)
        val second = repo.summary(GameHalf.SECOND)
        assertEquals(RatioValue(1, 2), first.shots)
        assertEquals(RatioValue(1, 1), second.shots)
        assertEquals(RatioValue(1, 1), first.saves)
        assertEquals(RatioValue(0, 1), second.saves)
        assertEquals(RatioValue(1, 1), first.penaltySaves)
        assertEquals(RatioValue(0, 1), second.penaltySaves)
        assertEquals(0 to 1, first.technicalMistakes to second.technicalMistakes)
        assertEquals(0 to 1, first.passMistakes to second.passMistakes)
        assertEquals(0 to 1, first.twoMinuteSuspensions to second.twoMinuteSuspensions)
        assertEquals(RatioValue(2, 3), repo.summary(GameHalf.ALL).shots)
    }

    @Test
    fun correctionInSecondHalfTakesSecondHalfFirst() {
        val repo = repo()
        repo.miss()
        repo.setGameClockSeconds(1, 2000)
        repo.miss()
        repo.goal()

        repo.miss(-1)
        assertEquals(RatioValue(0, 1), repo.summary(GameHalf.FIRST).shots)
        assertEquals(RatioValue(1, 1), repo.summary(GameHalf.SECOND).shots)

        // kein Fehlwurf mehr in der 2. Halbzeit: die Korrektur trifft die 1., das Tor bleibt in der 2.
        repo.miss(-1)
        assertEquals(RatioValue(0, 0), repo.summary(GameHalf.FIRST).shots)
        assertEquals(RatioValue(1, 1), repo.summary(GameHalf.SECOND).shots)
    }

    @Test
    fun suspensionCorrectionTakesSecondHalfFirst() {
        val repo = repo()
        repo.suspend(1)
        repo.setGameClockSeconds(1, 2000)
        repo.suspend(2)
        assertEquals(1, repo.summary(GameHalf.SECOND).twoMinuteSuspensions)

        repo.suspend(1)
        assertEquals(1, repo.summary(GameHalf.FIRST).twoMinuteSuspensions)
        assertEquals(0, repo.summary(GameHalf.SECOND).twoMinuteSuspensions)

        repo.suspend(0)
        assertEquals(0, repo.summary(GameHalf.FIRST).twoMinuteSuspensions)
    }

    @Test
    fun undoRestoresTheHalf() {
        val repo = repo()
        repo.goal()
        val before = repo.snapshot.value
        repo.goal()
        repo.setGameClockSeconds(1, 2000)
        repo.restoreGameState(1, before)
        assertEquals(RatioValue(1, 1), repo.summary(GameHalf.FIRST).shots)
        assertEquals(RatioValue(0, 0), repo.summary(GameHalf.SECOND).shots)
    }

    @Test
    fun olderGamesHaveNoHalves() {
        val withShots = repo(field = FieldPlayerGameStats(1, 1, goalsScored = 3, goalesAttempted = 4))
        assertFalse(hasHalfStats(withShots.snapshot.value, 1))
        withShots.goal() // Nachtrag macht die alten Werte nicht zuordenbar
        assertFalse(hasHalfStats(withShots.snapshot.value, 1))
        assertEquals(RatioValue(4, 5), withShots.summary(GameHalf.ALL).shots)

        val withSuspension = repo(suspensions = 1)
        assertFalse(hasHalfStats(withSuspension.snapshot.value, 1))
        withSuspension.suspend(2)
        assertFalse(hasHalfStats(withSuspension.snapshot.value, 1))
    }

    @Test
    fun halvesSurviveSavingAndOldDataStillLoads() {
        val repo = repo()
        repo.goal()
        repo.suspend(1)
        val json = Json { encodeDefaults = true }
        val saved = repo.snapshot.value
        assertEquals(saved, json.decodeFromString<DatabaseSnapshot>(json.encodeToString(saved)))

        val old = json.decodeFromString<FieldPlayerGameStats>("""{"fieldPlayerGamestatsId":1,"playerGameId":1,"goalsScored":2}""")
        assertEquals(null, old.firstHalf)
    }

    @Test
    fun clockStopsAtHalftimeAndEnd() {
        assertTrue(isPeriodEnd(1800) && isPeriodEnd(3600))
        assertFalse(isPeriodEnd(0) || isPeriodEnd(1799) || isPeriodEnd(1801))
    }
}
