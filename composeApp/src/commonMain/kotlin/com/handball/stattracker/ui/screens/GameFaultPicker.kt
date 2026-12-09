package com.handball.stattracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.handball.stattracker.model.FaultType
import com.handball.stattracker.model.FieldPlayerGameStats

internal val FaultType.label: String
    get() = when (this) {
        FaultType.TECHNICAL -> "Techn. Fehler"
        FaultType.PASS -> "Passfehler"
    }

/**
 * Auswahl der Fehlerart: ein Tipp bucht (bzw. nimmt zurück) und schließt.
 * Beim Zurücknehmen ([removing]) stehen nur Arten mit mindestens einem Fehler zur Wahl.
 */
@Composable
internal fun FaultTypePicker(
    title: String,
    stats: FieldPlayerGameStats?,
    removing: Boolean = false,
    onPick: (FaultType) -> Unit,
    onDismiss: () -> Unit
) {
    val types = FaultType.entries.filter { !removing || (stats != null && it.count(stats) > 0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                types.forEach { type ->
                    val count = stats?.let { type.count(it) } ?: 0
                    FilledTonalButton(
                        onClick = { onPick(type) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    ) {
                        Text(if (count > 0) "${type.label} ($count)" else type.label)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } }
    )
}
