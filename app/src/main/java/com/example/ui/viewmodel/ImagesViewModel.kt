package com.example.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.SavedStudyImage
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.data.remote.StudyImageGenerator
import com.example.data.remote.WebDiagramResult
import com.example.data.remote.WebDiagramSearchService
import com.example.data.repository.ProgressRepository
import com.example.data.repository.QuotaRepository
import com.example.data.repository.StudyImageStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Suppress("UNUSED_PARAMETER")
class ImagesViewModel(
    private val imageGenerator: StudyImageGenerator,
    private val imageStorage: StudyImageStorage,
    private val quotaRepository: QuotaRepository,
    private val progressRepository: ProgressRepository,
    private val currentUserId: String,
    private val webDiagramSearchService: WebDiagramSearchService = WebDiagramSearchService()
) : ViewModel() {

    private val _savedImages = MutableStateFlow<List<SavedStudyImage>>(emptyList())
    val savedImages: StateFlow<List<SavedStudyImage>> = _savedImages.asStateFlow()

    private val _webSearchQuery = MutableStateFlow("")
    val webSearchQuery: StateFlow<String> = _webSearchQuery.asStateFlow()

    private val _webSearchResults = MutableStateFlow<UiState<List<WebDiagramResult>>?>(null)
    val webSearchResults: StateFlow<UiState<List<WebDiagramResult>>?> = _webSearchResults.asStateFlow()

    private val _currentPreviewBatch = MutableStateFlow(1)
    val currentPreviewBatch: StateFlow<Int> = _currentPreviewBatch.asStateFlow()

    private var cachedPool: List<WebDiagramResult> = emptyList()
    private var poolOffset: Int = 0
    private var queryVariation: Int = 0

    init {
        refreshSavedImages()
    }

    fun refreshSavedImages() {
        viewModelScope.launch {
            _savedImages.value = imageStorage.loadImages(currentUserId)
        }
    }

    fun updateWebSearchQuery(query: String) {
        _webSearchQuery.value = query
    }

    fun clearWebSearch() {
        cachedPool = emptyList()
        poolOffset = 0
        queryVariation = 0
        _currentPreviewBatch.value = 1
        _webSearchResults.value = null
    }

    fun searchFreeWebDiagrams(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        _webSearchQuery.value = clean
        poolOffset = 0
        queryVariation = 0
        _currentPreviewBatch.value = 1
        fetchBatchFromGoogle(clean, variation = 0)
    }

    fun reloadWebDiagrams() {
        val clean = _webSearchQuery.value.trim()
        if (clean.isEmpty() || _webSearchResults.value is UiState.Loading) return

        val nextOffset = poolOffset + PREVIEW_LIMIT
        if (nextOffset < cachedPool.size) {
            poolOffset = nextOffset
            _currentPreviewBatch.value += 1
            _webSearchResults.value = UiState.Success(
                cachedPool.drop(poolOffset).take(PREVIEW_LIMIT)
            )
        } else {
            queryVariation += 1
            poolOffset = 0
            _currentPreviewBatch.value += 1
            fetchBatchFromGoogle(clean, variation = queryVariation)
        }
    }

    private fun fetchBatchFromGoogle(query: String, variation: Int) {
        viewModelScope.launch {
            _webSearchResults.value = UiState.Loading
            val res = webDiagramSearchService.searchGoogleImages(query, variationIndex = variation)
            _webSearchResults.value = res.fold(
                onSuccess = { list ->
                    cachedPool = list
                    poolOffset = 0
                    UiState.Success(list.take(PREVIEW_LIMIT))
                },
                onFailure = { err ->
                    UiState.Error(
                        err.localizedMessage ?: "No pudimos cargar imágenes de Google en este momento."
                    )
                }
            )
        }
    }

    fun generateFromChatTopic(
        topicPrompt: String,
        subject: SubjectArea = SubjectArea.CIENCIA_TECNOLOGIA,
        aiBillingActive: Boolean = false
    ) {
        val clean = topicPrompt.trim()
        if (clean.isEmpty()) return
        searchFreeWebDiagrams(clean)
    }

    fun deleteSavedImage(id: String) {
        viewModelScope.launch {
            imageStorage.deleteImage(currentUserId, id)
            _savedImages.value = imageStorage.loadImages(currentUserId)
        }
    }

    fun decodeSavedBitmap(path: String): Bitmap? = imageStorage.decodeBitmap(path)

    companion object {
        const val PREVIEW_LIMIT = 3
    }
}
