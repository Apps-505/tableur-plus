package com.leclaude.tableurplus.testing

import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.counter.rules.CounterRoundRecord
import com.leclaude.tableurplus.domain.counter.rules.CounterSavedGame
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.testing.SampleGames.ids

/** Compteurs et parties d'exemple, avec les joueurs de [SampleGames]. */
object CounterGames {
    val belote = Counter(1, "Belote", "four_leaf_clover", ScoreOrder.HIGHEST_WINS, CounterEnd.Target(1000))

    val golf = Counter(2, "Golf", "fox", ScoreOrder.LOWEST_WINS, CounterEnd.RoundCount(3))

    /** Scores dans l'ordre des joueurs. */
    fun round(vararg scores: Int): Map<PlayerId, Int> = ids.zip(scores.toList()).toMap()

    fun game(vararg rounds: Map<PlayerId, Int>, counter: Counter = belote, playerCount: Int = 3) = CounterSavedGame(
        id = 1,
        createdAt = 1_766_200_000_000,
        counter = counter,
        players = ids.take(playerCount),
        end = counter.end,
        records = rounds.map { CounterRoundRecord(it) },
        finish = null,
    )
}
