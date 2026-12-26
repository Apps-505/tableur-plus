package com.leclaude.tableurplus.data.db.skyjo

import com.leclaude.tableurplus.domain.skyjo.model.GameEnd
import com.leclaude.tableurplus.domain.skyjo.model.SkyjoGameSettings
import com.leclaude.tableurplus.domain.skyjo.model.Variants

/** Conversion des réglages d'une partie en colonnes, et inversement. */
object SkyjoSettingsMapper {

    fun toColumns(settings: SkyjoGameSettings): SettingsColumns {
        val variants = settings.variants
        return SettingsColumns(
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
        )
    }

    fun toDomain(columns: SettingsColumns): SkyjoGameSettings = SkyjoGameSettings(
        end = columns.pointLimit?.let { GameEnd.PointLimit(it, columns.maxRounds) }
            ?: GameEnd.RoundCount(checkNotNull(columns.maxRounds) { "Ni limite de points ni nombre de manches" }),
        variants = Variants(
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
        ),
    )
}
