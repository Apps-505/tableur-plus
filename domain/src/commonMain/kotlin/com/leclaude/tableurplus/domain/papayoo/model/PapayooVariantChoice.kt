package com.leclaude.tableurplus.domain.papayoo.model

/**
 * Derniers réglages de variantes choisis à la création d'une partie.
 *
 * Quand l'interrupteur général est désactivé ([enabled] faux), la partie est créée avec [PapayooVariants.NONE],
 * mais [variants] garde les réglages, pour les proposer de nouveau quand on le réactive.
 */
data class PapayooVariantChoice(val enabled: Boolean, val variants: PapayooVariants) {
    /** Variantes à enregistrer dans la partie. */
    val effective: PapayooVariants get() = if (enabled) variants else PapayooVariants.NONE

    companion object {
        val DEFAULT = PapayooVariantChoice(enabled = false, variants = PapayooVariants.NONE)
    }
}
