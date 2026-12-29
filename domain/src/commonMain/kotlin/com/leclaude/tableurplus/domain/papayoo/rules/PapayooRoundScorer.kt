package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants

/** Vérifie et calcule le score d'une manche selon les variantes de la partie. */
object PapayooRoundScorer {

    private const val PAYOO_ONE_BONUS = -10

    /** Liste des erreurs de saisie ; vide si la manche peut être validée. */
    fun validate(
        input: PapayooRoundInput,
        players: List<PlayerId>,
        variants: PapayooVariants,
    ): List<PapayooRoundError> {
        if (input.trickPoints.keys != players.toSet()) return listOf(PapayooRoundError.PlayersMismatch)
        return buildList {
            input.trickPoints.filterValues { it < 0 }.keys.forEach { add(PapayooRoundError.NegativePoints(it)) }
            val total = input.trickPoints.values.sum()
            if (total != PapayooDeck.ROUND_TOTAL) add(PapayooRoundError.WrongTotal(total))
            addAll(holderErrors(input, variants))
            addAll(revengeErrors(input, players, variants))
            addAll(betErrors(input, players, variants))
        }
    }

    /**
     * Erreurs d'une manche saisie ou corrigée : celles de [validate], et un contrôle ajouté depuis. Une manche déjà
     * enregistrée ou importée ne le passe pas : elle reste lisible, avec le même score.
     */
    fun validateEntry(
        input: PapayooRoundInput,
        players: List<PlayerId>,
        variants: PapayooVariants,
    ): List<PapayooRoundError> {
        val holder = input.papayooHolder?.takeIf { it == input.payooOneHolder }
        val bothCards = PapayooDeck.PAPAYOO_VALUE + PapayooDeck.PAYOO_ONE
        // En dessous de 40 points, [validate] refuse déjà le Papayoo.
        val tooFew = holder != null && input.pointsOf(holder) in PapayooDeck.PAPAYOO_VALUE..<bothCards
        return validate(input, players, variants) +
            if (tooFew) listOf(PapayooRoundError.BothCardsWithoutPoints(checkNotNull(holder))) else emptyList()
    }

    /**
     * Score de la manche. La saisie doit être valide (voir [validate]).
     *
     * Grand Chelem : le joueur qui a ramassé les 250 points marque 0 et chacun des autres 250.
     * Il garde le bonus du Payoo 1, puisqu'il l'a forcément ramassé.
     *
     * Paris : un pari est réussi si les points des plis égalent l'annonce ; il rapporte alors l'annonce en négatif.
     * Pendant un Grand Chelem, les paris sont jugés sur les points des plis réellement ramassés
     * (voir docs/REGLES.md).
     *
     * Vengeance : [revenges], vengeances en attente avant la manche. Ses points s'ajoutent en dernier, même à l'auteur
     * d'un Grand Chelem.
     */
    fun score(
        input: PapayooRoundInput,
        players: List<PlayerId>,
        variants: PapayooVariants,
        revenges: List<PapayooRevenge> = emptyList(),
    ): PapayooRoundScore {
        val errors = validate(input, players, variants)
        require(errors.isEmpty()) { "Saisie de manche invalide : $errors" }
        val grandSlam = if (variants.grandSlam) {
            players.firstOrNull { input.trickPoints.getValue(it) == PapayooDeck.ROUND_TOTAL }
        } else {
            null
        }
        val revenge = variants.revenge?.let { variant ->
            PapayooRevengeRules.taken(revenges, giver = input.papayooGiver, holder = input.papayooHolder)
                ?.let { PapayooRevengeTaken(it, points = it.papayoos * variant.points) }
        }
        val scores = players.associateWith { player ->
            val trickPoints = input.trickPoints.getValue(player)
            PapayooPlayerRoundScore(
                trickPoints = trickPoints,
                basePoints = basePoints(player, trickPoints, grandSlam),
                payooOneBonus = if (variants.payooOneBonus && input.payooOneHolder == player) PAYOO_ONE_BONUS else 0,
                bet = betOutcome(input.bets[player], trickPoints, variants),
                revengePoints = revenge?.takeIf { it.revenge.culprit == player }?.points ?: 0,
            )
        }
        return PapayooRoundScore(players = scores, grandSlam = grandSlam, revenge = revenge)
    }

    private fun basePoints(player: PlayerId, trickPoints: Int, grandSlam: PlayerId?): Int = when (grandSlam) {
        null -> trickPoints
        player -> 0
        else -> PapayooDeck.ROUND_TOTAL
    }

    private fun betOutcome(announced: Int?, trickPoints: Int, variants: PapayooVariants): PapayooBetOutcome? {
        val betVariant = variants.bet
        return when {
            betVariant == null || announced == null -> null
            announced == trickPoints -> PapayooBetOutcome.Won(announced)
            else -> PapayooBetOutcome.Lost(announced, betVariant.missPenalty.pointsFor(announced))
        }
    }

    private fun holderErrors(input: PapayooRoundInput, variants: PapayooVariants): List<PapayooRoundError> = buildList {
        val payooOneHolder = input.payooOneHolder
        if (variants.payooOneBonus && payooOneHolder == null) add(PapayooRoundError.PayooOneHolderMissing)
        if (payooOneHolder != null && input.pointsOf(payooOneHolder) < PapayooDeck.PAYOO_ONE) {
            add(PapayooRoundError.HolderWithoutPoints(payooOneHolder))
        }
        val papayooHolder = input.papayooHolder
        if (papayooHolder != null && input.pointsOf(papayooHolder) < PapayooDeck.PAPAYOO_VALUE) {
            add(PapayooRoundError.HolderWithoutPoints(papayooHolder))
        }
    }

    private fun revengeErrors(
        input: PapayooRoundInput,
        players: List<PlayerId>,
        variants: PapayooVariants,
    ): List<PapayooRoundError> = buildList {
        val giver = input.papayooGiver
        if (giver != null && giver !in players) add(PapayooRoundError.PlayersMismatch)
        if (variants.revenge == null) return@buildList
        if (giver == null) add(PapayooRoundError.PapayooGiverMissing)
        if (input.papayooHolder == null) add(PapayooRoundError.PapayooHolderMissing)
    }

    private fun betErrors(
        input: PapayooRoundInput,
        players: List<PlayerId>,
        variants: PapayooVariants,
    ): List<PapayooRoundError> = when {
        input.bets.isEmpty() -> emptyList()

        variants.bet == null -> listOf(PapayooRoundError.BetsNotAllowed)

        !players.containsAll(input.bets.keys) -> listOf(PapayooRoundError.PlayersMismatch)

        else ->
            input.bets
                .filterValues { it !in 0..PapayooDeck.ROUND_TOTAL }
                .keys
                .map { PapayooRoundError.InvalidBet(it) }
    }

    private fun PapayooRoundInput.pointsOf(player: PlayerId): Int = trickPoints[player] ?: 0
}
