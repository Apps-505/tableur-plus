package com.leclaude.tableurplus.ui.components

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

/** Nom d'un joueur sur une seule ligne : il rétrécit plutôt que d'être coupé en deux sur un petit téléphone. */
@Composable
fun PlayerName(name: String, style: TextStyle, modifier: Modifier = Modifier) {
    Text(
        text = name,
        style = style,
        modifier = modifier,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
    )
}
