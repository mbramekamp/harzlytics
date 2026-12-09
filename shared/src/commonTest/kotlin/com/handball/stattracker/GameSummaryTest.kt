package com.handball.stattracker

import com.handball.stattracker.model.DatabaseSnapshot
import com.handball.stattracker.model.FieldPlayerGameStats
import com.handball.stattracker.model.GoalKeeperGameStats
import com.handball.stattracker.model.PlayerGame
import com.handball.stattracker.repository.RatioValue
import com.handball.stattracker.repository.gameTeamSummary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GameSummaryTest {

    private val snapshot = DatabaseSnapshot(
        playerGames = listOf(
            PlayerGame(playerGameId = 1, gameId = 7, playerId = 1, twoMinuteSuspensions = 1),
            PlayerGame(playerGameId = 2, gameId = 7, playerId = 2),
            PlayerGame(playerGameId = 3, gameId = 7, playerId = 3),
            PlayerGame(playerGameId = 4, gameId = 7, playerId = 4),
            // anderes Spiel: darf nicht mitzählen
            PlayerGame(playerGameId = 9, gameId = 8, playerId = 1, twoMinuteSuspensions = 2)
        ),
        fieldPlayerStats = listOf(
            FieldPlayerGameStats(1, 1, goalsScored = 5, goalesAttempted = 8, penaltiesScored = 2, penaltiesAttempted = 3, assists = 2, technicalMistakes = 1, passMistakes = 1),
            FieldPlayerGameStats(2, 2, goalsScored = 1, goalesAttempted = 4, steals = 2, blocks = 1, technicalMistakes = 2),
            FieldPlayerGameStats(9, 9, goalsScored = 10, goalesAttempted = 10, technicalMistakes = 5)
        ),
        goalKeeperStats = listOf(
            GoalKeeperGameStats(1, 3, saves = 6, goalesConceded = 10, penaltiesSaved = 1, penaltiesConceded = 2),
            GoalKeeperGameStats(2, 4, saves = 2, goalesConceded = 2, penaltiesSaved = 0, penaltiesConceded = 1)
        )
    )

    @Test
    fun sumsAllPlayersOfTheGameOnly() {
        val s = gameTeamSummary(snapshot, 7)
        assertEquals(RatioValue(6, 12), s.shots)
        assertEquals(50, s.shots.percent)
        assertEquals(RatioValue(2, 3), s.penalties)
        assertEquals(66, s.penalties.percent)
        assertEquals(3, s.technicalMistakes)
        assertEquals(1, s.passMistakes)
        assertEquals(1, s.twoMinuteSuspensions)
    }

    @Test
    fun goalkeeperRatesAddUpSeveralKeepers() {
        val s = gameTeamSummary(snapshot, 7)
        assertEquals(RatioValue(8, 20), s.saves)
        assertEquals(40, s.saves.percent)
        assertEquals(RatioValue(1, 4), s.penaltySaves)
        assertEquals(25, s.penaltySaves.percent)
    }

    @Test
    fun noAttemptsGiveNoPercent() {
        val s = gameTeamSummary(snapshot, 99)
        assertEquals(RatioValue(0, 0), s.shots)
        assertNull(s.shots.percent)
        assertNull(s.saves.percent)
        assertNull(s.penalties.percent)
        assertNull(s.penaltySaves.percent)
        assertEquals(0, s.technicalMistakes)
    }
}
