package com.leclaude.tableurplus.core

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Échecs des actions de l'utilisateur, tous écrans confondus : `App` affiche un message pour chacun. Un écran qui
 * garde une saisie à valider montre plutôt l'échec à côté de son bouton ([trySave]).
 */
class ActionErrors {
    // Des échecs rapprochés ne donnent qu'un message.
    private val failures = Channel<Unit>(Channel.CONFLATED)
    val events: Flow<Unit> = failures.receiveAsFlow()

    /** Exécute [action] ; si elle échoue, le signale et renvoie faux. */
    suspend fun guard(action: suspend () -> Unit): Boolean =
        trySave(action).also { done -> if (!done) failures.trySend(Unit) }
}

/** Lance une action de l'utilisateur ; un échec est signalé dans [errors]. */
fun ViewModel.launchAction(errors: ActionErrors, action: suspend () -> Unit): Job =
    viewModelScope.launch { errors.guard(action) }
