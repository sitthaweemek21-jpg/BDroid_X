package com.example.bd2modmanager.ui.dialogs

import com.example.bd2modmanager.i18n.tr
import com.example.bd2modmanager.i18n.trf
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.bd2modmanager.data.model.*
import com.example.bd2modmanager.ui.components.InstallJobRow
import com.example.bd2modmanager.ui.components.SelectionRow
import android.net.Uri
import com.example.bd2modmanager.data.model.MoveState


@Composable
fun UnpackDialog(
    unpackState: UnpackState,
    inputFile: Uri?,
    onSetInputFile: (Uri) -> Unit,
    onInitiateUnpack: () -> Unit,
    onResetState: () -> Unit,
    onDismiss: () -> Unit
) {
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let { onSetInputFile(it) }
        }
    )

    AlertDialog(
        onDismissRequest = {
            if (unpackState !is UnpackState.Unpacking) {
                onResetState()
                onDismiss()
            }
        },
        icon = { Icon(Icons.Default.Unarchive, contentDescription = tr("Unpack Bundle")) },
        title = { Text(tr("Unpack Bundle")) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                when (val state = unpackState) {
                    is UnpackState.Idle -> {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            SelectionRow(
                                label = tr("Input File:"),
                                value = inputFile?.lastPathSegment ?: tr("Not selected"),
                                onClick = { filePickerLauncher.launch(arrayOf("*/*")) }
                            )
                            Text(tr("Output will be saved to Download/outputs/"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    is UnpackState.Unpacking -> {
                        Text(tr("Unpacking in progress..."), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(16.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(16.dp))
                        Text(state.progressMessage, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                    }
                    is UnpackState.Finished -> {
                        Icon(Icons.Default.CheckCircle, contentDescription = tr("Success"), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(16.dp))
                        Text(tr("Success!"), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(state.message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                    }
                    is UnpackState.Failed -> {
                        Icon(Icons.Default.Error, contentDescription = tr("Failed"), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(16.dp))
                        Text(tr("Operation Failed"), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(state.error, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            if (unpackState is UnpackState.Idle) {
                Button(
                    onClick = onInitiateUnpack,
                    enabled = inputFile != null
                ) {
                    Text(tr("Unpack"))
                }
            }
        },
        dismissButton = {
            if (unpackState !is UnpackState.Unpacking) {
                TextButton(onClick = {
                    onResetState()
                    onDismiss()
                }) {
                    Text(tr("Close"))
                }
            }
        }
    )
}

@Composable
fun ParallelInstallDialog(
    installJobs: List<InstallJob>,
    finalResult: FinalInstallResult?,
    moveState: MoveState,
    onMoveToGame: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = { if (finalResult != null) onDismiss() },
        modifier = Modifier
            .fillMaxHeight(0.8f)
            .fillMaxWidth(0.95f),
        title = {
            Text(tr(if (finalResult == null) "Processing Mods" else "Batch Repack Complete"))
        },
        text = {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    if (finalResult == null) {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(installJobs, key = { it.job.hashedName }) { installJob ->
                                InstallJobRow(installJob)
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.verticalScroll(rememberScrollState())
                        ) {
                            Text(trf("Summary: {succeeded} succeeded, {failed} failed.", "succeeded" to finalResult.successfulJobs, "failed" to finalResult.failedJobs), style = MaterialTheme.typography.titleMedium)
                            
                            // 顯示總耗時
                            if (finalResult.elapsedTimeMs > 0) {
                                val elapsedSeconds = finalResult.elapsedTimeMs / 1000.0
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = trf("Total time: {seconds} seconds", "seconds" to String.format("%.1f", elapsedSeconds)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            
                            if (finalResult.command == null && finalResult.successfulJobs > 0) {
                                Spacer(Modifier.height(16.dp))
                                Text(tr("Installed directly into the game."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                            }
                            finalResult.command?.let {
                                Spacer(Modifier.height(16.dp))
                                
                                when (moveState) {
                                    is MoveState.Success -> {
                                        Icon(Icons.Default.CheckCircle, contentDescription = tr("Success"), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                                        Spacer(Modifier.height(8.dp))
                                        Text(moveState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                                    }
                                    is MoveState.Failed -> {
                                        Icon(Icons.Default.Error, contentDescription = tr("Failed"), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(36.dp))
                                        Spacer(Modifier.height(8.dp))
                                        Text(moveState.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                                        Spacer(Modifier.height(8.dp))
                                        // Fallback to manual command
                                        Text(tr("You can also run this command manually:"), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                                        Spacer(Modifier.height(4.dp))
                                        SelectionContainer {
                                            Text(
                                                text = it,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                                modifier = Modifier
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                                    .padding(12.dp)
                                                    .fillMaxWidth()
                                            )
                                        }
                                    }
                                    is MoveState.Moving -> {
                                        Text(tr("Moving files to game directory..."), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                                        Spacer(Modifier.height(8.dp))
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    }
                                    is MoveState.Idle -> {
                                        if (finalResult.shizukuAvailable) {
                                            Button(onClick = onMoveToGame) {
                                                Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(tr("Move to Game Directory"))
                                            }
                                            Spacer(Modifier.height(8.dp))
                                            Text(tr("Or run this command manually in a root shell:"), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                                        } else {
                                            Text(tr("Run this command in a root shell to move all files:"), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Button(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(it))
                                                Toast.makeText(context, tr("Command copied!"), Toast.LENGTH_SHORT).show()
                                            }
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(tr("Copy Command"))
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        SelectionContainer {
                                            Text(
                                                text = it,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                                modifier = Modifier
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                                    .padding(12.dp)
                                                    .fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                            
                            // 顯示失敗任務的詳細資訊
                            if (finalResult.failedJobDetails.isNotEmpty()) {
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    tr("Failed Groups:"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.height(8.dp))
                                finalResult.failedJobDetails.forEach { failedJob ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(8.dp))
                                            .clickable {
                                                clipboardManager.setText(AnnotatedString(failedJob.error))
                                                Toast.makeText(context, tr("Error log copied!"), Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = trf("Group: {name}...", "name" to failedJob.hashedName.take(16)),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        SelectionContainer {
                                            Text(
                                                text = failedJob.error,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier
                                                    .horizontalScroll(rememberScrollState())
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (finalResult != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(onClick = onDismiss) { Text("OK") }
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
fun UninstallConfirmationDialog(
    targetHash: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (targetHash == null) return

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Warning, contentDescription = tr("Warning")) },
        title = { Text(tr("Confirm Restore")) },
        text = {
            Text(
                trf("Are you sure you want to restore the original file for this group?\n\nTarget: {target}", "target" to targetHash),
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(targetHash) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(tr("Confirm"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel"))
            }
        }
    )
}

@Composable
fun UninstallAllConfirmationDialog(
    visible: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Warning, contentDescription = tr("Warning")) },
        title = { Text(tr("Uninstall All Mods")) },
        text = {
            Text(
                tr("Restore the original file for every bundle this app has modded?\n\nOriginals are restored from local backups when available; otherwise the game downloads them again. Requires Shizuku."),
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(tr("Confirm"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancel"))
            }
        }
    )
}

@Composable
fun UninstallDialog(
    state: UninstallState,
    moveState: MoveState,
    onMoveToGame: () -> Unit,
    onDismiss: () -> Unit
) {
    if (state is UninstallState.Idle) return

    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = {
            if (state !is UninstallState.Downloading) {
                onDismiss()
            }
        },
        icon = {
            when (state) {
                is UninstallState.Downloading -> Icon(Icons.Default.Download, contentDescription = tr("Downloading"))
                is UninstallState.Finished, is UninstallState.Restored -> Icon(Icons.Default.CheckCircle, contentDescription = tr("Success"))
                is UninstallState.Failed -> Icon(Icons.Default.Error, contentDescription = tr("Failed"))
                else -> {}
            }
        },
        title = {
            val text = when (state) {
                is UninstallState.Downloading -> tr("Restoring Original File...")
                is UninstallState.Finished, is UninstallState.Restored -> tr("Restore Successful!")
                is UninstallState.Failed -> tr("Restore Failed")
                else -> ""
            }
            Text(text)
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                when (state) {
                    is UninstallState.Downloading -> {
                        if (state.hashedName.isNotEmpty()) {
                            Text(trf("Downloading original file for: {name}", "name" to state.hashedName), textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(state.progressMessage, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                    }
                    is UninstallState.Finished -> {
                        Text(tr("Original file saved to your Downloads folder."), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        
                        when (moveState) {
                            is MoveState.Success -> {
                                Icon(Icons.Default.CheckCircle, contentDescription = tr("Success"), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(moveState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                            }
                            is MoveState.Failed -> {
                                Icon(Icons.Default.Error, contentDescription = tr("Failed"), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(moveState.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                                Spacer(Modifier.height(8.dp))
                                Text(tr("You can also run this command manually:"), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                                Spacer(Modifier.height(4.dp))
                                SelectionContainer {
                                    Text(
                                        text = state.command,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                            .padding(12.dp)
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                    )
                                }
                            }
                            is MoveState.Moving -> {
                                Text(tr("Moving files to game directory..."), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                            is MoveState.Idle -> {
                                if (state.shizukuAvailable) {
                                    Button(onClick = onMoveToGame) {
                                        Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(tr("Move to Game Directory"))
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(tr("Or run this command manually in a root shell:"), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                                } else {
                                    Text(tr("For advanced users, run this command in a root shell to move the file:"), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                                }
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(state.command))
                                        Toast.makeText(context, tr("Command copied!"), Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(tr("Copy Command"))
                                }
                                Spacer(Modifier.height(8.dp))
                                SelectionContainer {
                                    Text(
                                        text = state.command,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                            .padding(12.dp)
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                    )
                                }
                            }
                        }
                    }
                    is UninstallState.Failed -> Text(state.error, textAlign = TextAlign.Center)
                    is UninstallState.Restored -> Text(state.message, textAlign = TextAlign.Center)
                    else -> {}
                }
            }
        },
        confirmButton = {
            if (state !is UninstallState.Downloading) {
                Button(onClick = onDismiss) {
                    Text("OK")
                }
            }
        },
        dismissButton = null
    )
}

@Composable
fun MergeSpineDialog(state: MergeState, onDismiss: () -> Unit) {
    if (state is MergeState.Idle) return

    AlertDialog(
        onDismissRequest = {
            if (state !is MergeState.Merging) {
                onDismiss()
            }
        },
        icon = {
            when (state) {
                is MergeState.Merging -> Icon(Icons.Default.Merge, contentDescription = tr("Merging"))
                is MergeState.Finished -> Icon(Icons.Default.CheckCircle, contentDescription = tr("Success"))
                is MergeState.Failed -> Icon(Icons.Default.Error, contentDescription = tr("Failed"))
                else -> {}
            }
        },
        title = {
            val text = when (state) {
                is MergeState.Merging -> tr("Merging Spine Assets...")
                is MergeState.Finished -> tr("Merge Successful!")
                is MergeState.Failed -> tr("Merge Failed")
                else -> ""
            }
            Text(text)
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                when (state) {
                    is MergeState.Merging -> {
                        Text(tr("Merging spine assets..."), textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(16.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(state.progressMessage, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                    }
                    is MergeState.Finished -> {
                        Icon(Icons.Default.CheckCircle, contentDescription = tr("Success"), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(state.message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                    }
                    is MergeState.Failed -> {
                        Text(state.error, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
                    }
                    else -> {}
                }
            }
        },
        confirmButton = {
            if (state !is MergeState.Merging) {
                Button(onClick = onDismiss) {
                    Text("OK")
                }
            }
        },
        dismissButton = null
    )
}
