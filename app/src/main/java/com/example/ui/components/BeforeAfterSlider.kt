package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MorphVersionEntity
import com.example.ui.GenerationUiState
import kotlin.math.roundToInt

@Composable
fun BeforeAfterComparisonStage(
    beforeBitmap: Bitmap?,
    afterBitmap: Bitmap?,
    activeVersion: MorphVersionEntity?,
    targetPreviewBitmap: Bitmap?,
    sliderPosition: Float,
    generationState: GenerationUiState,
    onSliderPositionChange: (Float) -> Unit,
    onDownloadClick: () -> Unit,
    onFullscreenClick: () -> Unit,
    onUseAsTargetClick: () -> Unit,
    onCancelGeneration: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasComparison = beforeBitmap != null && afterBitmap != null
    val aspectRatio = remember(beforeBitmap, targetPreviewBitmap) {
        val ref = beforeBitmap ?: targetPreviewBitmap
        if (ref != null && ref.height > 0) {
            (ref.width.toFloat() / ref.height.toFloat()).coerceIn(0.66f, 1.45f)
        } else {
            0.82f
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Stage Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Compare,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.slider_stage_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (activeVersion != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "v${activeVersion.versionNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (hasComparison && generationState !is GenerationUiState.Generating) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = onFullscreenClick,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("fullscreen_preview_button"),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = stringResource(R.string.fullscreen_preview),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        FilledTonalButton(
                            onClick = onDownloadClick,
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("download_active_button"),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 12.dp,
                                vertical = 0.dp
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.download_result),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Main Viewport Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .aspectRatio(aspectRatio)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                when {
                    generationState is GenerationUiState.Generating -> {
                        GeneratingScannerOverlay(
                            previewBitmap = targetPreviewBitmap,
                            elapsedSeconds = generationState.elapsedSeconds,
                            onCancel = onCancelGeneration
                        )
                    }

                    hasComparison -> {
                        InteractiveBeforeAfterCanvas(
                            beforeBitmap = beforeBitmap!!,
                            afterBitmap = afterBitmap!!,
                            sliderPosition = sliderPosition,
                            onSliderPositionChange = onSliderPositionChange,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("before_after_slider")
                        )
                    }

                    else -> {
                        EmptyComparisonState(targetPreviewBitmap = targetPreviewBitmap)
                    }
                }
            }

            // Footer Metadata & Actions Bar when a version is active
            if (hasComparison && activeVersion != null && generationState !is GenerationUiState.Generating) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeVersion.blendingNotes.isNotBlank()) {
                                "\"${activeVersion.blendingNotes}\""
                            } else {
                                stringResource(R.string.slider_drag_hint)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${activeVersion.modelUsed} • ${(sliderPosition * 100).roundToInt()}% split",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    OutlinedButton(
                        onClick = onUseAsTargetClick,
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("use_result_as_target_button"),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 10.dp,
                            vertical = 0.dp
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.use_as_target),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun InteractiveBeforeAfterCanvas(
    beforeBitmap: Bitmap,
    afterBitmap: Bitmap,
    sliderPosition: Float,
    onSliderPositionChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var containerWidthPx by remember { mutableIntStateOf(1) }
    val density = LocalDensity.current

    val beforeImageBitmap = remember(beforeBitmap) { beforeBitmap.asImageBitmap() }
    val afterImageBitmap = remember(afterBitmap) { afterBitmap.asImageBitmap() }

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { size ->
                if (size.width > 0) containerWidthPx = size.width
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (containerWidthPx > 0) {
                        onSliderPositionChange((offset.x / containerWidthPx.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    if (containerWidthPx > 0) {
                        onSliderPositionChange(
                            (change.position.x / containerWidthPx.toFloat()).coerceIn(0f, 1f)
                        )
                    }
                }
            }
    ) {
        // Base layer: AFTER (face-swapped result underneath)
        Image(
            bitmap = afterImageBitmap,
            contentDescription = stringResource(R.string.after_label),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Top clipped layer: BEFORE (original target image on left up to sliderPosition)
        Image(
            bitmap = beforeImageBitmap,
            contentDescription = stringResource(R.string.before_label),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    val splitX = size.width * sliderPosition
                    clipRect(left = 0f, top = 0f, right = splitX, bottom = size.height) {
                        this@drawWithContent.drawContent()
                    }
                }
        )

        // Corner BEFORE & AFTER labels
        AnimatedVisibility(
            visible = sliderPosition > 0.14f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        ) {
            ComparisonPillBadge(
                label = stringResource(R.string.before_label),
                accentColor = MaterialTheme.colorScheme.onSurface
            )
        }

        AnimatedVisibility(
            visible = sliderPosition < 0.86f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
        ) {
            ComparisonPillBadge(
                label = stringResource(R.string.after_label),
                accentColor = MaterialTheme.colorScheme.primary
            )
        }

        // Glowing vertical divider line + tactile handle
        val dividerX = (containerWidthPx * sliderPosition).roundToInt()
        val lineHalfWidthPx = with(density) { 1.5.dp.toPx() }.roundToInt()
        val handleHalfSizePx = with(density) { 22.dp.toPx() }.roundToInt()

        Box(
            modifier = Modifier
                .offset { IntOffset(dividerX - lineHalfWidthPx, 0) }
                .width(3.dp)
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                            Color.White,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        Surface(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset(dividerX - handleHalfSizePx, 0) }
                .size(44.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 10.dp,
            border = BorderStroke(2.5.dp, Color.White)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.UnfoldMore,
                    contentDescription = stringResource(R.string.slider_drag_hint),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(90f)
                )
            }
        }
    }
}

@Composable
private fun ComparisonPillBadge(
    label: String,
    accentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.Black.copy(alpha = 0.64f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun GeneratingScannerOverlay(
    previewBitmap: Bitmap?,
    elapsedSeconds: Int,
    onCancel: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scanner")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_line"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    Box(modifier = Modifier.fillMaxSize()) {
        if (previewBitmap != null) {
            Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = 0.42f
            )
        }

        // Animated light-beam scanline
        Canvas(modifier = Modifier.fillMaxSize()) {
            val beamY = size.height * scanProgress
            val bandHeight = size.height * 0.22f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        primaryColor.copy(alpha = 0.26f),
                        secondaryColor.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    startY = (beamY - bandHeight).coerceAtLeast(0f),
                    endY = (beamY + bandHeight).coerceAtMost(size.height)
                )
            )
            drawLine(
                color = primaryColor,
                start = Offset(0f, beamY),
                end = Offset(size.width, beamY),
                strokeWidth = 3.dp.toPx()
            )
        }

        // Centered progress card
        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(24.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        strokeWidth = 3.5.dp,
                        modifier = Modifier.size(52.dp)
                    )
                    Text(
                        text = "${elapsedSeconds}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.generating_headline),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.generating_subline),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("cancel_generation_button"),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(stringResource(R.string.cancel_generation))
                }
            }
        }
    }
}

@Composable
private fun EmptyComparisonState(
    targetPreviewBitmap: Bitmap?
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.12f),
                        secondaryColor.copy(alpha = 0.05f),
                        Color.Transparent
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (targetPreviewBitmap != null) {
            Image(
                bitmap = targetPreviewBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = 0.25f
            )
        }

        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.size(62.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.slider_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.slider_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
