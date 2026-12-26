package com.leclaude.tableurplus.feature.skyjo.game

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSavedGame
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSetupChange
import com.leclaude.tableurplus.feature.skyjo.setup.skyjoEndLabel
import com.leclaude.tableurplus.feature.skyjo.setup.skyjoVariantsLabel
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
data class SkyjoChangeRow(val beforeRound: Int, val items: List<SkyjoChangeItem>)

/** Un élément d'un changement de paramètres, dans l'ordre d'affichage. */
sealed interface SkyjoChangeItem {
    data class End(val from: SkyjoGameEnd, val to: SkyjoGameEnd) : SkyjoChangeItem

    data class Arrival(val name: String, val score: Int) : SkyjoChangeItem

    data class Departure(val name: String) : SkyjoChangeItem

    /** Ordre autour de la table modifié pour les joueurs restés. */
    data object Seating : SkyjoChangeItem

    /** Variantes en vigueur après le changement. */
    data class NewVariants(val settings: SkyjoGameSettings) : SkyjoChangeItem
}

/** Décrit chaque changement de paramètres par rapport à ceux qui le précèdent. */
object SkyjoGameChangesMapper {

    fun map(game: SkyjoSavedGame, names: Map<PlayerId, String>): List<SkyjoChangeRow> {
        val changes = game.progress.changes
        val before = listOf(game.setup) + changes.map { it.setup }
        return changes.zip(before) { change, previous ->
            SkyjoChangeRow(change.beforeRound, items(previous, change, names))
        }
    }

    private fun items(
        previous: SkyjoGameSetup,
        change: SkyjoSetupChange,
        names: Map<PlayerId, String>,
    ): List<SkyjoChangeItem> {
        val next = change.setup
        val stayed = previous.players.filter { it in next.players }
        return buildList {
            if (next.settings.end != previous.settings.end) {
                add(SkyjoChangeItem.End(previous.settings.end, next.settings.end))
            }
            change.arrivals.forEach { (player, score) -> add(SkyjoChangeItem.Arrival(names[player].orEmpty(), score)) }
            (previous.players - next.players.toSet()).forEach { add(SkyjoChangeItem.Departure(names[it].orEmpty())) }
            if (next.players.filter { it in stayed } != stayed) add(SkyjoChangeItem.Seating)
            if (next.settings.variants != previous.settings.variants) add(SkyjoChangeItem.NewVariants(next.settings))
        }
    }
}

/** Ce qui change, en quelques mots, pour le tableau des manches. */
@Composable
internal fun skyjoChangeText(item: SkyjoChangeItem): String = when (item) {
    is SkyjoChangeItem.End -> stringResource(Res.string.change_end, skyjoEndLabel(item.from), skyjoEndLabel(item.to))

    is SkyjoChangeItem.Arrival -> stringResource(Res.string.change_arrival, item.name, score(item.score))

    is SkyjoChangeItem.Departure -> stringResource(Res.string.change_departure, item.name)

    SkyjoChangeItem.Seating -> stringResource(Res.string.change_seating)

    is SkyjoChangeItem.NewVariants -> skyjoVariantsLabel(item.settings)
        ?.let { stringResource(Res.string.change_variants, it) }
        ?: stringResource(Res.string.change_variants_none)
}
