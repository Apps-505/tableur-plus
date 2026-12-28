package com.leclaude.tableurplus.data.db.papayoo

import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooDeck

/** Conversion entre les lignes `papayoo_draft_scores` et la saisie de fin de manche pas encore validée. */
object PapayooEntryMapper {

    fun toDomain(detailed: Boolean, scores: List<PapayooDraftScoreEntity>): PapayooEntryDraft {
        fun holder(has: (PapayooDraftScoreEntity) -> Boolean) = scores.firstOrNull(has)?.let { PlayerId(it.playerId) }
        return PapayooEntryDraft(
            detailed = detailed,
            trickPoints = scores.mapNotNull { score -> score.trickPoints?.let { PlayerId(score.playerId) to it } }
                .toMap(),
            papayooHolder = holder { it.hasPapayoo },
            payooOneHolder = holder { it.hasPayooOne },
            payoos = scores.filter { it.payoos != 0 }.associate { PlayerId(it.playerId) to toPayoos(it.payoos) },
            detailPapayooHolder = holder { it.hasDetailPapayoo },
            detailPlayer = holder { it.isDetailPlayer },
            papayooGiver = holder { it.hasPlayedPapayoo },
        )
    }

    private fun toPayoos(bits: Int): Set<Int> =
        (PapayooDeck.PAYOO_MIN..PapayooDeck.PAYOO_MAX).filterTo(mutableSetOf()) { bits and (1 shl it) != 0 }

    fun toEntities(gameId: Long, entry: PapayooEntryDraft): List<PapayooDraftScoreEntity> =
        entry.players.map { player ->
            PapayooDraftScoreEntity(
                gameId = gameId,
                playerId = player.value,
                trickPoints = entry.trickPoints[player],
                hasPapayoo = player == entry.papayooHolder,
                hasPayooOne = player == entry.payooOneHolder,
                payoos = entry.payoos[player].orEmpty().fold(0) { bits, payoo -> bits or (1 shl payoo) },
                hasDetailPapayoo = player == entry.detailPapayooHolder,
                isDetailPlayer = player == entry.detailPlayer,
                hasPlayedPapayoo = player == entry.papayooGiver,
            )
        }
}
