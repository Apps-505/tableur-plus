package com.leclaude.tableurplus.feature.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.change_before_round
import com.leclaude.tableurplus.resources.game_correct_last_round
import com.leclaude.tableurplus.resources.game_last_round_hint
import com.leclaude.tableurplus.resources.game_round_short
import com.leclaude.tableurplus.resources.game_rounds
import com.leclaude.tableurplus.ui.components.SectionTitle
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.String
import kotlin.Unit
import kotlin.collections.List

/**
 * Tableau des manches, une colonne par joueur ; seule la dernière manche se touche, pour la corriger.
 *
 * @param hint explication au-dessus du tableau.
 * @param before contenu placé avant une manche (changement de paramètres).
 * @param after contenu placé sous une manche (explication d'un score).
 * @param footer contenu placé après la dernière manche.
 * @param cell résultat d'une manche (numéro) pour un joueur (index).
 */
@Composable
internal fun RoundsTable(
    players: List<String>,
    rounds: Int,
    onCorrect: () -> Unit,
    hint: String = stringResource(Res.string.game_last_round_hint),
    before: @Composable (round: Int) -> Unit = {},
    after: @Composable (round: Int) -> Unit = {},
    footer: @Composable () -> Unit = {},
    cell: @Composable (round: Int, player: Int) -> Unit,
) {
    val correct = stringResource(Res.string.game_correct_last_round)
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionTitle(stringResource(Res.string.game_rounds))
            TableHint(hint)
            TableRow(label = "", columns = players.size) { index ->
                val style = MaterialTheme.typography.labelMedium
                // À huit joueurs, un nom rétrécit au lieu de passer à la ligne.
                Text(
                    text = players[index].take(NAME_ABBREVIATION),
                    style = style,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 9.sp,
                        maxFontSize = style.fontSize,
                        stepSize = 0.5.sp,
                    ),
                    modifier = Modifier.padding(start = 3.dp),
                )
            }
            for (round in 1..rounds) {
                before(round)
                HorizontalDivider()
                TableRow(
                    label = stringResource(Res.string.game_round_short, round),
                    columns = players.size,
                    modifier = if (round == rounds) {
                        Modifier
                            .clickable(onClickLabel = correct, role = Role.Button, onClick = onCorrect)
                            .heightIn(min = 48.dp)
                    } else {
                        Modifier.heightIn(min = 44.dp)
                    },
                ) { index -> cell(round, index) }
                after(round)
            }
            footer()
        }
    }
}

/** Résultat d'une manche dans le tableau, null si le joueur ne l'a pas jouée. */
@Composable
internal fun ResultCell(result: Int?) {
    Text(text = result?.let(::score) ?: "–", style = ScoreTextStyle.copy(fontSize = 14.sp))
}

/** Explication en petit, au-dessus ou au-dessous du tableau. */
@Composable
internal fun TableHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Changement de paramètres : [items], ce qui change avant la manche [beforeRound]. */
@Composable
internal fun ChangeLine(beforeRound: Int, items: List<String>) {
    HorizontalDivider()
    Text(
        text = stringResource(Res.string.change_before_round, beforeRound) + " : " + items.joinToString(" ; "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.padding(vertical = 6.dp),
    )
}

@Composable
private fun TableRow(label: String, columns: Int, modifier: Modifier = Modifier, cell: @Composable (Int) -> Unit) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(40.dp),
        )
        repeat(columns) { index ->
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) { cell(index) }
        }
    }
}

private const val NAME_ABBREVIATION = 4
