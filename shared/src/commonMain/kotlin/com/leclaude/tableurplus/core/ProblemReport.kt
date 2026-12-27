package com.leclaude.tableurplus.core

/** Signalement d'un problème : un e-mail ou un formulaire GitHub, que l'utilisateur relit et envoie lui-même. */
object ProblemReport {
    const val EMAIL = "apps505@proton.me"
    private const val NEW_ISSUE_URL = "https://github.com/Apps-505/tableur-plus/issues/new"
    private const val HEX = 16

    /** Caractères écrits tels quels dans une adresse web (RFC 3986). */
    private val UNRESERVED = ('a'..'z') + ('A'..'Z') + ('0'..'9') + "-._~".toList()

    fun emailUri(subject: String, body: String): String =
        // Les retours à la ligne d'un lien mailto s'écrivent CR LF (RFC 6068).
        "mailto:$EMAIL?subject=${encode(subject)}&body=${encode(body.replace("\n", "\r\n"))}"

    /** Les paramètres `version` et `device` sont des champs de `.github/ISSUE_TEMPLATE/bug_report.yml`. */
    fun issueUri(info: AppInfo): String =
        "$NEW_ISSUE_URL?template=bug_report.yml&version=${encode(info.version)}&device=${encode(info.device)}"

    /** Écrit [text] pour une adresse web : `%` et deux chiffres par octet, hors [UNRESERVED]. */
    private fun encode(text: String): String = text.encodeToByteArray().joinToString("") { byte ->
        val char = byte.toUByte().toInt().toChar()
        if (char in UNRESERVED) {
            char.toString()
        } else {
            "%" + byte.toUByte().toString(HEX).uppercase().padStart(2, '0')
        }
    }
}
