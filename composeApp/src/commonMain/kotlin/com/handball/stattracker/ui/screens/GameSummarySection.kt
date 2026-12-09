package com.handball.stattracker.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.handball.stattracker.model.DatabaseSnapshot
import com.handball.stattracker.repository.GameTeamSummary
import com.handball.stattracker.repository.RatioValue
import com.handball.stattracker.repository.gameTeamSummary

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

/** Spiel-Tab "Statistik": Mannschaftswerte auf einen Blick (reine Anzeige). */
@Composable
internal fun GameSummarySection(snapshot: DatabaseSnapshot, gameId: Int, isWide: Boolean) {
    val summary = remember(snapshot, gameId) { gameTeamSummary(snapshot, gameId) }
    Box(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        ProfileStatGrid(tiles = gameSummaryTiles(summary), columns = if (isWide) 3 else 2)
    }
}
