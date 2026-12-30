package com.leclaude.tableurplus.feature.skullking.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.skullking.model.SkullKingGameLimits
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariant
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.feature.setup.VariantSwitch
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_variants
import com.leclaude.tableurplus.resources.variant_loot_two_players
import com.leclaude.tableurplus.ui.components.SectionTitle
import org.jetbrains.compose.resources.stringResource

/** Un interrupteur par variante ; celle qui n'existe pas à [playerCount] joueurs est grisée. */
@Composable
fun SkullKingVariantsSection(
    variants: SkullKingVariants,
    playerCount: Int,
    onVariants: (SkullKingVariants) -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = SkullKingVariant.active(variants)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.new_game_variants))
        Card(shape = RoundedCornerShape(16.dp)) {
            SkullKingVariant.entries.forEachIndexed { index, variant ->
                if (index > 0) HorizontalDivider()
                // Joueurs pas encore choisis : toutes les variantes restent possibles.
                val offered = playerCount !in SkullKingGameLimits.PLAYERS || variant.isOffered(playerCount)
                VariantSwitch(
                    title = stringResource(skullKingVariantTitle(variant)),
                    description = stringResource(
                        if (offered) skullKingVariantDescription(variant) else Res.string.variant_loot_two_players,
                    ),
                    checked = offered && variant in active,
                    onChecked = { onVariants(variants.with(variant, it)) },
                    enabled = offered,
                )
            }
        }
    }
}

private fun SkullKingVariants.with(variant: SkullKingVariant, active: Boolean) = when (variant) {
    SkullKingVariant.KEPT_BONUS -> copy(keptBonus = active)
    SkullKingVariant.KRAKEN -> copy(kraken = active)
    SkullKingVariant.WHITE_WHALE -> copy(whiteWhale = active)
    SkullKingVariant.LOOT -> copy(loot = active)
}
