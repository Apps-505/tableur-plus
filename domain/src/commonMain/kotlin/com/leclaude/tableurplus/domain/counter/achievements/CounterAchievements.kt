package com.leclaude.tableurplus.domain.counter.achievements

import com.leclaude.tableurplus.domain.achievements.GameCourse
import com.leclaude.tableurplus.domain.achievements.RoundStanding
import com.leclaude.tableurplus.domain.counter.rules.CounterRanking
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame

/** Succès d'une partie avec un compteur : seulement les succès communs (docs/REGLES.md, § 7 « Succès »). */
object CounterAchievements {
    fun course(game: CounterSavedGame) = GameCourse(
        rounds = game.progress.rounds.map { round ->
            RoundStanding(
                played = game.players,
                places = CounterRanking.of(round.totalsAfter, game.counter.order).associate { it.player to it.place },
                inherited = round.record.inherited,
            )
        },
        totals = game.progress.totals,
    )
}
