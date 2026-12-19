package com.pouchly.app.ui.navigation

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pouchly.app.domain.model.AiProviderCatalog
import com.pouchly.app.domain.model.ConnectionStatus
import com.pouchly.app.ui.components.ArtifactBottomSheet
import com.pouchly.app.ui.components.CommandPaletteDialog
import com.pouchly.app.ui.components.OnboardingDialog
import com.pouchly.app.ui.components.PouchlyLogoIcon
import com.pouchly.app.ui.components.StatusDot
import com.pouchly.app.ui.screens.chat.ChatScreen
import com.pouchly.app.ui.screens.chat.ChatViewModel
import com.pouchly.app.ui.screens.history.HistoryScreen
import com.pouchly.app.ui.screens.keys.KeysScreen
import com.pouchly.app.ui.screens.keys.KeysViewModel
import com.pouchly.app.ui.screens.mcp.McpScreen
import com.pouchly.app.ui.screens.mcp.McpViewModel
import com.pouchly.app.ui.screens.models.ModelsScreen
import com.pouchly.app.ui.screens.settings.SettingsScreen
import com.pouchly.app.ui.theme.PouchlyAccent
import com.pouchly.app.ui.theme.PouchlyAccentInk
import com.pouchly.app.ui.theme.PouchlyAccentSoft
import com.pouchly.app.ui.theme.PouchlyBg
import com.pouchly.app.ui.theme.PouchlyBgElevated
import com.pouchly.app.ui.theme.PouchlyBorder
import com.pouchly.app.ui.theme.PouchlyFaint
import com.pouchly.app.ui.theme.PouchlyMuted
import com.pouchly.app.ui.theme.PouchlyOk
import com.pouchly.app.ui.theme.PouchlySurface
import com.pouchly.app.ui.theme.PouchlySurface2
import com.pouchly.app.ui.theme.PouchlyText
import com.pouchly.app.ui.theme.PouchlyTheme
import com.pouchly.app.ui.theme.PouchlyWarn
import kotlinx.coroutines.launch

