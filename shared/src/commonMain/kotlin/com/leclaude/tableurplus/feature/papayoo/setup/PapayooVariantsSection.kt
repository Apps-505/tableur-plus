package com.leclaude.tableurplus.feature.papayoo.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetPenalty
import com.leclaude.tableurplus.domain.papayoo.model.PapayooBetVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooPassRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariantChoice
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDealRules
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDeck
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooPassPlanner
import com.leclaude.tableurplus.feature.setup.VariantSwitch
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.new_game_variants
import com.leclaude.tableurplus.resources.new_game_variants_off
import com.leclaude.tableurplus.resources.new_game_variants_on
import com.leclaude.tableurplus.resources.pass_left
import com.leclaude.tableurplus.resources.pass_left_plus
import com.leclaude.tableurplus.resources.pass_none
import com.leclaude.tableurplus.resources.pass_right
import com.leclaude.tableurplus.resources.pass_round
import com.leclaude.tableurplus.resources.variant_bet
import com.leclaude.tableurplus.resources.variant_bet_desc
import com.leclaude.tableurplus.resources.variant_bet_penalty
import com.leclaude.tableurplus.resources.variant_bet_penalty_equal
import com.leclaude.tableurplus.resources.variant_bet_penalty_fixed
import com.leclaude.tableurplus.resources.variant_bet_penalty_points
import com.leclaude.tableurplus.resources.variant_exact_score
import com.leclaude.tableurplus.resources.variant_exact_score_desc
import com.leclaude.tableurplus.resources.variant_grand_slam
import com.leclaude.tableurplus.resources.variant_grand_slam_desc
import com.leclaude.tableurplus.resources.variant_payoo_one
import com.leclaude.tableurplus.resources.variant_payoo_one_desc
import com.leclaude.tableurplus.resources.variant_rotation
import com.leclaude.tableurplus.resources.variant_rotation_desc
import com.leclaude.tableurplus.resources.variant_rotation_left_right
import com.leclaude.tableurplus.resources.variant_rotation_no_pass
import com.leclaude.tableurplus.resources.variant_rotation_progressive
import com.leclaude.tableurplus.ui.components.ChoiceRow
import com.leclaude.tableurplus.ui.components.SectionTitle
import com.leclaude.tableurplus.ui.components.digitsOnly
import com.leclaude.tableurplus.ui.components.numberKeyboard
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import kotlin.Boolean
import kotlin.Int
import kotlin.OptIn
import kotlin.String
import kotlin.Unit
import kotlin.collections.List

/** Variantes : interrupteur général, puis le réglage de chacune. */
@Composable
fun PapayooVariantsSection(
    choice: PapayooVariantChoice,
    playerCount: Int,
    onEnabled: (Boolean) -> Unit,
    onVariants: (PapayooVariants) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.toggleable(value = choice.enabled, role = Role.Switch, onValueChange = onEnabled),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionTitle(stringResource(Res.string.new_game_variants))
                Text(
                    text = stringResource(
                        if (choice.enabled) Res.string.new_game_variants_on else Res.string.new_game_variants_off,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = choice.enabled, onCheckedChange = null)
        }
        if (choice.enabled) {
            VariantsCard(variants = choice.variants, playerCount = playerCount, onVariants = onVariants)
        }
    }
}

@Composable
private fun VariantsCard(variants: PapayooVariants, playerCount: Int, onVariants: (PapayooVariants) -> Unit) {
    Card(shape = RoundedCornerShape(16.dp)) {
        Column {
            VariantSwitch(
                title = stringResource(Res.string.variant_grand_slam),
                description = stringResource(Res.string.variant_grand_slam_desc),
                checked = variants.grandSlam,
                onChecked = { onVariants(variants.copy(grandSlam = it)) },
            )
            HorizontalDivider()
            VariantSwitch(
                title = stringResource(Res.string.variant_payoo_one),
                description = stringResource(Res.string.variant_payoo_one_desc),
                checked = variants.payooOneBonus,
                onChecked = { onVariants(variants.copy(payooOneBonus = it)) },
            )
            HorizontalDivider()
            BetVariantRow(variants, onVariants)
            HorizontalDivider()
            RotationVariantRow(variants, playerCount, onVariants)
            HorizontalDivider()
            VariantSwitch(
                title = stringResource(Res.string.variant_exact_score),
                description = stringResource(Res.string.variant_exact_score_desc),
                checked = variants.exactScore,
                onChecked = { onVariants(variants.copy(exactScore = it)) },
            )
        }
    }
}

