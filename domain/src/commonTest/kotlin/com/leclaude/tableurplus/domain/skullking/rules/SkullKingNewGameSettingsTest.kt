package com.leclaude.tableurplus.domain.skullking.rules

import com.leclaude.tableurplus.domain.skullking.fixtures.CAMILLE
import com.leclaude.tableurplus.domain.skullking.fixtures.PAUL
import com.leclaude.tableurplus.domain.skullking.fixtures.SKULL_KING_SETUP
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SkullKingNewGameSettingsTest {

    private fun game(id: Long, activity: Long, setup: SkullKingGameSetup, createdAt: Long = 0) = SkullKingSavedGame(
        id = id,
        createdAt = createdAt,
        setup = setup,
        records = emptyList(),
        finish = null,
        lastActivityAt = activity,
    )

    @Test
    fun blankSettingsHaveNoPlayerAndNoVariant() {
        assertEquals(SkullKingNewGameSettings(emptyList(), SkullKingVariants()), SkullKingNewGameSettings.BLANK)
        assertNull(SkullKingNewGameSettings.fromLast(emptyList()))
    }

    @Test
    fun theLastUsedGameIsProposed() {
        val kraken = SkullKingGameSetup(listOf(PAUL, CAMILLE), firstDealer = PAUL, SkullKingVariants(kraken = true))
        val games = listOf(game(1, activity = 9, setup = kraken), game(2, activity = 5, setup = SKULL_KING_SETUP))
        assertEquals(
            SkullKingNewGameSettings(listOf(PAUL, CAMILLE), SkullKingVariants(kraken = true)),
            SkullKingNewGameSettings.fromLast(games),
        )
        // La dernière utilisée, même créée avant l'autre.
        assertEquals(1, SkullKingNewGameSettings.last(games.map { it.copy(createdAt = it.id) })?.id)
        // Même date d'utilisation : la plus récente.
        val same = games.map { it.copy(lastActivityAt = 9, createdAt = it.id) }
        assertEquals(2, SkullKingNewGameSettings.last(same)?.id)
    }
}
