package com.leclaude.tableurplus.feature.gamelist

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.feature.papayoo.setup.PapayooVariantTag
import com.leclaude.tableurplus.feature.papayoo.setup.papayooVariantLabel
import com.leclaude.tableurplus.feature.skyjo.setup.skyjoEndLabel
import com.leclaude.tableurplus.feature.skyjo.setup.skyjoVariantsLabel
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_target
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.String
import kotlin.collections.List

/** Fin de partie et variantes, propres à chaque jeu. */
sealed interface GameSettingsUi {
    data class Papayoo(val target: Int, val variants: List<PapayooVariantTag>) : GameSettingsUi

    data class Skyjo(val settings: SkyjoGameSettings) : GameSettingsUi
}

/** Fin de partie : « cible 350 », « limite 100 », « en 5 manches ». */
@Composable
internal fun endText(settings: GameSettingsUi): String = when (settings) {
    is GameSettingsUi.Papayoo -> stringResource(Res.string.game_target, settings.target)
    is GameSettingsUi.Skyjo -> skyjoEndLabel(settings.settings.end)
}

/** Fin de partie et variantes : « Cible 350 · Grand Chelem, Pari ». */
@Composable
internal fun settingsText(settings: GameSettingsUi): String {
    val variants = when (settings) {
        is GameSettingsUi.Papayoo -> settings.variants.map { papayooVariantLabel(it) }.joinToString(", ")
        is GameSettingsUi.Skyjo -> skyjoVariantsLabel(settings.settings).orEmpty()
    }
    val end = endText(settings).replaceFirstChar(Char::uppercase)
    return listOf(end, variants).filter { it.isNotEmpty() }.joinToString(" · ")
}
