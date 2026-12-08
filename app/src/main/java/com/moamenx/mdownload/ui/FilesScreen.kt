package com.moamenx.mdownload.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moamenx.mdownload.data.DownloadTask
import com.moamenx.mdownload.data.TaskState

/** Everything the app has saved, newest first. The same row the home screen uses. */
@Composable
fun FilesScreen(
    vm: HomeViewModel,
    onOpen: (DownloadTask) -> Unit,
    contentPadding: PaddingValues
) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val files = tasks.sortedWith(compareByDescending<DownloadTask> { it.state == TaskState.COMPLETED }
        .thenByDescending { it.updatedAt })
    val finished = files.count { !it.state.isActive }
    var pendingDelete by remember { mutableStateOf<DownloadTask?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Files",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                if (finished > 0) {
                    Text(
                        text = "CLEAR FINISHED",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { confirmClear = true }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }
        if (files.isEmpty()) {
            item {
                FrostedCard {
                    Column(Modifier.padding(18.dp)) {
                        Text(
                            text = "No files yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Finished downloads land here, and they stay in Downloads/M Download on the phone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        items(files, key = { it.id }) { task ->
            RecentRow(
                task = task,
                onCancel = { vm.cancel(task.id) },
                onRetry = { vm.retry(task) },
                onOpen = { onOpen(task) },
                onDelete = { pendingDelete = task }
            )
        }
    }

    val doomed = pendingDelete
    if (doomed != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete this download?") },
            text = {
                Text(
                    (doomed.fileName.ifBlank { "This file" }) +
                        " is removed from the phone as well as from the list. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(doomed)
                    pendingDelete = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Keep") } }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear finished downloads?") },
            text = { Text("$finished finished item${if (finished == 1) "" else "s"} and the files themselves are removed. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearFinished()
                    confirmClear = false
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Keep") } }
        )
    }
}
