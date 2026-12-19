package com.pouchly.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.pouchly.app.ui.screens.chat.ChatScreen
import com.pouchly.app.ui.screens.chat.ChatUiState
import com.pouchly.app.ui.theme.PouchlyTheme
import org.junit.Rule
import org.junit.Test

class ChatScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyChat_displaysGreetingAndModelSelector() {
        composeRule.setContent {
            PouchlyTheme {
                ChatScreen(
                    uiState = ChatUiState(),
                    showTokenUsage = true,
                    onComposerChange = {},
                    onSendOrStop = {},
                    onSelectModel = {},
                    onAttachUri = { _, _ -> },
                    onRemoveDraftAttachment = {},
                    onUpdateDraftAttachmentText = { _, _ -> },
                    onRegenerate = {},
                    onToggleLike = {},
                    onDeleteMessage = {},
                    onResolveMcp = { _, _, _, _ -> },
                    onOpenArtifact = { _, _, _ -> },
                    onNavigateToKeys = {},
                    onToast = {}
                )
            }
        }
        composeRule.onNodeWithText("Claude Sonnet 5.5").assertIsDisplayed()
    }
}
