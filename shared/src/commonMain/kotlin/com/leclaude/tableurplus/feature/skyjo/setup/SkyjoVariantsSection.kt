package com.leclaude.tableurplus.feature.skyjo.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariant
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants
import com.leclaude.tableurplus.feature.setup.VariantSwitch
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_variants
import com.leclaude.tableurplus.resources.new_game_variants_counted
import com.leclaude.tableurplus.resources.new_game_variants_reminded
import com.leclaude.tableurplus.resources.variant_gambler_last_turn
import com.leclaude.tableurplus.resources.variant_needs_limit
import com.leclaude.tableurplus.ui.components.ChoiceRow
import com.leclaude.tableurplus.ui.components.SectionTitle
import com.leclaude.tableurplus.ui.format.score
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.Boolean
import kotlin.Unit

/** Variantes : celles que l'appli compte, puis celles à appliquer à la table. */
@Composable
fun SkyjoVariantsSection(
    settings: SkyjoGameSettings,
    onVariants: (SkyjoVariants) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.new_game_variants))
        GroupTitle(Res.string.new_game_variants_counted)
        CountedVariants(settings, onVariants)
        GroupTitle(Res.string.new_game_variants_reminded)
        RemindedVariants(settings.variants, onVariants)
    }
}

@Composable
private fun GroupTitle(text: StringResource) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun CountedVariants(settings: SkyjoGameSettings, onVariants: (SkyjoVariants) -> Unit) {
    val variants = settings.variants
    // Sauvetage et Survie dépendent de la limite de points.
    val hasLimit = settings.pointLimit != null
    Card(shape = RoundedCornerShape(16.dp)) {
        VariantRow(SkyjoVariant.CLOSING_BONUS, variants.closingBonus) {
            onVariants(variants.copy(closingBonus = it))
        }
        HorizontalDivider()
        VariantRow(SkyjoVariant.RESCUE, variants.rescue, hasLimit) { onVariants(variants.copy(rescue = it)) }
        HorizontalDivider()
        VariantRow(SkyjoVariant.MILESTONES, variants.milestoneBonus != null) { on ->
            onVariants(variants.copy(milestoneBonus = if (on) SkyjoVariants.DEFAULT_MILESTONE_BONUS else null))
        }
        variants.milestoneBonus?.let { bonus ->
            ChoiceRow(
                options = SkyjoVariants.MILESTONE_BONUSES.map { it to score(it) },
                selected = bonus,
                onSelect = { onVariants(variants.copy(milestoneBonus = it)) },
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            )
        }
        HorizontalDivider()
        VariantRow(SkyjoVariant.SURVIVAL, variants.survival, hasLimit) { onVariants(variants.copy(survival = it)) }
        HorizontalDivider()
        VariantRow(SkyjoVariant.RESCUE_KIT, variants.rescueKit) { onVariants(variants.copy(rescueKit = it)) }
    }
}

@Composable
private fun RemindedVariants(variants: SkyjoVariants, onVariants: (SkyjoVariants) -> Unit) {
    Card(shape = RoundedCornerShape(16.dp)) {
        VariantRow(SkyjoVariant.IDENTICAL_ROW, variants.identicalRow) {
            onVariants(variants.copy(identicalRow = it))
        }
        HorizontalDivider()
        VariantRow(SkyjoVariant.STRAIGHT, variants.straight) { onVariants(variants.copy(straight = it)) }
        HorizontalDivider()
        VariantRow(SkyjoVariant.GAMBLER, variants.gambler) { onVariants(variants.copy(gambler = it)) }
        if (variants.gambler) {
            VariantSwitch(
                title = stringResource(Res.string.variant_gambler_last_turn),
                description = null,
                checked = variants.gamblerOnLastTurn,
                onChecked = { onVariants(variants.copy(gamblerOnLastTurn = it)) },
            )
        }
        HorizontalDivider()
        VariantRow(SkyjoVariant.DOUBLE_DISCARD, variants.doubleDiscard) {
            onVariants(variants.copy(doubleDiscard = it))
        }
        HorizontalDivider()
        VariantRow(SkyjoVariant.ME_FIRST, variants.meFirst) { onVariants(variants.copy(meFirst = it)) }
    }
}

/** Interrupteur d'une variante ; [available] faux : sans effet dans cette partie, faute de limite de points. */
@Composable
private fun VariantRow(
    variant: SkyjoVariant,
    checked: Boolean,
    available: Boolean = true,
    onChecked: (Boolean) -> Unit,
) {
    VariantSwitch(
        title = stringResource(skyjoVariantTitle(variant)),
        description = stringResource(
            if (available) skyjoVariantDescription(variant) else Res.string.variant_needs_limit,
        ),
        checked = checked && available,
        onChecked = onChecked,
        enabled = available,
    )
}
