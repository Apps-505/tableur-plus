package com.leclaude.tableurplus.feature.papayoo.round

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooBetOutcome
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.entry_accept_suggestion
import com.leclaude.tableurplus.resources.entry_bet_lost
import com.leclaude.tableurplus.resources.entry_bet_won
import com.leclaude.tableurplus.resources.entry_exact_score
import com.leclaude.tableurplus.resources.entry_grand_slam
import com.leclaude.tableurplus.resources.entry_payoo_one_bonus
import com.leclaude.tableurplus.resources.entry_points_label
import com.leclaude.tableurplus.resources.entry_result_label
import com.leclaude.tableurplus.resources.entry_revenge_points
import com.leclaude.tableurplus.resources.entry_suggestion_to_accept
import com.leclaude.tableurplus.resources.ic_check
import com.leclaude.tableurplus.ui.components.ChainedNumberField
import com.leclaude.tableurplus.ui.components.NumberFieldChain
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import com.leclaude.tableurplus.ui.components.rememberNumberFieldChain
import com.leclaude.tableurplus.ui.format.signed
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Détail du résultat d'un joueur : pari, bonus du Payoo 1, Grand Chelem, vengeance, Score exact. */
@Composable
internal fun papayooPlayerNote(entry: PapayooRoundEntryUi, player: PlayerId): String {
    val score = entry.evaluation.score ?: return ""
    val result = score.players.getValue(player)
    return buildList {
        if (score.grandSlam == player) add(stringResource(Res.string.entry_grand_slam))
        when (val bet = result.bet) {
            is PapayooBetOutcome.Won -> add(stringResource(Res.string.entry_bet_won, bet.announced))
            is PapayooBetOutcome.Lost -> add(stringResource(Res.string.entry_bet_lost, bet.announced, bet.penalty))
            null -> Unit
        }
        if (result.payooOneBonus != 0) add(stringResource(Res.string.entry_payoo_one_bonus))
        if (result.revengePoints != 0) add(stringResource(Res.string.entry_revenge_points, result.revengePoints))
        entry.halvings[player]?.let { add(stringResource(Res.string.entry_exact_score, it.from, it.to)) }
    }.joinToString(" · ")
}

@Composable
internal fun PapayooTotalsCard(entry: PapayooRoundEntryUi, onTotal: (PlayerId, String) -> Unit) {
    val chain = rememberNumberFieldChain(entry.seats.map { it.id })
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(Res.string.entry_points_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(Res.string.entry_result_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            entry.seats.forEach { seat ->
                Row(
                    modifier = Modifier.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PlayerAvatar(seat.name, seat.colorIndex)
                    val suggestion = entry.evaluation.suggestions[seat.id]
                    Column(modifier = Modifier.weight(1f)) {
                        PlayerName(seat.name, MaterialTheme.typography.titleSmall)
                        PlayerNote(entry, seat.id, suggested = suggestion != null)
                    }
                    TotalField(
                        chain = chain,
                        player = seat.id,
                        name = seat.name,
                        value = entry.form.totals[seat.id].orEmpty(),
                        suggestion = suggestion,
                        onValue = { onTotal(seat.id, it) },
                    )
                    if (suggestion == null) {
                        PapayooResultText(entry, seat.id)
                    } else {
                        AcceptButton(seat.name, suggestion, onAccept = { onTotal(seat.id, suggestion.toString()) })
                    }
                }
            }
        }
    }
}

/** Sous le nom : « Score à valider » si le score n'est que proposé, sinon le détail du résultat. */
@Composable
private fun PlayerNote(entry: PapayooRoundEntryUi, player: PlayerId, suggested: Boolean) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = if (suggested) {
            stringResource(Res.string.entry_suggestion_to_accept)
        } else {
            papayooPlayerNote(
                entry,
                player,
            )
        },
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (suggested) FontWeight.SemiBold else null,
        color = if (suggested) colors.secondary else colors.onSurfaceVariant,
    )
}

/** Points d'un joueur ; [suggestion] s'affiche dans la case vide, en pointillé : un appui ou Entrée la valide. */
@Composable
private fun TotalField(
    chain: NumberFieldChain,
    player: PlayerId,
    name: String,
    value: String,
    suggestion: Int?,
    onValue: (String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    // Case en cours de saisie : on laisse taper, sans valider la proposition.
    val proposed = suggestion != null && !focused
    Box {
        ChainedNumberField(
            chain = chain,
            fieldKey = player,
            value = value,
            onValue = onValue,
            onEnter = { if (value.isEmpty() && suggestion != null) onValue(suggestion.toString()) },
            // Toujours présent, même vide : ajouté après coup, le texte proposé resterait invisible.
            placeholder = { Text(suggestion?.toString().orEmpty()) },
            colors = if (proposed) proposedColors() else OutlinedTextFieldDefaults.colors(),
            modifier = Modifier
                .width(FIELD_WIDTH.dp)
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = name },
        )
        if (proposed) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(OutlinedTextFieldDefaults.shape)
                    .dashedBorder(MaterialTheme.colorScheme.primary)
                    .clickable {
                        focusManager.clearFocus()
                        onValue(suggestion.toString())
                    }
                    // Même action que le bouton ✓ voisin, seul lu par TalkBack.
                    .clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun proposedColors() = OutlinedTextFieldDefaults.colors(
    unfocusedBorderColor = Color.Transparent,
    unfocusedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = PROPOSED_ALPHA),
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.primary,
)

private fun Modifier.dashedBorder(color: Color) = drawBehind {
    val width = 2.dp.toPx()
    val dash = 5.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
    )
}

/** ✓ à la place du résultat : valide le score proposé. */
@Composable
private fun AcceptButton(name: String, suggestion: Int, onAccept: () -> Unit) {
    val focusManager = LocalFocusManager.current
    FilledIconButton(
        onClick = {
            focusManager.clearFocus()
            onAccept()
        },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.width(RESULT_WIDTH.dp),
    ) {
        Icon(
            painterResource(Res.drawable.ic_check),
            contentDescription = stringResource(Res.string.entry_accept_suggestion, name, suggestion),
        )
    }
}

@Composable
internal fun PapayooResultText(entry: PapayooRoundEntryUi, player: PlayerId) {
    Text(
        text = entry.evaluation.score?.totalOf(player)?.let(::signedResult).orEmpty(),
        style = ScoreTextStyle.copy(fontSize = 17.sp),
        textAlign = TextAlign.End,
        modifier = Modifier.width(RESULT_WIDTH.dp),
    )
}

private fun signedResult(value: Int): String = if (value < 0) signed(value) else value.toString()

private const val FIELD_WIDTH = 76
private const val RESULT_WIDTH = 48
private const val PROPOSED_ALPHA = 0.5f
