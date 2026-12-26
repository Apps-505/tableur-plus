package com.leclaude.tableurplus.feature.setup

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.model.PlayerId
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.Int
import kotlin.Long
import kotlin.Unit
import kotlin.collections.List

/** Glisser-déposer des joueurs à table, dans une liste dont la clé est leur identifiant. */
@Composable
internal fun rememberSeatReorderState(
    listState: LazyListState,
    onMoveSeat: (PlayerId, PlayerId) -> Unit,
): ReorderableLazyListState = rememberReorderableLazyListState(listState) { from, to ->
    val fromId = from.key as? Long
    val toId = to.key as? Long
    if (fromId != null && toId != null) onMoveSeat(PlayerId(fromId), PlayerId(toId))
}

/** Copie de la liste où [item] a pris la place de [target] (glisser-déposer) ; inchangée si l'un des deux manque. */
internal fun <T> List<T>.movedTo(item: T, target: T): List<T> {
    val from = indexOf(item)
    val to = indexOf(target)
    if (from < 0 || to < 0) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}

/** Copie de la liste où [item] a avancé de [offset] places ; inchangée au bord de la liste. */
internal fun <T> List<T>.shifted(item: T, offset: Int): List<T> {
    val index = indexOf(item)
    val target = if (index < 0) null else getOrNull(index + offset)
    return if (target == null) this else movedTo(item, target)
}
