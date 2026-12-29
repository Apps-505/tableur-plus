package com.leclaude.tableurplus.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.tableurplus.domain.papayoo.model.PapayooDealerRotation
import com.leclaude.tableurplus.domain.papayoo.model.PapayooEntryDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundDraft
import com.leclaude.tableurplus.domain.papayoo.model.PapayooRoundInput
import com.leclaude.tableurplus.domain.papayoo.model.PapayooSuit
import com.leclaude.tableurplus.domain.papayoo.model.PapayooVariants
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameEdit
import com.leclaude.tableurplus.domain.papayoo.rules.PapayooGameSetup
import com.leclaude.tableurplus.testing.assertRefused
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

/** Saisie en cours, correction et modification d'une partie de Papayoo, dans la vraie base. */
@RunWith(AndroidJUnit4::class)
class PapayooRepositoryEditTest : PapayooRepositoryTestBase() {

    @Test
    fun aCorrectedRoundKeepsItsOwnRules() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 300)
        games.addRound(id, round(100, 50, 100, bets = mapOf(seating[1] to 50)))
        // Les paris sont retirés pour la suite : la manche déjà jouée les accepte toujours.
        games.editGame(
            id,
            PapayooGameEdit(
                seating,
                PapayooVariants.NONE,
                seating[1],
                PapayooDealerRotation.CLOCKWISE,
                400,
                emptyMap(),
            ),
        )
        games.replaceLastRound(id, round(110, 40, 100, bets = mapOf(seating[1] to 40)))
        val corrected = game(id)
        assertEquals(0, corrected.progress.totals.getValue(seating[1]))
        assertEquals(300, corrected.records.single().target)
        assertEquals(1, corrected.changes.size)
    }

    @Test
    fun theRoundDraftIsKeptUntilTheRoundIsAdded() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 300)
        val draft = PapayooRoundDraft(papayooSuit = PapayooSuit.HEARTS, bets = mapOf(seating[0] to 50))
        games.saveDraft(id, draft)
        assertEquals(draft, game(id).draft)
        games.saveDraft(id, draft.copy(bets = mapOf(seating[1] to 20)))
        assertEquals(mapOf(seating[1] to 20), game(id).draft.bets)
        games.addRound(id, round(100, 50, 100))
        assertEquals(PapayooRoundDraft.EMPTY, game(id).draft)
    }

    @Test
    fun theRoundEntryIsKeptUntilTheRoundIsAdded() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 300)
        val entry = PapayooEntryDraft(
            detailed = true,
            trickPoints = mapOf(seating[0] to 0, seating[1] to 120),
            papayooHolder = seating[1],
            payooOneHolder = seating[0],
            payoos = mapOf(seating[1] to setOf(1, 7, 20), seating[2] to setOf(2)),
            detailPapayooHolder = seating[2],
            detailPlayer = seating[1],
            papayooGiver = seating[2],
        )
        games.saveEntry(id, entry)
        assertEquals(entry, game(id).entry)
        // Le début de manche s'enregistre à part, sans toucher à la fin.
        games.saveDraft(id, PapayooRoundDraft(papayooSuit = PapayooSuit.HEARTS))
        assertEquals(entry, game(id).entry)
        // Une copie ne reprend pas la manche en cours.
        assertEquals(PapayooEntryDraft.EMPTY, game(games.duplicateGame(id, null)).entry)
        // Changer la cible garde la saisie, changer le donneur l'efface.
        val edit = PapayooGameEdit(seating, variants, seating[0], PapayooDealerRotation.CLOCKWISE, 400, emptyMap())
        games.editGame(id, edit)
        assertEquals(entry, game(id).entry)
        games.editGame(id, edit.copy(nextDealer = seating[1]))
        assertEquals(PapayooEntryDraft.EMPTY, game(id).entry)

        games.saveEntry(id, entry)
        games.addRound(id, round(100, 50, 100))
        assertEquals(PapayooEntryDraft.EMPTY, game(id).entry)
    }

    @Test
    fun deletingARoundErasesTheEntryOfAPlayerWhoNoLongerPlays() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 300)
        games.addRound(id, round(100, 50, 100))
        games.saveEntry(id, PapayooEntryDraft(detailed = true, trickPoints = mapOf(seating[0] to 10)))
        games.deleteLastRound(id)
        assertEquals(mapOf(seating[0] to 10), game(id).entry.trickPoints)

        games.addRound(id, round(100, 50, 100))
        val sam = players.addPlayer("Sam").getOrThrow().id
        games.editGame(
            id,
            PapayooGameEdit(
                seating + sam,
                PapayooVariants.NONE,
                sam,
                PapayooDealerRotation.CLOCKWISE,
                300,
                mapOf(sam to 83),
            ),
        )
        games.saveEntry(id, PapayooEntryDraft(detailed = true, trickPoints = mapOf(sam to 10)))
        games.deleteLastRound(id)
        assertEquals(PapayooEntryDraft.EMPTY, game(id).entry)
    }

    @Test
    fun deletingARoundAlsoDeletesTheChangeMadeAfterIt() = runTest {
        val setup = PapayooGameSetup(seating, variants)
        val id = games.createGame(setup, 300)
        games.addRound(id, round(100, 50, 100))
        games.addRound(id, round(50, 50, 150, bets = mapOf(seating[1] to 50)))
        val direction = PapayooDealerRotation.CLOCKWISE
        games.editGame(
            id,
            PapayooGameEdit(seating, PapayooVariants.NONE, seating[0], direction, 300, emptyMap()),
        )
        assertEquals(3, game(id).changes.single().beforeRound)

        games.deleteLastRound(id)
        val reopened = game(id)
        assertEquals(emptyList(), reopened.changes)
        assertEquals(1, reopened.records.size)
        assertEquals(setup, reopened.progress.setup)
    }

    @Test
    fun deletingARoundRestoresTheTargetChangedAfterIt() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 300)
        val clockwise = PapayooDealerRotation.CLOCKWISE
        games.addRound(id, round(100, 50, 100))
        games.editGame(id, PapayooGameEdit(seating, variants, seating[1], clockwise, 400, emptyMap()))
        games.addRound(id, round(100, 50, 100))
        games.editGame(id, PapayooGameEdit(seating, variants, seating[2], clockwise, 500, emptyMap()))

        // Seule la cible choisie après la manche supprimée est annulée.
        games.deleteLastRound(id)
        assertEquals(400, game(id).target)
        assertEquals(300 to 400, game(id).changes.single().let { it.previousTarget to it.target })
        games.deleteLastRound(id)
        assertEquals(300, game(id).target)
        assertEquals(emptyList(), game(id).changes)
    }

    @Test
    fun editingAGameStoresTheChangeForTheNextRound() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 300)
        games.addRound(id, round(100, 50, 100))
        val sam = players.addPlayer("Sam").getOrThrow().id
        val newSeating = seating + sam
        games.saveDraft(id, PapayooRoundDraft(papayooSuit = PapayooSuit.HEARTS, bets = mapOf(seating[0] to 50)))
        games.editGame(
            id,
            PapayooGameEdit(
                newSeating,
                PapayooVariants.NONE,
                sam,
                PapayooDealerRotation.COUNTERCLOCKWISE,
                400,
                mapOf(sam to 83),
            ),
        )

        val edited = game(id)
        val change = edited.changes.single()
        assertEquals(2, change.beforeRound)
        assertEquals(newSeating, change.setup.players)
        assertEquals(mapOf(sam to 83), change.arrivals)
        assertEquals(300 to 400, change.previousTarget to change.target)
        assertEquals(400, edited.target)
        assertEquals(sam, edited.progress.nextRound.dealer)
        // Joueurs changés pendant une manche commencée : son début est effacé.
        assertEquals(PapayooRoundDraft.EMPTY, edited.draft)

        games.addRound(
            id,
            PapayooRoundInput(trickPoints = mapOf(seating[0] to 50, seating[1] to 50, seating[2] to 50, sam to 100)),
        )
        assertEquals(83 + 100, game(id).progress.totals.getValue(sam))
        // Sam joue désormais : une manche à trois joueurs est refusée.
        assertRefused("PlayersMismatch") {
            games.addRound(id, round(100, 50, 100))
        }
    }

    @Test
    fun changingOnlyVariantsDuringARoundKeepsItsStart() = runTest {
        val id = games.createGame(PapayooGameSetup(seating, variants), 300)
        val draft = PapayooRoundDraft(papayooSuit = PapayooSuit.HEARTS, bets = mapOf(seating[0] to 50))
        games.saveDraft(id, draft)
        val edit =
            PapayooGameEdit(
                seating,
                variants.copy(grandSlam = false),
                seating[0],
                PapayooDealerRotation.CLOCKWISE,
                300,
                emptyMap(),
            )
        games.editGame(id, edit)
        assertEquals(draft, game(id).draft)
        games.editGame(id, edit.copy(variants = PapayooVariants.NONE))
        assertEquals(PapayooRoundDraft(papayooSuit = PapayooSuit.HEARTS), game(id).draft)
        // Retour aux paramètres d'origine : plus aucun changement.
        games.editGame(id, edit.copy(variants = variants))
        assertEquals(emptyList(), game(id).changes)
    }
}
