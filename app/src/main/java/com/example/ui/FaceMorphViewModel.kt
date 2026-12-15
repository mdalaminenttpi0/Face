package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ai.FaceMorphAiService
import com.example.data.AppDatabase
import com.example.data.ImageStorageHelper
import com.example.data.MorphHistoryRepository
import com.example.data.MorphVersionEntity
import com.example.data.UserApiKeyStore
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "FaceMorphViewModel"

data class SlotImage(
    val bitmap: Bitmap,
    val label: String
)

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Generating(val elapsedSeconds: Int = 0) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

data class FaceMorphUiState(
    val targetImage: SlotImage? = null,
    val faceReferenceImage: SlotImage? = null,
    val blendingNotes: String = "",
    val generationState: GenerationUiState = GenerationUiState.Idle,
    val history: List<MorphVersionEntity> = emptyList(),
    val activeVersion: MorphVersionEntity? = null,
    val activeBeforeBitmap: Bitmap? = null,
    val activeAfterBitmap: Bitmap? = null,
    val sliderPosition: Float = 0.5f,
    val isFullscreenPreview: Boolean = false,
    val snackbarMessage: String? = null,
    val pendingSafExportVersion: MorphVersionEntity? = null,
    val maskedPersonalApiKey: String? = null,
    val showApiKeyDialog: Boolean = false
) {
    val canGenerate: Boolean
        get() = targetImage != null &&
            faceReferenceImage != null &&
            generationState !is GenerationUiState.Generating
}

