package com.soniclabo.dofcam.ui.result

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Dialog for selecting a region on an image.
 * User can drag to select a rectangular area, then confirm to extract text via OCR.
 */
@Composable
fun ImageRegionSelectorDialog(
    imageUri: Uri,
    fieldName: String,
    onRegionSelected: (Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bitmap = remember(imageUri) {
        context.contentResolver.openInputStream(imageUri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    }

    if (bitmap == null) {
        onDismiss()
        return
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = "${fieldName}の領域を選択",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "ドラッグして領域を指定してください",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                var selectionRect by remember { mutableStateOf<Rect?>(null) }
                var dragStart by remember { mutableStateOf<Offset?>(null) }
                var imageSize by remember { mutableStateOf(IntSize.Zero) }

                val aspectRatio = bitmap.width.toFloat() / bitmap.height.toFloat()

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(aspectRatio)
                            .onSizeChanged { imageSize = it }
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        dragStart = offset
                                        selectionRect = null
                                    },
                                    onDrag = { change, _ ->
                                        val start = dragStart ?: return@detectDragGestures
                                        val current = change.position
                                        selectionRect = Rect(
                                            left = minOf(start.x, current.x).coerceIn(0f, imageSize.width.toFloat()),
                                            top = minOf(start.y, current.y).coerceIn(0f, imageSize.height.toFloat()),
                                            right = maxOf(start.x, current.x).coerceIn(0f, imageSize.width.toFloat()),
                                            bottom = maxOf(start.y, current.y).coerceIn(0f, imageSize.height.toFloat())
                                        )
                                    },
                                    onDragEnd = {
                                        dragStart = null
                                    }
                                )
                            }
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "選択用画像",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )

                        // Draw selection rectangle
                        selectionRect?.let { rect ->
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                // Semi-transparent overlay outside selection
                                drawRect(
                                    color = Color.Black.copy(alpha = 0.3f),
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, rect.top)
                                )
                                drawRect(
                                    color = Color.Black.copy(alpha = 0.3f),
                                    topLeft = Offset(0f, rect.bottom),
                                    size = Size(size.width, size.height - rect.bottom)
                                )
                                drawRect(
                                    color = Color.Black.copy(alpha = 0.3f),
                                    topLeft = Offset(0f, rect.top),
                                    size = Size(rect.left, rect.height)
                                )
                                drawRect(
                                    color = Color.Black.copy(alpha = 0.3f),
                                    topLeft = Offset(rect.right, rect.top),
                                    size = Size(size.width - rect.right, rect.height)
                                )

                                // Selection border
                                drawRect(
                                    color = Color.Red,
                                    topLeft = Offset(rect.left, rect.top),
                                    size = Size(rect.width, rect.height),
                                    style = Stroke(width = 3f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("キャンセル")
                    }
                    Spacer(modifier = Modifier.weight(0.1f))
                    Button(
                        onClick = {
                            selectionRect?.let { rect ->
                                if (rect.width > 10 && rect.height > 10 && imageSize.width > 0) {
                                    // Calculate the actual bitmap coordinates
                                    val scaleX = bitmap.width.toFloat() / imageSize.width
                                    val scaleY = bitmap.height.toFloat() / imageSize.height

                                    val cropLeft = (rect.left * scaleX).toInt().coerceIn(0, bitmap.width - 1)
                                    val cropTop = (rect.top * scaleY).toInt().coerceIn(0, bitmap.height - 1)
                                    val cropWidth = (rect.width * scaleX).toInt().coerceIn(1, bitmap.width - cropLeft)
                                    val cropHeight = (rect.height * scaleY).toInt().coerceIn(1, bitmap.height - cropTop)

                                    val croppedBitmap = Bitmap.createBitmap(
                                        bitmap,
                                        cropLeft,
                                        cropTop,
                                        cropWidth,
                                        cropHeight
                                    )
                                    onRegionSelected(croppedBitmap)
                                }
                            }
                        },
                        enabled = selectionRect != null && selectionRect!!.width > 10 && selectionRect!!.height > 10,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("抽出")
                    }
                }
            }
        }
    }
}
