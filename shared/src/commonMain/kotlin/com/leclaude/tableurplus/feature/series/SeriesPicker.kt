package com.leclaude.tableurplus.feature.series

import androidx.compose.runtime.key
import com.leclaude.tableurplus.domain.model.PlayedGame
import com.leclaude.tableurplus.domain.model.PlayerNames
import com.leclaude.tableurplus.domain.series.Series
import com.leclaude.tableurplus.domain.series.SeriesChoice
import kotlinx.coroutines.flow.map

/** Série proposée au choix, avec son nombre de parties ; [id] null : nouvelle, créée une fois le choix validé. */
data class SeriesOptionUi(val id: Long?, val name: String, val games: Int, val checked: Boolean)

/** Gestes du choix des séries ; [onCreate] reçoit le nom de la nouvelle. */
data class SeriesPanelActions(val onToggle: (SeriesOptionUi) -> Unit = {}, val onCreate: (String) -> Unit = {})

/** Choix des séries d'une partie : plusieurs séries, ou aucune (docs/REGLES.md, § 9). */
object SeriesPicker {
    /** Les séries du jeu, la dernière jouée en premier, puis les nouvelles. */
    fun options(series: List<Series>, game: PlayedGame, choice: SeriesChoice): List<SeriesOptionUi> = series
        .filter { it.game == game }
        .sortedByDescending { it.gameIds.maxOrNull() ?: 0 }
        .map { SeriesOptionUi(it.id, it.name, it.gameIds.size, checked = it.id in choice.existing) } +
        choice.created.map { SeriesOptionUi(id = null, name = it, games = 0, checked = true) }

    /** Coche ou décoche une série ; une nouvelle série décochée n'est plus proposée. */
    fun toggle(choice: SeriesChoice, option: SeriesOptionUi): SeriesChoice {
        val id = option.id
        return when {
            id == null -> choice.copy(created = choice.created - option.name)
            id in choice.existing -> choice.copy(existing = choice.existing - id)
            else -> choice.copy(existing = choice.existing + id)
        }
    }

    /** Ajoute une nouvelle série ; un nom déjà pris coche la série qui le porte. */
    fun create(choice: SeriesChoice, name: String, series: List<Series>, game: PlayedGame): SeriesChoice {
        val cleaned = PlayerNames.clean(name)
        val key = PlayerNames.key(cleaned)
        val known = series.firstOrNull { it.game == game && PlayerNames.key(it.name) == key }
        return when {
            known != null -> choice.copy(existing = choice.existing + known.id)
            cleaned.isEmpty() || choice.created.any { PlayerNames.key(it) == key } -> choice
            else -> choice.copy(created = choice.created + cleaned)
        }
    }

    /** Séries de la partie [gameId]. */
    fun current(series: List<Series>, gameId: Long) =
        SeriesChoice(existing = series.filter { gameId in it.gameIds }.map { it.id }.toSet())
}
