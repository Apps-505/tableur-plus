package com.leclaude.tableurplus.feature.papayoo.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_revenge_pending
import com.leclaude.tableurplus.resources.game_revenge_taken
import com.leclaude.tableurplus.resources.game_revenges
import com.leclaude.tableurplus.resources.icon_crossed_swords
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import com.leclaude.tableurplus.ui.format.signed
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Épées croisées, signe de la variante « Vengeance ». */
@Composable
internal fun PapayooRevengeIcon(size: Dp) {
    Image(painterResource(Res.drawable.icon_crossed_swords), contentDescription = null, Modifier.size(size))
}

/** Vengeances en attente : qui peut se venger de qui, et les points que cela coûterait. */
@Composable
internal fun PapayooRevengesCard(revenges: List<PapayooRevengeRow>, players: List<String>) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.game_revenges), style = MaterialTheme.typography.titleMedium)
            revenges.forEach { PendingRevenge(it, players) }
        }
    }
}

@Composable
private fun PendingRevenge(revenge: PapayooRevengeRow, players: List<String>) {
    val avenger = players[revenge.avenger]
    val culprit = players[revenge.culprit]
    val description = stringResource(Res.string.game_revenge_pending, avenger, culprit, revenge.points)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            PlayerAvatar(avenger, revenge.avenger, size = 28.dp)
            PlayerName(avenger, MaterialTheme.typography.titleSmall, Modifier.weight(1f, fill = false))
            PapayooRevengeIcon(18.dp)
            PlayerAvatar(culprit, revenge.culprit, size = 28.dp)
            PlayerName(culprit, MaterialTheme.typography.titleSmall, Modifier.weight(1f, fill = false))
        }
        Text(
            signed(revenge.points),
            style = ScoreTextStyle.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize),
        )
    }
}

/** Sous une manche du tableau : la vengeance qui explique le score. */
@Composable
internal fun PapayooRevengeLine(revenge: PapayooRevengeRow, players: List<String>) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(start = 40.dp, bottom = 6.dp),
    ) {
        PapayooRevengeIcon(14.dp)
        Text(
            text = stringResource(
                Res.string.game_revenge_taken,
                players[revenge.avenger],
                players[revenge.culprit],
                revenge.points,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}
