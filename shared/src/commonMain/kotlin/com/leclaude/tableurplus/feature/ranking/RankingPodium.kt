package com.leclaude.tableurplus.feature.ranking

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.stats.RankingSort
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.home_rank
import com.leclaude.tableurplus.resources.wins_count
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.components.PlayerName
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Unit

/** Les trois premières places, le premier au milieu. Toucher une icône ouvre les statistiques du joueur. */
@Composable
internal fun RankingPodium(steps: List<PodiumStepUi>, sort: RankingSort, onOpenPlayer: (PlayerId) -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .padding(start = 14.dp, end = 14.dp, top = 14.dp)
                .semantics { isTraversalGroup = true },
            verticalAlignment = Alignment.Bottom,
        ) {
            val margin = (STEPS - steps.size) / 2f
            if (margin > 0) Spacer(Modifier.weight(margin))
            // Deuxième, premier, troisième ; un lecteur d'écran les lit dans l'ordre des places.
            steps.sortedBy { DisplayOrder.indexOf(it.place) }.forEach {
                Step(it, sort, onOpenPlayer, Modifier.weight(1f).semantics { traversalIndex = it.place.toFloat() })
            }
            if (margin > 0) Spacer(Modifier.weight(margin))
        }
    }
}

/** Une marche ; les ex æquo la partagent. */
@Composable
private fun Step(step: PodiumStepUi, sort: RankingSort, onOpenPlayer: (PlayerId) -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .padding(horizontal = 3.dp)
            .semantics { isTraversalGroup = true },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        step.players.firstOrNull()?.let { first ->
            val score = mainScore(first, sort)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                step.players.forEach {
                    StepPlayer(it, avatarSize(step), score, onOpen = { onOpenPlayer(it.player.id) })
                }
            }
            // Déjà lus avec les icônes.
            Column(
                modifier = Modifier.padding(top = 2.dp).clearAndSetSemantics {},
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                step.players.forEach { PlayerName(it.player.name, MaterialTheme.typography.titleSmall) }
                Text(
                    text = score,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .height(stepHeight(step.place))
                .background(colors.primaryContainer, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = step.place.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun StepPlayer(ranked: RankedPlayerUi, size: Dp, score: String, onOpen: () -> Unit) {
    val player = ranked.player
    val description = listOf(player.name, stringResource(Res.string.home_rank, ranked.place), score).joinToString(", ")
    Box(
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onOpen)
            .semantics { contentDescription = description },
    ) {
        PlayerAvatar(player.name, player.colorIndex, size = size, icon = player.icon, winner = ranked.place == 1)
    }
}

/** « 38 % » ou « 9 victoires », selon le tri. */
@Composable
private fun mainScore(ranked: RankedPlayerUi, sort: RankingSort): String = when (sort) {
    RankingSort.SHARE -> winShare(ranked.record)
    RankingSort.WINS -> pluralStringResource(Res.plurals.wins_count, ranked.record.wins, ranked.record.wins)
}

private fun avatarSize(step: PodiumStepUi): Dp = when {
    step.players.size > 1 -> 40.dp
    step.place == 1 -> 60.dp
    else -> 48.dp
}

private fun stepHeight(place: Int): Dp = when (place) {
    1 -> 64.dp
    2 -> 44.dp
    else -> 30.dp
}

private const val STEPS = 3
private val DisplayOrder = listOf(2, 1, 3)
