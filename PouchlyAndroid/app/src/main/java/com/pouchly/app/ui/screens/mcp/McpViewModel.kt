package com.pouchly.app.ui.screens.mcp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pouchly.app.domain.model.McpServer
import com.pouchly.app.domain.repository.McpRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class McpUiState(
    val editingServerId: String? = null,
    val name: String = "",
    val url: String = "",
    val authHeader: String = "",
    val isTesting: Boolean = false,
    val statusMessage: String? = null,
    val toolResultPreview: String? = null
)

@HiltViewModel
class McpViewModel @Inject constructor(
    private val mcpRepository: McpRepository
) : ViewModel() {

    val servers: StateFlow<List<McpServer>> = mcpRepository.observeServers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(McpUiState())
    val uiState: StateFlow<McpUiState> = _uiState.asStateFlow()

    fun updateName(v: String) = _uiState.update { it.copy(name = v) }
    fun updateUrl(v: String) = _uiState.update { it.copy(url = v) }
    fun updateAuthHeader(v: String) = _uiState.update { it.copy(authHeader = v) }
    fun clearMessage() = _uiState.update { it.copy(statusMessage = null) }
    fun clearToolResult() = _uiState.update { it.copy(toolResultPreview = null) }

    fun startEdit(server: McpServer) {
        _uiState.update {
            it.copy(
                editingServerId = server.id,
                name = server.name,
                url = server.url,
                authHeader = ""
            )
        }
    }

    fun resetForm() {
        _uiState.update {
            McpUiState()
        }
    }

    fun testFormEndpoint() {
        val state = _uiState.value
        if (state.url.isBlank()) {
            _uiState.update { it.copy(statusMessage = "Isi URL server MCP terlebih dulu.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isTesting = true) }
            val result = mcpRepository.testEndpoint(state.url, state.authHeader.ifBlank { null })
            result.onSuccess { info ->
                val srvLabel = info.serverInfoName?.let { " · $it" }.orEmpty()
                _uiState.update {
                    it.copy(
                        isTesting = false,
                        statusMessage = "Terhubung (${info.latencyMs}ms)$srvLabel · ${info.tools.size} tool ditemukan."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isTesting = false,
                        statusMessage = "Gagal menguji: ${err.message}"
                    )
                }
            }
        }
    }

    fun saveServer() {
        val state = _uiState.value
        if (state.name.isBlank() || state.url.isBlank()) {
            _uiState.update { it.copy(statusMessage = "Nama dan URL server MCP wajib diisi.") }
            return
        }
        viewModelScope.launch {
            val saved = mcpRepository.saveServer(
                name = state.name,
                url = state.url,
                authHeader = state.authHeader.ifBlank { null },
                existingId = state.editingServerId
            )
            _uiState.update {
                it.copy(
                    editingServerId = null,
                    name = "",
                    url = "",
                    authHeader = "",
                    statusMessage = "Server ${saved.name} disimpan, memeriksa koneksi..."
                )
            }
            testSavedServer(saved.id)
        }
    }

    fun testSavedServer(serverId: String) {
        viewModelScope.launch {
            val result = mcpRepository.testAndDiscover(serverId)
            result.onSuccess { info ->
                val protoLabel = " (MCP ${info.protocolVersion})"
                _uiState.update {
                    it.copy(statusMessage = "MCP terhubung (${info.latencyMs}ms)$protoLabel · ${info.tools.size} tool aktif.")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(statusMessage = "MCP tidak terjangkau: ${err.message}")
                }
            }
        }
    }

    fun deleteServer(serverId: String) {
        viewModelScope.launch {
            mcpRepository.deleteServer(serverId)
            _uiState.update { it.copy(statusMessage = "Server MCP dihapus.") }
        }
    }

    fun executeToolWithConfirmation(serverId: String, toolName: String, argsJson: String) {
        viewModelScope.launch {
            val result = mcpRepository.executeTool(serverId, toolName, argsJson)
            result.onSuccess { out ->
                _uiState.update {
                    it.copy(
                        toolResultPreview = "[$toolName]\n$out",
                        statusMessage = "Tool $toolName selesai."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        toolResultPreview = "[$toolName] Error:\n${err.message}",
                        statusMessage = "Gagal menjalankan $toolName."
                    )
                }
            }
        }
    }
}
