package com.leclaude.tableurplus.domain.papayoo.rules

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants

/**
 * Joueurs (dans l'ordre autour de la table), variantes et distribution d'une partie.
 *
 * @property firstDealer joueur qui distribue la première manche.
 * @property dealerRotation sens dans lequel la distribution tourne ensuite.
 */
data class PapayooGameSetup(
    val players: List<PlayerId>,
    val variants: PapayooVariants,
    val firstDealer: PlayerId = players.first(),
    val dealerRotation: PapayooDealerRotation = PapayooDealerRotation.CLOCKWISE,
) {
    init {
        require(PapayooDealRules.isValidPlayerCount(players.size)) { "Nombre de joueurs invalide : ${players.size}" }
        require(players.distinct().size == players.size) { "Un joueur figure deux fois" }
        require(firstDealer in players) { "Le premier donneur doit être un joueur de la partie" }
    }

    /** Joueur qui distribue la manche [roundNumber] (à partir de 1). */
    fun dealer(roundNumber: Int): PlayerId {
        require(roundNumber >= 1) { "Les manches sont numérotées à partir de 1 : $roundNumber" }
        val step = when (dealerRotation) {
            PapayooDealerRotation.CLOCKWISE -> 1
            PapayooDealerRotation.COUNTERCLOCKWISE -> -1
        }
        val index = players.indexOf(firstDealer) + step * (roundNumber - 1)
        return players[index.mod(players.size)]
    }
}

/**
 * Une manche enregistrée.
 *
 * @property target score cible en vigueur quand la manche a été jouée. La cible peut être relevée
 * pour reprendre une partie terminée ; garder la cible de chaque manche évite de réécrire
 * l'historique de la variante « Score exact ».
 * @property inherited vrai pour une manche copiée depuis une autre partie (partie dupliquée) :
 * elle compte dans les scores mais pas dans les statistiques.
 */
data class PapayooRoundRecord(val input: PapayooRoundInput, val target: Int, val inherited: Boolean = false)

/**
 * Règles d'une manche : joueurs présents dans l'ordre autour de la table, variantes, donneur.
 *
 * @property passRound rang de la manche dans le cycle d'écart (repart à 1 quand la rotation de l'écart
 *   ou le nombre de joueurs change en cours de partie).
 * @property revenges vengeances en attente avant la manche (variante « Vengeance »).
 */
data class PapayooRoundRules(
    val number: Int,
    val players: List<PlayerId>,
    val variants: PapayooVariants,
    val dealer: PlayerId,
    val passRound: Int,
    val revenges: List<PapayooRevenge> = emptyList(),
) {
    /** Dons d'écart de la manche, vide pour une manche sans écart. */
    val passes: List<PapayooPass> get() = PapayooPassPlanner.passes(passRound, players, variants.passRotation)
}

/**
 * Une manche calculée.
 *
 * @property rules règles en vigueur pour cette manche (joueurs, variantes, donneur).
 * @property halved joueurs dont le score a été divisé par deux (variante « Score exact »).
 * @property totalsAfter scores cumulés des joueurs présents après cette manche.
 */
data class PapayooProgressRound(
    val number: Int,
    val record: PapayooRoundRecord,
    val rules: PapayooRoundRules,
    val score: PapayooRoundScore,
    val halved: Set<PlayerId>,
    val totalsAfter: Map<PlayerId, Int>,
)

/**
 * État d'une partie après ses manches et ses changements de paramètres.
 *
 * @property setup paramètres en vigueur pour la prochaine manche (joueurs présents, variantes…).
 * @property totals scores des joueurs présents : base du classement et de la fin de partie.
 * @property changes changements de paramètres, dans l'ordre des manches.
 * @property nextRound règles de la prochaine manche.
 * @property allPlayers tous les joueurs ayant pris part à la partie, dans l'ordre de leur arrivée.
 * @property departed score au moment de leur départ des joueurs qui ont quitté la partie (hors classement).
 */
data class PapayooGameProgress(
    val setup: PapayooGameSetup,
    val rounds: List<PapayooProgressRound>,
    val totals: Map<PlayerId, Int>,
    val target: Int,
    val changes: List<PapayooSetupChange> = emptyList(),
    val nextRound: PapayooRoundRules =
        PapayooRoundRules(rounds.size + 1, setup.players, setup.variants, setup.firstDealer, 1),
    val allPlayers: List<PlayerId> = setup.players,
    val departed: Map<PlayerId, Int> = emptyMap(),
) {
    /** Vrai dès qu'un joueur atteint ou dépasse la cible : la partie est alors terminée. */
    val isTargetReached: Boolean get() = totals.values.any { it >= target }

    val ranking: List<PapayooRankedPlayer> get() = PapayooRanking.of(totals)

    val winners: Set<PlayerId> get() = PapayooRanking.winners(totals)

    /** Numéro de la prochaine manche à jouer. */
    val nextRoundNumber: Int get() = rounds.size + 1

    /** Points restants avant la cible pour [player] (négatif si elle est dépassée). */
    fun remainingBeforeTarget(player: PlayerId): Int = target - totals.getValue(player)

    /** Changement décidé avant la manche [roundNumber], s'il y en a un. */
    fun changeBefore(roundNumber: Int): PapayooSetupChange? = changes.firstOrNull { it.beforeRound == roundNumber }
}

