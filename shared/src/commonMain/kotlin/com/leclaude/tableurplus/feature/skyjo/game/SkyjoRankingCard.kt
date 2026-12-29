package com.leclaude.tableurplus.feature.skyjo.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.feature.achievements.AchievementBadges
import com.leclaude.tableurplus.feature.achievements.EarnedAchievementUi
import com.leclaude.tableurplus.feature.game.RankingLine
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_eliminated
import com.leclaude.tableurplus.resources.game_kit_description
import com.leclaude.tableurplus.resources.game_kit_used
import com.leclaude.tableurplus.resources.icon_adhesive_bandage
import com.leclaude.tableurplus.resources.variant_rescue_kit
import com.leclaude.tableurplus.ui.components.ScoreBar
import com.leclaude.tableurplus.ui.components.playerColor
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Boolean
import kotlin.String
import kotlin.Unit

/** Classement, avec les succès [earned] ; le détenteur d'un kit de secours y note qu'il l'a utilisé. */
@Composable
internal fun SkyjoRankingCard(
    game: SkyjoGameUi,
    onKitUsed: (PlayerId, Boolean) -> Unit,
    earned: List<EarnedAchievementUi>,
) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
            game.ranking.forEachIndexed { index, row ->
                if (index > 0) HorizontalDivider()
                RankingLine(
                    place = row.place,
                    name = row.name,
                    colorIndex = row.colorIndex,
                    lastRound = row.lastRound,
                    total = row.total,
                    winner = game.finished && row.place == 1,
                    badges = { AchievementBadges(earned, row.playerId) },
                ) { Status(row) }
                row.kitUsed?.let { used -> KitChip(row.name, used, onUsed = { onKitUsed(row.playerId, it) }) }
            }
        }
    }
}

/** Manche de sortie (Survie), ou barre vers la limite de points ; rien dans une partie sans limite. */
@Composable
private fun Status(row: SkyjoGameRankingRow) {
    if (row.eliminatedAt != null) {
        Text(
            text = stringResource(Res.string.game_eliminated, row.eliminatedAt),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    } else if (row.progress != null) {
        ScoreBar(
            progress = row.progress,
            color = playerColor(row.colorIndex),
            track = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .padding(top = 6.dp)
                // Même longueur sur chaque ligne, quelle que soit la largeur des nombres, dès 360 dp.
                .width(BAR_WIDTH.dp),
        )
    }
}

@Composable
private fun KitChip(name: String, used: Boolean, onUsed: (Boolean) -> Unit) {
    val description = stringResource(Res.string.game_kit_description, name)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .padding(start = NAME_START.dp)
            // Zone à toucher de 48 dp, plus haute que la puce.
            .minimumInteractiveComponentSize()
            .toggleable(used, role = Role.Checkbox, onValueChange = onUsed)
            .semantics { contentDescription = description },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Image(
                painterResource(Res.drawable.icon_adhesive_bandage),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(stringResource(Res.string.variant_rescue_kit), style = MaterialTheme.typography.labelMedium)
            Checkbox(checked = used, onCheckedChange = null, modifier = Modifier.padding(start = 6.dp))
            Text(stringResource(Res.string.game_kit_used), style = MaterialTheme.typography.labelMedium)
        }
    }
}

private const val BAR_WIDTH = 112

/** Début du nom dans une ligne du classement : rang, pastille et espaces. */
private const val NAME_START = 76
