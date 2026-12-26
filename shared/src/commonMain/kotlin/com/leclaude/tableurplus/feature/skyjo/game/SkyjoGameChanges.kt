package com.leclaude.tableurplus.feature.skyjo.game

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.GameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.rules.GameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SetupChange
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.feature.skyjo.setup.endLabel
import com.leclaude.tableurplus.feature.skyjo.setup.variantsLabel
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.change_arrival
import com.leclaude.tableurplus.resources.change_departure
import com.leclaude.tableurplus.resources.change_end
import com.leclaude.tableurplus.resources.change_seating
import com.leclaude.tableurplus.resources.change_variants
import com.leclaude.tableurplus.resources.change_variants_none
import com.leclaude.tableurplus.ui.format.score
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map

/** Changement de paramètres décidé avant la manche [beforeRound]. */
data class ChangeRow(val beforeRound: Int, val items: List<ChangeItem>)

/** Un élément d'un changement de paramètres, dans l'ordre d'affichage. */
sealed interface ChangeItem {
    data class End(val from: GameEnd, val to: GameEnd) : ChangeItem

    data class Arrival(val name: String, val score: Int) : ChangeItem

    data class Departure(val name: String) : ChangeItem

    /** Ordre autour de la table modifié pour les joueurs restés. */
    data object Seating : ChangeItem

    /** Variantes en vigueur après le changement. */
    data class NewVariants(val settings: SkyjoGameSettings) : ChangeItem
}

/** Décrit chaque changement de paramètres par rapport à ceux qui le précèdent. */
object GameChangesMapper {

    fun map(game: SkyjoSavedGame, names: Map<PlayerId, String>): List<ChangeRow> {
        val changes = game.progress.changes
        val before = listOf(game.setup) + changes.map { it.setup }
        return changes.zip(before) { change, previous -> ChangeRow(change.beforeRound, items(previous, change, names)) }
    }

    private fun items(previous: GameSetup, change: SetupChange, names: Map<PlayerId, String>): List<ChangeItem> {
        val next = change.setup
        val stayed = previous.players.filter { it in next.players }
        return buildList {
            if (next.settings.end != previous.settings.end) {
                add(ChangeItem.End(previous.settings.end, next.settings.end))
            }
            change.arrivals.forEach { (player, score) -> add(ChangeItem.Arrival(names[player].orEmpty(), score)) }
            (previous.players - next.players.toSet()).forEach { add(ChangeItem.Departure(names[it].orEmpty())) }
            if (next.players.filter { it in stayed } != stayed) add(ChangeItem.Seating)
            if (next.settings.variants != previous.settings.variants) add(ChangeItem.NewVariants(next.settings))
        }
    }
}

/** Ce qui change, en quelques mots, pour le tableau des manches. */
@Composable
internal fun changeText(item: ChangeItem): String = when (item) {
    is ChangeItem.End -> stringResource(Res.string.change_end, endLabel(item.from), endLabel(item.to))

    is ChangeItem.Arrival -> stringResource(Res.string.change_arrival, item.name, score(item.score))

    is ChangeItem.Departure -> stringResource(Res.string.change_departure, item.name)

    ChangeItem.Seating -> stringResource(Res.string.change_seating)

    is ChangeItem.NewVariants -> variantsLabel(item.settings)
        ?.let { stringResource(Res.string.change_variants, it) }
        ?: stringResource(Res.string.change_variants_none)
}
