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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
    onPickHeader: () -> Unit,
    onAdjustHeader: () -> Unit,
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
    val subtitle = when (doneToday) {
        0 -> "Ready when you are"
        1 -> "1 file today"
        else -> "$doneToday files today"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeaderBand(
                path = vm.headerPath,
                scale = vm.headerScale,
                focusX = vm.headerFocusX,
                focusY = vm.headerFocusY,
                onPick = onPickHeader,
                onAdjust = onAdjustHeader
            )
        }

        item { Header(subtitle) }

        item {
            PasteCard(
                value = vm.url,
                onValueChange = vm::onUrlChange,
                onPaste = onPaste,
                onSubmit = { if (vm.url.isNotBlank()) vm.resolve() }
            )
        }

        item { InlineResolve(vm) }

        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionLabel("Queue", Modifier.weight(1f))
                if (tasks.any { !it.state.isActive }) {
                    Text(
                        text = "CLEAR FINISHED",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = vm::clearFinished)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (tasks.isEmpty()) {
            item { EmptyState() }
        }

        items(tasks, key = { it.id }) { task ->
            TaskRow(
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
private fun Header(subtitle: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(15.dp))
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
        Column(Modifier.weight(1f)) {
            Text(
                text = "M Download",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
private fun EmptyState() {
    FrostedCard {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 22.dp)) {
            Text(
                text = "Nothing in the queue yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Video at the best quality, audio only, images, or a direct file link. Share a link into M Download from any app, paste it above, or open the page in Browse.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
