package com.pouchly.app.ui.screens.chat

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pouchly.app.core.config.AppConfig
import com.pouchly.app.core.util.AppError
import com.pouchly.app.core.util.FileUtils
import com.pouchly.app.core.util.TokenEstimator
import com.pouchly.app.data.remote.ai.AiClientFactory
import com.pouchly.app.data.remote.ai.AiCompletionRequest
import com.pouchly.app.data.remote.ai.AiImagePart
import com.pouchly.app.data.remote.ai.AiRequestMessage
import com.pouchly.app.data.remote.ai.AiStreamEvent
import com.pouchly.app.domain.model.AiModel
import com.pouchly.app.domain.model.AiProviderCatalog
import com.pouchly.app.domain.model.AppSettings
import com.pouchly.app.domain.model.Artifact
import com.pouchly.app.domain.model.Attachment
import com.pouchly.app.domain.model.ChatMessage
import com.pouchly.app.domain.model.Conversation
import com.pouchly.app.domain.model.McpApprovalState
import com.pouchly.app.domain.model.McpServer
import com.pouchly.app.domain.model.MessageRole
import com.pouchly.app.domain.model.ToolCallRecord
import com.pouchly.app.domain.repository.ApiKeyRepository
import com.pouchly.app.domain.repository.ArtifactRepository
import com.pouchly.app.domain.repository.ChatRepository
import com.pouchly.app.domain.repository.McpRepository
import com.pouchly.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

