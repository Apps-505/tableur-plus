package com.leclaude.tableurplus.feature.achievements

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.domain.achievements.Achievement
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.achievement_analyst
import com.leclaude.tableurplus.resources.achievement_analyst_rule
import com.leclaude.tableurplus.resources.achievement_boxing_glove
import com.leclaude.tableurplus.resources.achievement_buzzer
import com.leclaude.tableurplus.resources.achievement_buzzer_beater
import com.leclaude.tableurplus.resources.achievement_buzzer_beater_rule
import com.leclaude.tableurplus.resources.achievement_cart
import com.leclaude.tableurplus.resources.achievement_clean_hands
import com.leclaude.tableurplus.resources.achievement_clean_hands_rule
import com.leclaude.tableurplus.resources.achievement_cold_blood
import com.leclaude.tableurplus.resources.achievement_cold_blood_rule
import com.leclaude.tableurplus.resources.achievement_comeback
import com.leclaude.tableurplus.resources.achievement_comeback_rule
import com.leclaude.tableurplus.resources.achievement_crowns
import com.leclaude.tableurplus.resources.achievement_crowns_rule
import com.leclaude.tableurplus.resources.achievement_double_lock
import com.leclaude.tableurplus.resources.achievement_double_lock_rule
import com.leclaude.tableurplus.resources.achievement_fall
import com.leclaude.tableurplus.resources.achievement_free_fall
import com.leclaude.tableurplus.resources.achievement_free_fall_rule
import com.leclaude.tableurplus.resources.achievement_guess_who
import com.leclaude.tableurplus.resources.achievement_guess_who_rule
import com.leclaude.tableurplus.resources.achievement_hat_trick
import com.leclaude.tableurplus.resources.achievement_hat_trick_rule
import com.leclaude.tableurplus.resources.achievement_jackpot
import com.leclaude.tableurplus.resources.achievement_jackpot_rule
import com.leclaude.tableurplus.resources.achievement_knife
import com.leclaude.tableurplus.resources.achievement_mat
import com.leclaude.tableurplus.resources.achievement_metronome
import com.leclaude.tableurplus.resources.achievement_metronome_rule
import com.leclaude.tableurplus.resources.achievement_pawn
import com.leclaude.tableurplus.resources.achievement_pear
import com.leclaude.tableurplus.resources.achievement_regular
import com.leclaude.tableurplus.resources.achievement_regular_rule
import com.leclaude.tableurplus.resources.achievement_scope
import com.leclaude.tableurplus.resources.achievement_shipwreck
import com.leclaude.tableurplus.resources.achievement_shipwreck_rule
import com.leclaude.tableurplus.resources.achievement_sniper
import com.leclaude.tableurplus.resources.achievement_sniper_rule
import com.leclaude.tableurplus.resources.achievement_soap
import com.leclaude.tableurplus.resources.achievement_soft_touch
import com.leclaude.tableurplus.resources.achievement_soft_touch_rule
import com.leclaude.tableurplus.resources.achievement_stowaway
import com.leclaude.tableurplus.resources.achievement_stowaway_rule
import com.leclaude.tableurplus.resources.achievement_sweep
import com.leclaude.tableurplus.resources.achievement_sweep_rule
import com.leclaude.tableurplus.resources.achievement_thermometer
import com.leclaude.tableurplus.resources.achievement_tit_for_tat
import com.leclaude.tableurplus.resources.achievement_tit_for_tat_rule
import com.leclaude.tableurplus.resources.achievement_versatile
import com.leclaude.tableurplus.resources.achievement_versatile_rule
import com.leclaude.tableurplus.resources.achievement_visionary
import com.leclaude.tableurplus.resources.achievement_visionary_rule
import com.leclaude.tableurplus.resources.achievement_wreck
import com.leclaude.tableurplus.resources.icon_boomerang
import com.leclaude.tableurplus.resources.icon_chart_decreasing
import com.leclaude.tableurplus.resources.icon_crown
import com.leclaude.tableurplus.resources.icon_dagger
import com.leclaude.tableurplus.resources.icon_four_leaf_clover
import com.leclaude.tableurplus.resources.icon_locked_with_key
import com.leclaude.tableurplus.resources.icon_money_bag
import com.leclaude.tableurplus.resources.icon_rat
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// Sans `else` : un succès ajouté ne compile qu'avec son nom, son icône et sa condition.

