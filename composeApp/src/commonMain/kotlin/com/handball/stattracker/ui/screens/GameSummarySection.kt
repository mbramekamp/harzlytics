package com.handball.stattracker.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.handball.stattracker.model.DatabaseSnapshot
import com.handball.stattracker.model.GameHalf
import com.handball.stattracker.repository.GameTeamSummary
import com.handball.stattracker.repository.RatioValue
import com.handball.stattracker.repository.gameTeamSummary
import com.handball.stattracker.repository.hasHalfStats

private fun RatioValue.pair() = "$made / $total"
private fun RatioValue.quote(label: String = "Quote") = "$label: ${percent?.let { "$it%" } ?: "–"}"

/** Kacheln der Mannschaftswerte eines Spiels, eine Kachel = ein Wert. */
internal fun gameSummaryTiles(s: GameTeamSummary): List<ProfileStatTile> = listOf(
    ProfileStatTile("Tore / Würfe", s.shots.pair(), s.shots.quote()),
    ProfileStatTile("7-Meter", s.penalties.pair(), s.penalties.quote()),
    ProfileStatTile("Paraden / Gegentore", "${s.saves.made} / ${s.saves.total - s.saves.made}", s.saves.quote("Fangquote")),
    ProfileStatTile("7m-Paraden", s.penaltySaves.pair(), s.penaltySaves.quote()),
    ProfileStatTile("Techn. Fehler", "${s.technicalMistakes}", "${s.technicalMistakes - s.passMistakes} Techn. • ${s.passMistakes} Pass"),
    ProfileStatTile("2 Minuten", "${s.twoMinuteSuspensions}")
)

/** Spiel-Tab "Statistik": Mannschaftswerte auf einen Blick (reine Anzeige), nach Halbzeit filterbar. */
@Composable
internal fun GameSummarySection(snapshot: DatabaseSnapshot, gameId: Int, isWide: Boolean, initialHalf: GameHalf = GameHalf.ALL) {
    val canFilter = remember(snapshot, gameId) { hasHalfStats(snapshot, gameId) }
    var selected by remember(gameId) { mutableStateOf(initialHalf) }
    val half = if (canFilter) selected else GameHalf.ALL
    val summary = remember(snapshot, gameId, half) { gameTeamSummary(snapshot, gameId, half) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (canFilter) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GameHalf.entries.forEach { option ->
                    FilterChip(
                        selected = half == option,
                        onClick = { selected = option },
                        label = { Text(option.label) }
                    )
                }
            }
        }
        ProfileStatGrid(tiles = gameSummaryTiles(summary), columns = if (isWide) 3 else 2)
    }
}
