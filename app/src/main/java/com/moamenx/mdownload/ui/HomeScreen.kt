package com.moamenx.mdownload.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.moamenx.mdownload.util.Names
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moamenx.mdownload.data.DownloadKind
import com.moamenx.mdownload.data.DownloadTask
import com.moamenx.mdownload.data.TaskState
import java.util.Calendar

@Composable
fun HomeScreen(
    vm: HomeViewModel,
    onOpen: (DownloadTask) -> Unit,
    onPaste: () -> Unit,
    onSeeAll: () -> Unit,
    contentPadding: PaddingValues
) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val todayStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val doneToday = tasks.count { it.state == TaskState.COMPLETED && it.updatedAt >= todayStart }
    var pendingDelete by remember { mutableStateOf<DownloadTask?>(null) }
    val recent = tasks.sortedByDescending { it.updatedAt }.take(4)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { AppHeader() }

        item { DownloadsTitle(doneToday) }

        item {
            PasteCard(
                value = vm.url,
                onValueChange = vm::onUrlChange,
                onPaste = onPaste,
                onSubmit = { if (vm.url.isNotBlank()) vm.resolve() },
                kindSelector = {
                    SegmentedPills(
                        options = listOf(
                            DownloadKind.VIDEO to "Video · Max",
                            DownloadKind.AUDIO to "Audio",
                            DownloadKind.IMAGE to "Image"
                        ),
                        selected = vm.kind,
                        onSelect = vm::onKindChange
                    )
                }
            )
        }

        item { InlineResolve(vm) }

        item { ActiveDownload(vm, tasks) }

        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "See all",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onSeeAll)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }

        if (recent.isEmpty()) {
            item { EmptyState() }
        }

        items(recent, key = { it.id }) { task ->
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
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Keep") }
            }
        )
    }
}

@Composable
private fun AppHeader() {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(LocalAccentBrush.current),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "M",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = "M Download",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "MM",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun DownloadsTitle(doneToday: Int) {
    Column {
        Text(
            text = "Downloads",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Success)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = when (doneToday) {
                    0 -> "Nothing yet today"
                    1 -> "1 file today"
                    else -> "$doneToday files today"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

/** One row of the recent list: the file, where it came from, and where it stands. */
@Composable
fun RecentRow(
    task: DownloadTask,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val active = task.state.isActive
    if (active) {
        val accent = LocalAccentBrush.current
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(accent)
                .clickable(onClick = onCancel)
        ) {
            Row(
                Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Glyphs.play,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = task.fileName.ifBlank { task.title.ifBlank { "Download" } },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = rowMeta(task),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${task.progress.coerceIn(0, 100)}%",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(Color.White.copy(alpha = 0.25f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth((task.progress / 100f).coerceIn(0.02f, 1f))
                        .height(5.dp)
                        .background(Color.White)
                )
            }
        }
        return
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable {
                when (task.state) {
                    TaskState.FAILED -> onRetry()
                    TaskState.COMPLETED -> onOpen()
                    else -> Unit
                }
            }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ThumbnailTile(kind = task.kind, dim = task.state != TaskState.COMPLETED)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = task.fileName.ifBlank { task.title.ifBlank { "Download" } },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (task.state == TaskState.FAILED && task.error.isNotBlank()) {
                    task.error
                } else {
                    rowMeta(task)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (task.state == TaskState.FAILED) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        when (task.state) {
            TaskState.COMPLETED -> Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Success.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Glyphs.shield,
                    contentDescription = null,
                    tint = Success,
                    modifier = Modifier.size(13.dp)
                )
            }
            TaskState.FAILED -> StatusPill(
                text = "RETRY",
                background = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                foreground = MaterialTheme.colorScheme.error
            )
            TaskState.CANCELED -> StatusPill(
                text = "CANCELED",
                background = MaterialTheme.colorScheme.surfaceVariant,
                foreground = MaterialTheme.colorScheme.onSurfaceVariant
            )
            else -> StatusPill(
                text = "QUEUED",
                background = MaterialTheme.colorScheme.surfaceVariant,
                foreground = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!task.state.isActive) {
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Glyphs.trash,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

/** source · quality · size, the way the row reads. */
private fun rowMeta(task: DownloadTask): String {
    val parts = mutableListOf<String>()
    Names.site(task.sourceUrl.ifBlank { task.url }).takeIf { it.isNotBlank() }?.let { parts.add(it) }
    when (task.kind) {
        DownloadKind.AUDIO -> parts.add("Audio")
        DownloadKind.IMAGE -> parts.add("Image")
        DownloadKind.FILE -> Unit
        DownloadKind.VIDEO -> parts.add(if (task.quality == "best") "Max" else task.quality + "p")
    }
    task.mimeType.substringAfter('/', "").takeIf { it.isNotBlank() }?.let { parts.add(it.uppercase()) }
    if (task.sizeBytes > 0) parts.add(sizeLabel(task.sizeBytes))
    return parts.joinToString(" · ")
}

private fun sourceOf(url: String): String? {
    val host = runCatching { java.net.URI(url).host.orEmpty() }.getOrDefault("")
    if (host.isBlank()) return null
    val cleaned = host.removePrefix("www.").removePrefix("m.")
    return cleaned.substringBefore('.').replaceFirstChar { it.uppercase() }
}

private fun sizeLabel(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1) String.format("%.1f MB", mb) else String.format("%.0f KB", bytes / 1024.0)
}

@Composable
private fun EmptyState() {
    FrostedCard {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 22.dp)) {
            Text(
                text = "Nothing downloaded yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Video at the best quality, audio only, images, or a direct file link. Share a link into M Download from any app, or paste it above.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
