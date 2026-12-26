package com.leclaude.tableurplus.feature.papayoo.round

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.pass_left
import com.leclaude.tableurplus.resources.pass_left_plus
import com.leclaude.tableurplus.resources.pass_none
import com.leclaude.tableurplus.resources.pass_right
import com.leclaude.tableurplus.resources.suit_clubs
import com.leclaude.tableurplus.resources.suit_diamonds
import com.leclaude.tableurplus.resources.suit_hearts
import com.leclaude.tableurplus.resources.suit_spades
import org.jetbrains.compose.resources.stringResource

/** Libellé du sens de l'écart. */
@Composable
internal fun papayooDirectionLabel(direction: PapayooPassDirection): String = when (direction) {
    PapayooPassDirection.None -> stringResource(Res.string.pass_none)
    PapayooPassDirection.Left -> stringResource(Res.string.pass_left)
    PapayooPassDirection.Right -> stringResource(Res.string.pass_right)
    is PapayooPassDirection.LeftPlus -> stringResource(Res.string.pass_left_plus, direction.extra)
}

/** Symbole et nom de chaque couleur. */
@Composable
internal fun papayooSuitName(suit: PapayooSuit): String = when (suit) {
    PapayooSuit.SPADES -> stringResource(Res.string.suit_spades)
    PapayooSuit.HEARTS -> stringResource(Res.string.suit_hearts)
    PapayooSuit.DIAMONDS -> stringResource(Res.string.suit_diamonds)
    PapayooSuit.CLUBS -> stringResource(Res.string.suit_clubs)
}

internal fun papayooSuitSymbol(suit: PapayooSuit): String = when (suit) {
    PapayooSuit.SPADES -> "♠"
    PapayooSuit.HEARTS -> "♥"
    PapayooSuit.DIAMONDS -> "♦"
    PapayooSuit.CLUBS -> "♣"
}
