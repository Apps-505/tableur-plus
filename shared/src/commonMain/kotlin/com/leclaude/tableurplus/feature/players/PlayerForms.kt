package com.leclaude.tableurplus.feature.players

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.action_add
import com.leclaude.tableurplus.resources.action_cancel
import com.leclaude.tableurplus.resources.action_delete
import com.leclaude.tableurplus.resources.action_save
import com.leclaude.tableurplus.resources.ic_edit
import com.leclaude.tableurplus.resources.icons_change
import com.leclaude.tableurplus.resources.players_delete
import com.leclaude.tableurplus.resources.players_delete_text
import com.leclaude.tableurplus.resources.players_delete_title
import com.leclaude.tableurplus.resources.players_edit
import com.leclaude.tableurplus.resources.players_name
import com.leclaude.tableurplus.resources.players_name_blank
import com.leclaude.tableurplus.resources.players_name_taken
import com.leclaude.tableurplus.resources.players_new
import com.leclaude.tableurplus.ui.components.PlayerAvatar
import com.leclaude.tableurplus.ui.icons.LocalPlayerIcons
import com.leclaude.tableurplus.ui.icons.PlayerIconCategory
import com.leclaude.tableurplus.ui.icons.PlayerIconGrid
import com.leclaude.tableurplus.ui.icons.PlayerIconPicker
import com.leclaude.tableurplus.ui.icons.PlayerIcons
import com.leclaude.tableurplus.ui.icons.iconCategories
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Petite fenêtre de création d'un joueur. Une icône libre est tirée au hasard à l'ouverture et peut être changée avant
 * de valider. [initialIcon] : icône imposée (tests).
 */
@Composable
fun NewPlayerDialog(
    error: NameError?,
    onConfirm: (name: String, icon: String) -> Unit,
    onDismiss: () -> Unit,
    initialIcon: String? = null,
) {
    val usedIcons = LocalPlayerIcons.current.values
    var name by rememberSaveable { mutableStateOf("") }
    var icon by rememberSaveable { mutableStateOf(initialIcon ?: PlayerIcons.randomId(usedIcons)) }
    Dialog(onDismissRequest = onDismiss) {
        NewPlayerForm(
            name = name,
            icon = icon,
            error = error,
            onName = { name = it },
            onIcon = { icon = it },
            onConfirm = { onConfirm(name, icon) },
            onDismiss = onDismiss,
        )
    }
}

/** Contenu de la fenêtre de création. */
@Composable
fun NewPlayerForm(
    name: String,
    icon: String,
    error: NameError?,
    onName: (String) -> Unit,
    onIcon: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FormTitle(stringResource(Res.string.players_new))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                IconButtonWithPicker(name, colorIndex = 0, icon = icon, size = 64.dp, onIcon = onIcon)
                NameField(name, error, onName, Modifier.weight(1f))
            }
            FormButtons(stringResource(Res.string.action_add), onConfirm, onDismiss)
        }
    }
}

/** Volet du bas pour changer le nom et l'icône d'un joueur, ou le supprimer s'il n'a aucune partie. */
@OptIn(ExperimentalMaterial3Api::class)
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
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
            TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.players_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun DeletePlayerDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.players_delete_title, name)) },
        text = { Text(stringResource(Res.string.players_delete_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
private fun FormTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
}

/** Pastille du joueur, avec un stylo : la toucher ouvre toutes les icônes et la recherche. */
@Composable
private fun IconButtonWithPicker(name: String, colorIndex: Int, icon: String, size: Dp, onIcon: (String) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(Res.string.icons_change)
    Box {
        PlayerAvatar(
            name = name,
            colorIndex = colorIndex,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button) { picking = true }
                .semantics { contentDescription = description },
            size = size,
            icon = icon,
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(26.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_edit),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
    if (picking) {
        PlayerIconPicker(
            selected = icon,
            onPick = {
                picking = false
                onIcon(it)
            },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun NameField(name: String, error: NameError?, onName: (String) -> Unit, modifier: Modifier = Modifier) {
    val message = when (error) {
        null -> null
        NameError.Blank -> stringResource(Res.string.players_name_blank)
        is NameError.Taken -> stringResource(Res.string.players_name_taken, error.name)
    }
    OutlinedTextField(
        value = name,
        onValueChange = onName,
        modifier = modifier,
        label = { Text(stringResource(Res.string.players_name)) },
        isError = message != null,
        supportingText = message?.let { { Text(it) } },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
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

@Composable
private fun FormButtons(confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val size = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
        OutlinedButton(onClick = onDismiss, modifier = size, shape = shape) {
            Text(stringResource(Res.string.action_cancel))
        }
        Button(onClick = onConfirm, modifier = size, shape = shape) { Text(confirm) }
    }
}

/** Deux rangées d'icônes et le début de la troisième, qui montre que la grille défile. */
private val IconGridHeight = 148.dp