@Composable
private fun BetVariantRow(variants: PapayooVariants, onVariants: (PapayooVariants) -> Unit) {
    val bet = variants.bet
    Column {
        VariantSwitch(
            title = stringResource(Res.string.variant_bet),
            description = stringResource(Res.string.variant_bet_desc),
            checked = bet != null,
            onChecked = { on ->
                onVariants(variants.copy(bet = if (on) PapayooBetVariant(PapayooBetPenalty.Fixed()) else null))
            },
        )
        if (bet == null) return@Column
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = stringResource(Res.string.variant_bet_penalty), style = MaterialTheme.typography.labelLarge)
            val penalty = bet.missPenalty
            ChoiceRow(
                options = listOf(
                    false to stringResource(Res.string.variant_bet_penalty_equal),
                    true to stringResource(Res.string.variant_bet_penalty_fixed),
                ),
                selected = penalty is PapayooBetPenalty.Fixed,
                onSelect = { fixed ->
                    val newPenalty = if (fixed) PapayooBetPenalty.Fixed() else PapayooBetPenalty.EqualToBet
                    onVariants(variants.copy(bet = PapayooBetVariant(newPenalty)))
                },
            )
            if (penalty is PapayooBetPenalty.Fixed) {
                PenaltyPointsField(points = penalty.points) { points ->
                    onVariants(variants.copy(bet = PapayooBetVariant(PapayooBetPenalty.Fixed(points))))
                }
            }
        }
    }
}

@Composable
private fun PenaltyPointsField(points: Int, onPoints: (Int) -> Unit) {
    var text by rememberSaveable(points) { mutableStateOf(points.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { value ->
            text = digitsOnly(value, MAX_PENALTY_DIGITS)
            text.toIntOrNull()?.takeIf { it in 0..PapayooDeck.ROUND_TOTAL }?.let(onPoints)
        },
        label = { Text(stringResource(Res.string.variant_bet_penalty_points)) },
        singleLine = true,
        keyboardOptions = numberKeyboard,
        modifier = Modifier.width(PENALTY_FIELD_WIDTH.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RotationVariantRow(variants: PapayooVariants, playerCount: Int, onVariants: (PapayooVariants) -> Unit) {
    val rotation = variants.passRotation
    Column {
        VariantSwitch(
            title = stringResource(Res.string.variant_rotation),
            description = stringResource(Res.string.variant_rotation_desc),
            checked = rotation != null,
            onChecked = { on ->
                onVariants(variants.copy(passRotation = if (on) PapayooPassRotation.LeftRight() else null))
            },
        )
        if (rotation == null) return@Column
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ChoiceRow(
                options = listOf(
                    false to stringResource(Res.string.variant_rotation_left_right),
                    true to stringResource(Res.string.variant_rotation_progressive),
                ),
                selected = rotation == PapayooPassRotation.Progressive,
                onSelect = { progressive ->
                    val newRotation =
                        if (progressive) PapayooPassRotation.Progressive else PapayooPassRotation.LeftRight()
                    onVariants(variants.copy(passRotation = newRotation))
                },
            )
            if (rotation is PapayooPassRotation.LeftRight) {
                VariantSwitch(
                    title = stringResource(Res.string.variant_rotation_no_pass),
                    description = null,
                    checked = rotation.withNoPassRound,
                    onChecked = {
                        onVariants(variants.copy(passRotation = PapayooPassRotation.LeftRight(withNoPassRound = it)))
                    },
                )
            }
            if (PapayooDealRules.isValidPlayerCount(playerCount)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    cycleLabels(rotation, playerCount).forEach { label ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Libellés d'un cycle complet de rotation de l'écart (« M1 gauche », « M2 droite »…). */
@Composable
private fun cycleLabels(rotation: PapayooPassRotation, playerCount: Int): List<String> {
    val cycleLength = when (rotation) {
        is PapayooPassRotation.LeftRight -> if (rotation.withNoPassRound) LEFT_RIGHT_WITH_NO_PASS else LEFT_RIGHT
        PapayooPassRotation.Progressive -> playerCount
    }
    return (1..cycleLength).map { round ->
        val offset = PapayooPassPlanner.seatOffset(round, playerCount, rotation)
        val direction = when {
            offset == null -> stringResource(Res.string.pass_none)
            offset == 1 -> stringResource(Res.string.pass_left)
            rotation is PapayooPassRotation.LeftRight -> stringResource(Res.string.pass_right)
            else -> stringResource(Res.string.pass_left_plus, offset - 1)
        }
        stringResource(Res.string.pass_round, round, direction)
    }
}

private const val LEFT_RIGHT = 2
private const val LEFT_RIGHT_WITH_NO_PASS = 3
private const val PENALTY_FIELD_WIDTH = 180

private const val MAX_PENALTY_DIGITS = 3
