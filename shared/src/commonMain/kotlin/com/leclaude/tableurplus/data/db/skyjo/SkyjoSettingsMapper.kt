package com.leclaude.tableurplus.data.db.skyjo

import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoVariants

/** Conversion des réglages d'une partie en colonnes, et inversement. */
object SkyjoSettingsMapper {

    fun toColumns(settings: SkyjoGameSettings): SkyjoSettingsColumns {
        val variants = settings.variants
        return SkyjoSettingsColumns(
            pointLimit = settings.pointLimit,
            maxRounds = settings.end.maxRounds,
            closingBonus = variants.closingBonus,
            rescue = variants.rescue,
            milestoneBonus = variants.milestoneBonus,
            survival = variants.survival,
            rescueKit = variants.rescueKit,
            identicalRow = variants.identicalRow,
            straight = variants.straight,
            gambler = variants.gambler,
            gamblerOnLastTurn = variants.gamblerOnLastTurn,
            doubleDiscard = variants.doubleDiscard,
            meFirst = variants.meFirst,
        )
    }

    fun toDomain(columns: SkyjoSettingsColumns): SkyjoGameSettings = SkyjoGameSettings(
        end = columns.pointLimit?.let { SkyjoGameEnd.PointLimit(it, columns.maxRounds) }
            ?: SkyjoGameEnd.RoundCount(checkNotNull(columns.maxRounds) { "Ni limite de points ni nombre de manches" }),
        variants = SkyjoVariants(
            closingBonus = columns.closingBonus,
            rescue = columns.rescue,
            milestoneBonus = columns.milestoneBonus,
            survival = columns.survival,
            rescueKit = columns.rescueKit,
            identicalRow = columns.identicalRow,
            straight = columns.straight,
            gambler = columns.gambler,
            gamblerOnLastTurn = columns.gamblerOnLastTurn,
            doubleDiscard = columns.doubleDiscard,
            meFirst = columns.meFirst,
        ),
    )
}
