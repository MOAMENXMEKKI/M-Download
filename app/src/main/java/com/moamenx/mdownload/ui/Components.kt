package com.moamenx.mdownload.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moamenx.mdownload.data.DownloadKind
import com.moamenx.mdownload.data.DownloadTask
import com.moamenx.mdownload.data.TaskState

private val CardShape = RoundedCornerShape(26.dp)

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = modifier
    )
}

@Composable
fun FrostedCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val style = LocalCardStyle.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = style.elevation,
                shape = CardShape,
                ambientColor = Color(0x1A6B5CFF),
                spotColor = Color(0x1F4E8CFF)
            )
            .then(if (style.hairline) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CardShape) else Modifier)
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
    ) {
        content()
    }
}

@Composable
fun PasteCard(
    value: String,
    onValueChange: (String) -> Unit,
    onPaste: () -> Unit,
    onSubmit: () -> Unit,
    kindSelector: (@Composable () -> Unit)? = null
) {
    FrostedCard {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Paste a link", Modifier.weight(1f))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Success)
                    )
                    Spacer(Modifier.width(6.dp))
                    SectionLabel("Auto-detect", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Glyphs.link,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = "Paste or share a link",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.width(8.dp))
                GradientCircleButton(onClick = onSubmit, icon = Glyphs.download)
            }
            if (kindSelector != null) {
                Spacer(Modifier.height(12.dp))
                kindSelector()
            }
            Spacer(Modifier.height(10.dp))
            // Always visible, so a blocked automatic clipboard read is never a dead end.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                        .clickable(onClick = onPaste)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Glyphs.copy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "PASTE FROM CLIPBOARD",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "or share a link to M Download",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun GradientCircleButton(onClick: () -> Unit, icon: ImageVector, enabled: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, label = "press")
    Box(
        Modifier
            .size(44.dp)
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(LocalAccentBrush.current)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun GradientButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, label = "press")
    val quiet = MaterialTheme.colorScheme.surfaceVariant
    val fill = if (enabled) LocalAccentBrush.current else Brush.linearGradient(listOf(quiet, quiet))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .scale(scale)
            .clip(RoundedCornerShape(20.dp))
            .background(fill)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun QuietButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun SegmentedPills(
    options: List<Pair<DownloadKind, String>>,
    selected: DownloadKind,
    onSelect: (DownloadKind) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onSelect(value) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun GradientProgress(fraction: Float, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "progress")
    Box(
        modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .clip(RoundedCornerShape(3.dp))
                .background(LocalAccentBrush.current)
        )
    }
}

@Composable
internal fun kindGradient(kind: DownloadKind): Brush {
    val palette = LocalKindPalette.current
    return when (kind) {
        DownloadKind.VIDEO -> palette.video
        DownloadKind.AUDIO -> palette.audio
        DownloadKind.IMAGE -> palette.image
        DownloadKind.FILE -> palette.file
    }
}

internal fun kindIcon(kind: DownloadKind): ImageVector = when (kind) {
    DownloadKind.VIDEO -> Glyphs.play
    DownloadKind.AUDIO -> Glyphs.music
    DownloadKind.IMAGE -> Glyphs.image
    DownloadKind.FILE -> Glyphs.file
}

internal fun kindLabel(kind: DownloadKind): String = when (kind) {
    DownloadKind.VIDEO -> "VIDEO SOURCE"
    DownloadKind.AUDIO -> "AUDIO ONLY"
    DownloadKind.IMAGE -> "IMAGE"
    DownloadKind.FILE -> "DIRECT FILE"
}

internal fun kindExt(kind: DownloadKind): String = when (kind) {
    DownloadKind.VIDEO -> "MP4"
    DownloadKind.AUDIO -> "MP3"
    DownloadKind.IMAGE -> "IMAGE"
    DownloadKind.FILE -> "FILE"
}

