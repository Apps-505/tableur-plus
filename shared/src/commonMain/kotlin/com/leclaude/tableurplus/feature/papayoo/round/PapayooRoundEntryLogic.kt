package com.leclaude.tableurplus.feature.papayoo.round

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooCardTally
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDeck
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooMissingPoints
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundError
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundScore
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooRoundScorer
import com.leclaude.tableurplus.domain.papayoo.rules.RoundRecord

/** Chiffres d'un nombre de points d'une manche ou d'un pari : 250 au plus. */
internal const val MAX_POINT_DIGITS = 3

enum class EntryMode { TOTAL, DETAIL }

/**
 * Saisie de fin de manche en cours.
 *
 * Saisie rapide : [totals] (texte tapé), [papayooHolder] (facultatif) et [payooOneHolder].
 * Saisie détaillée : [payoos] cochés par joueur, [detailPapayooHolder], joueur affiché [detailPlayer].
 * Correction : [bets] (texte tapé, vide = pas de pari) remplace les paris du début de manche ; null hors correction.
 */
data class RoundEntryForm(
    val mode: EntryMode = EntryMode.TOTAL,
    val totals: Map<PlayerId, String> = emptyMap(),
    val papayooHolder: PlayerId? = null,
    val payooOneHolder: PlayerId? = null,
    val payoos: Map<PlayerId, Set<Int>> = emptyMap(),
    val detailPapayooHolder: PlayerId? = null,
    val detailPlayer: PlayerId? = null,
    val bets: Map<PlayerId, String>? = null,
) {
    val tally: PapayooCardTally get() = PapayooCardTally(payoos, detailPapayooHolder)

    /** Saisie à enregistrer tant que la manche n'est pas validée. */
    fun toDraft(): PapayooEntryDraft = PapayooEntryDraft(
        detailed = mode == EntryMode.DETAIL,
        trickPoints = parseNumbers(totals),
        papayooHolder = papayooHolder,
        payooOneHolder = payooOneHolder,
        payoos = payoos.filterValues { it.isNotEmpty() },
        detailPapayooHolder = detailPapayooHolder,
        detailPlayer = detailPlayer,
    )

    companion object {
        /** Formulaire repris là où la saisie s'est arrêtée. */
        fun from(draft: PapayooEntryDraft): RoundEntryForm = RoundEntryForm(
            mode = if (draft.detailed) EntryMode.DETAIL else EntryMode.TOTAL,
            totals = draft.trickPoints.mapValues { it.value.toString() },
            papayooHolder = draft.papayooHolder,
            payooOneHolder = draft.payooOneHolder,
            payoos = draft.payoos,
            detailPapayooHolder = draft.detailPapayooHolder,
            detailPlayer = draft.detailPlayer,
        )

        /** Formulaire pré-rempli pour corriger une manche enregistrée (saisie rapide). */
        fun from(record: RoundRecord): RoundEntryForm = RoundEntryForm(
            totals = record.input.trickPoints.mapValues { it.value.toString() },
            papayooHolder = record.input.papayooHolder,
            payooOneHolder = record.input.payooOneHolder,
            bets = record.input.bets.mapValues { it.value.toString() },
        )
    }
}

/** Nombres tapés ; un champ vide (ou non numérique) est ignoré. */
private fun parseNumbers(texts: Map<PlayerId, String>): Map<PlayerId, Int> =
    texts.mapNotNull { (player, text) -> text.trim().toIntOrNull()?.let { player to it } }.toMap()

/**
 * Évaluation d'une saisie.
 *
 * @property input saisie complète, ou null tant qu'un total manque (saisie rapide)
 *   ou qu'une carte n'est pas attribuée (saisie détaillée).
 * @property remaining points des plis restant à attribuer sur 250 ; négatif si la saisie dépasse.
 * @property suggestions points proposés aux joueurs sans total (saisie rapide).
 * @property score résultat de la manche, si la saisie est complète et valide.
 */
data class RoundEntryEvaluation(
    val input: PapayooRoundInput?,
    val remaining: Int,
    val suggestions: Map<PlayerId, Int>,
    val errors: List<PapayooRoundError>,
    val score: PapayooRoundScore?,
)

/** Construit la saisie du domaine à partir du formulaire, et la vérifie. */
object PapayooRoundEntryLogic {

    fun evaluate(
        form: RoundEntryForm,
        players: List<PlayerId>,
        variants: PapayooVariants,
        papayooSuit: PapayooSuit?,
        bets: Map<PlayerId, Int>,
    ): RoundEntryEvaluation {
        val points = trickPoints(form, players)
        val complete = points.size == players.size &&
            (form.mode == EntryMode.TOTAL || form.tally.isComplete)
        val input = if (complete) {
            PapayooRoundInput(
                trickPoints = points,
                papayooSuit = papayooSuit,
                papayooHolder = if (form.mode == EntryMode.TOTAL) form.papayooHolder else form.detailPapayooHolder,
                payooOneHolder = payooOneHolder(form, variants),
                bets = form.bets?.let(::parseNumbers) ?: bets,
            )
        } else {
            null
        }
        val errors = input?.let { PapayooRoundScorer.validate(it, players, variants) }.orEmpty()
        return RoundEntryEvaluation(
            input = input,
            remaining = PapayooMissingPoints.remaining(points),
            suggestions = if (form.mode ==
                EntryMode.TOTAL
            ) {
                PapayooMissingPoints.suggest(points, players)
            } else {
                emptyMap()
            },
            errors = errors,
            score = if (input != null && errors.isEmpty()) PapayooRoundScorer.score(input, players, variants) else null,
        )
    }

    private fun trickPoints(form: RoundEntryForm, players: List<PlayerId>): Map<PlayerId, Int> = when (form.mode) {
        EntryMode.TOTAL -> players.mapNotNull { player ->
            form.totals[player]?.trim()?.toIntOrNull()?.let { player to it }
        }.toMap()

        EntryMode.DETAIL -> form.tally.trickPoints(players)
    }

    private fun payooOneHolder(form: RoundEntryForm, variants: PapayooVariants): PlayerId? = when (form.mode) {
        EntryMode.TOTAL -> form.payooOneHolder.takeIf { variants.payooOneBonus }
        EntryMode.DETAIL -> form.tally.payooOneHolder
    }

    /** Payoos qu'on peut cocher pour [player] : ceux qui ne sont pas déjà attribués à un autre joueur. */
    fun isTakenByOther(form: RoundEntryForm, player: PlayerId, payoo: Int): Boolean =
        form.payoos.any { (owner, cards) -> owner != player && payoo in cards }

    /** Coche ou décoche [payoo] pour [player], sauf s'il appartient déjà à un autre joueur. */
    fun togglePayoo(form: RoundEntryForm, player: PlayerId, payoo: Int): RoundEntryForm {
        if (payoo !in PapayooDeck.PAYOO_MIN..PapayooDeck.PAYOO_MAX || isTakenByOther(form, player, payoo)) return form
        val cards = form.payoos[player].orEmpty()
        val updated = if (payoo in cards) cards - payoo else cards + payoo
        return form.copy(payoos = form.payoos + (player to updated))
    }
}
