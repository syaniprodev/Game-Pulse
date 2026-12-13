package com.gamepulse.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.core.validation.ManualEntryResult
import com.gamepulse.core.validation.ManualEntryValidator
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.ui.util.minTouchTarget
import com.gamepulse.ui.util.toMessage
import kotlinx.coroutines.launch

@Composable
fun TimerCorrectionDialog(
    timer: UpgradeTimer,
    onDismiss: () -> Unit,
    onSave: suspend (Int) -> Result<Unit>
) {
    val scope = rememberCoroutineScope()
    var minutesText by rememberSaveable(timer.id) { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Koreksi timer") },
        text = {
            Column {
                Text(timer.itemName, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = {
                        minutesText = it.filter(Char::isDigit).take(5)
                        error = null
                    },
                    label = { Text("Sisa waktu (menit)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                error?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                modifier = Modifier.minTouchTarget(),
                onClick = {
                    when (val parsed = ManualEntryValidator.timerMinutes(minutesText)) {
                        is ManualEntryResult.Invalid -> error = parsed.error.toMessage()
                        is ManualEntryResult.Valid -> {
                            saving = true
                            scope.launch {
                                onSave(parsed.value).fold(
                                    onSuccess = { onDismiss() },
                                    onFailure = { error = it.message ?: "Gagal mengoreksi timer." }
                                )
                                saving = false
                            }
                        }
                    }
                },
                enabled = !saving
            ) { Text(if (saving) "Menyimpan..." else "Simpan") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minTouchTarget(),
                enabled = !saving
            ) { Text("Batal") }
        }
    )
}
