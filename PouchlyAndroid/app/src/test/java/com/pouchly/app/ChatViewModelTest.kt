package com.pouchly.app

import com.pouchly.app.data.remote.ai.AiClientFactory
import com.pouchly.app.domain.model.AppSettings
import com.pouchly.app.domain.repository.ApiKeyRepository
import com.pouchly.app.domain.repository.ArtifactRepository
import com.pouchly.app.domain.repository.ChatRepository
import com.pouchly.app.domain.repository.McpRepository
import com.pouchly.app.domain.repository.SettingsRepository
import com.pouchly.app.ui.screens.chat.ChatViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ChatViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun pasteAsAttachmentIfLarge_convertsLongTextToDraftAttachment() = runTest {
        val chatRepo = mockk<ChatRepository>(relaxed = true)
        val keyRepo = mockk<ApiKeyRepository>(relaxed = true)
        val mcpRepo = mockk<McpRepository>(relaxed = true)
        val artifactRepo = mockk<ArtifactRepository>(relaxed = true)
        val settingsRepo = mockk<SettingsRepository>(relaxed = true)
        val factory = mockk<AiClientFactory>(relaxed = true)

        every { chatRepo.observeConversations() } returns flowOf(emptyList())
        every { keyRepo.observeKeys() } returns flowOf(emptyList())
        every { mcpRepo.observeServers() } returns flowOf(emptyList())
        every { artifactRepo.observeLatestArtifact() } returns flowOf(null)
        every { settingsRepo.observeSettings() } returns flowOf(AppSettings())

        val vm = ChatViewModel(chatRepo, keyRepo, mcpRepo, artifactRepo, settingsRepo, factory, Json)
        val longText = "a".repeat(2000)
        val handled = vm.handlePasteAsAttachmentIfLarge(longText)

        assertTrue(handled)
        assertEquals(1, vm.uiState.value.draftAttachments.size)
        assertTrue(vm.uiState.value.draftAttachments.first().isPasted)
    }
}
