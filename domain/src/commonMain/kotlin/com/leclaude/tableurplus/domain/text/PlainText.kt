package com.leclaude.tableurplus.domain.text

/** Texte ramené à des minuscules sans accents, pour trier et chercher. */
object PlainText {
    fun of(text: String): String = text.lowercase().map { accents[it] ?: it.toString() }.joinToString("")

    private val accents: Map<Char, String> = mapOf(
        'à' to "a", 'â' to "a", 'ä' to "a", 'á' to "a", 'ã' to "a",
        'é' to "e", 'è' to "e", 'ê' to "e", 'ë' to "e",
        'î' to "i", 'ï' to "i", 'í' to "i",
        'ô' to "o", 'ö' to "o", 'ó' to "o", 'õ' to "o",
        'ù' to "u", 'û' to "u", 'ü' to "u", 'ú' to "u",
        'ç' to "c", 'ñ' to "n", 'ÿ' to "y", 'œ' to "oe", 'æ' to "ae",
    )
}