@Composable
fun PouchlyRoot() {
    val chatViewModel: ChatViewModel = hiltViewModel()
    val settings by chatViewModel.settings.collectAsStateWithLifecycle()

    PouchlyTheme(themeMode = settings.themeMode) {
        val navController = rememberNavController()
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }
        val context = LocalContext.current

        val chatState by chatViewModel.uiState.collectAsStateWithLifecycle()
        val conversations by chatViewModel.conversations.collectAsStateWithLifecycle()
        val mcpServers by chatViewModel.mcpServers.collectAsStateWithLifecycle()
        val apiKeys by chatViewModel.apiKeys.collectAsStateWithLifecycle()
        val latestArtifact by chatViewModel.latestArtifact.collectAsStateWithLifecycle()

        var showCmdPalette by remember { mutableStateOf(false) }
        var showArtifactSheet by remember { mutableStateOf(false) }
        var showOnboardingOverride by remember { mutableStateOf(false) }

        val backStack by navController.currentBackStackEntryAsState()
        val currentRoute = backStack?.destination?.route ?: "chat"

        fun showToast(msg: String) {
            scope.launch { snackbarHostState.showSnackbar(msg) }
        }

        fun navigateTo(route: String) {
            scope.launch { drawerState.close() }
            if (currentRoute != route) {
                navController.navigate(route) {
                    popUpTo("chat") { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }

        LaunchedEffect(chatState.statusNotice) {
            chatState.statusNotice?.let {
                snackbarHostState.showSnackbar(it)
                chatViewModel.clearNotice()
            }
        }

        val topbarTitle = when (currentRoute) {
            "chat" -> chatState.activeTitle
            "models" -> "Pustaka model"
            "mcp" -> "Server MCP"
            "keys" -> "Kunci API"
            "history" -> "Riwayat chat"
            "settings" -> "Pengaturan"
            else -> "Pouchly"
        }

        val onlineMcpCount = mcpServers.count { it.status == ConnectionStatus.CONNECTED }

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = PouchlyBgElevated,
                    drawerContentColor = PouchlyText,
                    modifier = Modifier.width(292.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Brand Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            PouchlyLogoIcon(size = 36.dp)
                            Column {
                                Text("Pouchly", style = MaterialTheme.typography.titleMedium, color = PouchlyText)
                                Text("Workspace rakun", style = MaterialTheme.typography.labelSmall, color = PouchlyFaint)
                            }
                        }

                        // New Chat button
                        Button(
                            onClick = {
                                chatViewModel.startNewChat()
                                navigateTo("chat")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PouchlyAccent,
                                contentColor = PouchlyAccentInk
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Chat baru", fontWeight = FontWeight.SemiBold)
                        }

                        // Command Palette trigger
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(PouchlySurface)
                                .border(1.dp, PouchlyBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    scope.launch { drawerState.close() }
                                    showCmdPalette = true
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = PouchlyFaint, modifier = Modifier.width(16.dp))
                            Text("Lompat cepat...", style = MaterialTheme.typography.bodySmall, color = PouchlyFaint)
                        }

                        // Navigation Items
                        DrawerNavItem("Chat", Icons.Rounded.ChatBubbleOutline, currentRoute == "chat") {
                            navigateTo("chat")
                        }
                        DrawerNavItem(
                            label = "Model",
                            icon = Icons.Rounded.Layers,
                            selected = currentRoute == "models",
                            count = AiProviderCatalog.allModels.size
                        ) { navigateTo("models") }
                        DrawerNavItem(
                            label = "Server MCP",
                            icon = Icons.Rounded.Dns,
                            selected = currentRoute == "mcp",
                            count = mcpServers.size.takeIf { it > 0 }
                        ) { navigateTo("mcp") }
                        DrawerNavItem(
                            label = "Kunci API",
                            icon = Icons.Rounded.Key,
                            selected = currentRoute == "keys",
                            count = apiKeys.size.takeIf { it > 0 }
                        ) { navigateTo("keys") }
                        DrawerNavItem("Riwayat", Icons.Rounded.History, currentRoute == "history") {
                            navigateTo("history")
                        }
                        HorizontalDivider(color = PouchlyBorder, modifier = Modifier.padding(vertical = 2.dp))
                        DrawerNavItem("Pengaturan", Icons.Rounded.Settings, currentRoute == "settings") {
                            navigateTo("settings")
                        }

                        // Recent Conversations
                        Text(
                            "RIWAYAT TERBARU",
                            style = MaterialTheme.typography.labelSmall,
                            color = PouchlyFaint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (conversations.isEmpty()) {
                                item {
                                    Text(
                                        "Belum ada riwayat",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PouchlyFaint,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            } else {
                                items(conversations.take(15), key = { it.id }) { conv ->
                                    val active = conv.id == chatState.activeConversationId
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) PouchlyAccentSoft else androidx.compose.ui.graphics.Color.Transparent)
                                            .clickable {
                                                chatViewModel.openConversation(conv)
                                                navigateTo("chat")
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = conv.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (active) PouchlyText else PouchlyMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Sidebar Footer Status Box
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(PouchlySurface)
                                .border(1.dp, PouchlyBorder, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusDot(color = PouchlyOk, pulse = true)
                                    Text("Mode lokal", style = MaterialTheme.typography.labelSmall, color = PouchlyMuted)
                                }
                                Text(
                                    chatState.activeModel.displayName.removePrefix("Claude "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PouchlyText
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusDot(
                                        color = when {
                                            mcpServers.isEmpty() -> PouchlyFaint
                                            onlineMcpCount == mcpServers.size -> PouchlyOk
                                            else -> PouchlyWarn
                                        }
                                    )
                                    Text("MCP Aktif", style = MaterialTheme.typography.labelSmall, color = PouchlyMuted)
                                }
                                Text(
                                    if (mcpServers.isEmpty()) "Belum ada server"
                                    else "$onlineMcpCount/${mcpServers.size} online",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PouchlyMuted
                                )
                            }
                        }
                    }
                }
            }
        ) {
            Scaffold(
                containerColor = PouchlyBg,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = PouchlyBg,
                            titleContentColor = PouchlyText
                        ),
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Rounded.Menu, contentDescription = "Buka menu navigasi", tint = PouchlyMuted)
                            }
                        },
                        title = {
                            Text(
                                topbarTitle,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            if (currentRoute == "chat") {
                                IconButton(onClick = { showArtifactSheet = true }) {
                                    Icon(Icons.Rounded.ViewSidebar, contentDescription = "Buka panel artefak", tint = PouchlyMuted)
                                }
                                IconButton(onClick = {
                                    val shareBody = buildString {
                                        appendLine("Pouchly — ${chatState.activeTitle}")
                                        appendLine()
                                        chatState.messages.forEach { m ->
                                            val who = if (m.role == com.pouchly.app.domain.model.MessageRole.USER) "Kamu" else "Pouchly"
                                            appendLine("$who: ${m.content}")
                                            appendLine()
                                        }
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareBody.trim())
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Bagikan percakapan"))
                                }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Bagikan percakapan", tint = PouchlyMuted)
                                }
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    NavHost(navController = navController, startDestination = "chat") {
                        composable("chat") {
                            ChatScreen(
                                uiState = chatState,
                                showTokenUsage = settings.showTokenUsage,
                                onComposerChange = chatViewModel::updateComposerText,
                                onSendOrStop = chatViewModel::sendMessage,
                                onSelectModel = chatViewModel::selectModel,
                                onAttachUri = chatViewModel::addAttachmentFromUri,
                                onRemoveDraftAttachment = chatViewModel::removeDraftAttachment,
                                onUpdateDraftAttachmentText = chatViewModel::updateDraftAttachmentText,
                                onRegenerate = chatViewModel::regenerateLastResponse,
                                onToggleLike = chatViewModel::toggleMessageLike,
                                onDeleteMessage = chatViewModel::deleteMessage,
                                onResolveMcp = chatViewModel::resolveMcpApproval,
                                onOpenArtifact = { name, lang, code ->
                                    chatViewModel.saveArtifact(name, lang, code)
                                    showArtifactSheet = true
                                },
                                onNavigateToKeys = { navigateTo("keys") },
                                onToast = ::showToast
                            )
                        }

                        composable("models") {
                            ModelsScreen(
                                activeModel = chatState.activeModel,
                                onSelectModelAndOpenChat = { model ->
                                    chatViewModel.selectModel(model)
                                    navigateTo("chat")
                                }
                            )
                        }

                        composable("mcp") {
                            val mcpViewModel: McpViewModel = hiltViewModel()
                            val servers by mcpViewModel.servers.collectAsStateWithLifecycle()
                            val mcpUi by mcpViewModel.uiState.collectAsStateWithLifecycle()
                            McpScreen(
                                servers = servers,
                                uiState = mcpUi,
                                onNameChange = mcpViewModel::updateName,
                                onUrlChange = mcpViewModel::updateUrl,
                                onAuthChange = mcpViewModel::updateAuthHeader,
                                onTestForm = mcpViewModel::testFormEndpoint,
                                onSaveServer = mcpViewModel::saveServer,
                                onEditServer = mcpViewModel::startEdit,
                                onTestServer = mcpViewModel::testSavedServer,
                                onDeleteServer = mcpViewModel::deleteServer,
                                onExecuteTool = mcpViewModel::executeToolWithConfirmation,
                                onResetForm = mcpViewModel::resetForm,
                                onToast = ::showToast,
                                onClearMessage = mcpViewModel::clearMessage,
                                onClearToolResult = mcpViewModel::clearToolResult
                            )
                        }

                        composable("keys") {
                            val keysViewModel: KeysViewModel = hiltViewModel()
                            val keys by keysViewModel.savedKeys.collectAsStateWithLifecycle()
                            val keysUi by keysViewModel.uiState.collectAsStateWithLifecycle()
                            KeysScreen(
                                savedKeys = keys,
                                uiState = keysUi,
                                onSelectProvider = keysViewModel::selectProvider,
                                onKeyInputChange = keysViewModel::updateKeyInput,
                                onModelOverrideChange = keysViewModel::updateModelOverride,
                                onBaseUrlChange = keysViewModel::updateBaseUrlOverride,
                                onToggleVisibility = keysViewModel::toggleKeyVisibility,
                                onTestForm = keysViewModel::testFormKey,
                                onSaveKey = keysViewModel::saveKey,
                                onTestSaved = keysViewModel::testSavedKey,
                                onEditSaved = keysViewModel::editSavedKey,
                                onDeleteSaved = keysViewModel::deleteKey,
                                onToast = ::showToast,
                                onClearMessage = keysViewModel::clearMessage
                            )
                        }

                        composable("history") {
                            HistoryScreen(
                                conversations = conversations,
                                onNewChat = {
                                    chatViewModel.startNewChat()
                                    navigateTo("chat")
                                },
                                onOpenConversation = { conv ->
                                    chatViewModel.openConversation(conv)
                                    navigateTo("chat")
                                },
                                onRenameConversation = chatViewModel::renameConversation,
                                onDeleteConversation = chatViewModel::deleteConversation
                            )
                        }

                        composable("settings") {
                            SettingsScreen(
                                settings = settings,
                                onUpdateSettings = chatViewModel::updateSettings,
                                onOpenOnboarding = { showOnboardingOverride = true },
                                onDeleteAllChats = chatViewModel::deleteAllConversations,
                                onNavigateToModels = { navigateTo("models") },
                                onNavigateToKeys = { navigateTo("keys") },
                                onNavigateToMcp = { navigateTo("mcp") }
                            )
                        }
                    }
                }
            }
        }

        if (showCmdPalette) {
            CommandPaletteDialog(
                models = AiProviderCatalog.allModels,
                onDismiss = { showCmdPalette = false },
                onNewChat = {
                    chatViewModel.startNewChat()
                    navigateTo("chat")
                },
                onToggleArtifact = {
                    navigateTo("chat")
                    showArtifactSheet = !showArtifactSheet
                },
                onNavigate = ::navigateTo,
                onSelectModel = chatViewModel::selectModel
            )
        }

        if (showArtifactSheet) {
            ArtifactBottomSheet(
                artifact = latestArtifact,
                onDismiss = { showArtifactSheet = false },
                onToast = ::showToast
            )
        }

        if (!settings.onboardingDone || showOnboardingOverride) {
            OnboardingDialog(
                onComplete = {
                    showOnboardingOverride = false
                    chatViewModel.updateSettings { it.copy(onboardingDone = true) }
                }
            )
        }
    }
}

@Composable
private fun DrawerNavItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    count: Int? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) PouchlySurface else androidx.compose.ui.graphics.Color.Transparent)
            .border(
                1.dp,
                if (selected) PouchlyBorder else androidx.compose.ui.graphics.Color.Transparent,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) PouchlyAccent else PouchlyMuted,
            modifier = Modifier.width(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) PouchlyText else PouchlyMuted,
            modifier = Modifier.weight(1f)
        )
        if (count != null) {
            Text(
                text = count.toString(),
                fontSize = 11.sp,
                color = if (selected) PouchlyAccent else PouchlyFaint,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (selected) PouchlyAccentSoft else PouchlySurface2)
                    .padding(horizontal = 7.dp, vertical = 1.dp)
            )
        }
    }
}
