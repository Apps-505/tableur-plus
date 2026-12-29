package com.leclaude.tableurplus.feature.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlin.Boolean
import kotlin.Unit

/** Quitte l'écran d'une partie ou d'une série supprimée, ou introuvable (adresse ouverte dans un navigateur). */
@Composable
internal fun CloseWhenDeleted(deleted: Boolean, onBack: () -> Unit) {
    LaunchedEffect(deleted) { if (deleted) onBack() }
}
