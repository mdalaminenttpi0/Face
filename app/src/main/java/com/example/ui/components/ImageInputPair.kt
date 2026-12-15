package com.example.ui.components

import android.app.Activity
import android.content.ClipDescription
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.PhotoCameraBack
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import com.example.R
import com.example.ui.SlotImage

@Composable
fun ImageInputPair(
    targetImage: SlotImage?,
    faceReferenceImage: SlotImage?,
    onPickTarget: () -> Unit,
    onPickFace: () -> Unit,
    onDropTargetUri: (Uri) -> Unit,
    onDropFaceUri: (Uri) -> Unit,
    onClearTarget: () -> Unit,
    onClearFace: () -> Unit,
    onSwapImages: () -> Unit,
    modifier: Modifier = Modifier
) {
    var swapClickCount by remember { mutableIntStateOf(0) }
    val swapRotation by animateFloatAsState(
        targetValue = swapClickCount * 180f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
        label = "swap_rotation"
    )
    val canSwap = targetImage != null || faceReferenceImage != null

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ImageDropSlotCard(
                badgeText = "TARGET",
                title = stringResource(R.string.target_image_title),
                subtitle = stringResource(R.string.target_image_subtitle),
                emptyIcon = Icons.Rounded.PhotoCameraBack,
                accentColor = MaterialTheme.colorScheme.primary,
                slotImage = targetImage,
                onClick = onPickTarget,
                onDropUri = onDropTargetUri,
                onClear = onClearTarget,
                cardTestTag = "target_image_picker",
                clearTestTag = "clear_target_button",
                modifier = Modifier.weight(1f)
            )

            ImageDropSlotCard(
                badgeText = "FACE REF",
                title = stringResource(R.string.face_reference_title),
                subtitle = stringResource(R.string.face_reference_subtitle),
                emptyIcon = Icons.Rounded.FaceRetouchingNatural,
                accentColor = MaterialTheme.colorScheme.secondary,
                slotImage = faceReferenceImage,
                onClick = onPickFace,
                onDropUri = onDropFaceUri,
                onClear = onClearFace,
                cardTestTag = "face_reference_picker",
                clearTestTag = "clear_face_button",
                modifier = Modifier.weight(1f)
            )
        }

        // Centered floating quick Swap Target & Face button
        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .minimumInteractiveComponentSize()
                .testTag("swap_target_face_button"),
            shape = CircleShape,
            color = if (canSwap) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            },
            shadowElevation = if (canSwap) 8.dp else 2.dp,
            border = BorderStroke(
                width = 3.dp,
                color = MaterialTheme.colorScheme.background
            )
        ) {
            IconButton(
                onClick = {
                    if (canSwap) {
                        swapClickCount++
                        onSwapImages()
                    }
                },
                enabled = canSwap,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(R.string.swap_target_and_face),
                    tint = if (canSwap) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(swapRotation)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ImageDropSlotCard(
    badgeText: String,
    title: String,
    subtitle: String,
    emptyIcon: ImageVector,
    accentColor: Color,
    slotImage: SlotImage?,
    onClick: () -> Unit,
    onDropUri: (Uri) -> Unit,
    onClear: () -> Unit,
    cardTestTag: String,
    clearTestTag: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isDraggingOver by remember { mutableStateOf(false) }

    val dropTarget = remember(context, onDropUri) {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) {
                isDraggingOver = true
            }

            override fun onExited(event: DragAndDropEvent) {
                isDraggingOver = false
            }

            override fun onEnded(event: DragAndDropEvent) {
                isDraggingOver = false
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                isDraggingOver = false
                val androidEvent = event.toAndroidDragEvent()
                val clipData = androidEvent.clipData ?: return false
                if (clipData.itemCount <= 0) return false
                val uri = clipData.getItemAt(0).uri ?: return false
                context.findActivity()?.let { activity ->
                    runCatching {
                        ActivityCompat.requestDragAndDropPermissions(activity, androidEvent)
                    }
                }
                onDropUri(uri)
                return true
            }
        }
    }

    val borderColor by animateColorAsState(
        targetValue = when {
            isDraggingOver -> accentColor
            slotImage != null -> accentColor.copy(alpha = 0.55f)
            else -> MaterialTheme.colorScheme.outline
        },
        label = "slot_border_color"
    )
    val surfaceColor by animateColorAsState(
        targetValue = if (isDraggingOver) {
            accentColor.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        label = "slot_bg_color"
    )

    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .aspectRatio(0.84f)
            .clip(shape)
            .background(surfaceColor)
            .dragAndDropTarget(
                shouldStartDragAndDrop = { event ->
                    val mimes = event.mimeTypes()
                    mimes.any { it.startsWith("image/") } ||
                        mimes.contains(ClipDescription.MIMETYPE_TEXT_URILIST)
                },
                target = dropTarget
            )
            .then(
                if (slotImage == null) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            color = borderColor,
                            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                            style = Stroke(
                                width = if (isDraggingOver) 2.5.dp.toPx() else 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                            )
                        )
                    }
                } else {
                    Modifier.border(1.5.dp, borderColor, shape)
                }
            )
            .clickable(onClick = onClick)
            .testTag(cardTestTag)
    ) {
        if (slotImage != null) {
            Image(
                bitmap = slotImage.bitmap.asImageBitmap(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Subtle darkroom bottom & top scrims for crisp legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.45f),
                            0.35f to Color.Transparent,
                            0.65f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.72f)
                        )
                    )
            )

            // Top badge + Clear button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SlotBadgePill(text = badgeText, accentColor = accentColor)

                FilledTonalIconButton(
                    onClick = onClear,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag(clearTestTag),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.58f),
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.clear_image),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Bottom label caption
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.replace_image),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }
        } else {
            // Empty interactive dropzone
            Box(
                modifier = Modifier
                    .padding(10.dp)
                    .align(Alignment.TopStart)
            ) {
                SlotBadgePill(text = badgeText, accentColor = accentColor)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = emptyIcon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.tap_or_drop_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SlotBadgePill(
    text: String,
    accentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.Black.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
