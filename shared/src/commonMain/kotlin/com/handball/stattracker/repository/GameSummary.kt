package com.handball.stattracker.repository

import com.handball.stattracker.model.DatabaseSnapshot
import com.handball.stattracker.model.FieldFirstHalf
import com.handball.stattracker.model.GameHalf
import com.handball.stattracker.model.KeeperFirstHalf
import com.handball.stattracker.model.halfTotals
import com.handball.stattracker.model.knownFirstHalf
import com.handball.stattracker.model.knownFirstHalfSuspensions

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

/** Werte der gewählten Halbzeit aus Gesamtwert und Anteil der 1. Halbzeit. */
private fun GameHalf.pick(total: Int, first: Int): Int = when (this) {
    GameHalf.ALL -> total
    GameHalf.FIRST -> first
    GameHalf.SECOND -> total - first
}

/**
 * Ob sich das Spiel nach Halbzeiten trennen lässt. Falsch, sobald ein Spieler Werte
 * ohne Aufteilung hat (Spiele, die vor der Halbzeit-Erfassung eingetragen wurden).
 */
fun hasHalfStats(snapshot: DatabaseSnapshot, gameId: Int): Boolean {
    val playerGames = snapshot.playerGames.filter { it.gameId == gameId }
    val ids = playerGames.map { it.playerGameId }.toSet()
    return playerGames.all { it.knownFirstHalfSuspensions() != null } &&
        snapshot.fieldPlayerStats.all { it.playerGameId !in ids || it.knownFirstHalf() != null } &&
        snapshot.goalKeeperStats.all { it.playerGameId !in ids || it.knownFirstHalf() != null }
}

/**
 * Summiert die Werte aller Spieler eines Spiels, auf Wunsch nur einer Halbzeit.
 * Unbekannte Spiele ergeben lauter Nullen. Für einzelne Halbzeiten vorher [hasHalfStats] prüfen.
 */
fun gameTeamSummary(snapshot: DatabaseSnapshot, gameId: Int, half: GameHalf = GameHalf.ALL): GameTeamSummary {
    val playerGames = snapshot.playerGames.filter { it.gameId == gameId }
    val ids = playerGames.map { it.playerGameId }.toSet()
    val field = snapshot.fieldPlayerStats.filter { it.playerGameId in ids }
        .map { it.halfTotals() to (it.knownFirstHalf() ?: FieldFirstHalf()) }
    val keepers = snapshot.goalKeeperStats.filter { it.playerGameId in ids }
        .map { it.halfTotals() to (it.knownFirstHalf() ?: KeeperFirstHalf()) }

    fun fieldSum(value: (FieldFirstHalf) -> Int) = field.sumOf { (total, first) -> half.pick(value(total), value(first)) }
    fun keeperSum(value: (KeeperFirstHalf) -> Int) = keepers.sumOf { (total, first) -> half.pick(value(total), value(first)) }

    val goals = fieldSum { it.goals }
    val penaltiesScored = fieldSum { it.penaltiesScored }
    val passMistakes = fieldSum { it.passMistakes }
    val saves = keeperSum { it.saves }
    val penaltiesSaved = keeperSum { it.penaltiesSaved }

    return GameTeamSummary(
        shots = RatioValue(goals, goals + fieldSum { it.missedShots }),
        penalties = RatioValue(penaltiesScored, penaltiesScored + fieldSum { it.penaltiesMissed }),
        saves = RatioValue(saves, saves + keeperSum { it.goalsConceded }),
        penaltySaves = RatioValue(penaltiesSaved, penaltiesSaved + keeperSum { it.penaltiesConceded }),
        technicalMistakes = passMistakes + fieldSum { it.nonPassMistakes },
        passMistakes = passMistakes,
        twoMinuteSuspensions = playerGames.sumOf { half.pick(it.twoMinuteSuspensions, it.knownFirstHalfSuspensions() ?: 0) }
    )
}
