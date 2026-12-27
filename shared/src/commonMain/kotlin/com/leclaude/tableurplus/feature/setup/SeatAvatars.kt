package com.leclaude.tableurplus.feature.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_dealer_button
import com.leclaude.tableurplus.ui.components.DealerIcon
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import org.jetbrains.compose.resources.stringResource
import kotlin.Unit
import kotlin.collections.List

/**
 * Joueurs dans l'ordre de la table. En toucher un le désigne comme premier donneur ([onDealer]) : l'icône de
 * cartes le marque, et un contour pointillé invite à le choisir. Dans un jeu sans donneur, [onDealer] est null et
 * les pastilles ne se touchent pas. Au-delà de [ONE_ROW] joueurs, sur deux rangées.
 */
@Composable
internal fun SeatAvatars(seats: List<SeatedPlayer>, onDealer: ((PlayerId) -> Unit)?) {
    val toChoose = onDealer != null && seats.none { it.isDealer }
    val perRow = if (seats.size <= ONE_ROW) seats.size.coerceAtLeast(1) else (seats.size + 1) / 2
    Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        seats.chunked(perRow).forEach { row ->
            Row {
                row.forEach { SeatAvatar(it, onDealer, toChoose, Modifier.weight(1f)) }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SeatAvatar(seat: SeatedPlayer, onDealer: ((PlayerId) -> Unit)?, toChoose: Boolean, modifier: Modifier) {
    val name = seat.player.name
    val choice = if (onDealer == null) {
        Modifier
    } else {
        val description = stringResource(Res.string.new_game_dealer_button, name)
        Modifier
            .selectable(selected = seat.isDealer, role = Role.RadioButton, onClick = { onDealer(seat.player.id) })
            .semantics { contentDescription = description }
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .then(choice)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val ring = if (toChoose) Modifier.dashedRing(MaterialTheme.colorScheme.secondary) else Modifier
        Box(modifier = Modifier.size(56.dp).then(ring)) {
            PlayerAvatar(name, seat.colorIndex, Modifier.align(Alignment.Center), size = 52.dp)
            if (seat.isDealer) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(26.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { DealerIcon(selected = true, Modifier.size(20.dp)) }
            }
        }
        Text(
            text = name,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

/** Contour pointillé autour d'une pastille à toucher. */
private fun Modifier.dashedRing(color: Color) = drawBehind {
    val dash = 5.dp.toPx()
    drawCircle(
        color = color,
        radius = size.minDimension / 2 + 1.dp.toPx(),
        style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
    )
}

private const val ONE_ROW = 5