class FaceMorphViewModel(
    private val aiService: FaceMorphAiService,
    private val repository: MorphHistoryRepository,
    private val userApiKeyStore: UserApiKeyStore,
    private val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        FaceMorphUiState(
            maskedPersonalApiKey = userApiKeyStore.getMaskedPreview(currentUserId)
        )
    )
    val uiState: StateFlow<FaceMorphUiState> = _uiState.asStateFlow()

    private var activeGenerationJob: Job? = null

    init {
        observeVersionHistory()
    }

    private fun observeVersionHistory() {
        viewModelScope.launch {
            repository.observeVersions(currentUserId).collectLatest { versions ->
                val currentActive = _uiState.value.activeVersion
                val updatedActive = when {
                    currentActive != null && versions.any { it.id == currentActive.id } ->
                        versions.first { it.id == currentActive.id }
                    versions.isNotEmpty() -> versions.first()
                    else -> null
                }

                _uiState.update { state ->
                    state.copy(
                        history = versions,
                        activeVersion = updatedActive,
                        activeBeforeBitmap = if (updatedActive == null) null else state.activeBeforeBitmap,
                        activeAfterBitmap = if (updatedActive == null) null else state.activeAfterBitmap
                    )
                }

                if (updatedActive != null &&
                    (currentActive?.id != updatedActive.id || _uiState.value.activeAfterBitmap == null)
                ) {
                    loadBitmapsForVersion(updatedActive)
                }
            }
        }
    }

    private fun loadBitmapsForVersion(version: MorphVersionEntity) {
        viewModelScope.launch {
            val beforeBitmap = repository.loadBitmap(version.targetImagePath)
            val afterBitmap = repository.loadBitmap(version.resultImagePath)
            _uiState.update { state ->
                if (state.activeVersion?.id == version.id) {
                    state.copy(
                        activeBeforeBitmap = beforeBitmap,
                        activeAfterBitmap = afterBitmap
                    )
                } else {
                    state
                }
            }
        }
    }

    fun onTargetUriPicked(uri: Uri) {
        viewModelScope.launch {
            try {
                val bitmap = repository.decodeUri(uri)
                _uiState.update {
                    it.copy(
                        targetImage = SlotImage(bitmap = bitmap, label = "Target"),
                        generationState = if (it.generationState is GenerationUiState.Error) {
                            GenerationUiState.Idle
                        } else {
                            it.generationState
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode target image", e)
                _uiState.update {
                    it.copy(snackbarMessage = "Could not load target image: ${e.localizedMessage ?: "unsupported format"}")
                }
            }
        }
    }

    fun onFaceUriPicked(uri: Uri) {
        viewModelScope.launch {
            try {
                val bitmap = repository.decodeUri(uri)
                _uiState.update {
                    it.copy(
                        faceReferenceImage = SlotImage(bitmap = bitmap, label = "Face Ref"),
                        generationState = if (it.generationState is GenerationUiState.Error) {
                            GenerationUiState.Idle
                        } else {
                            it.generationState
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode face reference image", e)
                _uiState.update {
                    it.copy(snackbarMessage = "Could not load face image: ${e.localizedMessage ?: "unsupported format"}")
                }
            }
        }
    }

    fun onLoadSamplePair() {
        viewModelScope.launch {
            try {
                val targetBitmap = repository.decodeDrawable(R.drawable.img_sample_target_1797272482761)
                val faceBitmap = repository.decodeDrawable(R.drawable.img_sample_face_1797272480202)
                _uiState.update {
                    it.copy(
                        targetImage = SlotImage(bitmap = targetBitmap, label = "Sample Scene"),
                        faceReferenceImage = SlotImage(bitmap = faceBitmap, label = "Sample Face"),
                        blendingNotes = it.blendingNotes.ifBlank {
                            "Match golden hour sunlight, natural warm smile"
                        },
                        snackbarMessage = "Sample studio portraits loaded"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load sample images", e)
                _uiState.update { it.copy(snackbarMessage = "Could not load sample images") }
            }
        }
    }

    fun onSwapTargetAndFace() {
        _uiState.update { state ->
            if (state.targetImage == null && state.faceReferenceImage == null) {
                state
            } else {
                state.copy(
                    targetImage = state.faceReferenceImage,
                    faceReferenceImage = state.targetImage,
                    snackbarMessage = "Swapped Target & Face Reference"
                )
            }
        }
    }

    fun onClearTarget() {
        _uiState.update { it.copy(targetImage = null) }
    }

    fun onClearFace() {
        _uiState.update { it.copy(faceReferenceImage = null) }
    }

    fun onBlendingNotesChange(notes: String) {
        _uiState.update { it.copy(blendingNotes = notes) }
    }

    fun onTogglePresetNote(preset: String) {
        _uiState.update { state ->
            val current = state.blendingNotes.trim()
            val parts = if (current.isEmpty()) {
                emptyList()
            } else {
                current.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            }
            val exists = parts.any { it.equals(preset, ignoreCase = true) }
            val updatedParts = if (exists) {
                parts.filterNot { it.equals(preset, ignoreCase = true) }
            } else {
                parts + preset
            }
            state.copy(blendingNotes = updatedParts.joinToString(", "))
        }
    }

    fun onGenerateSwap() {
        val currentTarget = _uiState.value.targetImage?.bitmap ?: return
        val currentFace = _uiState.value.faceReferenceImage?.bitmap ?: return
        val notes = _uiState.value.blendingNotes

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            _uiState.update { it.copy(generationState = GenerationUiState.Generating(elapsedSeconds = 0)) }

            val timerJob = launch {
                var seconds = 0
                while (isActive) {
                    delay(1000L)
                    seconds++
                    _uiState.update { state ->
                        if (state.generationState is GenerationUiState.Generating) {
                            state.copy(generationState = GenerationUiState.Generating(elapsedSeconds = seconds))
                        } else {
                            state
                        }
                    }
                }
            }

            try {
                val personalKey = userApiKeyStore.getApiKey(currentUserId)
                val result = aiService.swapFace(
                    targetBitmap = currentTarget,
                    faceReferenceBitmap = currentFace,
                    blendingNotes = notes,
                    personalApiKey = personalKey
                )

                val savedVersion = repository.saveNewVersion(
                    userId = currentUserId,
                    targetBitmap = currentTarget,
                    faceBitmap = currentFace,
                    resultBitmap = result.bitmap,
                    blendingNotes = notes,
                    modelUsed = result.modelUsed
                )

                _uiState.update { state ->
                    state.copy(
                        generationState = GenerationUiState.Idle,
                        activeVersion = savedVersion,
                        activeBeforeBitmap = currentTarget,
                        activeAfterBitmap = result.bitmap,
                        sliderPosition = 0.5f,
                        snackbarMessage = "Created version v${savedVersion.versionNumber}"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Face swap timed out", e)
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            "Face swap timed out. Please try again with well-lit portraits."
                        )
                    )
                }
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Firebase AI quota exceeded", e)
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            "Rate limit or quota reached. Please wait a moment and try again."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Face swap failed", e)
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            e.localizedMessage ?: "Face swap failed. Please try again."
                        )
                    )
                }
            } finally {
                timerJob.cancel()
            }
        }
    }

    fun onCancelGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _uiState.update { it.copy(generationState = GenerationUiState.Idle) }
    }

    fun onSelectVersion(version: MorphVersionEntity) {
        if (_uiState.value.activeVersion?.id == version.id) return
        _uiState.update {
            it.copy(
                activeVersion = version,
                sliderPosition = 0.5f
            )
        }
        loadBitmapsForVersion(version)
    }

    fun onUseActiveResultAsTarget() {
        val afterBitmap = _uiState.value.activeAfterBitmap ?: return
        val versionNum = _uiState.value.activeVersion?.versionNumber
        _uiState.update {
            it.copy(
                targetImage = SlotImage(
                    bitmap = afterBitmap,
                    label = if (versionNum != null) "Result v$versionNum" else "Swapped Result"
                ),
                snackbarMessage = "Loaded swapped result as new Target Image"
            )
        }
    }

    fun onDeleteVersion(version: MorphVersionEntity) {
        viewModelScope.launch {
            repository.deleteVersion(currentUserId, version)
            _uiState.update { it.copy(snackbarMessage = "Removed version v${version.versionNumber}") }
        }
    }

    fun onDownloadVersion(version: MorphVersionEntity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            viewModelScope.launch {
                val success = repository.exportToGallery(version)
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (success) {
                            "Saved v${version.versionNumber} to Pictures/FaceMorph"
                        } else {
                            "Could not save image to gallery"
                        }
                    )
                }
            }
        } else {
            _uiState.update { it.copy(pendingSafExportVersion = version) }
        }
    }

    fun onSafExportUriSelected(uri: Uri?) {
        val version = _uiState.value.pendingSafExportVersion
        _uiState.update { it.copy(pendingSafExportVersion = null) }
        if (version == null || uri == null) return

        viewModelScope.launch {
            val success = repository.exportToUri(version, uri)
            _uiState.update {
                it.copy(
                    snackbarMessage = if (success) {
                        "Saved v${version.versionNumber}"
                    } else {
                        "Could not save image"
                    }
                )
            }
        }
    }

    fun onSliderPositionChange(position: Float) {
        _uiState.update { it.copy(sliderPosition = position.coerceIn(0f, 1f)) }
    }

    fun onToggleFullscreen(show: Boolean) {
        _uiState.update { it.copy(isFullscreenPreview = show) }
    }

    fun onDismissError() {
        _uiState.update {
            if (it.generationState is GenerationUiState.Error) {
                it.copy(generationState = GenerationUiState.Idle)
            } else {
                it
            }
        }
    }

    fun onOpenApiKeyDialog() {
        _uiState.update { it.copy(showApiKeyDialog = true) }
    }

    fun onDismissApiKeyDialog() {
        _uiState.update { it.copy(showApiKeyDialog = false) }
    }

    fun onSavePersonalApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        if (cleaned.isEmpty()) return
        userApiKeyStore.saveApiKey(currentUserId, cleaned)
        _uiState.update {
            it.copy(
                maskedPersonalApiKey = userApiKeyStore.getMaskedPreview(currentUserId),
                showApiKeyDialog = false,
                generationState = if (it.generationState is GenerationUiState.Error) {
                    GenerationUiState.Idle
                } else {
                    it.generationState
                },
                snackbarMessage = "Personal Gemini API key saved for your account"
            )
        }
    }

    fun onRemovePersonalApiKey() {
        userApiKeyStore.clearApiKey(currentUserId)
        _uiState.update {
            it.copy(
                maskedPersonalApiKey = null,
                showApiKeyDialog = false,
                snackbarMessage = "Personal API key removed"
            )
        }
    }

    fun onSnackbarShown() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    companion object {
        fun provideFactory(
            context: Context,
            currentUserId: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val db = AppDatabase.getInstance(appContext)
                val storage = ImageStorageHelper(appContext)
                val repo = MorphHistoryRepository(db.morphVersionDao(), storage)
                val apiKeyStore = UserApiKeyStore(appContext)
                val ai = FaceMorphAiService()
                FaceMorphViewModel(
                    aiService = ai,
                    repository = repo,
                    userApiKeyStore = apiKeyStore,
                    currentUserId = currentUserId
                )
            }
        }
    }
}
