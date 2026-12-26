package com.leclaude.tableurplus.data.db.skyjo

import com.leclaude.tableurplus.data.db.GameEntity
import com.leclaude.tableurplus.data.db.GamePlayerEntity
import com.leclaude.tableurplus.data.db.RoundEntity
import com.leclaude.tableurplus.data.db.SetupChangeEntity
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameMode
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoRoundDraft
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoFinishState
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoGameSetup
import com.leclaude.tableurplus.domain.skyjo.rules.SkyjoSetupChange
import org.junit.Test
import kotlin.test.assertEquals

class SkyjoMapperTest {

    private val game = GameEntity(
        id = 9,
        type = "skyjo",
        createdAt = 100,
        lastActivityAt = 150,
        finishedAt = 200,
        finishedManually = true,
        sourceGameId = 3,
    )

    private fun round(number: Int, closer: Long, vararg cards: Int) = SkyjoRoundWithScores(
        round = RoundEntity(id = number.toLong(), gameId = 9, number = number, inherited = number == 1),
        details = SkyjoRoundEntity(number.toLong(), closer),
        scores = cards.mapIndexed { index, value -> SkyjoScoreEntity(number.toLong(), 10L + index, value) },
    )

    @Test
    fun `players follow their seats and rounds their numbers`() {
        val saved = SkyjoMapper.toDomain(
            SkyjoGameWithDetails(
                game = game,
                details = SkyjoMapper.toGameEntity(9, SkyjoGameMode.SKYJOBAR.settings).copy(draftCloserId = 10),
                players = listOf(GamePlayerEntity(9, 2, 12), GamePlayerEntity(9, 0, 10), GamePlayerEntity(9, 1, 11)),
                rounds = listOf(round(2, closer = 11, 5, 6, 7), round(1, closer = 12, 1, -2, 3)),
                usedKits = listOf(SkyjoUsedKitEntity(9, 12)),
                draftScores = listOf(SkyjoDraftScoreEntity(9, 11, -4)),
            ),
        )
        assertEquals(listOf(PlayerId(10), PlayerId(11), PlayerId(12)), saved.setup.players)
        assertEquals(SkyjoGameMode.SKYJOBAR.settings, saved.setup.settings)
        assertEquals(listOf(true, false), saved.records.map { it.inherited })
        assertEquals(PlayerId(12), saved.records.first().input.closer)
        assertEquals(
            mapOf(PlayerId(10) to 1, PlayerId(11) to -2, PlayerId(12) to 3),
            saved.records.first().input.scores,
        )
        assertEquals(SkyjoFinishState(at = 200, manual = true), saved.finish)
        assertEquals(3L, saved.sourceGameId)
        assertEquals(setOf(PlayerId(12)), saved.usedKits)
        assertEquals(150, saved.lastActivityAt)
        assertEquals(SkyjoRoundDraft(mapOf(PlayerId(11) to -4), closer = PlayerId(10)), saved.draft)
    }

    @Test
    fun `a round converts back to entities`() {
        val stored = round(1, closer = 11, 1, -2, 3)
        val input = SkyjoMapper.toRecord(stored).input
        assertEquals(stored.details, SkyjoMapper.toRoundEntity(roundId = 1, input))
        assertEquals(stored.scores, SkyjoMapper.toScoreEntities(roundId = 1, input))
    }

    @Test
    fun `a change survives a round trip`() {
        val settings = SkyjoGameSettings(SkyjoGameEnd.RoundCount(8))
        val change =
            SkyjoSetupChange(3, SkyjoGameSetup(listOf(PlayerId(12), PlayerId(10)), settings), mapOf(PlayerId(12) to 40))
        val stored = SkyjoChangeWithPlayers(
            SetupChangeEntity(id = 7, gameId = 9, beforeRound = 3),
            SkyjoMapper.toChangeEntity(changeId = 7, change),
            SkyjoMapper.toChangePlayerEntities(changeId = 7, change).reversed(),
        )
        assertEquals(change, SkyjoMapper.toChange(stored))
    }
}
