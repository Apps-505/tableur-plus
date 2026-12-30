package com.leclaude.tableurplus.domain.achievements

import com.leclaude.tableurplus.domain.model.GameType

/**
 * Succès à obtenir (docs/REGLES.md, § 7 « Succès »).
 *
 * @property game jeu où il s'obtient, null pour tous les jeux.
 * @property steps nombre à atteindre pour chaque palier ; un seul palier pour la plupart des succès.
 */
@Suppress("MagicNumber") // Les nombres sont les paliers eux-mêmes, expliqués par chaque succès.
enum class Achievement(val game: GameType?, val steps: List<Int> = listOf(1)) {
    /** Gagner des parties. */
    CROWNS(null, listOf(1, 10, 25)),

    /** Terminer des parties. */
    REGULAR(null, listOf(10, 50, 100)),

    /** Gagner des parties de suite. */
    HAT_TRICK(null, listOf(3)),

    /** Gagner à des jeux différents. */
    VERSATILE(null, listOf(2)),

    /** Gagner après avoir été dernier à la moitié de la partie. */
    COMEBACK(null),

    /** Gagner seul, avec le plus petit écart possible. */
    BUZZER_BEATER(null),

    /** Gagner juste après une partie finie à la dernière place. */
    GUESS_WHO(null),

    /** Perdre plus de trois places en une manche. */
    FREE_FALL(null),

    /** Ramasser tous les points d'une manche. */
    SWEEP(GameType.PAPAYOO),

    /** Ne ramasser aucun point à plusieurs manches d'une partie. */
    CLEAN_HANDS(GameType.PAPAYOO),

    /** Ramasser plusieurs fois le Papayoo dans une partie. */
    SOFT_TOUCH(GameType.PAPAYOO),

    /** Réussir un gros pari. */
    VISIONARY(GameType.PAPAYOO),

    /** Rendre plusieurs Papayoos dans une partie. */
    TIT_FOR_TAT(GameType.PAPAYOO),

    /** Finir une manche avec des cartes sous zéro. */
    COLD_BLOOD(GameType.SKYJO),

    /** Réussir plusieurs fermetures dans une partie. */
    DOUBLE_LOCK(GameType.SKYJO),

    /** Rater une fermeture qui coûte cher. */
    ANALYST(GameType.SKYJO),

    /** Tomber pile sur la limite. */
    SNIPER(GameType.SKYJO),

    /** Réussir une mise à zéro avec beaucoup de cartes. */
    STOWAWAY(GameType.SKULL_KING),

    /** Réussir plusieurs mises de suite dans une partie. */
    METRONOME(GameType.SKULL_KING),

    /** Prendre un gros bonus en une manche. */
    JACKPOT(GameType.SKULL_KING),

    /** Perdre beaucoup de points en une manche. */
    SHIPWRECK(GameType.SKULL_KING),
}
