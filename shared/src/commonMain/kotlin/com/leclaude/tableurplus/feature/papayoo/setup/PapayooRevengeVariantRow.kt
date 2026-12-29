package com.leclaude.tableurplus.feature.papayoo.setup

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRevengeVariant
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.feature.setup.VariantSwitch
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.variant_revenge
import com.leclaude.tableurplus.resources.variant_revenge_desc
import com.leclaude.tableurplus.resources.variant_revenge_points
import com.leclaude.tableurplus.ui.components.WrongFields
import org.jetbrains.compose.resources.stringResource

/** Variante « Vengeance » et ses points. */
@Composable
internal fun PapayooRevengeVariantRow(
    variants: PapayooVariants,
    wrongPoints: WrongFields,
    onVariants: (PapayooVariants) -> Unit,
) {
    val revenge = variants.revenge
    Column {
        VariantSwitch(
            title = stringResource(Res.string.variant_revenge),
            description = stringResource(Res.string.variant_revenge_desc),
            checked = revenge != null,
            onChecked = { on -> onVariants(variants.copy(revenge = if (on) PapayooRevengeVariant() else null)) },
        )
        if (revenge != null) {
            Box(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                PapayooVariantPointsField(
                    label = stringResource(Res.string.variant_revenge_points),
                    points = revenge.points,
                    range = PapayooRevengeVariant.POINTS,
                    wrongPoints = wrongPoints,
                    onPoints = { onVariants(variants.copy(revenge = PapayooRevengeVariant(it))) },
                )
            }
        }
    }
}
