package com.leclaude.tableurplus.feature.papayoo.setup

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
