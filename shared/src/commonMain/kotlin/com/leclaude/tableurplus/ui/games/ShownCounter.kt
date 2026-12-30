package com.leclaude.tableurplus.ui.games

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.games.SavedGame
import com.leclaude.tableurplus.domain.model.GameType
import com.leclaude.tableurplus.domain.model.PlayedGame

/** Un compteur, tel que ses parties le montrent. */
data class ShownCounter(val id: Long, val name: String, val icon: String) : ShownGame {
    override val playable get() = PlayableGame.COUNTER
    override val played get() = PlayedGame(GameType.COUNTER, counter = id)
    override val key get() = "${PlayableGame.COUNTER.key}-$id"

    @Composable
    override fun title(): String = name

    companion object {
        fun of(counter: Counter) = ShownCounter(counter.id, counter.name, counter.icon)
    }
}

/** Jeux à proposer pour un choix : ceux qui ont leurs écrans, puis chaque compteur qui a une partie. */
object ShownGames {
    fun of(games: List<SavedGame>): List<ShownGame> = PlayableGame.entries.flatMap { game ->
        when (game) {
            PlayableGame.PAPAYOO, PlayableGame.SKYJO, PlayableGame.SKULL_KING -> listOf(game)
            PlayableGame.COUNTER -> counters(games).map { ShownCounter.of(it.first().game.counter) }
        }
    }

    /** Parties de chaque compteur, le dernier utilisé en premier. */
    fun counters(games: List<SavedGame>): List<List<SavedGame.Counter>> = games
        .filterIsInstance<SavedGame.Counter>()
        .groupBy { it.played }
        .values
        .sortedByDescending { all -> all.maxOf { it.lastActivityAt } }
}
