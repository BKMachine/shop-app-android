package net.bkmachine.shopapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import net.bkmachine.shopapp.MainViewModel

private const val MAX_CAPTION_LENGTH = 200

/**
 * Confirms a photo print: pick one of the printers set up in the web app
 * (the last one used is preselected) and add an optional caption.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrintPhotoDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onPrint: (caption: String, alsoUpload: Boolean) -> Unit
) {
    var caption by rememberSaveable { mutableStateOf("") }
    var alsoUpload by rememberSaveable { mutableStateOf(viewModel.uploadWithPrint) }
    var menuExpanded by remember { mutableStateOf(false) }
    val printers = viewModel.printers
    val selectedPrinter = printers.firstOrNull { it.id == viewModel.selectedPrinterId }

    // Refresh each time the dialog opens so printer changes in the web app show up.
    LaunchedEffect(Unit) { viewModel.loadPrinters() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Print photo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (viewModel.isLoadingPrinters && printers.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Loading printers...")
                    }
                }

                viewModel.printersError?.let { error ->
                    Text(text = error, color = MaterialTheme.colorScheme.error)
                }

                if (printers.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = menuExpanded,
                        onExpandedChange = { menuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedPrinter?.name ?: "",
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            label = { Text("Printer") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded) },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            printers.forEach { printer ->
                                DropdownMenuItem(
                                    text = { Text(printer.name) },
                                    onClick = {
                                        viewModel.selectPrinter(printer.id)
                                        menuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= MAX_CAPTION_LENGTH) caption = it },
                    label = { Text("Caption (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = alsoUpload,
                            role = Role.Checkbox,
                            onValueChange = { alsoUpload = it }
                        )
                ) {
                    Checkbox(checked = alsoUpload, onCheckedChange = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Also upload to server")
                }

                Text(
                    text = "Prints fit to the page, with the time the photo was taken in the corner.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(onClick = { onPrint(caption, alsoUpload) }, enabled = selectedPrinter != null) {
                Text("Print")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
