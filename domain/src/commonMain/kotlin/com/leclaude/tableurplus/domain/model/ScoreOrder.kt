package com.leclaude.tableurplus.domain.model

/** Sens du score d'une partie : ce que « meilleur » veut dire, pour tout le code commun aux jeux. */
enum class ScoreOrder {
    LOWEST_WINS,
    HIGHEST_WINS,
    ;

    /** Le meilleur score d'abord. */
    fun <T : Comparable<T>> bestFirst(): Comparator<T> = when (this) {
        LOWEST_WINS -> naturalOrder()
        HIGHEST_WINS -> reverseOrder()
    }

    /** Points d'avance de [score] sur [other] ; négatifs s'il est derrière. */
    fun lead(score: Int, other: Int): Int = when (this) {
        LOWEST_WINS -> other - score
        HIGHEST_WINS -> score - other
    }
}
