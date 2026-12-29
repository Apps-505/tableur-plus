package com.leclaude.tableurplus.feature.series

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.leclaude.tableurplus.feature.players.FormButtons
import com.leclaude.tableurplus.feature.players.FormTitle
import com.leclaude.tableurplus.feature.players.NameError
import com.leclaude.tableurplus.feature.players.NameField
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_add
import com.leclaude.tableurplus.resources.games_count
import com.leclaude.tableurplus.resources.series_hint
import com.leclaude.tableurplus.resources.series_new
import com.leclaude.tableurplus.resources.series_none
import com.leclaude.tableurplus.resources.series_title
import com.leclaude.tableurplus.ui.components.SecondaryButton
import com.leclaude.tableurplus.ui.components.SectionTitle
import com.leclaude.tableurplus.ui.components.rememberOpeningFocus
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Séries d'une partie, à cocher, et « Nouvelle série ». */
@Composable
fun SeriesPanel(game: PlayableGame, options: List<SeriesOptionUi>, actions: SeriesPanelActions) {
    var creating by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(stringResource(Res.string.series_title))
        Text(
            text = stringResource(Res.string.series_hint, stringResource(game.label)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        options.forEach { option ->
            CheckCard(option.checked, onToggle = { actions.onToggle(option) }) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(option.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (option.id == null) {
                            stringResource(Res.string.series_new)
                        } else {
                            pluralStringResource(Res.plurals.games_count, option.games, option.games)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        SecondaryButton(stringResource(Res.string.series_new), { creating = true }, Modifier.fillMaxWidth())
    }
    if (creating) {
        SeriesNameDialog(
            title = stringResource(Res.string.series_new),
            confirm = stringResource(Res.string.action_add),
            onConfirm = {
                creating = false
                actions.onCreate(it)
            },
            onDismiss = { creating = false },
        )
    }
}

/** Les séries choisies, sur une ligne : « Réveillon, Vacances ». */
@Composable
internal fun seriesSummary(options: List<SeriesOptionUi>): String =
    options.filter { it.checked }.joinToString(", ") { it.name }.ifEmpty { stringResource(Res.string.series_none) }

/** Carte à cocher ; cochée, elle est entourée. */
@Composable
internal fun CheckCard(checked: Boolean, onToggle: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(14.dp),
        border = if (checked) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Checkbox(checked = checked, onCheckedChange = null)
            content()
        }
    }
}

/** Nom d'une série, nouvelle ou renommée. [error] : nom refusé. Un nom vide n'est jamais envoyé. */
@Composable
internal fun SeriesNameDialog(
    title: String,
    confirm: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    initial: String = "",
    error: NameError? = null,
) {
    var name by rememberSaveable { mutableStateOf(initial) }
    var blank by rememberSaveable { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        SeriesNameForm(
            title = title,
            confirm = confirm,
            name = name,
            error = if (blank) NameError.Blank else error,
            onName = {
                name = it
                blank = false
            },
            onConfirm = { if (name.isBlank()) blank = true else onConfirm(name) },
            onDismiss = onDismiss,
        )
    }
}

/** Contenu de la fenêtre du nom, à part pour être capturé. */
@Composable
fun SeriesNameForm(
    title: String,
    confirm: String,
    name: String,
    error: NameError?,
    onName: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            FormTitle(title)
            NameField(
                name = name,
                error = error,
                onName = onName,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(rememberOpeningFocus()),
                onDone = onConfirm,
            )
            FormButtons(confirm, onConfirm, onDismiss)
        }
    }
}
