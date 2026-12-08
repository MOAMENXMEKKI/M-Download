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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Files",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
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
                onOpen = { onOpen(task) }
            )
        }
    }
}