/** Rejoue les manches d'une partie pour obtenir scores cumulés, classement et fin de partie. */
object PapayooGameEngine {

    private const val HALF = 2

    /**
     * [changes] : changements de paramètres ; chacun s'applique à partir de sa manche, et un changement
     * placé après la dernière manche enregistrée vaut pour la prochaine.
     */
    fun progress(
        setup: PapayooGameSetup,
        records: List<PapayooRoundRecord>,
        currentTarget: Int,
        changes: List<PapayooSetupChange> = emptyList(),
    ): PapayooGameProgress {
        require(currentTarget > 0) { "La cible doit être positive : $currentTarget" }
        val sorted = changes.sortedBy { it.beforeRound }
        require(
            sorted.map {
                it.beforeRound
            }.distinct().size == sorted.size,
        ) { "Deux changements avant la même manche" }
        require(sorted.all { it.beforeRound in 1..records.size + 1 }) { "Changement placé après la prochaine manche" }
        val state = Replay(setup)
        val rounds = records.mapIndexed { index, record ->
            val number = index + 1
            sorted.firstOrNull { it.beforeRound == number }?.let { state.apply(it) }
            state.play(number, record)
        }
        sorted.firstOrNull { it.beforeRound == records.size + 1 }?.let { state.apply(it) }
        return PapayooGameProgress(
            setup = state.setup,
            rounds = rounds,
            totals = state.totals.toMap(),
            target = currentTarget,
            changes = sorted,
            nextRound = state.rules(records.size + 1),
            allPlayers = state.everyone.toList(),
            departed = state.departed.toMap(),
        )
    }

    /** État pendant le rejeu des manches. */
    private class Replay(var setup: PapayooGameSetup) {
        val totals = LinkedHashMap(setup.players.associateWith { 0 })
        val everyone = LinkedHashSet(setup.players)
        val departed = LinkedHashMap<PlayerId, Int>()

        /** Vengeances en attente avant la prochaine manche. */
        private var revenges = emptyList<PapayooRevenge>()

        /** Première manche des paramètres en vigueur (donneur) et du cycle d'écart en cours. */
        private var segmentStart = 1
        private var passStart = 1

        fun apply(change: PapayooSetupChange) {
            val before = setup.players
            val after = change.setup.players
            val arriving = after.filterNot { it in before }.toSet()
            require(change.arrivals.keys == arriving) {
                "Score d'arrivée manquant ou en trop : ${change.arrivals.keys}"
            }
            before.filterNot { it in after }.forEach { departed[it] = totals.getValue(it) }
            val previous = totals.toMap()
            totals.clear()
            after.forEach { player ->
                totals[player] = change.arrivals[player] ?: previous.getValue(player)
                departed.remove(player)
                everyone += player
            }
            val passChanged = change.setup.variants.passRotation != setup.variants.passRotation
            if (passChanged || after.size != before.size) passStart = change.beforeRound
            segmentStart = change.beforeRound
            // Un départ ou l'arrêt de la variante efface les vengeances en attente, même en cas de retour.
            revenges = revenges.filter {
                change.setup.variants.revenge != null && it.avenger in after && it.culprit in after
            }
            setup = change.setup
        }

        fun rules(number: Int) = PapayooRoundRules(
            number = number,
            players = setup.players,
            variants = setup.variants,
            dealer = setup.dealer(number - segmentStart + 1),
            passRound = number - passStart + 1,
            revenges = revenges,
        )

        fun play(number: Int, record: PapayooRoundRecord): PapayooProgressRound {
            val rules = rules(number)
            val score = PapayooRoundScorer.score(record.input, rules.players, rules.variants, rules.revenges)
            if (rules.variants.revenge != null) revenges = PapayooRevengeRules.after(revenges, record.input)
            rules.players.forEach { totals[it] = totals.getValue(it) + score.totalOf(it) }
            val halved = applyExactScore(totals, record.target, rules.variants)
            return PapayooProgressRound(number, record, rules, score, halved, totals.toMap())
        }
    }

    /** Divise par deux (arrondi inférieur) le score de qui tombe pile sur la cible. */
    private fun applyExactScore(
        totals: MutableMap<PlayerId, Int>,
        target: Int,
        variants: PapayooVariants,
    ): Set<PlayerId> {
        if (!variants.exactScore) return emptySet()
        val halved = totals.filterValues { it == target }.keys
        halved.forEach { totals[it] = target.floorDiv(HALF) }
        return halved
    }
}
