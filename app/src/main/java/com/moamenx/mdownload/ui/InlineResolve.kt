package com.moamenx.mdownload.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moamenx.mdownload.data.DownloadKind

/**
 * Everything about a link happens here, on the home screen, under the input. There is no
 * details screen and no sheet: loading, the resolved details, the choices and the errors
 * all live in this one block.
 */
@Composable
fun InlineResolve(vm: HomeViewModel) {
    if (vm.url.isBlank()) return
    when {
        vm.resolving -> InlineLoading()
        vm.resolveFailed -> InlineError(vm)
        else -> InlineDetails(vm)
    }
}

@Composable
private fun InlineLoading() {
    FrostedCard {
        Row(
            Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "Reading the link",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "The engine is asking the site what it has.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InlineDetails(vm: HomeViewModel) {
    FrostedCard {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(kindGradient(vm.kind)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = kindIcon(vm.kind),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = vm.resolvedTitle.ifBlank { vm.url },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = detailsMeta(vm),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = kindExt(vm.kind),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            SectionLabel("Mode")
            Spacer(Modifier.height(8.dp))
            SegmentedPills(
                options = listOf(
                    DownloadKind.VIDEO to "Video",
                    DownloadKind.AUDIO to "Audio",
                    DownloadKind.IMAGE to "Image"
                ),
                selected = vm.kind,
                onSelect = vm::onKindChange
            )
            Spacer(Modifier.height(14.dp))
            SectionLabel("Quality")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                vm.formats.forEach { option ->
                    FormatRow(
                        title = option.title,
                        subtitle = option.subtitle,
                        selected = option.id == vm.quality,
                        onClick = { vm.onFormatChange(option.id) }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            GradientButton(text = "Download", onClick = vm::download)
        }
    }
}

@Composable
private fun InlineError(vm: HomeViewModel) {
    FrostedCard {
        Column(Modifier.padding(18.dp)) {
            Text(
                text = "This link can't be read",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "The engine did not find a media file here. A page that needs a login or a paid " +
                    "account cannot be downloaded, DRM is out of bounds, and a live stream has no file yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (vm.note.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = vm.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuietButton("TRY AGAIN", Modifier.weight(1f), vm::resolve)
                Box(Modifier.weight(1f)) {
                    QuietButton("DOWNLOAD ANYWAY", Modifier.fillMaxWidth(), vm::download)
                }
            }
        }
    }
}

@Composable
private fun FormatRow(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (selected) {
            Box(
                Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

private fun detailsMeta(vm: HomeViewModel): String {
    val parts = mutableListOf<String>()
    val duration = durationLabel(vm.resolvedDuration)
    if (duration.isNotBlank()) parts += duration
    parts += hostLabel(vm.url)
    if (vm.resolvedUploader.isNotBlank()) parts += vm.resolvedUploader
    return parts.joinToString(" · ")
}
