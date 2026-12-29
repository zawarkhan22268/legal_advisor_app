package com.legal.aichatbot.presentation.analyzer

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.legal.aichatbot.data.repository.SettingsRepository
import com.legal.aichatbot.domain.model.AppSettings
import com.legal.aichatbot.domain.model.DocumentAnalysisResult
import com.legal.aichatbot.domain.usecase.AnalyzeDocumentUseCase
import com.legal.aichatbot.utils.NetworkResult
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DocumentAnalyzerUiState(
    val selectedUri: Uri? = null,
    val selectedFileName: String? = null,
    val isAnalyzing: Boolean = false,
    val result: DocumentAnalysisResult? = null,
    val errorMessage: String? = null,
    val settings: AppSettings = AppSettings()
)

class DocumentAnalyzerViewModel(
    private val analyzeDocumentUseCase: AnalyzeDocumentUseCase,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _selectedUri = MutableStateFlow<Uri?>(null)
    private val _selectedFileName = MutableStateFlow<String?>(null)
    private val _isAnalyzing = MutableStateFlow(false)
    private val _result = MutableStateFlow<DocumentAnalysisResult?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DocumentAnalyzerUiState> = combine(
        combine(_selectedUri, _selectedFileName, _isAnalyzing) { u, n, a -> Triple(u, n, a) },
        combine(_result, _errorMessage, settingsRepository.settingsFlow) { r, e, s -> Triple(r, e, s) }
    ) { left, right ->
        DocumentAnalyzerUiState(
            selectedUri = left.first,
            selectedFileName = left.second,
            isAnalyzing = left.third,
            result = right.first,
            errorMessage = right.second,
            settings = right.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DocumentAnalyzerUiState()
    )

    fun onFileSelected(uri: Uri) {
        _selectedUri.value = uri
        _selectedFileName.value = analyzeDocumentUseCase.getFileDisplayName(uri)
        _result.value = null
        _errorMessage.value = null
    }

    fun analyzeSelectedDocument() {
        val uri = _selectedUri.value ?: return
        if (_isAnalyzing.value) return

        viewModelScope.launch {
            val settings = uiState.value.settings
            _isAnalyzing.value = true
            _errorMessage.value = null
            _result.value = null

            when (val res = analyzeDocumentUseCase(uri, settings.language, settings.jurisdiction)) {
                is NetworkResult.Success -> _result.value = res.data
                is NetworkResult.Error -> _errorMessage.value = res.message ?: "Analysis failed."
                else -> Unit
            }
            _isAnalyzing.value = false
        }
    }

    fun clearSelection() {
        _selectedUri.value = null
        _selectedFileName.value = null
        _result.value = null
        _errorMessage.value = null
    }

    class Factory(
        private val analyzeDocumentUseCase: AnalyzeDocumentUseCase,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DocumentAnalyzerViewModel(analyzeDocumentUseCase, settingsRepository) as T
        }
    }
}
