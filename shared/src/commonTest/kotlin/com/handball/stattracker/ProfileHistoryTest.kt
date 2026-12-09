package com.handball.stattracker

import com.handball.stattracker.model.PlayerRole
import com.handball.stattracker.repository.DemoDataSeed
import com.handball.stattracker.repository.HandballRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProfileHistoryTest {

    private val repo = HandballRepository(persistLocally = false).apply { replaceSnapshot(DemoDataSeed.createDemoSnapshot()) }

    @Test
    fun historyHpiMatchesThePerformanceGraph() {
        val state = repo.snapshot.value
        listOf(PlayerRole.FIELD_PLAYER, PlayerRole.GOALKEEPER).forEach { role ->
            val player = state.players.first { it.role == role && state.playerGames.any { pg -> pg.playerId == it.playerId } }
            val history = repo.getPlayerGameHistory(player.playerId)
            val series = repo.getPlayerPerformanceSeries(player.playerId).associateBy { it.gameId }
            assertTrue(history.isNotEmpty())
            history.forEach { entry ->
                assertEquals(series.getValue(entry.game.gameId).performanceScore, entry.performanceScore, "$role Spiel ${entry.game.gameId}")
            }
            assertTrue(history.any { it.performanceScore > 0.0 })
        }
    }

    @Test
    fun staffHasNoHpi() {
        val state = repo.snapshot.value
        val coach = state.players.first { it.role == PlayerRole.COACH && state.playerGames.any { pg -> pg.playerId == it.playerId } }
        assertTrue(repo.getPlayerGameHistory(coach.playerId).all { it.performanceScore == 0.0 })
    }
}
