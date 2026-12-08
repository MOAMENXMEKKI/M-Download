package com.moamenx.mdownload.ui

import android.content.ClipboardManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moamenx.mdownload.data.DownloadKind
import com.moamenx.mdownload.data.DownloadTask

@Composable
fun HomeScreen(vm: HomeViewModel, onOpen: (DownloadTask) -> Unit) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 44.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Header(onUpdateEngine = vm::updateEngine) }

        item {
            Text(
                text = "Paste a link.\nGet the file.",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            PasteCard(
                value = vm.url,
                onValueChange = vm::onUrlChange,
                onPaste = {
                    val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
                    val text = if (clip != null && clip.itemCount > 0) {
                        clip.getItemAt(0).text?.toString().orEmpty()
                    } else {
                        ""
                    }
                    if (text.isNotBlank()) vm.onUrlChange(text.trim())
                }
            )
        }

        item { KindPills(selected = vm.kind, onSelect = vm::onKindChange) }

        if (vm.kind == DownloadKind.VIDEO) {
            item { QualityPills(selected = vm.quality, onSelect = vm::onQualityChange) }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    text = if (vm.resolving) "READING" else "READ LINK",
                    enabled = vm.url.isNotBlank() && !vm.resolving,
                    modifier = Modifier.weight(0.42f),
                    onClick = vm::resolve
                )
                Box(Modifier.weight(0.58f)) {
                    PrimaryButton(
                        text = "DOWNLOAD",
                        enabled = vm.url.isNotBlank(),
                        onClick = vm::enqueue
                    )
                }
            }
        }

        item {
            AnimatedVisibility(
                visible = vm.resolvedTitle.isNotBlank() || vm.note.isNotBlank() || vm.resolvedMeta.isNotBlank(),
                enter = fadeIn() + slideInVertically { it / 4 },
                exit = fadeOut()
            ) {
                PreviewCard(title = vm.resolvedTitle, meta = vm.resolvedMeta, note = vm.note)
            }
        }

        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionLabel("Queue", Modifier.weight(1f))
                if (tasks.any { !it.state.isActive }) {
                    TextButton(onClick = vm::clearFinished) {
                        Text(
                            "CLEAR FINISHED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (tasks.isEmpty()) {
            item { EmptyState() }
        }

        items(tasks, key = { it.id }) { task ->
            TaskCard(
                task = task,
                onCancel = { vm.cancel(task.id) },
                onRetry = { vm.retry(task) },
                onRemove = { vm.remove(task.id) },
                onOpen = { onOpen(task) }
            )
        }
    }
}

@Composable
private fun Header(onUpdateEngine: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            SectionLabel("M Download", color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(2.dp))
            Text(
                "Downloader",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onUpdateEngine) {
            Text(
                "UPDATE ENGINE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SecondaryButton(
    text: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val foreground = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .height(56.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = foreground)
    }
}

@Composable
private fun PreviewCard(title: String, meta: String, note: String) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(18.dp)
    ) {
        SectionLabel("Ready", color = MaterialTheme.colorScheme.primary)
        if (title.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        if (meta.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (note.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyState() {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(horizontal = 18.dp, vertical = 22.dp)
    ) {
        Text(
            text = "Nothing in the queue yet.",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Video at the best quality, audio only, images, or any direct file link. Share a link into M Download from any app, or paste it above.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start
        )
    }
}