data class ChatUiState(
    val activeConversationId: String? = null,
    val activeTitle: String = "Chat baru",
    val messages: List<ChatMessage> = emptyList(),
    val activeModel: AiModel = AiProviderCatalog.allModels.first(),
    val composerText: String = "",
    val draftAttachments: List<Attachment> = emptyList(),
    val isStreaming: Boolean = false,
    val streamingBuffer: String = "",
    val statusNotice: String? = null,
    val needsApiKeyForProvider: String? = null
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val apiKeyRepository: ApiKeyRepository,
    private val mcpRepository: McpRepository,
    private val artifactRepository: ArtifactRepository,
    private val settingsRepository: SettingsRepository,
    private val aiClientFactory: AiClientFactory,
    private val json: Json
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    val conversations: StateFlow<List<Conversation>> = chatRepository.observeConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mcpServers: StateFlow<List<McpServer>> = mcpRepository.observeServers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val apiKeys = apiKeyRepository.observeKeys()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestArtifact: StateFlow<Artifact?> = artifactRepository.observeLatestArtifact()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val settings: StateFlow<AppSettings> = settingsRepository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private var streamJob: Job? = null
    private var messagesJob: Job? = null
    private val generationCounter = AtomicLong(0L)

    init {
        viewModelScope.launch {
            val initialSettings = settingsRepository.observeSettings().first()
            _uiState.update {
                it.copy(activeModel = AiProviderCatalog.findModelByName(initialSettings.defaultModelName))
            }
        }
    }

    fun greetingText(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greet = when {
            hour < 11 -> "Selamat pagi"
            hour < 15 -> "Selamat siang"
            hour < 19 -> "Selamat sore"
            else -> "Selamat malam"
        }
        return "$greet! Mau mulai dari mana?"
    }

    fun updateComposerText(text: String) {
        _uiState.update { it.copy(composerText = text) }
    }

    fun handlePasteAsAttachmentIfLarge(text: String): Boolean {
        val lineCount = text.count { it == '\n' } + 1
        if (text.length < AppConfig.PASTE_AS_FILE_CHARS && lineCount < AppConfig.PASTE_AS_FILE_LINES) {
            return false
        }
        val truncated = text.length > AppConfig.MAX_FILE_CHARS
        val body = if (truncated) text.take(AppConfig.MAX_FILE_CHARS) else text
        val attachment = Attachment(
            id = UUID.randomUUID().toString(),
            name = "Konten yang ditempel",
            mimeType = "text/plain",
            extensionBadge = "TXT",
            isImage = false,
            textContent = body,
            byteSize = body.toByteArray(Charsets.UTF_8).size.toLong(),
            isPasted = true,
            truncated = truncated
        )
        _uiState.update { it.copy(draftAttachments = it.draftAttachments + attachment) }
        postNotice(
            if (truncated) "Teks panjang ditempel dan dipotong ke ${AppConfig.MAX_FILE_CHARS} karakter."
            else "Teks panjang dijadikan lampiran."
        )
        return true
    }

    fun addAttachmentFromUri(context: Context, uri: Uri) {
        FileUtils.readFromUri(context, uri)
            .onSuccess { read ->
                val attachment = Attachment(
                    id = read.id,
                    name = read.name,
                    mimeType = read.mimeType,
                    extensionBadge = read.extensionBadge,
                    isImage = read.isImage,
                    uriString = uri.toString(),
                    localFilePath = read.localFilePath,
                    textContent = read.contentText,
                    byteSize = read.byteSize,
                    isPasted = false,
                    truncated = read.truncated
                )
                _uiState.update { it.copy(draftAttachments = it.draftAttachments + attachment) }
                val activeModel = _uiState.value.activeModel
                val visionWarning = if (read.isImage && !activeModel.supportsVision) {
                    " (Catatan: ${activeModel.displayName} mungkin tidak mendukung input gambar.)"
                } else ""
                postNotice(
                    when {
                        read.truncated -> "${read.name} dipotong ke ${AppConfig.MAX_FILE_CHARS} karakter pertama."
                        read.isImage -> "Gambar ${read.name} siap dikirim.$visionWarning"
                        else -> "Lampiran ${read.name} ditambahkan."
                    }
                )
            }
            .onFailure { err ->
                postNotice(err.message ?: "Gagal membaca lampiran.")
            }
    }

    fun updateDraftAttachmentText(attachmentId: String, updatedText: String) {
        _uiState.update { state ->
            state.copy(
                draftAttachments = state.draftAttachments.map {
                    if (it.id == attachmentId) it.copy(textContent = updatedText) else it
                }
            )
        }
    }

    fun removeDraftAttachment(attachmentId: String) {
        val removed = _uiState.value.draftAttachments.firstOrNull { it.id == attachmentId }
        FileUtils.deleteLocalAttachment(removed?.localFilePath)
        _uiState.update { state ->
            state.copy(draftAttachments = state.draftAttachments.filterNot { it.id == attachmentId })
        }
    }

    fun selectModel(model: AiModel) {
        _uiState.update { it.copy(activeModel = model, needsApiKeyForProvider = null) }
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(defaultModelName = model.displayName) }
        }
        postNotice("Model aktif: ${model.displayName}")
    }

    fun startNewChat() {
        stopGeneration()
        messagesJob?.cancel()
        _uiState.value.draftAttachments.forEach { FileUtils.deleteLocalAttachment(it.localFilePath) }
        _uiState.update {
            it.copy(
                activeConversationId = null,
                activeTitle = "Chat baru",
                messages = emptyList(),
                composerText = "",
                draftAttachments = emptyList(),
                streamingBuffer = "",
                isStreaming = false,
                needsApiKeyForProvider = null
            )
        }
    }

    fun openConversation(conversation: Conversation) {
        stopGeneration()
        messagesJob?.cancel()
        _uiState.update {
            it.copy(
                activeConversationId = conversation.id,
                activeTitle = conversation.title,
                needsApiKeyForProvider = null
            )
        }
        messagesJob = viewModelScope.launch {
            chatRepository.observeMessages(conversation.id).collect { list ->
                _uiState.update { it.copy(messages = list) }
            }
        }
    }

    fun renameConversation(conversationId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            chatRepository.renameConversation(conversationId, clean)
            if (_uiState.value.activeConversationId == conversationId) {
                _uiState.update { it.copy(activeTitle = clean) }
            }
            postNotice("Nama percakapan diperbarui.")
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            chatRepository.deleteConversation(conversationId)
            if (_uiState.value.activeConversationId == conversationId) {
                startNewChat()
            }
            postNotice("Percakapan dihapus.")
        }
    }

    fun deleteAllConversations() {
        viewModelScope.launch {
            chatRepository.deleteAllConversations()
            startNewChat()
            postNotice("Semua riwayat dihapus.")
        }
    }

    fun sendMessage() {
        val current = _uiState.value
        if (current.isStreaming) {
            stopGeneration()
            return
        }
        val text = current.composerText.trim().ifEmpty {
            if (current.draftAttachments.isNotEmpty()) "Tolong baca lampiran ini." else ""
        }
        if (text.isEmpty()) return

        val attachments = current.draftAttachments
        _uiState.update {
            it.copy(
                composerText = "",
                draftAttachments = emptyList(),
                needsApiKeyForProvider = null
            )
        }

        viewModelScope.launch {
            val saveHistory = settings.value.saveHistory
            val conversationId = current.activeConversationId ?: run {
                val title = if (text.length > 40) text.take(40).trim() + "…" else text
                if (saveHistory) {
                    val created = chatRepository.createConversation(title, current.activeModel.displayName)
                    _uiState.update { it.copy(activeConversationId = created.id, activeTitle = created.title) }
                    subscribeMessages(created.id)
                    created.id
                } else {
                    val tempId = "ephemeral_${UUID.randomUUID()}"
                    _uiState.update { it.copy(activeConversationId = tempId, activeTitle = title) }
                    tempId
                }
            }

            val userMessage = ChatMessage(
                id = UUID.randomUUID().toString(),
                conversationId = conversationId,
                role = MessageRole.USER,
                content = text,
                timestampMs = System.currentTimeMillis(),
                attachments = attachments
            )

            if (saveHistory && !conversationId.startsWith("ephemeral_")) {
                chatRepository.saveMessage(userMessage)
            } else {
                _uiState.update { it.copy(messages = it.messages + userMessage) }
            }

            requestAssistantReply(conversationId, current.activeModel, saveHistory)
        }
    }

    fun regenerateLastResponse() {
        val current = _uiState.value
        if (current.isStreaming) return
        val convId = current.activeConversationId ?: return
        val last = current.messages.lastOrNull() ?: return
        val saveHistory = settings.value.saveHistory

        viewModelScope.launch {
            if (last.role == MessageRole.ASSISTANT) {
                if (saveHistory && !convId.startsWith("ephemeral_")) {
                    chatRepository.deleteMessage(last.id)
                } else {
                    _uiState.update { it.copy(messages = it.messages.dropLast(1)) }
                }
            }
            requestAssistantReply(convId, current.activeModel, saveHistory)
        }
    }

    private suspend fun requestAssistantReply(
        conversationId: String,
        model: AiModel,
        saveHistory: Boolean
    ) {
        val provider = AiProviderCatalog.providerOf(model.providerId)
        if (provider == null) {
            saveErrorMessage(conversationId, "Provider ${model.providerId} belum didukung.", saveHistory)
            return
        }

        val keyEntry = apiKeyRepository.getKeyEntry(provider.id)
        val rawKey = apiKeyRepository.getRawKey(provider.id)
        if (keyEntry == null && !provider.noKeyRequired) {
            _uiState.update { it.copy(needsApiKeyForProvider = provider.id) }
            saveErrorMessage(
                conversationId,
                "Belum ada kunci API ${provider.label}. Tambahkan dulu di halaman Kunci API, lalu kirim pesanmu lagi.",
                saveHistory
            )
            return
        }
        if (rawKey.isBlank() && !provider.noKeyRequired) {
            _uiState.update { it.copy(needsApiKeyForProvider = provider.id) }
            saveErrorMessage(
                conversationId,
                "Kunci API ${provider.label} belum tersimpan. Silakan tambahkan di halaman Kunci API.",
                saveHistory
            )
            return
        }

        val resolvedModelId = keyEntry?.modelOverride?.ifBlank { null }
            ?: model.id.ifBlank { null }
            ?: provider.defaultModel

        val baseUrlOverride = keyEntry?.baseUrlOverride.orEmpty()
        var missingImageCount = 0
        var hasImageInLatestUserMsg = false
        val recentMsgs = _uiState.value.messages
            .takeLast(AppConfig.MAX_CONTEXT_MESSAGES)
            .filterNot { it.isError }

        val lastUserIdx = recentMsgs.indexOfLast { it.role == MessageRole.USER }

        val historyMessages = recentMsgs
            .mapIndexed { idx, msg ->
                val textBlocks = mutableListOf<String>()
                val imageParts = mutableListOf<AiImagePart>()

                if (msg.role == MessageRole.USER && msg.attachments.isNotEmpty()) {
                    msg.attachments.forEach { att ->
                        when {
                            att.textContent != null -> {
                                textBlocks.add("<lampiran nama=\"${att.name}\">\n${att.textContent}\n</lampiran>")
                            }
                            att.isImage -> {
                                if (idx == lastUserIdx) hasImageInLatestUserMsg = true
                                val base64 = FileUtils.encodeImageFileToBase64(att.localFilePath)
                                if (base64 != null) {
                                    imageParts.add(AiImagePart(mimeType = att.mimeType, base64Data = base64))
                                } else {
                                    missingImageCount++
                                    textBlocks.add("<lampiran nama=\"${att.name}\" tipe=\"gambar\">(file gambar tidak ditemukan di penyimpanan lokal)</lampiran>")
                                }
                            }
                            else -> {
                                textBlocks.add("<lampiran nama=\"${att.name}\">(isi tidak tersedia)</lampiran>")
                            }
                        }
                    }
                }

                val content = if (textBlocks.isNotEmpty()) {
                    "${textBlocks.joinToString("\n\n")}\n\n${msg.content}"
                } else {
                    msg.content
                }

                AiRequestMessage(
                    role = if (msg.role == MessageRole.USER) "user" else "assistant",
                    content = content,
                    images = imageParts
                )
            }
            .dropWhile { it.role != "user" }

        if (hasImageInLatestUserMsg && !model.supportsVision && !provider.supportsVision) {
            postNotice("Peringatan: ${model.displayName} mungkin tidak mendukung input gambar.")
        } else if (missingImageCount > 0) {
            postNotice("$missingImageCount lampiran gambar tidak ditemukan di penyimpanan lokal.")
        }

        val lastUserPrompt = historyMessages.lastOrNull { it.role == "user" }?.content.orEmpty()
        val tokensIn = TokenEstimator.estimate(lastUserPrompt)
        val startMs = System.currentTimeMillis()
        val streamEnabled = settings.value.streamingEnabled
        val generationId = generationCounter.incrementAndGet()

        _uiState.update {
            it.copy(isStreaming = true, streamingBuffer = "", needsApiKeyForProvider = null)
        }

        val adapter = aiClientFactory.adapterFor(provider.kind)
        streamJob = viewModelScope.launch {
            adapter.streamCompletion(
                AiCompletionRequest(
                    provider = provider,
                    modelId = resolvedModelId,
                    apiKey = rawKey,
                    baseUrlOverride = baseUrlOverride,
                    systemPrompt = AppConfig.SYSTEM_PROMPT,
                    messages = historyMessages,
                    maxTokens = AppConfig.DEFAULT_MAX_TOKENS,
                    stream = streamEnabled
                )
            ).collect { event ->
                if (generationId != generationCounter.get()) return@collect
                when (event) {
                    is AiStreamEvent.Delta -> {
                        _uiState.update { it.copy(streamingBuffer = it.streamingBuffer + event.text) }
                    }
                    is AiStreamEvent.Complete -> {
                        val finalText = event.fullText.ifBlank { _uiState.value.streamingBuffer }
                            .ifBlank { "(Model tidak mengirim jawaban.)" }
                        val durationSec = (System.currentTimeMillis() - startMs) / 1000.0
                        val aiMessage = ChatMessage(
                            id = UUID.randomUUID().toString(),
                            conversationId = conversationId,
                            role = MessageRole.ASSISTANT,
                            content = finalText,
                            timestampMs = System.currentTimeMillis(),
                            modelName = model.displayName,
                            durationSec = durationSec,
                            tokensIn = tokensIn,
                            tokensOut = TokenEstimator.estimate(finalText)
                        )
                        if (saveHistory && !conversationId.startsWith("ephemeral_")) {
                            chatRepository.saveMessage(aiMessage)
                        } else {
                            _uiState.update { it.copy(messages = it.messages + aiMessage) }
                        }

                        // Automatically extract first code block into persisted Artifact panel
                        FileUtils.extractFirstCodeBlock(finalText)?.let { (fileName, code) ->
                            val lang = fileName.substringAfterLast('.', "txt")
                            artifactRepository.saveArtifact(conversationId, fileName, lang, code)
                        }

                        _uiState.update { it.copy(isStreaming = false, streamingBuffer = "") }
                    }
                    is AiStreamEvent.Error -> {
                        val err = event.error
                        if ((err as? AppError)?.isAuthError == true) {
                            _uiState.update { it.copy(needsApiKeyForProvider = provider.id) }
                        }
                        saveErrorMessage(
                            conversationId,
                            "Gagal memanggil ${provider.label}: ${err.message ?: "kesalahan jaringan"}",
                            saveHistory
                        )
                        _uiState.update { it.copy(isStreaming = false, streamingBuffer = "") }
                    }
                }
            }
        }
    }

    fun stopGeneration() {
        generationCounter.incrementAndGet()
        val partial = _uiState.value.streamingBuffer.trim()
        val convId = _uiState.value.activeConversationId
        streamJob?.cancel()
        streamJob = null
        if (_uiState.value.isStreaming) {
            _uiState.update { it.copy(isStreaming = false, streamingBuffer = "") }
            if (partial.isNotEmpty() && convId != null) {
                viewModelScope.launch {
                    val msg = ChatMessage(
                        id = UUID.randomUUID().toString(),
                        conversationId = convId,
                        role = MessageRole.ASSISTANT,
                        content = partial,
                        timestampMs = System.currentTimeMillis(),
                        modelName = _uiState.value.activeModel.displayName
                    )
                    if (settings.value.saveHistory && !convId.startsWith("ephemeral_")) {
                        chatRepository.saveMessage(msg)
                    } else {
                        _uiState.update { it.copy(messages = it.messages + msg) }
                    }
                }
            }
            postNotice("Streaming dihentikan.")
        }
    }

    private suspend fun saveErrorMessage(conversationId: String, text: String, saveHistory: Boolean) {
        val errMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            conversationId = conversationId,
            role = MessageRole.ASSISTANT,
            content = text,
            timestampMs = System.currentTimeMillis(),
            modelName = _uiState.value.activeModel.displayName,
            isError = true
        )
        if (saveHistory && !conversationId.startsWith("ephemeral_")) {
            chatRepository.saveMessage(errMsg)
        } else {
            _uiState.update { it.copy(messages = it.messages + errMsg) }
        }
    }

    fun toggleMessageLike(message: ChatMessage) {
        val next = !message.liked
        viewModelScope.launch {
            if (settings.value.saveHistory && !message.conversationId.startsWith("ephemeral_")) {
                chatRepository.setMessageLiked(message.id, next)
            } else {
                _uiState.update { state ->
                    state.copy(messages = state.messages.map {
                        if (it.id == message.id) it.copy(liked = next) else it
                    })
                }
            }
            postNotice(if (next) "Terima kasih atas masukannya" else "Suka dibatalkan")
        }
    }

    fun deleteMessage(message: ChatMessage) {
        viewModelScope.launch {
            if (settings.value.saveHistory && !message.conversationId.startsWith("ephemeral_")) {
                chatRepository.deleteMessage(message.id)
            } else {
                message.attachments.forEach { FileUtils.deleteLocalAttachment(it.localFilePath) }
                _uiState.update { state ->
                    state.copy(messages = state.messages.filterNot { it.id == message.id })
                }
            }
            postNotice("Pesan dihapus.")
        }
    }

    fun resolveMcpApproval(
        message: ChatMessage,
        toolCallId: String,
        approved: Boolean,
        forSession: Boolean
    ) {
        viewModelScope.launch {
            val target = message.toolCalls.firstOrNull { it.id == toolCallId } ?: return@launch
            val newState = when {
                !approved -> McpApprovalState.REJECTED
                forSession -> McpApprovalState.APPROVED_SESSION
                else -> McpApprovalState.APPROVED
            }
            val updatedCall: ToolCallRecord = if (approved) {
                val t0 = System.currentTimeMillis()
                val exec = mcpRepository.executeTool(target.serverId, target.toolName, target.argumentsJson)
                val dur = System.currentTimeMillis() - t0
                target.copy(
                    approvalState = newState,
                    durationMs = dur,
                    isError = exec.isFailure,
                    resultText = exec.getOrElse { "Gagal: ${it.message}" }
                )
            } else {
                target.copy(approvalState = newState, resultText = "Ditolak oleh pengguna.")
            }

            val updatedList = message.toolCalls.map { if (it.id == toolCallId) updatedCall else it }
            chatRepository.updateToolCallApproval(message.id, json.encodeToString(updatedList))
            postNotice(if (approved) "Aksi MCP dijalankan." else "Aksi MCP ditolak.")
        }
    }

    fun saveArtifact(name: String, language: String, content: String) {
        viewModelScope.launch {
            artifactRepository.saveArtifact(_uiState.value.activeConversationId, name, language, content)
            postNotice("Artefak dibuka.")
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsRepository.updateSettings(transform) }
    }

    fun clearNotice() {
        _uiState.update { it.copy(statusNotice = null) }
    }

    private fun postNotice(message: String) {
        _uiState.update { it.copy(statusNotice = message) }
    }

    private fun subscribeMessages(conversationId: String) {
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            chatRepository.observeMessages(conversationId).collect { list ->
                _uiState.update { it.copy(messages = list) }
            }
        }
    }
}
