package com.leclaude.tableurplus.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.save_failed
import org.jetbrains.compose.resources.stringResource

/** Bouton d'enregistrement d'un écran ; si le dernier essai a échoué ([failed]), un message le dit au-dessus. */
@Composable
fun SaveButton(label: String, onClick: () -> Unit, enabled: Boolean, failed: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (failed) {
            Text(
                text = stringResource(Res.string.save_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        MainButton(label = label, onClick = onClick, enabled = enabled)
    }
}