@Composable
fun ThumbnailTile(kind: DownloadKind, dim: Boolean = false) {
    val quiet = Brush.linearGradient(listOf(Color(0xFFF0F0F6), Color(0xFFE7E8F0)))
    Box(
        Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (dim) quiet else kindGradient(kind)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = kindIcon(kind),
            contentDescription = null,
            tint = if (dim) MaterialTheme.colorScheme.onSurfaceVariant else Color.White,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun StatusPill(text: String, background: Color, foreground: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = foreground,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

@Composable
fun TaskRow(
    task: DownloadTask,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
    onOpen: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(LocalCardStyle.current.elevation, RoundedCornerShape(24.dp), ambientColor = Color(0x126B5CFF), spotColor = Color(0x144E8CFF))
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThumbnailTile(task.kind, dim = task.state == TaskState.QUEUED)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = task.title.ifBlank { task.url },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = taskMeta(task),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            when (task.state) {
                TaskState.DOWNLOADING, TaskState.RESOLVING, TaskState.PROCESSING ->
                    Text(
                        text = if (task.state == TaskState.DOWNLOADING) "${task.progress}%" else "...",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                TaskState.COMPLETED ->
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE4F8EE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Success,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                TaskState.QUEUED -> StatusPill(
                    "QUEUED",
                    MaterialTheme.colorScheme.surfaceVariant,
                    MaterialTheme.colorScheme.onSurfaceVariant
                )
                TaskState.FAILED, TaskState.CANCELED -> StatusPill(
                    if (task.state == TaskState.FAILED) "FAILED" else "CANCELED",
                    Color(0xFFFDECEB),
                    MaterialTheme.colorScheme.error
                )
            }
        }
        if (task.state == TaskState.DOWNLOADING) {
            GradientProgress(task.progress / 100f, Modifier.padding(horizontal = 14.dp))
            Spacer(Modifier.height(10.dp))
        }
        if (task.error.isNotBlank()) {
            Text(
                text = task.error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
        Row(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 4.dp)) {
            when {
                task.state.isActive -> RowAction("CANCEL", onCancel)
                task.state == TaskState.COMPLETED -> {
                    if (task.outputUri.startsWith("content://")) RowAction("OPEN", onOpen)
                    RowAction("REMOVE", onRemove)
                }
                task.state == TaskState.FAILED || task.state == TaskState.CANCELED -> {
                    RowAction("RETRY", onRetry)
                    RowAction("REMOVE", onRemove)
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun RowAction(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    )
}

@Composable
fun BottomDock(
    current: String,
    onHome: () -> Unit,
    onFiles: () -> Unit,
    onSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .shadow(20.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x1A6B5CFF), spotColor = Color(0x1F4E8CFF))
            .clip(RoundedCornerShape(26.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        DockItem("Home", current == "home", onHome)
        DockItem("Files", current == "files", onFiles)
        DockItem("Setup", current == "setup", onSetup)
    }
}

@Composable
private fun DockItem(label: String, active: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .size(if (active) 5.dp else 0.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

internal fun taskMeta(task: DownloadTask): String {
    val parts = mutableListOf<String>()
    parts += hostLabel(task.url)
    when (task.kind) {
        DownloadKind.AUDIO -> parts += "Audio"
        DownloadKind.VIDEO -> parts += when (task.quality) {
            "1080" -> "1080p"
            "720" -> "720p"
            "480" -> "480p"
            else -> "Max quality"
        }
        DownloadKind.IMAGE -> parts += "Image"
        DownloadKind.FILE -> Unit
    }
    if (task.sizeBytes > 0) parts += formatBytes(task.sizeBytes)
    return parts.joinToString(" · ")
}

internal fun hostLabel(url: String): String {
    val host = runCatching { java.net.URI(url).host.orEmpty() }.getOrDefault("").removePrefix("www.")
    return when {
        host.contains("youtu") -> "YouTube"
        host.contains("instagram") -> "Instagram"
        host.contains("tiktok") -> "TikTok"
        host.contains("twitter") || host == "x.com" -> "X"
        host.contains("facebook") -> "Facebook"
        host.contains("pinterest") -> "Pinterest"
        host.isNotBlank() -> host
        else -> "Link"
    }
}

internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) String.format(java.util.Locale.US, "%.1f GB", mb / 1024) else String.format(java.util.Locale.US, "%.1f MB", mb)
}

internal fun durationLabel(seconds: Int): String {
    if (seconds <= 0) return ""
    val minutes = seconds / 60
    val rest = seconds % 60
    return if (minutes >= 60) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", minutes / 60, minutes % 60, rest)
    } else {
        String.format(java.util.Locale.US, "%d:%02d", minutes, rest)
    }
}
