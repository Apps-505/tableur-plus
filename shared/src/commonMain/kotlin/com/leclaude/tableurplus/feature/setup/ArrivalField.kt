package com.leclaude.tableurplus.feature.setup

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.edit_game_arrival
import com.leclaude.tableurplus.resources.edit_game_arrival_label
import com.leclaude.tableurplus.ui.components.numberKeyboard
import org.jetbrains.compose.resources.stringResource
import kotlin.String
import kotlin.Unit

/** Score de départ de [player], qui arrive ou revient. [error] : message si la valeur n'est pas acceptée. */
@Composable
internal fun ArrivalField(player: Player, text: String, error: String?, onArrival: (PlayerId, String) -> Unit) {
    val description = stringResource(Res.string.edit_game_arrival_label, player.name)
    OutlinedTextField(
        value = text,
        onValueChange = { onArrival(player.id, it) },
        label = { Text(stringResource(Res.string.edit_game_arrival)) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = numberKeyboard,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            .semantics { contentDescription = description },
    )
}
