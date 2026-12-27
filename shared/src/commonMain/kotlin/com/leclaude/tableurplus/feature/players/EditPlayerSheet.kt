package com.leclaude.tableurplus.feature.players

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_cancel
import com.leclaude.tableurplus.resources.action_delete
import com.leclaude.tableurplus.resources.action_save
import com.leclaude.tableurplus.resources.players_delete
import com.leclaude.tableurplus.resources.players_delete_text
import com.leclaude.tableurplus.resources.players_delete_title
import com.leclaude.tableurplus.resources.players_edit
import com.leclaude.tableurplus.ui.components.DestructiveTextButton
import com.leclaude.tableurplus.ui.components.FormSheet
import com.leclaude.tableurplus.ui.icons.PlayerIconCategory
import com.leclaude.tableurplus.ui.icons.PlayerIconGrid
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import com.leclaude.tableurplus.ui.icons.iconCategories
import org.jetbrains.compose.resources.stringResource

/** Volet du bas pour changer le nom et l'icône d'un joueur, ou le supprimer s'il n'a aucune partie. */
@Composable
fun EditPlayerSheet(
    player: PlayerRowUi,
    error: NameError?,
    onSave: (name: String, icon: String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(player.name) }
    var icon by rememberSaveable { mutableStateOf(player.icon) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    FormSheet(onDismiss) {
        EditPlayerForm(
            player = player,
            name = name,
            icon = icon,
            error = error,
            onName = { name = it },
            onIcon = { icon = it },
            onSave = { onSave(name, icon) },
            onDelete = { confirmDelete = true },
            onDismiss = onDismiss,
        )
    }
    if (confirmDelete) {
        DeletePlayerDialog(player.name, onConfirm = onDelete, onDismiss = { confirmDelete = false })
    }
}

/** Contenu du volet de modification. */
@Composable
fun EditPlayerForm(
    player: PlayerRowUi,
    name: String,
    icon: String,
    error: NameError?,
    onName: (String) -> Unit,
    onIcon: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var category by rememberSaveable {
        mutableStateOf(PlayerIcons.find(player.icon)?.category ?: PlayerIconCategory.ANIMALS)
    }
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FormTitle(stringResource(Res.string.players_edit, player.name))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            IconButtonWithPicker(name, player.colorIndex, icon, size = 104.dp, onIcon = onIcon)
        }
        NameField(name, error, onName, Modifier.fillMaxWidth())
        CategoryChips(category, onSelect = { category = it })
        PlayerIconGrid(
            icons = PlayerIcons.search("", category),
            selected = icon,
            onPick = onIcon,
            modifier = Modifier.height(IconGridHeight),
        )
        FormButtons(stringResource(Res.string.action_save), onSave, onDismiss)
        if (player.canBeDeleted) {
            DestructiveTextButton(stringResource(Res.string.players_delete), onDelete, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun DeletePlayerDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.players_delete_title, name)) },
        text = { Text(stringResource(Res.string.players_delete_text)) },
        confirmButton = { DestructiveTextButton(stringResource(Res.string.action_delete), onClick = onConfirm) },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
private fun CategoryChips(selected: PlayerIconCategory, onSelect: (PlayerIconCategory) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        iconCategories.forEach { (category, label) ->
            val isSelected = category == selected
            Box(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.primary else colors.surfaceVariant)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(category) })
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(label),
                    color = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/** Deux rangées d'icônes et le début de la troisième, qui montre que la grille défile. */
private val IconGridHeight = 148.dp
