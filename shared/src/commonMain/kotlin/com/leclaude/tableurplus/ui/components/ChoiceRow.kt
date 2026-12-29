package com.leclaude.tableurplus.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlin.Boolean
import kotlin.String
import kotlin.Unit
import kotlin.collections.List

/**
 * Choix exclusif entre quelques options, présenté comme un groupe de boutons radio. [selected] null : aucune ne l'est.
 * [isEnabled] grise une option. [compact] : plus bas, pour deux sélecteurs sur la même ligne.
 */
@Composable
fun <T> ChoiceRow(
    options: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: (T) -> Boolean = { true },
    compact: Boolean = false,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .padding(4.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                val enabled = isEnabled(value)
                val colors = MaterialTheme.colorScheme
                val background = if (isSelected) colors.surface else colors.surfaceVariant
                val textColor = when {
                    isSelected -> colors.primary
                    enabled -> colors.onSurfaceVariant
                    else -> colors.onSurfaceVariant.copy(alpha = DISABLED_ALPHA)
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = if (compact) 40.dp else 48.dp)
                        .selectable(
                            selected = isSelected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { onSelect(value) },
                        ),
                    shape = RoundedCornerShape(9.dp),
                    color = background,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(
                            horizontal = if (compact) 4.dp else 8.dp,
                            vertical = if (compact) 6.dp else 10.dp,
                        ),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = textColor,
                        )
                    }
                }
            }
        }
    }
}

private const val DISABLED_ALPHA = 0.38f
