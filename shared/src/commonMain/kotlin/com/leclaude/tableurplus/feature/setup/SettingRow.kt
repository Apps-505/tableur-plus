package com.leclaude.tableurplus.feature.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.ui.components.PenButton
import kotlin.String
import kotlin.Unit

/** Réglage résumé en une ligne, modifiable avec le stylo. */
@Composable
internal fun SettingRow(title: String, summary: String, edit: String, onEdit: () -> Unit, missing: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (missing) FontWeight.SemiBold else null,
                color = if (missing) colors.secondary else colors.onSurfaceVariant,
            )
        }
        PenButton(edit, onClick = onEdit)
    }
}
