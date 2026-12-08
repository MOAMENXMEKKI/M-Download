package com.moamenx.mdownload.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import com.moamenx.mdownload.util.IconSwitcher
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.moamenx.mdownload.R
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp

@Composable
fun SetupScreen(vm: HomeViewModel, contentPadding: PaddingValues) {
    val context = LocalContext.current
    val version = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }.getOrDefault("")
    val ready = vm.engineReady()
    val engineError = vm.engineError()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Setup",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item { IconPickerCard(vm) }

        item {
            FrostedCard {
                Column(Modifier.padding(18.dp)) {
                    SectionLabel("Intake")
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Start a download on its own",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (vm.autoDownload) {
                                    "A link copied in another app is filled in, read and started when you come back."
                                } else {
                                    "A link copied in another app is filled in and read. You press the download button."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Switch(
                            checked = vm.autoDownload,
                            onCheckedChange = vm::chooseAutoDownload
                        )
                    }
                }
            }
        }

        item {
            FrostedCard {
                Column(Modifier.padding(18.dp)) {
                    SectionLabel("Look")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Three directions. The choice stays until you change it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    ThemeChoice.entries.forEach { choice ->
                        ThemeRow(
                            choice = choice,
                            selected = choice == vm.theme,
                            onClick = { vm.chooseTheme(choice) }
                        )
                        if (choice != ThemeChoice.entries.last()) Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }

        item {
            FrostedCard {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("Download engine", Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (ready) Success else MaterialTheme.colorScheme.error)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (ready) "READY" else "NOT READY",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ready) Success else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Bundled yt-dlp, kept up to date from inside the app. Sites change often; " +
                            "updating the engine is the fix for a link that suddenly stops resolving.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (engineError.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = engineError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(onClick = vm::updateEngine),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "UPDATE ENGINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (vm.note.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = vm.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            FrostedCard {
                Column(Modifier.padding(18.dp)) {
                    SectionLabel("Where files go")
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Downloads/M Download",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Files are published through Android's media store, so they show up in Files, " +
                            "Gallery and your music app without extra permissions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            FrostedCard {
                Column(Modifier.padding(18.dp)) {
                    SectionLabel("What it will not do")
                    Spacer(Modifier.height(10.dp))
                    listOf(
                        "Download a page that needs a login or a paid subscription",
                        "Bypass DRM or any other copy protection",
                        "Save a live stream that has no finished file yet",
                        "Read the clipboard while the app is in the background"
                    ).forEach { line ->
                        Row(Modifier.padding(bottom = 8.dp)) {
                            Box(
                                Modifier
                                    .padding(top = 6.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            FrostedCard {
                Column(Modifier.padding(18.dp)) {
                    SectionLabel("About")
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "M Download",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.ownership_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Version $version",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.license_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "SOURCE ON GITHUB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse("https://github.com/MOAMENXMEKKI/M-Download")
                                        )
                                    )
                                }
                            }
                            .padding(vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeRow(choice: ThemeChoice, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.clip(RoundedCornerShape(10.dp))) {
            swatchColors(choice).forEach { colour ->
                Box(
                    Modifier
                        .size(width = 14.dp, height = 34.dp)
                        .background(colour)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = choice.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = choice.blurb,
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

private fun swatchColors(choice: ThemeChoice): List<Color> = when (choice) {
    ThemeChoice.SOFT -> listOf(Color(0xFFEDE9FF), Color(0xFF7B5CFF), Color(0xFF4E8CFF))
    ThemeChoice.PAPER -> listOf(Color(0xFFF6E7D2), Color(0xFFB45309), Color(0xFF1B1A17))
    ThemeChoice.INK -> listOf(Color(0xFF181B20), Color(0xFF34D399), Color(0xFF22D3EE))
    ThemeChoice.VIOLET -> listOf(Color(0xFFEDEAFF), Color(0xFF5B4BFF), Color(0xFF8B5CF6))
}

@Composable
private fun IconPickerCard(vm: HomeViewModel) {
    FrostedCard {
        Column(Modifier.padding(18.dp)) {
            SectionLabel("Launcher icon")
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Pick the launcher icon: maroon A or B, the mint arrow, or a white M on a colour. Android swaps the icon through a launcher alias, " +
                    "so a few launchers keep the old one until you remove the shortcut and add it again.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                IconSwitcher.variants.forEach { variant ->
                    val selected = variant == vm.iconName
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .size(if (selected) 58.dp else 52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .then(
                                    if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                                    else Modifier
                                )
                                .clickable { vm.chooseIcon(variant) }
                        ) {
                            IconPreview(variant)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Launcher icons are adaptive drawables on API 26 and newer, and Compose cannot build a
 * painter from one of those. Asking it to used to throw the moment this screen opened, so
 * the preview draws the plain foreground bitmap over the variant colour and falls back to
 * the colour alone if even that fails.
 */
@Composable
private fun IconPreview(variant: String) {
    val context = LocalContext.current
    val bitmap = remember(variant) {
        runCatching {
            BitmapFactory.decodeResource(context.resources, foregroundRes(variant))?.asImageBitmap()
        }.getOrNull()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(iconBackground(variant)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun foregroundRes(variant: String): Int = when (variant) {
    "maroon_a" -> R.mipmap.ic_launcher_a_preview
    "maroon_b" -> R.mipmap.ic_launcher_b_preview
    "mint_arrow" -> R.mipmap.ic_launcher_mark
    "monoline_lightblue" -> R.mipmap.ic_launcher_monoline_lightblue_foreground
    "integrated_mint" -> R.mipmap.ic_launcher_integrated_mint_foreground
    "integrated_lightblue" -> R.mipmap.ic_launcher_integrated_lightblue_foreground
    else -> R.mipmap.ic_launcher_monoline_mint_foreground
}

@Composable
private fun iconBackground(variant: String): Color = when (variant) {
    "maroon_a" -> colorResource(R.color.ic_launcher_a_background)
    "maroon_b" -> colorResource(R.color.ic_launcher_b_background)
    "mint_arrow" -> colorResource(R.color.ic_launcher_background)
    "monoline_lightblue", "integrated_lightblue" -> Color(0xFFBEE7F5)
    else -> Color(0xFFBFF0DC)
}
