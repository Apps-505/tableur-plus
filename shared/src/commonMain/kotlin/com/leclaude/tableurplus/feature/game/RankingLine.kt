package com.leclaude.tableurplus.feature.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.format.score
import com.leclaude.tableurplus.ui.format.signed
import com.leclaude.tableurplus.ui.theme.ScoreTextStyle
import kotlin.Boolean
import kotlin.Int
import kotlin.String
import kotlin.Unit

/** Ligne du classement : rang, pastille, nom avec [details] puis [badges] dessous, dernière manche et total. */
@Composable
internal fun RankingLine(
    place: Int,
    name: String,
    colorIndex: Int,
    lastRound: Int?,
    total: Int,
    winner: Boolean,
    badges: @Composable () -> Unit = {},
    details: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = Modifier.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("$place.", style = ScoreTextStyle, modifier = Modifier.width(22.dp))
        PlayerAvatar(name, colorIndex, size = 34.dp, winner = winner)
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            details()
            badges()
        }
        lastRound?.let {
            Text(
                text = signed(it),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = score(total),
            style = ScoreTextStyle.copy(fontSize = 20.sp),
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 52.dp),
        )
    }
}
