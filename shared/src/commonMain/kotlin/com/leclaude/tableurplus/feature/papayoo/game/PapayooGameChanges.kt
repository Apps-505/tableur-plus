package com.leclaude.tableurplus.feature.papayoo.game

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.feature.papayoo.setup.papayooVariantLabel
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.change_arrival
import com.leclaude.tableurplus.resources.change_dealer
import com.leclaude.tableurplus.resources.change_departure
import com.leclaude.tableurplus.resources.change_seating
import com.leclaude.tableurplus.resources.change_target
import com.leclaude.tableurplus.resources.change_variants
import com.leclaude.tableurplus.resources.change_variants_none
import com.leclaude.tableurplus.resources.rotation_clockwise
import com.leclaude.tableurplus.resources.rotation_counterclockwise
import com.leclaude.tableurplus.ui.format.score
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import kotlin.String

/** Ce qui change, en quelques mots, pour le tableau des manches. */
@Composable
internal fun papayooChangeText(item: PapayooChangeItem): String = when (item) {
    is PapayooChangeItem.Target -> stringResource(Res.string.change_target, item.from, item.to)

    is PapayooChangeItem.Arrival -> stringResource(Res.string.change_arrival, item.name, score(item.score))

    is PapayooChangeItem.Departure -> stringResource(Res.string.change_departure, item.name)

    PapayooChangeItem.Seating -> stringResource(Res.string.change_seating)

    is PapayooChangeItem.Variants -> if (item.variants.isEmpty()) {
        stringResource(Res.string.change_variants_none)
    } else {
        stringResource(Res.string.change_variants, item.variants.map { papayooVariantLabel(it) }.joinToString(", "))
    }

    is PapayooChangeItem.Dealer -> stringResource(Res.string.change_dealer, item.name)

    is PapayooChangeItem.Rotation -> stringResource(
        when (item.rotation) {
            PapayooDealerRotation.CLOCKWISE -> Res.string.rotation_clockwise
            PapayooDealerRotation.COUNTERCLOCKWISE -> Res.string.rotation_counterclockwise
        },
    )
}
