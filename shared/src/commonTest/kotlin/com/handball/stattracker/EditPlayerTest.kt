package com.handball.stattracker

import com.handball.stattracker.model.PlayerRole
import com.handball.stattracker.repository.DemoDataSeed
import com.handball.stattracker.repository.HandballRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Kadereintrag bearbeiten (Demo-Spiel 1: #13 auf der Bank, #3 auf dem Feld). */
class EditPlayerTest {

    private fun demoRepo(canEdit: Boolean = true) = HandballRepository(persistLocally = false).apply {
        replaceSnapshot(DemoDataSeed.createDemoSnapshot())
        setCanEdit(canEdit)
    }

    private fun HandballRepository.player(id: Int) = snapshot.value.players.first { it.playerId == id }

    @Test
    fun editsNamePositionAndNumbers() {
        val repo = demoRepo()
        val before = repo.player(13)
        assertTrue(repo.editPlayer(13, " Max ", "Muster", "max@club.de", before.role, positionId = 2, jerseyHome = 9, jerseyAway = 19))
        val after = repo.player(13)
        assertEquals("Max", after.firstName)
        assertEquals("Muster", after.lastName)
        assertEquals(2, after.positionId)
        assertEquals(9, after.jerseyNumberHomeKit)
        assertEquals(19, after.jerseyNumberAwayKit)
    }

    @Test
    fun becomingStaffClearsPositionAndNumbers() {
        val repo = demoRepo()
        assertTrue(repo.editPlayer(13, "A", "B", "", PlayerRole.COACH, positionId = 2, jerseyHome = 9, jerseyAway = 9))
        val p = repo.player(13)
        assertEquals(PlayerRole.COACH, p.role)
        assertNull(p.positionId)
        assertNull(p.jerseyNumberHomeKit)
    }

    @Test
    fun roleChangeBlockedWhileOnCourtButOtherFieldsAllowed() {
        val repo = demoRepo()
        val p3 = repo.player(3)
        assertFalse(repo.editPlayer(3, p3.firstName, p3.lastName, p3.email, PlayerRole.GOALKEEPER, p3.positionId, 1, 1))
        assertEquals(PlayerRole.FIELD_PLAYER, repo.player(3).role)
        assertTrue(repo.editPlayer(3, p3.firstName, p3.lastName, p3.email, p3.role, p3.positionId, 15, 16))
        assertEquals(16, repo.player(3).jerseyNumberAwayKit)
    }

    @Test
    fun rejectsEmptyNameUnknownPositionAndReadOnlyRole() {
        val repo = demoRepo()
        assertFalse(repo.editPlayer(13, " ", "B", "", PlayerRole.FIELD_PLAYER, null, null, null))
        assertTrue(repo.editPlayer(13, "A", "B", "", PlayerRole.FIELD_PLAYER, positionId = 999, jerseyHome = null, jerseyAway = null))
        assertNull(repo.player(13).positionId, "unbekannte Position wird nicht gespeichert")

        val readOnly = demoRepo(canEdit = false)
        assertFalse(readOnly.editPlayer(13, "X", "Y", "", PlayerRole.FIELD_PLAYER, null, null, null))
    }
}
