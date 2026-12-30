package com.leclaude.tableurplus.domain.stats

import com.leclaude.tableurplus.domain.model.ScoreOrder

/** Score d'une manche et date de sa partie. */
data class DatedScore(val score: Int, val playedAt: Long)

/** Place d'un joueur et score final dans une partie terminée, à la date de sa fin. */
data class GameResult(val place: Int, val finalScore: Int, val finishedAt: Long)

/**
 * Statistiques d'un joueur communes à tous les jeux, pour un ensemble de parties d'un même jeu (docs/REGLES.md, § 7).
 * Chaque jeu décide des scores à compter ; ici, seulement des moyennes et des décomptes.
 *
 * @property gamesPlayed parties où il figure, terminées ou non, même s'il les a quittées en cours.
 * @property roundScores résumé des scores de manche, null si aucune manche jouée.
 * @property distribution nombre de manches par tranche du jeu.
 * @property results parties terminées où il est encore présent à la fin, de la plus ancienne à la plus récente.
 */
data class GameStats(
    val gamesPlayed: Int,
    val roundScores: ValueSummary?,
    val bestRound: DatedScore?,
    val worstRound: DatedScore?,
    val distribution: List<Int>,
    val results: List<GameResult>,
    val order: ScoreOrder,
) {
    val roundsPlayed: Int get() = roundScores?.count ?: 0

    /** Parties terminées où il est premier, seul ou ex æquo. */
    val wins: Int get() = results.count { it.place == 1 }

    val averagePlace: Double? get() = results.map { it.place }.averageOrNull()

    val averageFinalScore: Double? get() = results.map { it.finalScore }.averageOrNull()

    companion object {
        /** À score égal, la meilleure et la pire manche sont les plus anciennes. */
        fun of(
            gamesPlayed: Int,
            rounds: List<DatedScore>,
            bins: RoundBins,
            results: List<GameResult>,
            order: ScoreOrder,
        ): GameStats {
            val scores = rounds.sortedBy { it.playedAt }
            val bestFirst = compareBy<DatedScore, Int>(order.bestFirst()) { it.score }
            return GameStats(
                gamesPlayed = gamesPlayed,
                roundScores = ValueSummary.of(scores.map { it.score }),
                bestRound = scores.minWithOrNull(bestFirst),
                worstRound = scores.maxWithOrNull(bestFirst),
                distribution = bins.count(scores.map { it.score }),
                results = results.sortedBy { it.finishedAt },
                order = order,
            )
        }
    }
}

/** Moyenne, ou null pour une série vide. */
fun List<Int>.averageOrNull(): Double? = takeIf { it.isNotEmpty() }?.average()
