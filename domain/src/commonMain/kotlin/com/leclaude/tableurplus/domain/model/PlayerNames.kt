package com.leclaude.tableurplus.domain.model

import com.leclaude.tableurplus.domain.text.PlainText

/** Règles des noms de joueurs (docs/REGLES.md, « Joueurs »). */
object PlayerNames {
    /** Nom enregistré : sans espace autour, un seul espace entre les mots. */
    fun clean(name: String): String = name.trim().replace(Regex("\\s+"), " ")

    /**
     * Clé d'unicité : deux noms de même clé désignent le même joueur. Les majuscules ne comptent pas, y compris
     * accentuées (« Élodie » et « élodie »), ce que la comparaison de SQLite ne sait pas faire ; les accents comptent
     * (« Lea » et « Léa » sont deux joueurs).
     */
    fun key(name: String): String = clean(name).lowercase()

    /** Clé de tri alphabétique : sans majuscules ni accents, pour classer « Élodie » avant « Fanny ». */
    fun sortKey(name: String): String = PlainText.of(clean(name))
}
