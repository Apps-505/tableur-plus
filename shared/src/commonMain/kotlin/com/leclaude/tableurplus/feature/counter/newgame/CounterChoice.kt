package com.leclaude.tableurplus.feature.counter.newgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.counter_add
import com.leclaude.tableurplus.resources.counter_intro
import com.leclaude.tableurplus.resources.ic_add
import com.leclaude.tableurplus.ui.components.FilterButton
import com.leclaude.tableurplus.ui.games.CounterIcon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Compteurs à choisir et « Nouveau » ; sans aucun compteur, dit à quoi ils servent. */
@Composable
internal fun CounterChoice(counters: List<Counter>, selected: Counter?, onCounter: (Long) -> Unit, onNew: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (counters.isEmpty()) {
            Text(
                text = stringResource(Res.string.counter_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.selectableGroup(),
        ) {
            counters.forEach { counter ->
                FilterButton(
                    label = counter.name,
                    selected = counter.id == selected?.id,
                    onClick = { onCounter(counter.id) },
                    icon = { CounterIcon(counter.icon, size = 24.dp) },
                )
            }
            FilterButton(
                label = stringResource(Res.string.counter_add),
                selected = false,
                onClick = onNew,
                icon = {
                    Icon(
                        painter = painterResource(Res.drawable.ic_add),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                },
            )
        }
    }
}
