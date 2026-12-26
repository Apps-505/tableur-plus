package com.leclaude.tableurplus.feature.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_players_title
import com.leclaude.tableurplus.ui.components.SectionTitle
import org.jetbrains.compose.resources.stringResource
import kotlin.String

/** Titre de la liste des joueurs à table, avec son mode d'emploi. */
@Composable
internal fun PlayersIntro(hint: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(stringResource(Res.string.new_game_players_title))
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
