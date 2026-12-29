package com.leclaude.tableurplus.domain.skyjo.achievements

import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.domain.achievements.GameCourse
import com.leclaude.tableurplus.domain.achievements.RoundStanding
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoAdjustment
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoClosing
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoProgressRound
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRanking
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame

/** Succès du Skyjo (docs/REGLES.md, § 7 « Succès »). */
object SkyjoAchievements {

    /** Fermetures réussies dans une partie. */
    const val CLOSINGS = 2

    /** Plus petit score retenu d'une fermeture ratée qui compte. */
    const val MISSED_CLOSING = 40

    fun course(game: SkyjoSavedGame): GameCourse {
        val rounds = game.progress.rounds
        return GameCourse(
            rounds = rounds.mapIndexed { index, round ->
                RoundStanding(
                    played = round.rules.players,
                    places = SkyjoRanking.of(round.totalsAfter, eliminations(rounds.take(index + 1)))
                        .associate { it.player to it.place },
                    inherited = round.record.inherited,
                )
            },
            totals = game.progress.totals,
        )
    }

    /** Manche de sortie des joueurs éliminés après la dernière de [rounds] : un joueur revenu en jeu n'y est plus. */
    private fun eliminations(rounds: List<SkyjoProgressRound>): Map<PlayerId, Int> {
        val stillIn = rounds.last().results.filterValues { !it.eliminated }.keys
        return rounds
            .flatMap { round -> round.results.filterValues { it.eliminated }.keys.map { it to round.number } }
            .toMap() - stillIn
    }

    /** Succès mérités par [player] aux manches jouées dans [game], sans celles reprises d'une autre partie. */
    fun of(player: PlayerId, game: SkyjoSavedGame): Set<Achievement> {
        val results = game.progress.rounds.filterNot { it.record.inherited }.mapNotNull { it.results[player] }
        val missed = results.filter { it.closing == SkyjoClosing.FAILURE }
        return setOfNotNull(
            Achievement.COLD_BLOOD.takeIf { results.any { it.cards < 0 } },
            Achievement.DOUBLE_LOCK.takeIf { results.count { it.closing == SkyjoClosing.SUCCESS } >= CLOSINGS },
            Achievement.ANALYST.takeIf { missed.any { it.score >= MISSED_CLOSING } },
            Achievement.SNIPER.takeIf { results.any { it.adjustment == SkyjoAdjustment.RESCUE } },
        )
    }
}
