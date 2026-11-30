package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.QuotaUsageMode
import com.example.data.model.SavedStudyImage
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.data.remote.StudyImageGenerator
import com.example.data.remote.WebDiagramResult
import com.example.data.remote.WebDiagramSearchService
import com.example.data.repository.ProgressRepository
import com.example.data.repository.QuotaExceededException
import com.example.data.repository.QuotaRepository
import com.example.data.repository.StudyImageStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "ImagesViewModel"

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap, val prompt: String) : ImageGenUiState
    data class Error(val message: String, val isBillingError: Boolean = false) : ImageGenUiState
}

class ImagesViewModel(
    private val imageGenerator: StudyImageGenerator,
    private val imageStorage: StudyImageStorage,
    private val quotaRepository: QuotaRepository,
    private val progressRepository: ProgressRepository,
    private val currentUserId: String,
    private val webDiagramSearchService: WebDiagramSearchService = WebDiagramSearchService()
) : ViewModel() {

    private val _uiState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val uiState: StateFlow<ImageGenUiState> = _uiState.asStateFlow()

    private val _savedImages = MutableStateFlow<List<SavedStudyImage>>(emptyList())
    val savedImages: StateFlow<List<SavedStudyImage>> = _savedImages.asStateFlow()

    private val _sourceImageForEdit = MutableStateFlow<Bitmap?>(null)
    val sourceImageForEdit: StateFlow<Bitmap?> = _sourceImageForEdit.asStateFlow()

    private val _activePrompt = MutableStateFlow("")
    val activePrompt: StateFlow<String> = _activePrompt.asStateFlow()

    private val _webSearchQuery = MutableStateFlow("")
    val webSearchQuery: StateFlow<String> = _webSearchQuery.asStateFlow()

    private val _webSearchResults = MutableStateFlow<UiState<List<WebDiagramResult>>?>(null)
    val webSearchResults: StateFlow<UiState<List<WebDiagramResult>>?> = _webSearchResults.asStateFlow()

    init {
        refreshSavedImages()
    }

    fun refreshSavedImages() {
        viewModelScope.launch {
            _savedImages.value = imageStorage.loadImages(currentUserId)
        }
    }

    fun updatePrompt(prompt: String) {
        _activePrompt.value = prompt
    }

    fun updateWebSearchQuery(query: String) {
        _webSearchQuery.value = query
    }

    fun clearWebSearch() {
        _webSearchResults.value = null
    }

    fun searchFreeWebDiagrams(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        _webSearchQuery.value = clean
        viewModelScope.launch {
            _webSearchResults.value = UiState.Loading
            val res = webDiagramSearchService.searchFreeDiagrams(clean)
            _webSearchResults.value = res.fold(
                onSuccess = { list -> UiState.Success(list) },
                onFailure = { err ->
                    UiState.Error(
                        err.localizedMessage ?: "No pudimos buscar esquemas gratuitos en la web."
                    )
                }
            )
        }
    }

    fun setSourceImageForEdit(bitmap: Bitmap?) {
        _sourceImageForEdit.value = bitmap
    }

    fun generateFromChatTopic(
        topicPrompt: String,
        subject: SubjectArea = SubjectArea.CIENCIA_TECNOLOGIA,
        aiBillingActive: Boolean = false
    ) {
        val clean = topicPrompt.trim()
        if (clean.isEmpty()) return
        _sourceImageForEdit.value = null
        _activePrompt.value = clean
        if (!aiBillingActive) {
            searchFreeWebDiagrams(clean)
            _uiState.value = ImageGenUiState.Error(
                message = "La creación con IA (Gemini Imagen) requiere facturación Blaze activa en Firebase. Mientras tanto, buscamos esquemas gratuitos con fuente en la web.",
                isBillingError = true
            )
            return
        }
        generateOrEdit(clean, subject)
    }

    fun generateOrEdit(
        prompt: String,
        subject: SubjectArea = SubjectArea.CIENCIA_TECNOLOGIA
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty() || _uiState.value is ImageGenUiState.Loading) return

        val editSource = _sourceImageForEdit.value
        _activePrompt.value = cleanPrompt
        viewModelScope.launch {
            _uiState.value = ImageGenUiState.Loading
            try {
                // Connect diagram creation to the unified 1-100% quota (6h window + mode recharge).
                val quotaResult = quotaRepository.consumeTextTurn(currentUserId, QuotaUsageMode.DEEP)
                if (quotaResult.isFailure) {
                    val err = quotaResult.exceptionOrNull()
                    if (err is QuotaExceededException) {
                        _uiState.value = ImageGenUiState.Error(
                            err.message ?: "Alcanzaste tu límite de consultas. Espera la próxima recarga para crear más esquemas."
                        )
                        return@launch
                    }
                    Log.w(TAG, "Quota check failed before image gen; proceeding to AI request", err)
                }

                val bitmap = if (editSource != null) {
                    imageGenerator.editStudyDiagram(editSource, cleanPrompt)
                } else {
                    imageGenerator.generateStudyDiagram(cleanPrompt)
                }
                imageStorage.saveImage(currentUserId, cleanPrompt, bitmap)
                _savedImages.value = imageStorage.loadImages(currentUserId)
                _sourceImageForEdit.value = null

                progressRepository.recordStudyActivity(
                    userId = currentUserId,
                    subject = subject,
                    additionalSeconds = 20L,
                    diagramsDelta = 1L
                )

                _uiState.value = ImageGenUiState.Success(bitmap = bitmap, prompt = cleanPrompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation/editing failed", e)
                val rawMsg = e.localizedMessage.orEmpty()
                val looksLikeBilling = rawMsg.contains("billing", ignoreCase = true) ||
                    rawMsg.contains("blaze", ignoreCase = true) ||
                    rawMsg.contains("paid", ignoreCase = true) ||
                    rawMsg.contains("quota", ignoreCase = true) ||
                    rawMsg.contains("PERMISSION_DENIED", ignoreCase = true)
                _uiState.value = ImageGenUiState.Error(
                    message = if (looksLikeBilling) {
                        "La creación de imágenes con IA requiere facturación Blaze activa en Firebase. Puedes usar la búsqueda gratuita de esquemas con fuente arriba."
                    } else {
                        rawMsg.ifBlank { "No se pudo generar o editar el esquema." }
                    },
                    isBillingError = looksLikeBilling
                )
            }
        }
    }

    fun deleteSavedImage(id: String) {
        viewModelScope.launch {
            imageStorage.deleteImage(currentUserId, id)
            _savedImages.value = imageStorage.loadImages(currentUserId)
        }
    }

    fun decodeSavedBitmap(path: String): Bitmap? = imageStorage.decodeBitmap(path)

    fun resetState() {
        _uiState.value = ImageGenUiState.Idle
    }
}
