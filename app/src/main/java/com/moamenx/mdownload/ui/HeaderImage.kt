package com.moamenx.mdownload.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_SCALE = 5f

private fun decodeHeader(path: String): Bitmap? {
    if (path.isBlank()) return null
    val file = File(path)
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    val longest = maxOf(bounds.outWidth, bounds.outHeight)
    while (longest / sample > 2000) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return runCatching { BitmapFactory.decodeFile(path, options) }.getOrNull()
}

/**
 * The chosen header photo, cropped to the band. Scale and focus are stored as fractions so
 * the same framing holds on a phone, a tablet or a foldable.
 */
@Composable
fun HeaderBand(
    path: String,
    scale: Float,
    focusX: Float,
    focusY: Float,
    onPick: () -> Unit,
    onAdjust: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) { decodeHeader(path) }
    }
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val image = bitmap
        when {
            image != null -> {
                FramedImage(
                    bitmap = image,
                    scale = scale,
                    focusX = focusX,
                    focusY = focusY,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.45f to Color(0x00000000),
                                1f to Color(0x99000000)
                            )
                        )
                )
                Row(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PillAction("CHANGE", onPick)
                    PillAction("ADJUST", onAdjust)
                }
            }
            path.isNotBlank() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                }
            }
            else -> {
                Column(
                    Modifier
                        .fillMaxSize()
                        .clickable(onClick = onPick),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Glyphs.image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Add a header photo",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Your own picture, zoomed and placed the way you like",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PillAction(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x66000000))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    )
}

@Composable
private fun FramedImage(
    bitmap: Bitmap,
    scale: Float,
    focusX: Float,
    focusY: Float,
    modifier: Modifier = Modifier
) {
    var box by remember { mutableStateOf(IntSize.Zero) }
    Box(modifier.onSizeChanged { box = it }) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = focusX * box.width
                    translationY = focusY * box.height
                }
        )
    }
}

/**
 * Full screen adjuster: pinch to zoom, drag to place. Values come back as a scale and a
 * focus offset in fractions of the frame.
 */
@Composable
fun HeaderAdjustSheet(
    path: String,
    scale: Float,
    focusX: Float,
    focusY: Float,
    onCancel: () -> Unit,
    onSave: (Float, Float, Float) -> Unit
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) { decodeHeader(path) }
    }
    var currentScale by remember { mutableStateOf(scale.coerceIn(1f, MAX_SCALE)) }
    var currentX by remember { mutableStateOf(focusX) }
    var currentY by remember { mutableStateOf(focusY) }
    var frame by remember { mutableStateOf(IntSize.Zero) }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Text(
                text = "Place your header",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Pinch to zoom, drag to move. What you see in the frame is what the app shows.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(26.dp))
                    .onSizeChanged { frame = it }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val next = (currentScale * zoom).coerceIn(1f, MAX_SCALE)
                            currentScale = next
                            val limit = (next - 1f) / 2f
                            val width = frame.width.coerceAtLeast(1)
                            val height = frame.height.coerceAtLeast(1)
                            currentX = (currentX + pan.x / width).coerceIn(-limit, limit)
                            currentY = (currentY + pan.y / height).coerceIn(-limit, limit)
                        }
                    }
            ) {
                val image = bitmap
                if (image == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    }
                } else {
                    FramedImage(
                        bitmap = image,
                        scale = currentScale,
                        focusX = currentX,
                        focusY = currentY,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuietButton("RESET", Modifier.weight(1f)) {
                    currentScale = 1f
                    currentX = 0f
                    currentY = 0f
                }
                QuietButton("CANCEL", Modifier.weight(1f), onCancel)
            }
            Spacer(Modifier.weight(1f))
            GradientButton(text = "Save placement") { onSave(currentScale, currentX, currentY) }
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}
