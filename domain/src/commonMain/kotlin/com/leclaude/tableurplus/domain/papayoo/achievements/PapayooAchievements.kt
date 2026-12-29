package com.leclaude.tableurplus.domain.papayoo.achievements

import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.domain.achievements.GameCourse
import com.leclaude.tableurplus.domain.achievements.RoundStanding
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooBetOutcome
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDeck
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRanking
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooSavedGame

/** Succès du Papayoo (docs/REGLES.md, § 7 « Succès »). */
object PapayooAchievements {

    /** Manches sans aucun point dans une partie. */
    const val EMPTY_ROUNDS = 3

    /** Papayoos ramassés dans une partie. */
    const val PAPAYOOS_TAKEN = 3

    /** Plus petit pari qui compte. */
    const val MIN_BET = 20

    /** Papayoos rendus dans une partie. */
    const val PAPAYOOS_RETURNED = 2

    fun course(game: PapayooSavedGame) = GameCourse(
        rounds = game.progress.rounds.map { round ->
            RoundStanding(
                played = round.rules.players,
                places = PapayooRanking.of(round.totalsAfter).associate { it.player to it.place },
                inherited = round.record.inherited,
            )
        },
        totals = game.progress.totals,
    )

    /** Succès mérités par [player] aux manches jouées dans [game], sans celles reprises d'une autre partie. */
    fun of(player: PlayerId, game: PapayooSavedGame): Set<Achievement> {
        val rounds = game.progress.rounds.filter { player in it.rules.players && !it.record.inherited }
        val scores = rounds.map { it.score.players.getValue(player) }
        val taken = rounds.count { it.record.input.papayooHolder == player }
        val returned = rounds.mapNotNull { it.score.revenge?.revenge }
            .filter { it.avenger == player }.sumOf { it.papayoos }
        val bets = scores.mapNotNull { it.bet as? PapayooBetOutcome.Won }
        return setOfNotNull(
            Achievement.SWEEP.takeIf { scores.any { it.trickPoints == PapayooDeck.ROUND_TOTAL } },
            Achievement.CLEAN_HANDS.takeIf { scores.count { it.trickPoints == 0 } >= EMPTY_ROUNDS },
            Achievement.SOFT_TOUCH.takeIf { taken >= PAPAYOOS_TAKEN },
            Achievement.VISIONARY.takeIf { bets.any { it.announced >= MIN_BET } },
            Achievement.TIT_FOR_TAT.takeIf { returned >= PAPAYOOS_RETURNED },
        )
    }
}
