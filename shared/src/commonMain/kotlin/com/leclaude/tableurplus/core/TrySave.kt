package com.leclaude.tableurplus.core

import kotlinx.coroutines.CancellationException

/**
 * Exécute l'enregistrement [block]. Renvoie faux s'il a échoué : l'écran doit alors le dire et garder la saisie.
 * Contrairement à `runCatching`, laisse passer l'annulation (écran quitté), qui n'est pas un échec.
 */
@Suppress("TooGenericExceptionCaught") // Frontière : quelle que soit l'erreur, l'utilisateur doit être prévenu.
suspend fun trySave(block: suspend () -> Unit): Boolean = try {
    block()
    true
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    println("Enregistrement impossible : ${e.stackTraceToString()}")
    false
}
