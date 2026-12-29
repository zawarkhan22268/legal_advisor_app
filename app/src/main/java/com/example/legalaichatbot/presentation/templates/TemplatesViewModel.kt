package com.legal.aichatbot.presentation.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.legal.aichatbot.data.repository.SettingsRepository
import com.legal.aichatbot.domain.model.AppSettings
import com.legal.aichatbot.domain.model.LegalCatalog
import com.legal.aichatbot.domain.model.LegalTemplate
import com.legal.aichatbot.domain.usecase.GenerateTemplateDocumentUseCase
import com.legal.aichatbot.utils.NetworkResult
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class TemplatesUiState(
    val templates: List<LegalTemplate> = LegalCatalog.templates,
    val selectedTemplate: LegalTemplate? = null,
    val fieldValues: Map<String, String> = emptyMap(),
    val isGenerating: Boolean = false,
    val generatedDraft: String? = null,
    val errorMessage: String? = null,
    val settings: AppSettings = AppSettings()
)

class TemplatesViewModel(
    private val generateTemplateDocumentUseCase: GenerateTemplateDocumentUseCase,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _selectedTemplate = MutableStateFlow<LegalTemplate?>(null)
    private val _fieldValues = MutableStateFlow<Map<String, String>>(emptyMap())
    private val _isGenerating = MutableStateFlow(false)
    private val _generatedDraft = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TemplatesUiState> = combine(
        combine(_selectedTemplate, _fieldValues, _isGenerating) { t, f, g -> Triple(t, f, g) },
        combine(_generatedDraft, _errorMessage, settingsRepository.settingsFlow) { d, e, s -> Triple(d, e, s) }
    ) { left, right ->
        TemplatesUiState(
            selectedTemplate = left.first,
            fieldValues = left.second,
            isGenerating = left.third,
            generatedDraft = right.first,
            errorMessage = right.second,
            settings = right.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TemplatesUiState()
    )

    fun selectTemplate(template: LegalTemplate) {
        _selectedTemplate.value = template
        _fieldValues.value = template.fields.associate { it.key to "" }
        _generatedDraft.value = null
        _errorMessage.value = null
    }

    fun clearSelectedTemplate() {
        _selectedTemplate.value = null
        _fieldValues.value = emptyMap()
        _generatedDraft.value = null
        _errorMessage.value = null
    }

    fun updateField(key: String, value: String) {
        _fieldValues.value = _fieldValues.value.toMutableMap().apply { put(key, value) }
        _errorMessage.value = null
    }

    fun generateDraft() {
        val template = _selectedTemplate.value ?: return
        val values = _fieldValues.value
        val missing = template.fields.firstOrNull { it.required && values[it.key].isNullOrBlank() }
        if (missing != null) {
            _errorMessage.value = "Please fill in \"${missing.label}\"."
            return
        }

        viewModelScope.launch {
            val settings = uiState.value.settings
            _isGenerating.value = true
            _errorMessage.value = null

            val labeledFields = template.fields.associate { field ->
                field.label to (values[field.key]?.trim().orEmpty())
            }

            when (
                val res = generateTemplateDocumentUseCase(
                    templateTitle = template.title,
                    fields = labeledFields,
                    language = settings.language,
                    jurisdiction = settings.jurisdiction
                )
            ) {
                is NetworkResult.Success -> _generatedDraft.value = res.data
                is NetworkResult.Error -> _errorMessage.value = res.message ?: "Failed to generate draft."
                else -> Unit
            }
            _isGenerating.value = false
        }
    }

    class Factory(
        private val generateTemplateDocumentUseCase: GenerateTemplateDocumentUseCase,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TemplatesViewModel(generateTemplateDocumentUseCase, settingsRepository) as T
        }
    }
}
