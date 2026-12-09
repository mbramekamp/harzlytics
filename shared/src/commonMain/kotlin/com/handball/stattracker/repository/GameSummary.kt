package com.handball.stattracker.repository

import com.handball.stattracker.model.DatabaseSnapshot

/** Ein Verhältnis wie 12 / 20; [percent] ist null, wenn es keinen Versuch gab. */
data class RatioValue(val made: Int, val total: Int) {
    val percent: Int?
        get() = if (total > 0) ((made * 100.0) / total).toInt() else null
}

/**
 * Mannschaftswerte eines Spiels (Summe aller Spieler dieses Spiels), z. B. für die Halbzeit.
 * Torhüter-Quoten stammen nur aus den TW-Werten: Gegentore ohne Torhüter (7+0) zählen nicht mit.
 */
data class GameTeamSummary(
    /** Feldspieler-Tore / Würfe, inkl. 7m. */
    val shots: RatioValue,
    /** 7m der Feldspieler: verwandelt / geworfen. */
    val penalties: RatioValue,
    /** Paraden / (Paraden + Gegentore) aller Torhüter, inkl. 7m. */
    val saves: RatioValue,
    /** 7m der Torhüter: gehalten / (gehalten + 7m-Gegentore). */
    val penaltySaves: RatioValue,
    /** Alle Fehler (Technische Fehler + Passfehler). */
    val technicalMistakes: Int,
    /** Davon Passfehler. */
    val passMistakes: Int,
    val twoMinuteSuspensions: Int
)

/** Summiert die Werte aller Spieler eines Spiels. Unbekannte Spiele ergeben lauter Nullen. */
fun gameTeamSummary(snapshot: DatabaseSnapshot, gameId: Int): GameTeamSummary {
    val playerGames = snapshot.playerGames.filter { it.gameId == gameId }
    val ids = playerGames.map { it.playerGameId }.toSet()
    val field = snapshot.fieldPlayerStats.filter { it.playerGameId in ids }
    val keepers = snapshot.goalKeeperStats.filter { it.playerGameId in ids }

    val saves = keepers.sumOf { it.saves }
    val conceded = keepers.sumOf { it.goalesConceded }
    val penaltiesSaved = keepers.sumOf { it.penaltiesSaved }
    val penaltiesConceded = keepers.sumOf { it.penaltiesConceded }

    return GameTeamSummary(
        shots = RatioValue(field.sumOf { it.goalsScored }, field.sumOf { it.goalesAttempted }),
        penalties = RatioValue(field.sumOf { it.penaltiesScored }, field.sumOf { it.penaltiesAttempted }),
        saves = RatioValue(saves, saves + conceded),
        penaltySaves = RatioValue(penaltiesSaved, penaltiesSaved + penaltiesConceded),
        technicalMistakes = field.sumOf { it.technicalMistakes },
        passMistakes = field.sumOf { it.passMistakes.coerceIn(0, it.technicalMistakes) },
        twoMinuteSuspensions = playerGames.sumOf { it.twoMinuteSuspensions }
    )
}
