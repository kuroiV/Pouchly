package com.pouchly.app.ui.screens.keys

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pouchly.app.domain.model.AiProviderCatalog
import com.pouchly.app.domain.model.ApiKeyEntry
import com.pouchly.app.domain.repository.ApiKeyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class KeysUiState(
    val selectedProviderId: String = "Anthropic",
    val keyInput: String = "",
    val modelOverride: String = "",
    val baseUrlOverride: String = "",
    val showKeyPlain: Boolean = false,
    val isTesting: Boolean = false,
    val statusMessage: String? = null
)

@HiltViewModel
class KeysViewModel @Inject constructor(
    private val apiKeyRepository: ApiKeyRepository
) : ViewModel() {

    val savedKeys: StateFlow<List<ApiKeyEntry>> = apiKeyRepository.observeKeys()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(KeysUiState())
    val uiState: StateFlow<KeysUiState> = _uiState.asStateFlow()

    fun selectProvider(providerId: String) =
        _uiState.update { it.copy(selectedProviderId = providerId) }

    fun updateKeyInput(value: String) = _uiState.update { it.copy(keyInput = value) }
    fun updateModelOverride(value: String) = _uiState.update { it.copy(modelOverride = value) }
    fun updateBaseUrlOverride(value: String) = _uiState.update { it.copy(baseUrlOverride = value) }
    fun toggleKeyVisibility() = _uiState.update { it.copy(showKeyPlain = !it.showKeyPlain) }
    fun clearMessage() = _uiState.update { it.copy(statusMessage = null) }

    fun editSavedKey(entry: ApiKeyEntry) {
        _uiState.update {
            it.copy(
                selectedProviderId = entry.providerId,
                keyInput = "",
                modelOverride = entry.modelOverride,
                baseUrlOverride = entry.baseUrlOverride
            )
        }
    }

    fun testFormKey() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isTesting = true) }
            val result = apiKeyRepository.testKey(
                providerId = state.selectedProviderId,
                rawKey = state.keyInput,
                modelOverride = state.modelOverride,
                baseUrlOverride = state.baseUrlOverride
            )
            val label = AiProviderCatalog.providerOf(state.selectedProviderId)?.label ?: state.selectedProviderId
            result.onSuccess {
                _uiState.update { it.copy(isTesting = false, statusMessage = "Kunci $label valid!") }
            }.onFailure { err ->
                _uiState.update { it.copy(isTesting = false, statusMessage = "$label: ${err.message}") }
            }
        }
    }

    fun saveKey() {
        val state = _uiState.value
        val spec = AiProviderCatalog.providerOf(state.selectedProviderId)
        if (spec == null) {
            _uiState.update { it.copy(statusMessage = "Provider tidak dikenal.") }
            return
        }
        if (state.keyInput.isBlank() && !spec.noKeyRequired) {
            _uiState.update { it.copy(statusMessage = "Isi kunci API terlebih dulu.") }
            return
        }
        if (spec.isCustom && (state.baseUrlOverride.isBlank() || state.modelOverride.isBlank())) {
            _uiState.update { it.copy(statusMessage = "Provider kustom butuh Base URL dan ID model.") }
            return
        }
        viewModelScope.launch {
            apiKeyRepository.saveKey(
                providerId = state.selectedProviderId,
                rawKey = state.keyInput,
                modelOverride = state.modelOverride,
                baseUrlOverride = state.baseUrlOverride
            )
            _uiState.update {
                it.copy(
                    keyInput = "",
                    modelOverride = "",
                    baseUrlOverride = "",
                    statusMessage = "Kunci ${spec.label} disimpan aman. Menguji koneksi..."
                )
            }
            testSavedKey(state.selectedProviderId)
        }
    }

    fun testSavedKey(providerId: String) {
        viewModelScope.launch {
            val result = apiKeyRepository.testSavedKey(providerId)
            val label = AiProviderCatalog.providerOf(providerId)?.label ?: providerId
            result.onSuccess {
                _uiState.update { it.copy(statusMessage = "Kunci API $label terhubung.") }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = "$label: ${err.message}") }
            }
        }
    }

    fun deleteKey(providerId: String) {
        viewModelScope.launch {
            apiKeyRepository.deleteKey(providerId)
            val label = AiProviderCatalog.providerOf(providerId)?.label ?: providerId
            _uiState.update { it.copy(statusMessage = "Kunci $label dihapus.") }
        }
    }
}
