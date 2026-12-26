package com.leclaude.tableurplus.feature.skyjo.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.feature.skyjo.setup.SkyjoVariantInfo
import com.leclaude.tableurplus.feature.skyjo.setup.skyjoEndLabel
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_ok
import com.leclaude.tableurplus.resources.new_game_end
import com.leclaude.tableurplus.resources.rules_bonus
import com.leclaude.tableurplus.resources.rules_closing
import com.leclaude.tableurplus.resources.rules_closing_desc
import com.leclaude.tableurplus.resources.rules_last_turn_no
import com.leclaude.tableurplus.resources.rules_last_turn_yes
import com.leclaude.tableurplus.resources.rules_lowest_wins
import com.leclaude.tableurplus.resources.rules_start
import com.leclaude.tableurplus.resources.rules_start_desc
import com.leclaude.tableurplus.resources.rules_title
import com.leclaude.tableurplus.ui.format.score
import org.jetbrains.compose.resources.stringResource
import kotlin.String
import kotlin.Unit

/** Rappel des règles d'une partie : ce qui vaut toujours, puis les variantes actives et leurs réglages. */
@Composable
fun SkyjoRulesDialog(settings: SkyjoGameSettings, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.rules_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RuleItem(stringResource(Res.string.rules_start), stringResource(Res.string.rules_start_desc))
                RuleItem(stringResource(Res.string.rules_closing), stringResource(Res.string.rules_closing_desc))
                RuleItem(stringResource(Res.string.new_game_end), endDescription(settings))
                SkyjoVariantInfo.active(settings).forEach { info ->
                    RuleItem(stringResource(info.title), description(info, settings))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_ok)) } },
    )
}

@Composable
private fun RuleItem(title: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun endDescription(settings: SkyjoGameSettings): String {
    val label = skyjoEndLabel(settings.end).replaceFirstChar(Char::uppercase)
    return "$label. " + stringResource(Res.string.rules_lowest_wins)
}

@Composable
private fun description(info: SkyjoVariantInfo, settings: SkyjoGameSettings): String {
    val variants = settings.variants
    val details = when (info) {
        SkyjoVariantInfo.MILESTONES -> variants.milestoneBonus?.let {
            stringResource(Res.string.rules_bonus, score(it))
        }

        SkyjoVariantInfo.GAMBLER -> stringResource(
            if (variants.gamblerOnLastTurn) Res.string.rules_last_turn_yes else Res.string.rules_last_turn_no,
        )

        else -> null
    }
    return listOfNotNull(stringResource(info.description), details).joinToString(" ")
}
