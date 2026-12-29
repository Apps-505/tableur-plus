package com.leclaude.tableurplus.feature.skyjo.round

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameLimits
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoPlayerRound
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundInput
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundRules
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoRoundScorer

/** Saisie en cours : texte de chaque champ et joueur qui a fermé. */
data class SkyjoRoundEntryForm(val scores: Map<PlayerId, String> = emptyMap(), val closer: PlayerId? = null) {
    /** Saisie à enregistrer ; un champ vide ou réduit au signe moins n'y figure pas. */
    fun toDraft() = SkyjoRoundDraft(
        scores = scores.mapNotNull { (player, text) -> text.toIntOrNull()?.let { player to it } }.toMap(),
        closer = closer,
    )

    companion object {
        fun from(input: SkyjoRoundInput) = SkyjoRoundEntryForm(texts(input.scores), input.closer)

        fun from(draft: SkyjoRoundDraft) = SkyjoRoundEntryForm(texts(draft.scores), draft.closer)

        private fun texts(scores: Map<PlayerId, Int>) = scores.mapValues { it.value.toString() }
    }
}

/** Résultat d'un joueur, avec le kit de secours qu'il gagne éventuellement. */
data class SkyjoPlayerPreview(val result: SkyjoPlayerRound, val getsKit: Boolean)

/**
 * Lecture d'une saisie.
 *
 * @property impossible joueurs dont le score est impossible avec 12 cartes.
 * @property missing joueurs sans score, dans l'ordre de l'écran.
 * @property closerMissing vrai si le joueur qui a fermé n'est pas désigné.
 * @property input saisie valable, null tant qu'elle est incomplète ou fausse.
 * @property previews résultat de chaque joueur si la saisie est valable.
 */
data class SkyjoRoundEvaluation(
    val impossible: Set<PlayerId> = emptySet(),
    val missing: List<PlayerId> = emptyList(),
    val closerMissing: Boolean = false,
    val input: SkyjoRoundInput? = null,
    val previews: Map<PlayerId, SkyjoPlayerPreview> = emptyMap(),
)

object SkyjoRoundEntryLogic {
    private const val MAX_DIGITS = 3

    /** Garde le signe moins de tête et les chiffres, [maxDigits] au plus. */
    fun clean(text: String, maxDigits: Int = MAX_DIGITS): String {
        val trimmed = text.trim()
        val sign = if (trimmed.startsWith('-') || trimmed.startsWith('−')) "-" else ""
        return sign + trimmed.filter { it in '0'..'9' }.take(maxDigits)
    }

    /**
     * Ajoute [delta] au score, dans les limites possibles ; un champ vide compte pour 0. Descendre sous 0 donne un
     * score négatif : le clavier numérique de certains téléphones n'a pas de touche moins.
     */
    fun step(text: String, delta: Int): String =
        ((text.toIntOrNull() ?: 0) + delta).coerceIn(SkyjoGameLimits.ROUND_SCORE).toString()

    /** [totals] : totaux avant la manche des joueurs en jeu. */
    fun evaluate(form: SkyjoRoundEntryForm, rules: SkyjoRoundRules, totals: Map<PlayerId, Int>): SkyjoRoundEvaluation {
        val scores = rules.players.mapNotNull { player ->
            form.scores[player]?.toIntOrNull()?.let { player to it }
        }.toMap()
        val impossible = scores.filterValues { !SkyjoGameLimits.isPossibleScore(it) }.keys
        val input = form.closer?.let { SkyjoRoundInput(scores, it) }
            ?.takeIf { SkyjoRoundScorer.validate(it, rules.players).isEmpty() }
            ?: return SkyjoRoundEvaluation(
                impossible = impossible,
                missing = rules.players - scores.keys,
                closerMissing = form.closer !in rules.players,
            )
        val scorer = SkyjoRoundScorer(rules.settings)
        val results = scorer.score(totals, input)
        val kits = scorer.kitHolders(results)
        return SkyjoRoundEvaluation(
            input = input,
            previews = results.mapValues { (player, result) -> SkyjoPlayerPreview(result, getsKit = player in kits) },
        )
    }
}
