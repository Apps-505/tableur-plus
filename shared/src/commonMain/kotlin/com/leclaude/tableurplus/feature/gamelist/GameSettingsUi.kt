package com.leclaude.tableurplus.feature.gamelist

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariant
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.feature.counter.setup.counterEndLabel
import com.leclaude.tableurplus.feature.papayoo.setup.papayooVariantLabel
import com.leclaude.tableurplus.feature.skullking.setup.skullKingVariantsLabel
import com.leclaude.tableurplus.feature.skyjo.setup.skyjoEndLabel
import com.leclaude.tableurplus.feature.skyjo.setup.skyjoVariantsLabel
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.end_rounds
import com.leclaude.tableurplus.resources.game_target
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.String
import kotlin.collections.List

/** Fin de partie et variantes, propres à chaque jeu. */
sealed interface GameSettingsUi {
    data class Papayoo(val target: Int, val variants: List<PapayooVariant>) : GameSettingsUi

    data class Skyjo(val settings: SkyjoGameSettings) : GameSettingsUi

    data class Counter(val end: CounterEnd, val order: ScoreOrder) : GameSettingsUi

    data class SkullKing(val roundCount: Int, val variants: SkullKingVariants) : GameSettingsUi
}

/** Fin de partie : « cible 350 », « limite 100 », « en 5 manches ». */
@Composable
internal fun endText(settings: GameSettingsUi): String = when (settings) {
    is GameSettingsUi.Papayoo -> stringResource(Res.string.game_target, settings.target)
    is GameSettingsUi.Skyjo -> skyjoEndLabel(settings.settings.end)
    is GameSettingsUi.Counter -> counterEndLabel(settings.end, settings.order)
    is GameSettingsUi.SkullKing -> settings.roundCount.let { pluralStringResource(Res.plurals.end_rounds, it, it) }
}

/** Fin de partie et variantes : « Cible 350 · Grand Chelem, Pari ». */
@Composable
internal fun settingsText(settings: GameSettingsUi): String {
    val variants = when (settings) {
        is GameSettingsUi.Papayoo -> settings.variants.map { papayooVariantLabel(it) }.joinToString(", ")
        is GameSettingsUi.Skyjo -> skyjoVariantsLabel(settings.settings).orEmpty()
        is GameSettingsUi.Counter -> ""
        is GameSettingsUi.SkullKing -> skullKingVariantsLabel(settings.variants).orEmpty()
    }
    val end = endText(settings).replaceFirstChar(Char::uppercase)
    return listOf(end, variants).filter { it.isNotEmpty() }.joinToString(" · ")
}
