package com.handball.stattracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.handball.stattracker.model.DatabaseSnapshot
import com.handball.stattracker.model.Player
import com.handball.stattracker.model.PlayerRole
import com.handball.stattracker.repository.HandballRepository

/**
 * Kadereintrag bearbeiten (Trainer/Admin): Rolle, Name, E-Mail, Trikotnummern und Position.
 * Gleicher Rahmen wie die Formulare hinter "+" (Handy Vollbild, sonst Dialog).
 */
@Composable
internal fun EditPlayerForm(
    repository: HandballRepository,
    snapshot: DatabaseSnapshot,
    player: Player,
    onDismiss: () -> Unit
) {
    var firstName by remember(player.playerId) { mutableStateOf(player.firstName) }
    var lastName by remember(player.playerId) { mutableStateOf(player.lastName) }
    var email by remember(player.playerId) { mutableStateOf(player.email) }
    var role by remember(player.playerId) { mutableStateOf(player.role) }
    var positionId by remember(player.playerId) { mutableStateOf(player.positionId) }
    var jerseyHome by remember(player.playerId) { mutableStateOf(player.jerseyNumberHomeKit?.toString().orEmpty()) }
    var jerseyAway by remember(player.playerId) { mutableStateOf(player.jerseyNumberAwayKit?.toString().orEmpty()) }

    // Wer gerade auf dem Feld steht, behält seine Rolle (Regel 6+1 / 7+0)
    val onCourt = snapshot.playerGames.any { it.playerId == player.playerId && it.isOnCourt }
    val isStaff = role == PlayerRole.COACH

    CreationFormFrame(
        title = "Bearbeiten",
        actionLabel = "Speichern",
        actionEnabled = firstName.isNotBlank() && lastName.isNotBlank(),
        onAction = {
            val saved = repository.editPlayer(
                playerId = player.playerId,
                firstName = firstName,
                lastName = lastName,
                email = email,
                role = role,
                positionId = positionId,
                jerseyHome = jerseyHome.toIntOrNull(),
                jerseyAway = jerseyAway.toIntOrNull() ?: jerseyHome.toIntOrNull()
            )
            if (saved) onDismiss()
        },
        onClose = onDismiss
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).then(FormContentPadding),
            verticalArrangement = FormFieldSpacing
        ) {
            if (!onCourt) {
                SegmentedChoice(
                    listOf(PlayerRole.FIELD_PLAYER to "Feldspieler", PlayerRole.GOALKEEPER to "Torwart", PlayerRole.COACH to "Staff"),
                    role
                ) { newRole ->
                    role = newRole
                    if (newRole == PlayerRole.GOALKEEPER && positionId == null) {
                        positionId = snapshot.positions.firstOrNull { it.positionName.startsWith("TW") }?.positionId
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(firstName, { firstName = it }, label = { Text("Vorname") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(lastName, { lastName = it }, label = { Text("Nachname") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(email, { email = it }, label = { Text("E-Mail") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (!isStaff) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField("Nr. Heim", jerseyHome, { jerseyHome = it }, Modifier.weight(1f))
                    NumberField("Nr. Auswärts", jerseyAway, { jerseyAway = it }, Modifier.weight(1f))
                }
                DropdownField(
                    label = "Position",
                    options = snapshot.positions.map { it.positionId to it.positionName },
                    selected = positionId,
                    onSelect = { positionId = it }
                )
            }
        }
    }
}
