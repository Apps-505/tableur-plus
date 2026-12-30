package com.leclaude.tableurplus.feature.counter.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.feature.counter.setup.CounterEndSection
import com.leclaude.tableurplus.feature.counter.setup.CounterHint
import com.leclaude.tableurplus.feature.players.FormButtons
import com.leclaude.tableurplus.feature.players.FormTitle
import com.leclaude.tableurplus.feature.players.NameField
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_cancel
import com.leclaude.tableurplus.resources.action_delete
import com.leclaude.tableurplus.resources.action_save
import com.leclaude.tableurplus.resources.counter_create
import com.leclaude.tableurplus.resources.counter_delete
import com.leclaude.tableurplus.resources.counter_delete_games_first
import com.leclaude.tableurplus.resources.counter_delete_text
import com.leclaude.tableurplus.resources.counter_new
import com.leclaude.tableurplus.resources.counter_order
import com.leclaude.tableurplus.resources.counter_order_highest
import com.leclaude.tableurplus.resources.counter_order_locked
import com.leclaude.tableurplus.resources.counter_order_lowest
import com.leclaude.tableurplus.resources.players_delete_title
import com.leclaude.tableurplus.resources.players_edit
import com.leclaude.tableurplus.ui.components.ChoiceRow
import com.leclaude.tableurplus.ui.components.DestructiveTextButton
import com.leclaude.tableurplus.ui.components.FormSheet
import com.leclaude.tableurplus.ui.components.SectionTitle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Volet du bas pour créer ou modifier un compteur, ou le supprimer s'il n'a aucune partie. */
@Composable
fun CounterFormSheet(form: CounterFormUi, actions: CounterFormActions) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    FormSheet(actions.onDismiss) { CounterFormContent(form, actions, onDelete = { confirmDelete = true }) }
    if (confirmDelete && form.editing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(Res.string.players_delete_title, form.editing.name)) },
            text = { Text(stringResource(Res.string.counter_delete_text)) },
            confirmButton = {
                DestructiveTextButton(
                    label = stringResource(Res.string.action_delete),
                    onClick = {
                        confirmDelete = false
                        actions.onDelete()
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(Res.string.action_cancel)) }
            },
        )
    }
}

/** Contenu du volet. */
@Composable
fun CounterFormContent(form: CounterFormUi, actions: CounterFormActions, onDelete: () -> Unit) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        FormTitle(
            form.editing?.let { stringResource(Res.string.players_edit, it.name) }
                ?: stringResource(Res.string.counter_new),
        )
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CounterIconButton(form.icon, actions.onIcon)
        }
        NameField(form.name, form.nameError, actions.onName, Modifier.fillMaxWidth())
        OrderSection(form, actions.onOrder)
        CounterEndSection(form.end, actions.onEnd)
        FormButtons(
            confirm = stringResource(if (form.editing == null) Res.string.counter_create else Res.string.action_save),
            onConfirm = actions.onSave,
            onDismiss = actions.onDismiss,
        )
        if (form.canBeDeleted) {
            DestructiveTextButton(stringResource(Res.string.counter_delete), onDelete, Modifier.fillMaxWidth())
        } else if (form.editing != null) {
            CounterHint(stringResource(Res.string.counter_delete_games_first))
        }
    }
}

@Composable
private fun OrderSection(form: CounterFormUi, onOrder: (ScoreOrder) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(stringResource(Res.string.counter_order))
        ChoiceRow(
            options = listOf(
                ScoreOrder.HIGHEST_WINS to stringResource(Res.string.counter_order_highest),
                ScoreOrder.LOWEST_WINS to stringResource(Res.string.counter_order_lowest),
            ),
            selected = form.order,
            onSelect = onOrder,
            isEnabled = { !form.orderLocked || it == form.order },
        )
        if (form.orderLocked) {
            CounterHint(pluralStringResource(Res.plurals.counter_order_locked, form.games, form.games))
        }
    }
}
