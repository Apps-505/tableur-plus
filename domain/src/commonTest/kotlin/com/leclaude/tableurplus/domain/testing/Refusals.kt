package com.leclaude.tableurplus.domain.testing

import kotlin.test.assertContains
import kotlin.test.assertFailsWith

/**
 * Vérifie que [block] est refusé, et pour la bonne raison : [reason] est un extrait du message de la vérification.
 * À utiliser dès que plusieurs vérifications peuvent refuser le même appel.
 */
inline fun assertRefused(reason: String, block: () -> Unit) {
    val refusal = assertFailsWith<IllegalArgumentException> { block() }
    assertContains(refusal.message.orEmpty(), reason)
}