val Achievement.label: StringResource
    get() = when (this) {
        Achievement.CROWNS -> Res.string.achievement_crowns
        Achievement.REGULAR -> Res.string.achievement_regular
        Achievement.HAT_TRICK -> Res.string.achievement_hat_trick
        Achievement.VERSATILE -> Res.string.achievement_versatile
        Achievement.COMEBACK -> Res.string.achievement_comeback
        Achievement.BUZZER_BEATER -> Res.string.achievement_buzzer_beater
        Achievement.GUESS_WHO -> Res.string.achievement_guess_who
        Achievement.FREE_FALL -> Res.string.achievement_free_fall
        Achievement.SWEEP -> Res.string.achievement_sweep
        Achievement.CLEAN_HANDS -> Res.string.achievement_clean_hands
        Achievement.SOFT_TOUCH -> Res.string.achievement_soft_touch
        Achievement.VISIONARY -> Res.string.achievement_visionary
        Achievement.TIT_FOR_TAT -> Res.string.achievement_tit_for_tat
        Achievement.COLD_BLOOD -> Res.string.achievement_cold_blood
        Achievement.DOUBLE_LOCK -> Res.string.achievement_double_lock
        Achievement.ANALYST -> Res.string.achievement_analyst
        Achievement.SNIPER -> Res.string.achievement_sniper
        Achievement.STOWAWAY -> Res.string.achievement_stowaway
        Achievement.METRONOME -> Res.string.achievement_metronome
        Achievement.JACKPOT -> Res.string.achievement_jackpot
        Achievement.SHIPWRECK -> Res.string.achievement_shipwreck
    }

val Achievement.icon: DrawableResource
    get() = when (this) {
        Achievement.CROWNS -> Res.drawable.icon_crown
        Achievement.REGULAR -> Res.drawable.achievement_mat
        Achievement.HAT_TRICK -> Res.drawable.icon_four_leaf_clover
        Achievement.VERSATILE -> Res.drawable.achievement_knife
        Achievement.COMEBACK -> Res.drawable.achievement_boxing_glove
        Achievement.BUZZER_BEATER -> Res.drawable.achievement_buzzer
        Achievement.GUESS_WHO -> Res.drawable.icon_boomerang
        Achievement.FREE_FALL -> Res.drawable.achievement_fall
        Achievement.SWEEP -> Res.drawable.achievement_cart
        Achievement.CLEAN_HANDS -> Res.drawable.achievement_soap
        Achievement.SOFT_TOUCH -> Res.drawable.achievement_pear
        Achievement.VISIONARY -> Res.drawable.achievement_pawn
        Achievement.TIT_FOR_TAT -> Res.drawable.icon_dagger
        Achievement.COLD_BLOOD -> Res.drawable.achievement_thermometer
        Achievement.DOUBLE_LOCK -> Res.drawable.icon_locked_with_key
        Achievement.ANALYST -> Res.drawable.icon_chart_decreasing
        Achievement.SNIPER -> Res.drawable.achievement_scope
        Achievement.STOWAWAY -> Res.drawable.icon_rat
        Achievement.METRONOME -> Res.drawable.achievement_metronome
        Achievement.JACKPOT -> Res.drawable.icon_money_bag
        Achievement.SHIPWRECK -> Res.drawable.achievement_wreck
    }

/** Condition à remplir pour obtenir le palier [step] (à partir de 1). */
@Composable
internal fun Achievement.rule(step: Int): String {
    val count = steps[step - 1]
    return when (this) {
        Achievement.CROWNS -> pluralStringResource(Res.plurals.achievement_crowns_rule, count, count)
        Achievement.REGULAR -> pluralStringResource(Res.plurals.achievement_regular_rule, count, count)
        Achievement.HAT_TRICK -> stringResource(Res.string.achievement_hat_trick_rule)
        Achievement.VERSATILE -> stringResource(Res.string.achievement_versatile_rule)
        Achievement.COMEBACK -> stringResource(Res.string.achievement_comeback_rule)
        Achievement.BUZZER_BEATER -> stringResource(Res.string.achievement_buzzer_beater_rule)
        Achievement.GUESS_WHO -> stringResource(Res.string.achievement_guess_who_rule)
        Achievement.FREE_FALL -> stringResource(Res.string.achievement_free_fall_rule)
        Achievement.SWEEP -> stringResource(Res.string.achievement_sweep_rule)
        Achievement.CLEAN_HANDS -> stringResource(Res.string.achievement_clean_hands_rule)
        Achievement.SOFT_TOUCH -> stringResource(Res.string.achievement_soft_touch_rule)
        Achievement.VISIONARY -> stringResource(Res.string.achievement_visionary_rule)
        Achievement.TIT_FOR_TAT -> stringResource(Res.string.achievement_tit_for_tat_rule)
        Achievement.COLD_BLOOD -> stringResource(Res.string.achievement_cold_blood_rule)
        Achievement.DOUBLE_LOCK -> stringResource(Res.string.achievement_double_lock_rule)
        Achievement.ANALYST -> stringResource(Res.string.achievement_analyst_rule)
        Achievement.SNIPER -> stringResource(Res.string.achievement_sniper_rule)
        Achievement.STOWAWAY -> stringResource(Res.string.achievement_stowaway_rule)
        Achievement.METRONOME -> stringResource(Res.string.achievement_metronome_rule)
        Achievement.JACKPOT -> stringResource(Res.string.achievement_jackpot_rule)
        Achievement.SHIPWRECK -> stringResource(Res.string.achievement_shipwreck_rule)
    }
}
