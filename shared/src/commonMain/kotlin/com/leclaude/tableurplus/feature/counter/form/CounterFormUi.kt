package com.leclaude.tableurplus.feature.counter.form

import com.leclaude.tableurplus.domain.counter.model.Counter
import com.leclaude.tableurplus.domain.counter.model.CounterEnd
import com.leclaude.tableurplus.domain.model.ScoreOrder
import com.leclaude.tableurplus.domain.repository.CounterUse
import com.leclaude.tableurplus.feature.counter.setup.CounterEndChoices
import com.leclaude.tableurplus.feature.players.NameError

/**
 * Compteur en cours de création ou de modification.
 *
 * @property editing compteur modifié ; null à la création.
 * @property games parties qui l'utilisent : dès la première, « Qui gagne » ne change plus et il ne se supprime plus.
 */
data class CounterFormUi(
    val editing: Counter? = null,
    val games: Int = 0,
    val name: String = "",
    val icon: String,
    val order: ScoreOrder = ScoreOrder.HIGHEST_WINS,
    val end: CounterEnd = CounterEndChoices.DEFAULT_TARGET,
    val nameError: NameError? = null,
    val saving: Boolean = false,
) {
    val orderLocked: Boolean get() = games > 0
    val canBeDeleted: Boolean get() = editing != null && games == 0

    /** À enregistrer ; un nouveau compteur n'a pas encore d'identifiant. */
    fun toCounter() = Counter(id = editing?.id ?: 0, name = name, icon = icon, order = order, end = end)

    companion object {
        fun of(use: CounterUse) = CounterFormUi(
            editing = use.counter,
            games = use.games,
            name = use.counter.name,
            icon = use.counter.icon,
            order = use.counter.order,
            end = use.counter.end,
        )
    }
}

/** Actions du volet. */
data class CounterFormActions(
    val onName: (String) -> Unit = {},
    val onIcon: (String) -> Unit = {},
    val onOrder: (ScoreOrder) -> Unit = {},
    val onEnd: (CounterEnd) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onDismiss: () -> Unit = {},
)
