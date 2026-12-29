package com.handball.stattracker.model

import kotlinx.serialization.Serializable

/** Dauer einer Halbzeit bzw. des ganzen Spiels in Sekunden. */
const val HALF_SECONDS = 1800
const val GAME_SECONDS = 2 * HALF_SECONDS

/** Auswahl für die Spiel-Statistik. */
enum class GameHalf(val label: String) {
    ALL("Gesamt"),
    FIRST("1. Halbzeit"),
    SECOND("2. Halbzeit")
}

/** Bis einschließlich 30:00 läuft die 1. Halbzeit (z. B. 7m nach dem Pausenpfiff). */
fun isFirstHalf(gameSecond: Int): Boolean = gameSecond <= HALF_SECONDS

/** Bei 30:00 und 60:00 bleibt die Spieluhr stehen. */
fun isPeriodEnd(gameSecond: Int): Boolean = gameSecond == HALF_SECONDS || gameSecond >= GAME_SECONDS

/**
 * Anteil der 1. Halbzeit an [FieldPlayerGameStats]; die 2. Halbzeit ist Gesamt minus Anteil.
 * Die Werte überschneiden sich nicht (Tor oder Fehlwurf, Passfehler oder Technischer Fehler),
 * damit nach Korrekturen in keiner Halbzeit mehr Tore als Würfe stehen können.
 */
@Serializable
data class FieldFirstHalf(
    val goals: Int = 0,
    val missedShots: Int = 0,
    val penaltiesScored: Int = 0,
    val penaltiesMissed: Int = 0,
    val nonPassMistakes: Int = 0,
    val passMistakes: Int = 0
)

/** Anteil der 1. Halbzeit an [GoalKeeperGameStats]; die 2. Halbzeit ist Gesamt minus Anteil. */
@Serializable
data class KeeperFirstHalf(
    val saves: Int = 0,
    val goalsConceded: Int = 0,
    val penaltiesSaved: Int = 0,
    val penaltiesConceded: Int = 0
)

/**
 * Neuer Anteil der 1. Halbzeit, wenn ein Zähler bei [gameSecond] von [before] auf [after] geht.
 * In der 2. Halbzeit bleibt der Anteil gleich; eine Korrektur trifft dort zuerst die 2. Halbzeit
 * und erst danach die 1.
 */
fun firstHalfShare(share: Int, before: Int, after: Int, gameSecond: Int): Int =
    (if (isFirstHalf(gameSecond)) share + after - before else share).coerceIn(0, after.coerceAtLeast(0))

/** Alle Zähler, die [FieldFirstHalf] aufteilt, für das ganze Spiel. */
internal fun FieldPlayerGameStats.halfTotals() = FieldFirstHalf(
    goals = goalsScored,
    missedShots = (goalesAttempted - goalsScored).coerceAtLeast(0),
    penaltiesScored = penaltiesScored,
    penaltiesMissed = (penaltiesAttempted - penaltiesScored).coerceAtLeast(0),
    nonPassMistakes = nonPassMistakes,
    passMistakes = passMistakes.coerceIn(0, technicalMistakes.coerceAtLeast(0))
)

/** Alle Zähler, die [KeeperFirstHalf] aufteilt, für das ganze Spiel. */
internal fun GoalKeeperGameStats.halfTotals() = KeeperFirstHalf(
    saves = saves,
    goalsConceded = goalesConceded,
    penaltiesSaved = penaltiesSaved,
    penaltiesConceded = penaltiesConceded
)

/** Bekannter Anteil der 1. Halbzeit; null bei älteren Werten ohne Aufteilung. Ohne Werte ist er 0. */
internal fun FieldPlayerGameStats.knownFirstHalf(): FieldFirstHalf? =
    firstHalf ?: FieldFirstHalf().takeIf { halfTotals() == it }

internal fun GoalKeeperGameStats.knownFirstHalf(): KeeperFirstHalf? =
    firstHalf ?: KeeperFirstHalf().takeIf { halfTotals() == it }

internal fun PlayerGame.knownFirstHalfSuspensions(): Int? =
    twoMinuteSuspensionsFirstHalf ?: 0.takeIf { twoMinuteSuspensions == 0 }

/** Schreibt den Anteil der 1. Halbzeit nach einer Änderung von [before] auf diese Werte fort. */
internal fun FieldPlayerGameStats.withFirstHalfFrom(before: FieldPlayerGameStats, gameSecond: Int): FieldPlayerGameStats {
    val share = before.knownFirstHalf() ?: return copy(firstHalf = null)
    val old = before.halfTotals()
    val new = halfTotals()
    fun next(value: (FieldFirstHalf) -> Int) = firstHalfShare(value(share), value(old), value(new), gameSecond)
    return copy(
        firstHalf = FieldFirstHalf(
            goals = next { it.goals },
            missedShots = next { it.missedShots },
            penaltiesScored = next { it.penaltiesScored },
            penaltiesMissed = next { it.penaltiesMissed },
            nonPassMistakes = next { it.nonPassMistakes },
            passMistakes = next { it.passMistakes }
        )
    )
}

internal fun GoalKeeperGameStats.withFirstHalfFrom(before: GoalKeeperGameStats, gameSecond: Int): GoalKeeperGameStats {
    val share = before.knownFirstHalf() ?: return copy(firstHalf = null)
    val old = before.halfTotals()
    val new = halfTotals()
    fun next(value: (KeeperFirstHalf) -> Int) = firstHalfShare(value(share), value(old), value(new), gameSecond)
    return copy(
        firstHalf = KeeperFirstHalf(
            saves = next { it.saves },
            goalsConceded = next { it.goalsConceded },
            penaltiesSaved = next { it.penaltiesSaved },
            penaltiesConceded = next { it.penaltiesConceded }
        )
    )
}
