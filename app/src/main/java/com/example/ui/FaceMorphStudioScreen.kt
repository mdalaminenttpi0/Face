package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.ApiKeySettingsDialog
import com.example.ui.components.BeforeAfterComparisonStage
import com.example.ui.components.ImageInputPair
import com.example.ui.components.InteractiveBeforeAfterCanvas
import com.example.ui.components.VersionHistoryFilmstrip

@Composable
fun FaceMorphStudioScreen(
    viewModel: FaceMorphViewModel,
    userDisplayName: String?,
    userEmail: String?,
    userPhotoUrl: String?,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val targetPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { viewModel.onTargetUriPicked(it) } }
    )

    val facePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { viewModel.onFaceUriPicked(it) } }
    )

    val safExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
        onResult = { uri -> viewModel.onSafExportUriSelected(uri) }
    )

    LaunchedEffect(uiState.pendingSafExportVersion) {
        val pending = uiState.pendingSafExportVersion
        if (pending != null) {
            safExportLauncher.launch("FaceMorph_v${pending.versionNumber}.png")
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.onSnackbarShown()
        }
    }

    val presets = listOf(
        stringResource(R.string.preset_natural_smile),
        stringResource(R.string.preset_match_lighting),
        stringResource(R.string.preset_keep_glasses),
        stringResource(R.string.preset_preserve_hair),
        stringResource(R.string.preset_editorial_grade),
        stringResource(R.string.preset_soft_blend)
    )

    val pickTarget = {
        targetPhotoPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val pickFace = {
        facePhotoPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val primaryGlow = MaterialTheme.colorScheme.primary
    val secondaryGlow = MaterialTheme.colorScheme.secondary
    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.08f),
                        secondaryGlow.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    radius = 1200f
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                StudioHeaderBar(
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    userPhotoUrl = userPhotoUrl,
                    hasPersonalApiKey = uiState.maskedPersonalApiKey != null,
                    onLoadSamplesClick = viewModel::onLoadSamplePair,
                    onOpenApiKeySettings = viewModel::onOpenApiKeyDialog,
                    onSignOut = onSignOut,
                    modifier = Modifier.statusBarsPadding()
                )
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isWideLayout = maxWidth >= 720.dp

                if (isWideLayout) {
                    // Expanded / Tablet Two-Pane Studio Workbench
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(min = 340.dp, max = 420.dp)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ImageInputPair(
                                targetImage = uiState.targetImage,
                                faceReferenceImage = uiState.faceReferenceImage,
                                onPickTarget = pickTarget,
                                onPickFace = pickFace,
                                onDropTargetUri = viewModel::onTargetUriPicked,
                                onDropFaceUri = viewModel::onFaceUriPicked,
                                onClearTarget = viewModel::onClearTarget,
                                onClearFace = viewModel::onClearFace,
                                onSwapImages = viewModel::onSwapTargetAndFace
                            )

                            BlendingNotesCard(
                                notes = uiState.blendingNotes,
                                presets = presets,
                                onNotesChange = viewModel::onBlendingNotesChange,
                                onTogglePreset = viewModel::onTogglePresetNote
                            )

                            MorphPrimaryButton(
                                uiState = uiState,
                                onGenerateClick = viewModel::onGenerateSwap
                            )

                            ErrorBanner(
                                generationState = uiState.generationState,
                                onRetry = viewModel::onGenerateSwap,
                                onOpenApiKeySettings = viewModel::onOpenApiKeyDialog,
                                onDismiss = viewModel::onDismissError
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            BeforeAfterComparisonStage(
                                beforeBitmap = uiState.activeBeforeBitmap,
                                afterBitmap = uiState.activeAfterBitmap,
                                activeVersion = uiState.activeVersion,
                                targetPreviewBitmap = uiState.targetImage?.bitmap,
                                sliderPosition = uiState.sliderPosition,
                                generationState = uiState.generationState,
                                onSliderPositionChange = viewModel::onSliderPositionChange,
                                onDownloadClick = {
                                    uiState.activeVersion?.let { viewModel.onDownloadVersion(it) }
                                },
                                onFullscreenClick = { viewModel.onToggleFullscreen(true) },
                                onUseAsTargetClick = viewModel::onUseActiveResultAsTarget,
                                onCancelGeneration = viewModel::onCancelGeneration
                            )

                            VersionHistoryFilmstrip(
                                versions = uiState.history,
                                activeVersionId = uiState.activeVersion?.id,
                                onSelectVersion = viewModel::onSelectVersion,
                                onDownloadVersion = viewModel::onDownloadVersion,
                                onDeleteVersion = viewModel::onDeleteVersion
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                } else {
                    // Compact Portrait Studio Flow
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ImageInputPair(
                                targetImage = uiState.targetImage,
                                faceReferenceImage = uiState.faceReferenceImage,
                                onPickTarget = pickTarget,
                                onPickFace = pickFace,
                                onDropTargetUri = viewModel::onTargetUriPicked,
                                onDropFaceUri = viewModel::onFaceUriPicked,
                                onClearTarget = viewModel::onClearTarget,
                                onClearFace = viewModel::onClearFace,
                                onSwapImages = viewModel::onSwapTargetAndFace
                            )

                            BlendingNotesCard(
                                notes = uiState.blendingNotes,
                                presets = presets,
                                onNotesChange = viewModel::onBlendingNotesChange,
                                onTogglePreset = viewModel::onTogglePresetNote
                            )

                            MorphPrimaryButton(
                                uiState = uiState,
                                onGenerateClick = viewModel::onGenerateSwap
                            )

                            ErrorBanner(
                                generationState = uiState.generationState,
                                onRetry = viewModel::onGenerateSwap,
                                onOpenApiKeySettings = viewModel::onOpenApiKeyDialog,
                                onDismiss = viewModel::onDismissError
                            )

                            BeforeAfterComparisonStage(
                                beforeBitmap = uiState.activeBeforeBitmap,
                                afterBitmap = uiState.activeAfterBitmap,
                                activeVersion = uiState.activeVersion,
                                targetPreviewBitmap = uiState.targetImage?.bitmap,
                                sliderPosition = uiState.sliderPosition,
                                generationState = uiState.generationState,
                                onSliderPositionChange = viewModel::onSliderPositionChange,
                                onDownloadClick = {
                                    uiState.activeVersion?.let { viewModel.onDownloadVersion(it) }
                                },
                                onFullscreenClick = { viewModel.onToggleFullscreen(true) },
                                onUseAsTargetClick = viewModel::onUseActiveResultAsTarget,
                                onCancelGeneration = viewModel::onCancelGeneration
                            )

                            VersionHistoryFilmstrip(
                                versions = uiState.history,
                                activeVersionId = uiState.activeVersion?.id,
                                onSelectVersion = viewModel::onSelectVersion,
                                onDownloadVersion = viewModel::onDownloadVersion,
                                onDeleteVersion = viewModel::onDeleteVersion
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }

        // Personal Gemini API Key Settings Dialog
        if (uiState.showApiKeyDialog) {
            ApiKeySettingsDialog(
                userEmail = userEmail,
                maskedActiveKey = uiState.maskedPersonalApiKey,
                onSaveKey = viewModel::onSavePersonalApiKey,
                onRemoveKey = viewModel::onRemovePersonalApiKey,
                onDismiss = viewModel::onDismissApiKeyDialog
            )
        }

        // Fullscreen Before & After Lightbox Overlay
        if (uiState.isFullscreenPreview &&
            uiState.activeBeforeBitmap != null &&
            uiState.activeAfterBitmap != null
        ) {
            BackHandler {
                viewModel.onToggleFullscreen(false)
            }
            FullscreenBeforeAfterOverlay(
                beforeBitmap = uiState.activeBeforeBitmap!!,
                afterBitmap = uiState.activeAfterBitmap!!,
                versionLabel = uiState.activeVersion?.let { "v${it.versionNumber}" } ?: "",
                sliderPosition = uiState.sliderPosition,
                onSliderPositionChange = viewModel::onSliderPositionChange,
                onDownloadClick = {
                    uiState.activeVersion?.let { viewModel.onDownloadVersion(it) }
                },
                onClose = { viewModel.onToggleFullscreen(false) }
            )
        }
    }
}

@Composable
private fun StudioHeaderBar(
    userDisplayName: String?,
    userEmail: String?,
    userPhotoUrl: String?,
    hasPersonalApiKey: Boolean,
    onLoadSamplesClick: () -> Unit,
    onOpenApiKeySettings: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAccountMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                Surface(
                    onClick = onOpenApiKeySettings,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("api_key_badge_button")
                ) {
                    Text(
                        text = if (hasPersonalApiKey) {
                            "\uD83D\uDD11 ${stringResource(R.string.api_key_badge_active)}"
                        } else {
                            "\uD83C\uDF4C ${stringResource(R.string.model_badge)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        maxLines = 1
                    )
                }
            }
            Text(
                text = stringResource(R.string.studio_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onLoadSamplesClick,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.testTag("try_samples_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.try_samples),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Box {
                Surface(
                    onClick = { showAccountMenu = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .testTag("account_menu_button")
                ) {
                    if (!userPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userPhotoUrl,
                            contentDescription = stringResource(R.string.account_menu),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = stringResource(R.string.account_menu),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                DropdownMenu(
                    expanded = showAccountMenu,
                    onDismissRequest = { showAccountMenu = false }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.signed_in_as),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Google User",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.api_key_menu_item)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            showAccountMenu = false
                            onOpenApiKeySettings()
                        },
                        modifier = Modifier.testTag("api_key_menu_item")
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.sign_out)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            showAccountMenu = false
                            onSignOut()
                        },
                        modifier = Modifier.testTag("sign_out_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun BlendingNotesCard(
    notes: String,
    presets: List<String>,
    onNotesChange: (String) -> Unit,
    onTogglePreset: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.blending_notes_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = onNotesChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.blending_notes_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                textStyle = MaterialTheme.typography.bodyMedium,
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .testTag("blending_notes_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(presets) { preset ->
                    val isSelected = notes.contains(preset, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onTogglePreset(preset) },
                        label = {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outline,
                            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.testTag("preset_chip_${preset.lowercase().replace(' ', '_')}")
                    )
                }
            }
        }
    }
}

@Composable
private fun MorphPrimaryButton(
    uiState: FaceMorphUiState,
    onGenerateClick: () -> Unit
) {
    val isGenerating = uiState.generationState is GenerationUiState.Generating

    Button(
        onClick = onGenerateClick,
        enabled = uiState.canGenerate,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("swap_face_submit_button")
    ) {
        if (isGenerating) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.morph_button_generating),
                style = MaterialTheme.typography.titleSmall
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.AutoFixHigh,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.morph_button_label),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun ErrorBanner(
    generationState: GenerationUiState,
    onRetry: () -> Unit,
    onOpenApiKeySettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = generationState is GenerationUiState.Error,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        val message = (generationState as? GenerationUiState.Error)?.message.orEmpty()
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("error_banner"),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onOpenApiKeySettings,
                        modifier = Modifier.testTag("error_use_api_key_button")
                    ) {
                        Text(
                            text = stringResource(R.string.api_key_use_own_action),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(R.string.dismiss_error),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    TextButton(onClick = onRetry) {
                        Text(
                            text = stringResource(R.string.retry_action),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FullscreenBeforeAfterOverlay(
    beforeBitmap: android.graphics.Bitmap,
    afterBitmap: android.graphics.Bitmap,
    versionLabel: String,
    sliderPosition: Float,
    onSliderPositionChange: (Float) -> Unit,
    onDownloadClick: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        InteractiveBeforeAfterCanvas(
            beforeBitmap = beforeBitmap,
            afterBitmap = afterBitmap,
            sliderPosition = sliderPosition,
            onSliderPositionChange = onSliderPositionChange,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 68.dp, horizontal = 12.dp)
                .clip(RoundedCornerShape(20.dp))
                .testTag("fullscreen_before_after_slider")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.slider_stage_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                if (versionLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = versionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalIconButton(
                    onClick = onDownloadClick,
                    modifier = Modifier.testTag("fullscreen_download_button"),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = stringResource(R.string.download_result)
                    )
                }

                FilledTonalIconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_fullscreen_button"),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close_fullscreen)
                    )
                }
            }
        }
    }
}
