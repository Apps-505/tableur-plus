package com.leclaude.tableurplus.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.model.Player
import com.leclaude.tableurplus.domain.model.PlayerId
import com.leclaude.tableurplus.domain.skullking.model.SkullKingPlayerRound
import com.leclaude.tableurplus.domain.skullking.model.SkullKingRoundInput
import com.leclaude.tableurplus.domain.skullking.model.SkullKingVariants
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingFinishState
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingGameSetup
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingRoundRecord
import com.leclaude.tableurplus.domain.skullking.rules.SkullKingSavedGame
import com.leclaude.tableurplus.feature.skullking.game.SkullKingGameActions
import com.leclaude.tableurplus.feature.skullking.game.SkullKingGameScreen
import com.leclaude.tableurplus.feature.skullking.game.SkullKingGameUiMapper
import com.leclaude.tableurplus.feature.skullking.game.SkullKingGameUiState
import com.leclaude.tableurplus.feature.skullking.game.SkullKingRulesDialog
import com.leclaude.tableurplus.testing.SampleGames
import com.leclaude.tableurplus.testing.SkullKingSampleGames
import com.leclaude.tableurplus.ui.games.PlayableGame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Écran d'une partie de Skull King et rappel des règles. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h1500dp-xhdpi")
class SkullKingGameScreenshotTest : ScreenshotTest() {

    private fun capture(
        name: String,
        game: SkullKingSavedGame,
        darkTheme: Boolean = false,
        players: List<Player> = SampleGames.players,
    ) = capture(name, darkTheme) {
        val state = SkullKingGameUiState(loading = false, SkullKingGameUiMapper.map(game, players))
        SkullKingGameScreen(PlayableGame.COUNTER, state, SkullKingGameActions())
    }

    @Test
    fun inProgress() = capture(
        "skull_king_game_dark",
        SkullKingSampleGames.game(SkullKingSampleGames.fiveRounds),
        darkTheme = true,
    )

    @Test
    fun tied() = capture(
        "skull_king_game_tied",
        SkullKingSampleGames.game(SkullKingSampleGames.tenRounds)
            .copy(finish = SkullKingFinishState(at = 1, manual = false)),
    )

    /** Huit joueurs sur un petit téléphone, avec les plus longs scores. */
    @Test
    @Config(sdk = [35], qualifiers = "fr-w360dp-h1900dp-xhdpi")
    fun eightPlayers() {
        val names = listOf("Camille", "Paul", "Julie", "Sam", "Hugo", "Inès", "Maximilien-Alexandre", "Zoé")
        val players = names.mapIndexed { index, name -> Player(PlayerId(index + 1L), name, "fox") }
        val rounds = (1..10).map { round ->
            val cards = minOf(round, 8)
            // Le premier joueur prend tout, avec le plus gros bonus ; les autres tentent zéro ou la totalité.
            val lines = players.mapIndexed { index, player ->
                player.id to when (index) {
                    0 -> SkullKingPlayerRound(bid = cards, tricks = cards, bonus = 240)
                    1, 2, 3 -> SkullKingPlayerRound(bid = 0, tricks = 0)
                    else -> SkullKingPlayerRound(bid = cards, tricks = 0)
                }
            }
            SkullKingRoundRecord(cards, SkullKingRoundInput(lines.toMap()))
        }
        val setup = SkullKingGameSetup(players.map { it.id }, players.first().id)
        capture(
            "skull_king_game_eight",
            SkullKingSavedGame(1, SkullKingSampleGames.game().createdAt, setup, rounds, finish = null, roundCount = 11),
            players = players,
        )
    }

    @Test
    fun rules() = capture("skull_king_rules", screen = true) {
        SkullKingRulesDialog(SkullKingVariants(kraken = true, loot = true), playerCount = 8, onDismiss = {})
    }
}
