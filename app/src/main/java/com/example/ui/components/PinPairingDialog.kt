package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.viewmodel.PinPairingUiState

@Composable
fun PinPairingDialog(
    state: PinPairingUiState,
    onSubmitPin: (String) -> Unit,
    onSavePsk: (String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val tv = state.tv ?: return
    var pin by remember(tv.id) { mutableStateOf("") }
    var psk by remember(tv.id) { mutableStateOf(tv.psk) }
    var usePskMode by remember(tv.id) { mutableStateOf(state.pskSuggested) }

    LaunchedEffect(state.pskSuggested) {
        if (state.pskSuggested) {
            usePskMode = true
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pair with ${tv.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !usePskMode,
                        onClick = { usePskMode = false },
                        label = { Text("TV PIN") },
                        modifier = Modifier.weight(1f).testTag("chip_pair_pin")
                    )
                    FilterChip(
                        selected = usePskMode,
                        onClick = { usePskMode = true },
                        label = { Text("Use PSK") },
                        modifier = Modifier.weight(1f).testTag("chip_pair_psk")
                    )
                }

                if (state.isLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Communicating with ${tv.ipAddress}:${tv.port}…", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (usePskMode) {
                    Text(
                        text = "No PIN popup needed. Enter the exact Pre-Shared Key (case-sensitive) configured on your Sony TV.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = psk,
                        onValueChange = { psk = it },
                        label = { Text("Pre-Shared Key (PSK)") },
                        placeholder = { Text("e.g. 0000") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_dialog_psk")
                    )
                    Text(
                        text = "Sony X800H: Settings → Network & Internet → Home network setup → IP control → Authentication → 'Pre-Shared Key' (or 'Normal and Pre-Shared Key').",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = state.message.ifBlank { "Use the 4-digit PIN displayed on your Sony TV screen." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.awaitingPinEntry) {
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { if (it.length <= 4) pin = it.filter(Char::isDigit) },
                            label = { Text("4-Digit TV PIN") },
                            placeholder = { Text("1234") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth().testTag("input_tv_pin")
                        )
                    }
                    Text(
                        text = "TV not showing a PIN? Tap 'Use PSK' above if you set a Pre-Shared Key. Otherwise press Home on the TV and verify Settings → Network & Internet → Home network setup → IP control → Authentication is 'Normal and Pre-Shared Key' and Remote device settings → Control remotely is ON.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                state.errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            if (usePskMode) {
                Button(
                    enabled = !state.isLoading && psk.trim().isNotEmpty(),
                    onClick = { onSavePsk(psk) },
                    modifier = Modifier.testTag("btn_verify_psk")
                ) {
                    Text("Verify PSK")
                }
            } else if (state.awaitingPinEntry) {
                Button(
                    enabled = !state.isLoading && pin.length == 4,
                    onClick = { onSubmitPin(pin) },
                    modifier = Modifier.testTag("btn_submit_pin")
                ) {
                    Text("Pair")
                }
            } else {
                Button(
                    enabled = !state.isLoading,
                    onClick = onRetry
                ) {
                    Text("Retry")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!usePskMode && state.awaitingPinEntry) {
                    TextButton(enabled = !state.isLoading, onClick = onRetry) {
                        Text("Resend")
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
