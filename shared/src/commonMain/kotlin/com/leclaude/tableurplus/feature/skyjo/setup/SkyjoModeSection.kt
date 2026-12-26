package com.leclaude.tableurplus.feature.skyjo.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.mode_classic_desc
import com.leclaude.tableurplus.resources.mode_custom_desc
import com.leclaude.tableurplus.resources.mode_skyjobar_desc
import com.leclaude.tableurplus.resources.mode_survival_desc
import com.leclaude.tableurplus.resources.new_game_mode
import com.leclaude.tableurplus.ui.components.ChoiceRow
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import kotlin.Unit

/** Modes prêts à jouer ; « Personnalisé », sans mode choisi, dès qu'un réglage s'en écarte. */
@Composable
fun SkyjoModeSection(
    settings: SkyjoGameSettings,
    onSettings: (SkyjoGameSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mode = SkyjoGameMode.of(settings)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(Res.string.new_game_mode), style = MaterialTheme.typography.titleMedium)
        ChoiceRow(
            options = SkyjoGameMode.entries.map { it to skyjoModeName(it) },
            selected = mode,
            onSelect = { onSettings(it.settings) },
        )
        Text(
            text = stringResource(
                when (mode) {
                    SkyjoGameMode.CLASSIC -> Res.string.mode_classic_desc
                    SkyjoGameMode.SKYJOBAR -> Res.string.mode_skyjobar_desc
                    SkyjoGameMode.SURVIVAL -> Res.string.mode_survival_desc
                    null -> Res.string.mode_custom_desc
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
