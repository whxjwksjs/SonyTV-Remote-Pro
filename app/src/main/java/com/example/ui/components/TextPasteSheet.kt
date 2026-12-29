package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextPasteSheet(
    clipboardHistory: List<String>,
    onReadClipboard: () -> String,
    onCopyToClipboard: (String) -> Unit,
    onSendToTv: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "TV Text & Clipboard",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Paste passwords, URLs, or search queries straight into the active field on your TV.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Text for TV") },
                placeholder = { Text("Paste or type here…") },
                trailingIcon = {
                    if (draft.isNotEmpty()) {
                        IconButton(onClick = { draft = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear text")
                        }
                    }
                },
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tv_text_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val clip = onReadClipboard()
                        if (clip.isNotEmpty()) draft = clip
                    },
                    modifier = Modifier.weight(1f).testTag("btn_sheet_paste")
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Paste")
                }
                OutlinedButton(
                    onClick = { onCopyToClipboard(draft) },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.weight(1f).testTag("btn_sheet_copy")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onSendToTv(draft, false)
                        onDismiss()
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.weight(1f).testTag("btn_send_text")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Send")
                }
                Button(
                    onClick = {
                        onSendToTv(draft, true)
                        onDismiss()
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.weight(1f).testTag("btn_send_and_submit")
                ) {
                    Text("Send + OK")
                }
            }

            if (clipboardHistory.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "RECENT SNIPPETS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    clipboardHistory.forEach { item ->
                        AssistChip(
                            onClick = { draft = item },
                            label = {
                                Text(
                                    text = if (item.length > 24) item.take(24) + "…" else item,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
