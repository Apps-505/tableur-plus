package com.leclaude.tableurplus.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/** Ce qui empêche de valider, au-dessus du bouton : en gris ce qui manque, en rouge ce qui est faux ([wrong]). */
@Composable
internal fun EntryIssue(text: String, wrong: Boolean) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (wrong) colors.error else colors.onSurfaceVariant,
    )
}
