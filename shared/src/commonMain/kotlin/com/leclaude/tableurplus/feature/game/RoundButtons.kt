package com.leclaude.tableurplus.feature.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.game_correct
import com.leclaude.tableurplus.resources.start_title
import com.leclaude.tableurplus.ui.components.MainButton
import com.leclaude.tableurplus.ui.components.MainSideButton
import org.jetbrains.compose.resources.stringResource

/**
 * Haut d'une partie en cours : [label] ouvre la manche suivante ; à sa gauche, la correction de la dernière manche
 * jouée, la manche [played], absente avant la première.
 */
@Composable
internal fun RoundButtons(label: String, onNext: () -> Unit, played: Int, onCorrect: () -> Unit) {
    if (played == 0) {
        MainButton(label, onNext)
        return
    }
    Row(
        modifier = Modifier.height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MainSideButton(
            label = stringResource(Res.string.start_title, played),
            onClick = onCorrect,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            detail = stringResource(Res.string.game_correct),
        )
        MainButton(label, onNext, Modifier.weight(2f).fillMaxHeight())
    }
}
