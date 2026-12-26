package com.leclaude.tableurplus.feature.skyjo.game

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.skyjo.model.Closing
import com.leclaude.tableurplus.feature.game.ChangeLine
import com.leclaude.tableurplus.feature.game.ResultCell
import com.leclaude.tableurplus.feature.game.RoundsTable
import com.leclaude.tableurplus.feature.game.TableHint
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.legend_closed
import com.leclaude.tableurplus.resources.legend_failed
import com.leclaude.tableurplus.resources.legend_milestone
import com.leclaude.tableurplus.resources.legend_out
import com.leclaude.tableurplus.resources.legend_rescued
import com.leclaude.tableurplus.ui.format.score
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import kotlin.String
import kotlin.Unit
import kotlin.collections.List

/** Tableau des manches ; seule la dernière se touche, pour la corriger. */
@Composable
internal fun SkyjoRoundsCard(game: GameUi, onCorrect: () -> Unit) {
    RoundsTable(
        players = game.players,
        rounds = game.rounds.size,
        onCorrect = onCorrect,
        before = { round ->
            game.changes.firstOrNull { it.beforeRound == round }?.let { change ->
                ChangeLine(round, change.items.map { changeText(it) })
            }
        },
        footer = { legend(game)?.let { TableHint(it) } },
    ) { round, player -> Cell(game.rounds[round - 1].cells[player]) }
}

/** Score retenu, et dessous ce qui s'est passé. */
@Composable
private fun Cell(cell: RoundCell?) {
    ResultCell(cell?.score)
    val marks = cell?.let(::marks).orEmpty()
    if (marks.isNotEmpty()) {
        Text(
            text = marks.joinToString(" "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

private fun marks(cell: RoundCell): List<String> = listOfNotNull(
    when (cell.closing) {
        Closing.SUCCESS -> CLOSED
        Closing.FAILURE -> FAILED
        Closing.NONE -> null
    },
    RESCUED.takeIf { cell.rescued },
    cell.milestoneBonus?.let(::score),
    OUT.takeIf { cell.eliminated },
)

/** Explique les seuls signes présents dans le tableau. */
@Composable
private fun legend(game: GameUi): String? {
    val cells = game.rounds.flatMap { it.cells.filterNotNull() }
    return listOfNotNull(
        stringResource(Res.string.legend_closed, CLOSED).takeIf { cells.any { it.closing == Closing.SUCCESS } },
        stringResource(Res.string.legend_failed, FAILED).takeIf { cells.any { it.closing == Closing.FAILURE } },
        stringResource(Res.string.legend_rescued, RESCUED).takeIf { cells.any { it.rescued } },
        cells.firstNotNullOfOrNull { it.milestoneBonus }
            ?.let { stringResource(Res.string.legend_milestone, score(it)) },
        stringResource(Res.string.legend_out, OUT).takeIf { cells.any { it.eliminated } },
    ).takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

private const val CLOSED = "✓"
private const val FAILED = "✗"
private const val RESCUED = "÷2"
private const val OUT = "K.O."
