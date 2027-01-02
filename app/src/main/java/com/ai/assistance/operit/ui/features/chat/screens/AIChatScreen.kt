package com.ai.assistance.operit.ui.features.chat.screens

import com.ai.assistance.operit.core.chat.voice.call.AiVoiceCallSession
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ai.assistance.operit.ui.features.chat.components.voice.call.AiVoiceCallBubble
import com.ai.assistance.operit.ui.features.chat.components.voice.call.AiVoiceCallScreen
import android.content.ClipboardManager
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import com.ai.assistance.operit.services.core.StagedTurnTriggerOutcome
import com.ai.assistance.operit.services.core.StagedUserSendOutcome
import com.ai.assistance.operit.util.AppLogger
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CodeOff
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.ai.assistance.operit.ui.components.CustomScaffold
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ai.assistance.operit.R
import com.ai.assistance.operit.core.tools.AIToolHandler
import com.ai.assistance.operit.data.model.AITool
import com.ai.assistance.operit.data.model.ApiProviderType
import com.ai.assistance.operit.data.model.AttachmentInfo
import com.ai.assistance.operit.data.model.CharacterCardChatModelBindingMode
import com.ai.assistance.operit.data.model.CharacterCardMemoryProfileBindingMode
import com.ai.assistance.operit.data.model.InputProcessingState
import com.ai.assistance.operit.data.model.ToolParameter
import com.ai.assistance.operit.data.preferences.ApiPreferences
import com.ai.assistance.operit.data.preferences.DisplayPreferencesManager
import com.ai.assistance.operit.data.preferences.UserPreferencesManager
import com.ai.assistance.operit.data.preferences.WaifuPreferences
import com.ai.assistance.operit.ui.components.ErrorDialog
import com.ai.assistance.operit.ui.features.chat.components.*
import androidx.activity.compose.BackHandler
import com.ai.assistance.operit.data.repository.UserStickerCatalog
import com.ai.assistance.operit.services.core.StagedTurnStageResult
import com.ai.assistance.operit.ui.features.chat.components.sticker.ImeHeightProbe
import com.ai.assistance.operit.ui.features.chat.components.sticker.KeyboardHeightGate
import com.ai.assistance.operit.data.repository.AiStickerCatalog
import com.ai.assistance.operit.ui.features.chat.components.sticker.StickerCategory
import com.ai.assistance.operit.ui.features.chat.components.sticker.StickerGridItem
import com.ai.assistance.operit.ui.features.chat.components.sticker.UserStickerPanel
import com.ai.assistance.operit.ui.features.chat.components.sticker.LocalKeyboardHeightPx
import com.ai.assistance.operit.ui.features.chat.components.sticker.STICKER_PANEL_FALLBACK_HEIGHT_FRACTION
import com.ai.assistance.operit.ui.features.chat.components.sticker.StickerBottomSlot
import com.ai.assistance.operit.ui.features.chat.components.style.input.agent.AgentChatInputSection
import com.ai.assistance.operit.ui.features.chat.components.style.input.classic.ClassicChatInputSection
import com.ai.assistance.operit.ui.features.chat.components.style.input.common.ChatInputEvents
import com.ai.assistance.operit.ui.features.chat.components.style.input.common.ChatInputHookContext
import com.ai.assistance.operit.ui.features.chat.components.style.input.common.ChatInputHookRegistry
import com.ai.assistance.operit.ui.features.chat.components.style.input.common.ChatInputSubmitActions
import com.ai.assistance.operit.ui.features.chat.components.style.input.classic.ClassicChatModelSelector
import com.ai.assistance.operit.ui.features.chat.components.style.input.common.PendingQueueMessageItem
import com.ai.assistance.operit.ui.features.chat.components.style.bubble.BubbleImageStyleConfig
import com.ai.assistance.operit.ui.features.chat.components.AndroidExportDialog
import com.ai.assistance.operit.ui.features.chat.components.ExportCompleteDialog
import com.ai.assistance.operit.ui.features.chat.components.ExportPlatformDialog
import com.ai.assistance.operit.ui.features.chat.components.ExportProgressDialog
import com.ai.assistance.operit.ui.features.chat.components.WindowsExportDialog
import com.ai.assistance.operit.ui.features.chat.webview.MentionSuggestionPanelStyle
import com.ai.assistance.operit.ui.features.chat.webview.workspace.WorkspaceScreen
import com.ai.assistance.operit.ui.features.chat.webview.MentionSuggestionPanel
import com.ai.assistance.operit.ui.features.chat.webview.computer.ComputerScreen
import com.ai.assistance.operit.ui.features.chat.viewmodel.ChatViewModel
import com.ai.assistance.operit.ui.main.LocalTopBarActions
import com.ai.assistance.operit.ui.main.PendingChatDraftHandler
import com.ai.assistance.operit.ui.main.components.LocalAppBarContentColor
import com.ai.assistance.operit.ui.main.screens.GestureStateHolder
import com.ai.assistance.operit.ui.main.SharedFileHandler
import java.io.File
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.flowOf
import com.ai.assistance.operit.data.preferences.CharacterCardManager
import com.ai.assistance.operit.data.preferences.CharacterGroupCardManager
import com.ai.assistance.operit.ui.common.rememberLocal
import com.ai.assistance.operit.ui.features.chat.components.voice.ChatVoiceInput
import com.ai.assistance.operit.ui.features.chat.components.voice.VoiceRecordingOverlay
import com.ai.assistance.operit.ui.features.chat.components.voice.rememberChatVoiceInput
import com.ai.assistance.operit.ui.main.components.LocalIsCurrentScreen
import com.ai.assistance.operit.ui.main.components.LocalSetScreenSoftInputMode
import com.ai.assistance.operit.ui.main.components.LocalSetUseScreenImePadding
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlin.math.roundToInt
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.ai.assistance.operit.data.preferences.ActivePromptManager
import com.ai.assistance.operit.data.model.ActivePrompt
import com.ai.assistance.operit.ui.features.chat.viewmodel.ChatHistoryDisplayMode
import com.ai.assistance.operit.ui.features.chat.viewmodel.PendingMessageQueueState
import com.ai.assistance.operit.ui.theme.LocalThemePreferenceSnapshot
import com.ai.assistance.operit.ui.theme.getTextColorForBackground
import com.ai.assistance.operit.plugins.chatview.ChatViewEvent
import com.ai.assistance.operit.plugins.chatview.ChatViewHookParams
import com.ai.assistance.operit.plugins.chatview.ChatViewHookPluginRegistry
import java.util.UUID


@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Preview(showBackground = true)
fun AIChatScreen(
        padding: PaddingValues = PaddingValues(),
        viewModel: ChatViewModel? = null,
        isFloatingMode: Boolean = false,
        embedded: Boolean = false,
        onLoading: (Boolean) -> Unit = {},
        onError: (String) -> Unit = {},
        hasBackgroundImage: Boolean = false,
        onNavigateToTokenConfig: () -> Unit = {},
        onNavigateToSettings: () -> Unit = {},
        onNavigateToMemoryBase: () -> Unit = {},
        onNavigateToModelConfig: () -> Unit = {},
        onNavigateToOnboardingModelConfig: () -> Unit = {},
        onNavigateToModelPrompts: () -> Unit = {},
        onNavigateToPackageManager: () -> Unit = {},
        onGestureConsumed: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val colorScheme = MaterialTheme.colorScheme
    val isCurrentScreen = LocalIsCurrentScreen.current
// Correctly initialize ViewModel using the viewModel() composable function
val actualViewModel: ChatViewModel = viewModel ?: viewModel { ChatViewModel(context.applicationContext) }

    // 设置权限系统的颜色方案
    LaunchedEffect(colorScheme) { actualViewModel.setPermissionSystemColorScheme(colorScheme) }

    // Monitor shared files from external apps
    val sharedFiles by SharedFileHandler.sharedFiles.collectAsState()
    val sharedFileText by SharedFileHandler.sharedFileText.collectAsState()
    val sharedText by SharedFileHandler.sharedText.collectAsState()

    // Get background image state
    val preferencesManager = remember { UserPreferencesManager.getInstance(context) }
    val displayPreferencesManager = remember { DisplayPreferencesManager.getInstance(context) }
    val themeSnapshot = LocalThemePreferenceSnapshot.current
    val useBackgroundImage = themeSnapshot.useBackgroundImage
    val backgroundImageUri = themeSnapshot.backgroundImageUri
    val chatHeaderTransparent = themeSnapshot.chatHeaderTransparent
    val chatInputTransparent = themeSnapshot.chatInputTransparent
    val chatInputFloating = themeSnapshot.chatInputFloating
    val chatInputLiquidGlassRaw = themeSnapshot.chatInputLiquidGlass
    val chatInputWaterGlass = themeSnapshot.chatInputWaterGlass
    val chatInputLiquidGlass = chatInputLiquidGlassRaw && !chatInputWaterGlass
    val chatHeaderHistoryIconColor = themeSnapshot.chatHeaderHistoryIconColor
    val chatHeaderPipIconColor = themeSnapshot.chatHeaderPipIconColor
    val chatHeaderOverlayMode = themeSnapshot.chatHeaderOverlayMode
    val showInputProcessingStatus = themeSnapshot.showInputProcessingStatus
    val enableEnterToSend by displayPreferencesManager.enableEnterToSend.collectAsState(initial = false)
    val showChatFloatingDotsAnimation = themeSnapshot.showChatFloatingDotsAnimation
    val hasBackgroundImageFromPrefs = useBackgroundImage && backgroundImageUri != null
    val effectiveHasBackgroundImage = hasBackgroundImage || hasBackgroundImageFromPrefs

    // Collect chat style from preferences
    val chatStyleSetting = themeSnapshot.chatStyle
    val chatStyle = remember(chatStyleSetting) {
        when (chatStyleSetting) {
            UserPreferencesManager.CHAT_STYLE_BUBBLE -> ChatStyle.BUBBLE
            else -> ChatStyle.CURSOR
        }
    }
    val inputStyle = themeSnapshot.inputStyle
    val cursorUserBubbleFollowTheme = themeSnapshot.cursorUserBubbleFollowTheme
    val cursorUserBubbleLiquidGlassRaw = themeSnapshot.cursorUserBubbleLiquidGlass
    val cursorUserBubbleWaterGlass = themeSnapshot.cursorUserBubbleWaterGlass
    val cursorUserBubbleLiquidGlass = cursorUserBubbleLiquidGlassRaw && !cursorUserBubbleWaterGlass
    val bubbleUserBubbleLiquidGlassRaw = themeSnapshot.bubbleUserBubbleLiquidGlass
    val bubbleUserBubbleWaterGlass = themeSnapshot.bubbleUserBubbleWaterGlass
    val bubbleUserBubbleLiquidGlass =
        bubbleUserBubbleLiquidGlassRaw && !bubbleUserBubbleWaterGlass
    val bubbleAiBubbleLiquidGlassRaw = themeSnapshot.bubbleAiBubbleLiquidGlass
    val bubbleAiBubbleWaterGlass = themeSnapshot.bubbleAiBubbleWaterGlass
    val bubbleAiBubbleLiquidGlass =
        bubbleAiBubbleLiquidGlassRaw && !bubbleAiBubbleWaterGlass
    val cursorUserBubbleColorValue = themeSnapshot.cursorUserBubbleColor
    val bubbleUserBubbleColorValue = themeSnapshot.bubbleUserBubbleColor
    val bubbleAiBubbleColorValue = themeSnapshot.bubbleAiBubbleColor
    val bubbleUserTextColorValue = themeSnapshot.bubbleUserTextColor
    val bubbleAiTextColorValue = themeSnapshot.bubbleAiTextColor
    val bubbleUserUseImage = themeSnapshot.bubbleUserUseImage
    val bubbleAiUseImage = themeSnapshot.bubbleAiUseImage
    val bubbleUserImageUri = themeSnapshot.bubbleUserImageUri
    val bubbleAiImageUri = themeSnapshot.bubbleAiImageUri
    val bubbleUserImageCropLeft = themeSnapshot.bubbleUserImageCropLeft
    val bubbleUserImageCropTop = themeSnapshot.bubbleUserImageCropTop
    val bubbleUserImageCropRight = themeSnapshot.bubbleUserImageCropRight
    val bubbleUserImageCropBottom = themeSnapshot.bubbleUserImageCropBottom
    val bubbleUserImageRepeatStart = themeSnapshot.bubbleUserImageRepeatStart
    val bubbleUserImageRepeatEnd = themeSnapshot.bubbleUserImageRepeatEnd
    val bubbleUserImageRepeatYStart = themeSnapshot.bubbleUserImageRepeatYStart
    val bubbleUserImageRepeatYEnd = themeSnapshot.bubbleUserImageRepeatYEnd
    val bubbleUserImageScale = themeSnapshot.bubbleUserImageScale
    val bubbleAiImageCropLeft = themeSnapshot.bubbleAiImageCropLeft
    val bubbleAiImageCropTop = themeSnapshot.bubbleAiImageCropTop
    val bubbleAiImageCropRight = themeSnapshot.bubbleAiImageCropRight
    val bubbleAiImageCropBottom = themeSnapshot.bubbleAiImageCropBottom
    val bubbleAiImageRepeatStart = themeSnapshot.bubbleAiImageRepeatStart
    val bubbleAiImageRepeatEnd = themeSnapshot.bubbleAiImageRepeatEnd
    val bubbleAiImageRepeatYStart = themeSnapshot.bubbleAiImageRepeatYStart
    val bubbleAiImageRepeatYEnd = themeSnapshot.bubbleAiImageRepeatYEnd
    val bubbleAiImageScale = themeSnapshot.bubbleAiImageScale
    val bubbleImageRenderMode = themeSnapshot.bubbleImageRenderMode
    val bubbleUserRoundedCornersEnabled = themeSnapshot.bubbleUserRoundedCornersEnabled
    val bubbleAiRoundedCornersEnabled = themeSnapshot.bubbleAiRoundedCornersEnabled
    val bubbleUserContentPaddingLeft = themeSnapshot.bubbleUserContentPaddingLeft
    val bubbleUserContentPaddingRight = themeSnapshot.bubbleUserContentPaddingRight
    val bubbleAiContentPaddingLeft = themeSnapshot.bubbleAiContentPaddingLeft
    val bubbleAiContentPaddingRight = themeSnapshot.bubbleAiContentPaddingRight
    // Collect chat area horizontal padding from preferences
    val chatAreaHorizontalPadding by preferencesManager.chatAreaHorizontalPadding.collectAsState(initial = 16f)

    // 添加编辑按钮和编辑状态
    val editingMessageIndex = remember { mutableStateOf<Int?>(null) }
    val editingMessageContent = remember { mutableStateOf("") }

    // Collect state from ViewModel
    val apiKey by actualViewModel.apiKey.collectAsState()
    val activeChatConfigId by actualViewModel.activeChatConfigId.collectAsState()
    val modelName by actualViewModel.modelName.collectAsState()
    val chatHistory by actualViewModel.chatHistory.collectAsState()
    // 仅对当前会话显示处理中状态（影响“停止/发送”按钮）
    val isLoading by actualViewModel.currentChatIsLoading.collectAsState()
    val errorMessage by actualViewModel.errorMessage.collectAsState()
    // 按会话隔离的输入处理状态（用于进度条文案）
    val inputProcessingState by actualViewModel.currentChatInputProcessingState.collectAsState()

    val featureStates by actualViewModel.featureToggles.collectAsState()
    val enableThinkingMode by actualViewModel.enableThinkingMode.collectAsState() // 收集思考模式状态
    val thinkingOptionId by actualViewModel.thinkingOptionId.collectAsState()
    val enableMemoryAutoUpdate by actualViewModel.enableMemoryAutoUpdate.collectAsState()
    val enableMaxContextMode by actualViewModel.enableMaxContextMode.collectAsState()
    val enableTools by actualViewModel.enableTools.collectAsState()
    val toolPromptVisibility by actualViewModel.toolPromptVisibility.collectAsState()
    val toolPromptOrder by actualViewModel.toolPromptOrder.collectAsState()
    val disableStreamOutput by actualViewModel.disableStreamOutput.collectAsState()
    val disableUserPreferenceDescription by
            actualViewModel.disableUserPreferenceDescription.collectAsState()
    val isAutoReadEnabled by actualViewModel.isAutoReadEnabled.collectAsState()
    val showChatHistorySelector by actualViewModel.showChatHistorySelector.collectAsState()
    val chatHistories by actualViewModel.chatHistories.collectAsState()
    val currentChatId by actualViewModel.currentChatId.collectAsState()
    val hasNewerDisplayHistory by actualViewModel.hasNewerDisplayHistory.collectAsState()
    val isLoadingDisplayWindow by actualViewModel.isLoadingDisplayWindow.collectAsState()
    val popupMessage by actualViewModel.popupMessage.collectAsState()
    val chatViewRuntime = if (isFloatingMode) "floating" else "main"
    val voiceInput = rememberChatVoiceInput(actualViewModel, currentChatId, isCurrentScreen, inputStyle)
    val chatViewId = rememberSaveable { UUID.randomUUID().toString() }
    val currentChatView = remember(chatHistories, currentChatId) {
        chatHistories.find { it.id == currentChatId }
    }
    val latestChatViewParams by rememberUpdatedState(
        ChatViewHookParams(
            context = context,
            viewId = chatViewId,
            chatId = currentChatId,
            workspacePath = currentChatView?.workspace,
            workspaceEnv = currentChatView?.workspaceEnv,
            runtime = chatViewRuntime,
            title = currentChatView?.title
        )
    )
    var hasDispatchedChatViewOpen by remember(chatViewId) { mutableStateOf(false) }
    LaunchedEffect(
        chatViewId,
        currentChatId,
        currentChatView?.workspace,
        currentChatView?.workspaceEnv,
        currentChatView?.title,
        chatViewRuntime
    ) {
        val event =
            if (hasDispatchedChatViewOpen) {
                ChatViewEvent.VIEW_UPDATED
            } else {
                hasDispatchedChatViewOpen = true
                ChatViewEvent.VIEW_OPENED
            }
        ChatViewHookPluginRegistry.dispatchAsync(event, latestChatViewParams)
    }
    DisposableEffect(chatViewId) {
        onDispose {
            ChatViewHookPluginRegistry.dispatchAsync(
                ChatViewEvent.VIEW_CLOSED,
                latestChatViewParams
            )
        }
    }
    // 收集滚动事件
    val scrollToBottomEvent = actualViewModel.scrollToBottomEvent
    // 从ViewModel收集新的状态
    val shouldShowConfigDialog by actualViewModel.shouldShowConfigDialog.collectAsState()
    val isWorkspaceOpen by actualViewModel.isWorkspaceOpen.collectAsState()
    val isWorkspacePreparing by actualViewModel.isWorkspacePreparing.collectAsState()

    // 添加模型建议对话框状态
    var showModelSuggestionDialog by remember { mutableStateOf(false) }
    
    // 添加记忆文件夹选择对话框状态
    var showMemoryFolderDialog by remember { mutableStateOf(false) }

    // 当模型名称加载后，检查是否为建议更换的模型
    LaunchedEffect(modelName) {
        if (modelName.isNotBlank() && modelName.contains("deepseek-r1-0528-qwen3-8b:free", ignoreCase = true)) {
            showModelSuggestionDialog = true
        }
    }

    // 模型建议对话框
    if (showModelSuggestionDialog) {
        AlertDialog(
            onDismissRequest = { showModelSuggestionDialog = false },
            title = { Text(stringResource(R.string.model_suggestion_title)) },
            text = { Text(stringResource(R.string.model_suggestion_message)) },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        showModelSuggestionDialog = false
                        // 如果用户已输入token，直接保存配置
                        actualViewModel.updateApiKey("")
                        actualViewModel.updateApiEndpoint(ApiPreferences.DEFAULT_API_ENDPOINT)
                        actualViewModel.updateModelName(ApiPreferences.DEFAULT_MODEL_NAME)
                        actualViewModel.updateApiProviderType(ApiProviderType.DEEPSEEK)
                        actualViewModel.saveApiSettings()

                    }) {
                        Text(stringResource(R.string.change_model))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showModelSuggestionDialog = false }) {
                    Text(stringResource(R.string.ignore))
                }
            }
        )
    }

    SharedIncomingContentHandler(
        sharedFiles = sharedFiles,
        sharedFileText = sharedFileText,
        sharedText = sharedText,
        chatHistories = chatHistories,
        currentChatId = currentChatId,
        onHandleSharedFiles = actualViewModel::handleSharedFiles,
        onHandleSharedText = actualViewModel::handleSharedText,
        onClearSharedFiles = SharedFileHandler::clearSharedFiles,
        onClearSharedText = SharedFileHandler::clearSharedText
    )

    val pendingChatDraft by PendingChatDraftHandler.pendingDraft.collectAsState()
    LaunchedEffect(pendingChatDraft, isCurrentScreen) {
        if (!isCurrentScreen) return@LaunchedEffect
        val draft = pendingChatDraft?.trim().orEmpty()
        if (draft.isBlank()) return@LaunchedEffect

        actualViewModel.createNewChatWithDraft(draft)
        PendingChatDraftHandler.clearPendingDraft()
    }


    // 添加WebView刷新相关状态
    val webViewRefreshCounter by actualViewModel.webViewRefreshCounter.collectAsState()

    // Floating window mode state
    val isFloatingMode by actualViewModel.isFloatingMode.collectAsState()
    val canDrawOverlays = remember { mutableStateOf(Settings.canDrawOverlays(context)) }

    // UI state
    val scrollState = rememberScrollState()
    val historyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    // AI 语音通话
    var showVoiceCallScreen by remember { mutableStateOf(false) }
    var voiceCallMinimized by remember { mutableStateOf(false) }
    val voiceCallSession = remember { AiVoiceCallSession(context) }
    val voiceCallBubble = remember { AiVoiceCallBubble(context) }
    val characterCardManager = remember { CharacterCardManager.getInstance(context) }
    val characterGroupCardManager = remember { CharacterGroupCardManager.getInstance(context) }
    val activePromptManager = remember { ActivePromptManager.getInstance(context) }
    val activePrompt by activePromptManager.activePromptFlow.collectAsState(
        initial = ActivePrompt.CharacterCard(CharacterCardManager.DEFAULT_CHARACTER_CARD_ID)
    )
    val activeCharacterCard by remember(activePrompt) {
        when (val prompt = activePrompt) {
            is ActivePrompt.CharacterCard -> characterCardManager.getCharacterCardFlow(prompt.id)
            is ActivePrompt.CharacterGroup -> flowOf(null)
        }
    }.collectAsState(initial = null)
    val activeCharacterGroup by remember(activePrompt) {
        when (val prompt = activePrompt) {
            is ActivePrompt.CharacterGroup -> characterGroupCardManager.getCharacterGroupCardFlow(prompt.id)
            is ActivePrompt.CharacterCard -> flowOf(null)
        }
    }.collectAsState(initial = null)
    var historyDisplayMode by rememberLocal(
        "chat_history_display_mode",
        ChatHistoryDisplayMode.BY_FOLDER
    )
    var autoSwitchCharacterCard by rememberLocal(
        "chat_history_auto_switch_character_card",
        false
    )
    var autoSwitchChatOnCharacterSelect by rememberLocal(
        "chat_history_auto_switch_chat_on_character_select",
        false
    )
    val displayedChatHistories = remember(
        chatHistories,
        activePrompt,
        activeCharacterCard,
        activeCharacterGroup,
        historyDisplayMode
    ) {
        when (historyDisplayMode) {
            ChatHistoryDisplayMode.CURRENT_CHARACTER_ONLY -> {
                when (activePrompt) {
                    is ActivePrompt.CharacterGroup -> {
                        val group = activeCharacterGroup ?: return@remember emptyList()
                        chatHistories.filter { history ->
                            history.characterGroupId == group.id
                        }
                    }
                    is ActivePrompt.CharacterCard -> {
                        val activeCard = activeCharacterCard ?: return@remember emptyList()
                        chatHistories.filter { history ->
                            val historyCard = history.characterCardName
                            if (activeCard.isDefault) {
                                historyCard == null || historyCard == activeCard.name
                            } else {
                                historyCard == activeCard.name
                            }
                        }
                    }
                }
            }
            else -> chatHistories
        }
    }
    LaunchedEffect(autoSwitchCharacterCard) {
        actualViewModel.setAutoSwitchCharacterCard(autoSwitchCharacterCard)
    }
    LaunchedEffect(autoSwitchChatOnCharacterSelect) {
        actualViewModel.setAutoSwitchChatOnCharacterSelect(autoSwitchChatOnCharacterSelect)
    }
    LaunchedEffect(
        activePrompt,
        activeCharacterCard,
        activeCharacterGroup,
        displayedChatHistories,
        currentChatId,
        chatHistories,
        historyDisplayMode
    ) {
        if (historyDisplayMode != ChatHistoryDisplayMode.CURRENT_CHARACTER_ONLY) {
            return@LaunchedEffect
        }
        val hasActiveTarget = when (activePrompt) {
            is ActivePrompt.CharacterGroup -> activeCharacterGroup != null
            is ActivePrompt.CharacterCard -> activeCharacterCard != null
        }
        if (!hasActiveTarget || displayedChatHistories.isEmpty()) {
            return@LaunchedEffect
        }
        val currentId = currentChatId ?: ""
        if (currentId.isBlank()) {
            actualViewModel.switchChat(displayedChatHistories.first().id)
        }
    }
    val characterCardBoundChatModelConfigId =
        activeCharacterCard
            ?.takeIf {
                activePrompt is ActivePrompt.CharacterCard &&
                    CharacterCardChatModelBindingMode.normalize(it.chatModelBindingMode) ==
                    CharacterCardChatModelBindingMode.FIXED_CONFIG &&
                    !it.chatModelConfigId.isNullOrBlank()
            }
            ?.chatModelConfigId
    val characterCardBoundChatModelIndex =
        activeCharacterCard?.chatModelIndex?.coerceAtLeast(0) ?: 0
    val characterCardBoundMemoryProfileId =
        activeCharacterCard
            ?.takeIf {
                activePrompt is ActivePrompt.CharacterCard &&
                    CharacterCardMemoryProfileBindingMode.normalize(it.memoryProfileBindingMode) ==
                    CharacterCardMemoryProfileBindingMode.FIXED_PROFILE &&
                    !it.memoryProfileId.isNullOrBlank()
            }
            ?.memoryProfileId
    


    val defaultUserMessageColor = MaterialTheme.colorScheme.primaryContainer
    val defaultAiMessageColor = MaterialTheme.colorScheme.surface
    val cursorCustomUserMessageColor = cursorUserBubbleColorValue?.let(::Color)
    val bubbleCustomUserMessageColor = bubbleUserBubbleColorValue?.let(::Color)
    val bubbleCustomAiMessageColor = bubbleAiBubbleColorValue?.let(::Color)
    val bubbleCustomUserTextColor = bubbleUserTextColorValue?.let(::Color)
    val bubbleCustomAiTextColor = bubbleAiTextColorValue?.let(::Color)

    val userMessageColor =
        when (chatStyle) {
            ChatStyle.CURSOR -> {
                if (cursorUserBubbleFollowTheme) {
                    defaultUserMessageColor
                } else {
                    cursorCustomUserMessageColor ?: defaultUserMessageColor
                }
            }

            ChatStyle.BUBBLE -> bubbleCustomUserMessageColor ?: defaultUserMessageColor
        }
    val aiMessageColor =
        when (chatStyle) {
            ChatStyle.BUBBLE -> bubbleCustomAiMessageColor ?: defaultAiMessageColor
            ChatStyle.CURSOR -> defaultAiMessageColor
        }
    val userTextColor =
        when {
            chatStyle == ChatStyle.CURSOR && cursorUserBubbleFollowTheme ->
                MaterialTheme.colorScheme.onPrimaryContainer
            chatStyle == ChatStyle.BUBBLE && bubbleCustomUserTextColor != null ->
                bubbleCustomUserTextColor
            else -> getTextColorForBackground(userMessageColor.copy(alpha = 1f))
        }
    val aiTextColor =
        when {
            chatStyle == ChatStyle.BUBBLE && bubbleCustomAiTextColor != null ->
                bubbleCustomAiTextColor
            chatStyle == ChatStyle.BUBBLE ->
                getTextColorForBackground(aiMessageColor.copy(alpha = 1f))
            else -> MaterialTheme.colorScheme.onSurface
        }
    val systemMessageColor = MaterialTheme.colorScheme.surfaceVariant
    val systemTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val thinkingBackgroundColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    val thinkingTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    val bubbleUserImageStyle =
        remember(
            chatStyle,
            bubbleUserBubbleLiquidGlass,
            bubbleUserBubbleWaterGlass,
            bubbleUserUseImage,
            bubbleUserImageUri,
            bubbleUserImageCropLeft,
            bubbleUserImageCropTop,
            bubbleUserImageCropRight,
            bubbleUserImageCropBottom,
            bubbleUserImageRepeatStart,
            bubbleUserImageRepeatEnd,
            bubbleUserImageRepeatYStart,
            bubbleUserImageRepeatYEnd,
            bubbleUserImageScale,
            bubbleImageRenderMode,
        ) {
            val imageUri = bubbleUserImageUri
            if (
                chatStyle == ChatStyle.BUBBLE &&
                    !bubbleUserBubbleLiquidGlass &&
                    !bubbleUserBubbleWaterGlass &&
                    bubbleUserUseImage &&
                    !imageUri.isNullOrBlank()
            ) {
                BubbleImageStyleConfig(
                    imageUri = imageUri,
                    cropLeftRatio = bubbleUserImageCropLeft,
                    cropTopRatio = bubbleUserImageCropTop,
                    cropRightRatio = bubbleUserImageCropRight,
                    cropBottomRatio = bubbleUserImageCropBottom,
                    repeatXStartRatio = bubbleUserImageRepeatStart,
                    repeatXEndRatio = bubbleUserImageRepeatEnd,
                    repeatYStartRatio = bubbleUserImageRepeatYStart,
                    repeatYEndRatio = bubbleUserImageRepeatYEnd,
                    imageScale = bubbleUserImageScale,
                    renderMode = bubbleImageRenderMode,
                )
            } else {
                null
            }
        }

    val bubbleAiImageStyle =
        remember(
            chatStyle,
            bubbleAiUseImage,
            bubbleAiBubbleLiquidGlass,
            bubbleAiBubbleWaterGlass,
            bubbleAiImageUri,
            bubbleAiImageCropLeft,
            bubbleAiImageCropTop,
            bubbleAiImageCropRight,
            bubbleAiImageCropBottom,
            bubbleAiImageRepeatStart,
            bubbleAiImageRepeatEnd,
            bubbleAiImageRepeatYStart,
            bubbleAiImageRepeatYEnd,
            bubbleAiImageScale,
            bubbleImageRenderMode,
        ) {
            val imageUri = bubbleAiImageUri
            if (
                chatStyle == ChatStyle.BUBBLE &&
                    !bubbleAiBubbleLiquidGlass &&
                    !bubbleAiBubbleWaterGlass &&
                    bubbleAiUseImage &&
                    !imageUri.isNullOrBlank()
            ) {
                BubbleImageStyleConfig(
                    imageUri = imageUri,
                    cropLeftRatio = bubbleAiImageCropLeft,
                    cropTopRatio = bubbleAiImageCropTop,
                    cropRightRatio = bubbleAiImageCropRight,
                    cropBottomRatio = bubbleAiImageCropBottom,
                    repeatXStartRatio = bubbleAiImageRepeatStart,
                    repeatXEndRatio = bubbleAiImageRepeatEnd,
                    repeatYStartRatio = bubbleAiImageRepeatYStart,
                    repeatYEndRatio = bubbleAiImageRepeatYEnd,
                    imageScale = bubbleAiImageScale,
                    renderMode = bubbleImageRenderMode,
                )
            } else {
                null
            }
        }

    // 滚动状态
    var autoScrollToBottom by remember { mutableStateOf(true) }
    val onAutoScrollToBottomChange = remember { { it: Boolean -> autoScrollToBottom = it } }
    val requestAutoScrollToBottom = remember { { autoScrollToBottom = true } }
    // 键盘 inset 对象在这一层取（它是稳定的），但取像素值放到各 graphicsLayer
    // 的闭包里做。在这里直接取值的话，键盘动画每一帧都会让整个屏幕重组一次，
    // 而真正要这个值的只有下面几个位移图层。
    val imeInsets = WindowInsets.ime
    // 键盘高度：由 ImeHeightProbe 在布局阶段量出来，只在变大时写一次。表情面板要和它
    // 一样高，所以这个值是面板高度、也是面板收起后要占住的槽位高度。这里不是「第二套
    // 读取」——位移那边仍然用 imeInsets 的实时值，只多拿这个值做一次 max。
    // 上次量到的键盘高度存在表情库里（跨进程重启），第一次没键盘时用屏幕比例兜底。
    // 判「这个高度配不配当键盘高度」时要一个「屏幕多高」的分母。用 configuration 的
    // 可用高度：键盘只是窗口 inset，不会把它改小，所以它在键盘弹出/收起期间是同一个值。
    // 分屏下它反映分屏后的高度，阈值仍然成立。
    val screenHeightPx =
        with(density) { LocalConfiguration.current.screenHeightDp.dp.roundToPx() }
    var keyboardHeightPx by remember {
        // 读盘也要过一遍量级检查：这个值曾经被键盘收起动画写成过 40，留下来会让面板
        // 一直只有几十像素高（「一打开就自己合上」）。
        val saved = UserStickerCatalog.savedKeyboardHeightPx()
        mutableIntStateOf(if (KeyboardHeightGate.isPlausible(saved, screenHeightPx)) saved else 0)
    }
    // 探针报告的键盘高度，**稳定 200ms 并且看起来像真键盘**才认。
    //
    // 只判「停住 200ms」是不够的：键盘收起动画每一帧都在报中间高度（1101 → 900 →
    // … → 40），点表情图标时 `clearFocus()` 正好触发它；动画末尾停在 40 之后不再有
    // 更大的值，40 就同时满足了「停住」和「最后那个值」，被采用后面板高度变成
    // 40px，表现就是「面板一打开就自己合上」「既没有键盘也没有面板」。
    // 所以还要过 [KeyboardHeightGate]：低于可用高度 20% 一律不采用。
    var pendingImePx by remember { mutableIntStateOf(0) }
    LaunchedEffect(pendingImePx) {
        val measured = pendingImePx
        if (measured <= 0) return@LaunchedEffect
        val settleMs = 200L
        delay(settleMs)
        if (
            !KeyboardHeightGate.shouldAdopt(
                measuredPx = measured,
                areaHeightPx = screenHeightPx,
                // 走到这里说明这 200ms 内 pendingImePx 没再变过（变了这个 effect 会被
                // 取消重开），所以它就是「已经停住了 settleMs」。
                stableForMs = settleMs,
                settleMs = settleMs,
            )
        ) {
            AppLogger.d(
                "AIChatScreen",
                "忽略这次键盘高度: ${measured}px（可用高度 ${screenHeightPx}px，未被采用）",
            )
            return@LaunchedEffect
        }
        keyboardHeightPx = measured
        UserStickerCatalog.saveKeyboardHeightPx(measured)
    }
    val stickerPanelOpen by actualViewModel.stickerPanelState.collectAsState()
    // 表情面板的库：增删排序之后自己就刷新，面板不用手动刷新。
    val userStickers by UserStickerCatalog.stickers.collectAsState()
    LaunchedEffect(Unit) { UserStickerCatalog.ensureLoaded() }
    // 「AI 的」那一页：模型能发的表情包。和用户表情是两套目录、两条标记，
    // 面板里共用同一套交互。
    val aiStickers by AiStickerCatalog.visible.collectAsState()
    LaunchedEffect(Unit) { AiStickerCatalog.ensureLoaded() }
    // 面板开着时按返回：先收面板、把这块位置还给键盘，不退出页面（微信的行为）。
    BackHandler(enabled = stickerPanelOpen && isCurrentScreen) {
        // 只收面板，不带槽位：返回键之后键盘不会自己弹出来，占着槽位就是让输入行
        // 悬在半空。这里松开槽位，输入行回到屏幕底部，和「面板从未打开」一样。
        actualViewModel.setStickerPanelVisible(visible = false)
    }
    val latestChatHistory by rememberUpdatedState(chatHistory)
    val latestAutoScrollToBottom by rememberUpdatedState(autoScrollToBottom)
    val latestHasNewerDisplayHistory by rememberUpdatedState(hasNewerDisplayHistory)
    val latestIsLoadingDisplayWindow by rememberUpdatedState(isLoadingDisplayWindow)

    // 处理来自ViewModel的滚动事件（流式输出时）
    LaunchedEffect(Unit) {
        scrollToBottomEvent.collect {
            if (
                latestAutoScrollToBottom &&
                    !latestHasNewerDisplayHistory &&
                    !latestIsLoadingDisplayWindow
            ) {
                try {
                    if (latestChatHistory.isNotEmpty()) {
                        scrollState.animateScrollTo(scrollState.maxValue)
                    }
                } catch (e: Exception) {
                    // AppLogger.e("AIChatScreen", "自动滚动失败", e)
                }
            }
        }
    }

    // 移除原有的 snackbar 错误处理
    val snackbarHostState = remember { SnackbarHostState() }

    // 用新的错误弹窗替换原有的错误显示逻辑
    errorMessage?.let { message ->
        ErrorDialog(errorMessage = message, onDismiss = { actualViewModel.dismissErrorDialog() })
    }

    val toastEvent by actualViewModel.toastEvent.collectAsState()

    // Save chat on app exit
    DisposableEffect(Unit) {
        onDispose {
            // This is handled by the ViewModel
        }
    }

    var isSavingInitialConfiguration by remember { mutableStateOf(false) }
    var initialConfigurationSaveFailed by
        rememberSaveable(activeChatConfigId) { mutableStateOf(false) }
    val showConfig =
        shouldShowConfigDialog ||
            isSavingInitialConfiguration ||
            initialConfigurationSaveFailed

    // 添加手势状态
    var chatScreenGestureConsumed by remember { mutableStateOf(false) }
    val onChatScreenGestureConsumedChange = remember {
        { it: Boolean -> chatScreenGestureConsumed = it }
    }

    // 添加累计滑动距离变量
    var currentDrag by remember { mutableStateOf(0f) }
    val onCurrentDragChange = remember { { it: Float -> currentDrag = it } }
    var verticalDrag by remember { mutableStateOf(0f) }
    val onVerticalDragChange = remember { { it: Float -> verticalDrag = it } }
    val dragThreshold = 40f // 与PhoneLayout保持一致
    val onSwitchCharacter = remember(actualViewModel) {
        { target: CharacterSelectorTarget ->
            actualViewModel.switchActiveCharacterTarget(target)
        }
    }

    // 收集WebView显示状态
    val showWebView by actualViewModel.showWebView.collectAsState()
    // 收集AI电脑显示状态
    val showAiComputer by actualViewModel.showAiComputer.collectAsState()
    // AppContent owns the primary chat IME layout; embedded chat retains its local translation.
    val shouldUseChatLocalImeHandling =
        embedded &&
            inputStyle == UserPreferencesManager.INPUT_STYLE_AGENT &&
            !showWebView &&
            !showAiComputer
    var hasEverShownWebView by remember { mutableStateOf(false) }
    LaunchedEffect(showWebView, isWorkspacePreparing) {
        if (showWebView || isWorkspacePreparing) {
            hasEverShownWebView = true
        }
    }
    // 当手势状态改变时，通知父组件
    LaunchedEffect(chatScreenGestureConsumed, showWebView) {
        val finalGestureState = chatScreenGestureConsumed
        // 同时更新全局状态持有者，确保PhoneLayout能够访问到状态
        GestureStateHolder.isChatScreenGestureConsumed = finalGestureState
        onGestureConsumed(finalGestureState)
    }

    // 处理文件选择器请求
    val fileChooserRequest by actualViewModel.uiStateDelegate.fileChooserRequest.collectAsState()
    val fileChooserLauncher =
            rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                // 处理文件选择结果
                actualViewModel.handleFileChooserResult(result.resultCode, result.data)
                // 清除请求
                actualViewModel.uiStateDelegate.clearFileChooserRequest()
            }

    // 启动文件选择器
    LaunchedEffect(fileChooserRequest) {
        fileChooserRequest?.let { fileChooserLauncher.launch(it) }
    }

    // 从CompositionLocal获取设置TopBar Actions的函数
    val setTopBarActions = LocalTopBarActions.current
    val appBarContentColor = LocalAppBarContentColor.current
    val setScreenSoftInputMode = LocalSetScreenSoftInputMode.current
    val setUseScreenImePadding = LocalSetUseScreenImePadding.current
    val requestedSoftInputMode =
        if (shouldUseChatLocalImeHandling) {
            android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        } else {
            android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
    val shouldUseGlobalImePadding = !shouldUseChatLocalImeHandling
    val hasBoundWorkspace = !currentChatView?.workspace.isNullOrBlank()

    SideEffect {
        if (isCurrentScreen && !embedded) {
            setScreenSoftInputMode(requestedSoftInputMode)
            setUseScreenImePadding(shouldUseGlobalImePadding)
        }
    }


    // 当showWebView或showAiComputer状态改变时，更新TopAppBar的actions
    // 使用DisposableEffect确保当AIChatScreen离开组合时，actions被清空
    LaunchedEffect(isCurrentScreen, embedded, showWebView, showAiComputer, isWorkspacePreparing, appBarContentColor, hasBoundWorkspace) {
        if (isCurrentScreen && !embedded) {
            setTopBarActions {
                // AI电脑模式切换按钮
                IconButton(
                        enabled = !isWorkspacePreparing,
                        onClick = {
                            actualViewModel.onAiComputerButtonClick()
                        }
                ) {
                    Icon(
                            imageVector = Icons.Default.Terminal,
                            contentDescription = stringResource(R.string.ai_computer),
                            tint =
                            if (showAiComputer) MaterialTheme.colorScheme.primaryContainer
                            else appBarContentColor
                    )
                }

                // Web开发模式切换按钮
                IconButton(
                        enabled = !isWorkspacePreparing,
                        onClick = {
                            actualViewModel.onWorkspaceButtonClick()
                        }
                ) {
                    if (isWorkspacePreparing) {
                        CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = appBarContentColor
                        )
                    } else {
                        Icon(
                                imageVector =
                                if (hasBoundWorkspace) Icons.Default.Code
                                else Icons.Default.CodeOff,
                                contentDescription =
                                if (hasBoundWorkspace) stringResource(R.string.workspace)
                                else stringResource(R.string.setup_workspace),
                                tint =
                                if (showWebView) MaterialTheme.colorScheme.primaryContainer
                                else appBarContentColor
                        )
                    }
                }
            }
        }
    }

    // 导出相关状态
    var showExportPlatformDialog by remember { mutableStateOf(false) }
    var showAndroidExportDialog by remember { mutableStateOf(false) }
    var showWindowsExportDialog by remember { mutableStateOf(false) }
    var showExportProgressDialog by remember { mutableStateOf(false) }
    var showExportCompleteDialog by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableStateOf(0f) }
    var exportStatus by remember { mutableStateOf("") }
    var exportSuccess by remember { mutableStateOf(false) }
    var exportFilePath by remember { mutableStateOf<String?>(null) }
    var exportErrorMessage by remember { mutableStateOf<String?>(null) }
    var webContentDir by remember { mutableStateOf<File?>(null) }
    var showCharacterSelector by remember { mutableStateOf(false) }

    var bottomBarHeightPx by remember { mutableStateOf(0) }
    val bottomBarHeightDp = with(density) { bottomBarHeightPx.toDp() }
    Box(modifier = Modifier.fillMaxSize()) {
        // 查看层和聊天页在同一层，才能模糊聊天页本身；Dialog 有自己的窗口，做不到
        val imageViewerLauncher = remember { com.ai.assistance.operit.ui.features.chat.components.ImageViewerLauncher() }
        com.ai.assistance.operit.ui.features.chat.components.segment.OptionCardHost(
            userBubbleColor = userMessageColor,
            onSubmit = { text, answers -> actualViewModel.sendOptionCardAnswers(text, answers) },
            onDirectSubmit = { key, text -> actualViewModel.sendDirectOptionReply(key, text) },
        ) {
        com.ai.assistance.operit.ui.features.chat.components.ImageViewerHost(
            launcher = imageViewerLauncher,
            chatContent = {
            CustomScaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
            ) { paddingValues ->
                // 根据前面的逻辑条件决定是否显示配置界面
                if (showConfig) {
                    ConfigurationScreen(
                            apiKey = apiKey,
                            isSaving = isSavingInitialConfiguration,
                            onSaveApiKey = { normalizedApiKey ->
                                if (!isSavingInitialConfiguration) {
                                    coroutineScope.launch {
                                        isSavingInitialConfiguration = true
                                        initialConfigurationSaveFailed = false
                                        try {
                                            actualViewModel.saveDeepSeekConfiguration(
                                                activeChatConfigId,
                                                normalizedApiKey
                                            )
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            initialConfigurationSaveFailed = true
                                            actualViewModel.showErrorMessage(
                                                e.message ?: context.getString(R.string.save_failed)
                                            )
                                        } finally {
                                            isSavingInitialConfiguration = false
                                        }
                                    }
                                }
                            },
                            onNavigateToTokenConfig = onNavigateToTokenConfig,
                            onNavigateToModelConfig = {
                                initialConfigurationSaveFailed = false
                                onNavigateToOnboardingModelConfig()
                            }
                    )
                } else {
                    // 聊天区实测高度：面板高度的比例兜底要用它。不能用 LocalConfiguration，
                    // 分屏、横屏下它和真实可用高度对不上。只在这里量一次，不是每帧读。
                    var chatAreaHeightPx by remember { mutableIntStateOf(0) }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(paddingValues)
                                .clipToBounds()
                                .onSizeChanged { chatAreaHeightPx = it.height }
                    ) {
                        // 面板高度放到组合里算：面板渲染、槽位动画、探针释放共用这一个值。
                        // 之前它是在下面底栏的 graphicsLayer 闭包里算的，闭包里的值没法当
                        // 动画目标，收起面板时槽位只能一帧掉下去（输入行跟着跳）。
                        val panelHeightPx =
                            StickerBottomSlot.panelHeightPx(
                                keyboardHeightPx =
                                    keyboardHeightPx.takeIf {
                                        KeyboardHeightGate.isPlausible(it, screenHeightPx)
                                    } ?: 0,
                                fallbackPx =
                                    (STICKER_PANEL_FALLBACK_HEIGHT_FRACTION * chatAreaHeightPx)
                                        .roundToInt(),
                            )
                        // 键盘高度是不是由 AppContent 的 imePadding 让出来的：只有
                        // 「当前屏 + 非嵌入式 + 本页不自己处理 IME」才成立。这个判断必须
                        // 和上面 setUseScreenImePadding 的条件一模一样，否则两边都以为
                        // 对方会处理（11-16 上午：输入框被顶到屏幕最上方就是这么来的）。
                        val imeAppliedByLayout =
                            isCurrentScreen && !embedded && shouldUseGlobalImePadding
                        // 槽位高度带 200ms 动画：两种输入样式共用同一套表情面板，收面板时
                        // 面板淡出、它占的空间同时平滑收回，输入行跟着平滑落回底部，不会一帧跳下去。
                        val slotAnimated: State<Float> =
                            animateFloatAsState(
                                targetValue =
                                    if (stickerPanelOpen) {
                                        panelHeightPx.toFloat()
                                    } else {
                                        0f
                                    },
                                animationSpec = tween(200, easing = FastOutSlowInEasing),
                                label = "stickerSlotHeight",
                            )
                        Box(
                            modifier =
                                Modifier
                                    .matchParentSize()
                                    // 面板打开时，聊天区域的点击只用来收面板；滑动照常滚消息。
                                    .dismissChatTapWhileVisible(stickerPanelOpen) {
                                        actualViewModel.setStickerPanelVisible(visible = false)
                                    }
                                    .graphicsLayer {
                                        // 这里**不能**把表情面板的槽位也加进来：消息列表已经按
                                        // 底栏实测高度（bottomInset）让了位，而面板是垫在底栏
                                        // 下面的——底栏变高、bottomInset 跟着变大，列表自己就
                                        // 让开了。上一版在这里再抬一个面板高，等于让两次位，
                                        // 键盘一升整页内容直接被推出屏幕（11-15 深夜验收）。
                                        val insetPx =
                                            if (shouldUseChatLocalImeHandling) imeInsets.getBottom(this) else 0
                                        translationY = -StickerBottomSlot.contentTranslationPx(insetPx).toFloat()
                                    }
                        ) {
                            ChatScreenContent(
                                    modifier = Modifier.fillMaxSize(),
                                    paddingValues =
                                            PaddingValues(), // Padding is already handled by the parent Box
                                    // 面板占住底部时，消息列表也要留出这块：底部内边距
                                    // 是「底栏高度 + 面板高度」，最后一条才不会被面板盖住。
                                    // 只在面板开着 / 让位期间加，键盘弹起后槽位归零，自动复原。
                                    // 用目标值而不是动画值：底部内边距只影响「能滚多远」，
                                    // 不影响内容当前的位置，所以它不需要逐帧跟着动；放进
                                    // 组合里逐帧读，等于让整个消息列表在 200ms 内重组一遍。
                                    bottomInset =
                                        bottomBarHeightDp +
                                            if (stickerPanelOpen) {
                                                with(density) { panelHeightPx.toDp() }
                                            } else {
                                                0.dp
                                            },
                                    actualViewModel = actualViewModel,
                                    enableMessageDialogs = !isFloatingMode,
                                    showChatHistorySelector = showChatHistorySelector,
                                    chatHistory = chatHistory,
                                    isLoading = isLoading,
                                    userMessageColor = userMessageColor,
                                    aiMessageColor = aiMessageColor,
                                    userTextColor = userTextColor,
                                    aiTextColor = aiTextColor,
                                    systemMessageColor = systemMessageColor,
                                    systemTextColor = systemTextColor,
                                    thinkingBackgroundColor = thinkingBackgroundColor,
                                    thinkingTextColor = thinkingTextColor,
                                    hasBackgroundImage = effectiveHasBackgroundImage,
                                    editingMessageIndex = editingMessageIndex,
                                    editingMessageContent = editingMessageContent,
                                    chatScreenGestureConsumed = chatScreenGestureConsumed,
                                    onChatScreenGestureConsumed = onChatScreenGestureConsumedChange,
                                    currentDrag = currentDrag,
                                    onCurrentDragChange = onCurrentDragChange,
                                    verticalDrag = verticalDrag,
                                    onVerticalDragChange = onVerticalDragChange,
                                    dragThreshold = dragThreshold,
                                    scrollState = scrollState,
                                    autoScrollToBottom = autoScrollToBottom,
                                    onAutoScrollToBottomChange = onAutoScrollToBottomChange,
                                    coroutineScope = coroutineScope,
                                    chatHistories = chatHistories,
                                    currentChatId = currentChatId ?: "",
                                    chatHeaderTransparent = chatHeaderTransparent,
                                    chatHeaderHistoryIconColor = chatHeaderHistoryIconColor,
                                    chatHeaderPipIconColor = chatHeaderPipIconColor,
                                    chatHeaderOverlayMode = chatHeaderOverlayMode,
                                    chatStyle = chatStyle, // Pass chat style
                                    cursorUserBubbleLiquidGlass = cursorUserBubbleLiquidGlass,
                                    cursorUserBubbleWaterGlass = cursorUserBubbleWaterGlass,
                                    bubbleUserBubbleLiquidGlass = bubbleUserBubbleLiquidGlass,
                                    bubbleUserBubbleWaterGlass = bubbleUserBubbleWaterGlass,
                                    bubbleAiBubbleLiquidGlass = bubbleAiBubbleLiquidGlass,
                                    bubbleAiBubbleWaterGlass = bubbleAiBubbleWaterGlass,
                                    historyListState = historyListState,
                                    showCharacterSelector = showCharacterSelector,
                                    onShowCharacterSelectorChange = { showCharacterSelector = it },
                                    onSwitchCharacter = onSwitchCharacter,
                                    onOpenCharacterSettings = onNavigateToModelPrompts,
                                    chatAreaHorizontalPadding = chatAreaHorizontalPadding,
                                    bubbleUserImageStyle = bubbleUserImageStyle,
                                    bubbleAiImageStyle = bubbleAiImageStyle,
                                    bubbleUserRoundedCornersEnabled = bubbleUserRoundedCornersEnabled,
                                    bubbleAiRoundedCornersEnabled = bubbleAiRoundedCornersEnabled,
                                    bubbleUserContentPaddingLeft = bubbleUserContentPaddingLeft,
                                    bubbleUserContentPaddingRight = bubbleUserContentPaddingRight,
                                    bubbleAiContentPaddingLeft = bubbleAiContentPaddingLeft,
                                    bubbleAiContentPaddingRight = bubbleAiContentPaddingRight,
                                    showChatFloatingDotsAnimation = showChatFloatingDotsAnimation,
                                    onCallClick = { showVoiceCallScreen = true },
                            )


                        }

                        // 面板本身贴在屏幕底部，不跟底栏一起位移：底栏的位移只负责
                        // 把输入行抬到面板上方，两件事分开算，才不会互相叠加。
                        // AI 语音通话全屏覆盖
                        if (showVoiceCallScreen) {
                            Dialog(
                                onDismissRequest = {
                                    voiceCallSession.disconnect()
                                    showVoiceCallScreen = false
                                    voiceCallBubble.dismiss()
                                },
                                properties = DialogProperties(
                                    usePlatformDefaultWidth = false,
                                    decorFitsSystemWindows = false,
                                ),
                            ) {
                                LaunchedEffect(Unit) {
                                    val cs = voiceCallSession.stateFlow.value
                                    if (cs == AiVoiceCallSession.CallState.IDLE) voiceCallSession.connect()
                                }
                                DisposableEffect(Unit) {
                                    voiceCallBubble.onBubbleClick = {
                                        voiceCallBubble.dismiss()
                                        showVoiceCallScreen = true
                                    }
                                    onDispose {
                                        voiceCallBubble.dismiss()
                                    }
                                }
                                AiVoiceCallScreen(
                                    session = voiceCallSession,
                                    characterName = activeCharacterCard?.name ?: "",
                                    characterAvatarUri = null,
                                    onMinimize = {
                                        voiceCallMinimized = true
                                        showVoiceCallScreen = false
                                        voiceCallBubble.show()
                                    },
                                    onDismiss = {
                                        voiceCallMinimized = false
                                        val log = voiceCallSession.conversationLog
                                        voiceCallSession.disconnect()
                                        showVoiceCallScreen = false
                                        voiceCallBubble.dismiss()
                                        // 通话结束后自动触发系统消息
                                        if (log.isNotEmpty()) {
                                            val summary = buildString {
                                                appendLine("[系统消息] 刚刚与用户进行了一通语音通话，以下是通话内容：")
                                                log.forEach { (role, text) ->
                                                    val label = if (role == "user") "用户" else "AI"
                                                    appendLine("$label: $text")
                                                }
                                                appendLine("通话已结束。请根据通话内容自然地继续对话。")
                                            }
                                            actualViewModel.sendTextMessage(summary)
                                            voiceCallSession.clearConversationLog()
                                        }
                                    },
                                )
                            }
                        }
                        UserStickerPanel(
                            visible = stickerPanelOpen,
                            heightPx =
                                if (panelHeightPx > 0) {
                                    panelHeightPx
                                } else {
                                    keyboardHeightPx
                                },
                            mine =
                                userStickers.map {
                                    StickerGridItem(
                                        name = it.name,
                                        stillFile = it.stillFile,
                                        originalFile = it.originalFile,
                                    )
                                },
                            ai =
                                aiStickers.map {
                                    StickerGridItem(
                                        name = it.name,
                                        stillFile = it.stillFile,
                                        originalFile = it.originalFile,
                                    )
                                },
                            // 两页点下去都是「用户发了一张表情」：同一个静态副本入池、
                            // 同一种标记，按 ↑ 挂着。区别只在名字查的是哪个库。
                            onPick = { _, item ->
                                coroutineScope.launch {
                                    val result =
                                        actualViewModel.stageStickerOf(item.stillFile, item.name)
                                    if (result is StagedTurnStageResult.Failed) {
                                        actualViewModel.showToast(result.reason)
                                    }
                                }
                            },
                            onAdd = { category, uri, name ->
                                coroutineScope.launch {
                                    val error =
                                        when (category) {
                                            StickerCategory.Mine -> actualViewModel.addUserSticker(uri, name)
                                            StickerCategory.Ai -> actualViewModel.addAiSticker(uri, name)
                                        }
                                    if (error != null) actualViewModel.showToast(error)
                                }
                            },
                            onDelete = { category, name ->
                                coroutineScope.launch {
                                    when (category) {
                                        StickerCategory.Mine -> actualViewModel.deleteUserSticker(name)
                                        StickerCategory.Ai -> actualViewModel.deleteAiSticker(name)
                                    }
                                }
                            },
                            onMoveToFront = { category, name ->
                                coroutineScope.launch {
                                    when (category) {
                                        StickerCategory.Mine -> actualViewModel.moveUserStickerToFront(name)
                                        StickerCategory.Ai -> actualViewModel.moveAiStickerToFront(name)
                                    }
                                }
                            },
                            onRename = { category, oldName, newName ->
                                coroutineScope.launch {
                                    val error =
                                        when (category) {
                                            StickerCategory.Mine ->
                                                actualViewModel.renameUserSticker(oldName, newName)
                                            StickerCategory.Ai ->
                                                actualViewModel.renameAiSticker(oldName, newName)
                                        }
                                    if (error != null) actualViewModel.showToast(error)
                                }
                            },
                            modifier =
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .graphicsLayer {
                                        val imePx = imeInsets.getBottom(this)
                                        // 布局按键盘高度把整页抬起时，面板要贴住屏幕底部，
                                        // 就得把这份抬升抵掉；否则键盘升起过程中面板跟着
                                        // 往上跑（11-16 上午录屏）。
                                        translationY =
                                            if (imeAppliedByLayout) imePx.toFloat() else 0f
                                    },
                        )
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .onGloballyPositioned {
                                        bottomBarHeightPx = it.size.height
                                    }
                                    .graphicsLayer {
                                        // Keep the existing press target measured and attached under the overlay.
                                        alpha = if (voiceInput.preview == null) 1f else 0f
                                        // 槽位高度是动画值，在这里读：每帧只更新图层，
                                        // 不触发重组。两种输入样式共用同一套表情面板槽位。
                                        val reservedSlotPx = slotAnimated.value.roundToInt()
                                        translateForIme(
                                            shouldUseChatLocalImeHandling,
                                            imeInsets,
                                            reservedSlotPx,
                                            imeAppliedByLayout,
                                        )
                                    }
                        ) {
                            // 量键盘高度：自己 0 高，只在布局阶段读一次 IME inset。
                            ImeHeightProbe { px ->
                                if (px > 0 && px != pendingImePx) pendingImePx = px
                            }
                            CompositionLocalProvider(
                                LocalKeyboardHeightPx provides keyboardHeightPx,
                            ) {
                            ChatInputBottomBar(
                                    actualViewModel = actualViewModel,
                                    quotedUserBubbleColor = userMessageColor,
                                    quotedAiBubbleColor = aiMessageColor,
                                    voiceInput = voiceInput,
                                    inputStyle = inputStyle,
                                    currentChatId = currentChatId,
                                    inputMenuRuntime = chatViewRuntime,
                                    enableEnterToSend = enableEnterToSend,
                                    isLoading = isLoading,
                                    inputState = inputProcessingState,
                                    hasBackgroundImage = effectiveHasBackgroundImage,
                                    chatInputTransparent = chatInputTransparent,
                                    chatInputFloating = chatInputFloating,
                                    chatInputLiquidGlass = chatInputLiquidGlass,
                                    chatInputWaterGlass = chatInputWaterGlass,
                                    showInputProcessingStatus = showInputProcessingStatus,
                                    enableTools = enableTools,
                                    isWorkspaceOpen = isWorkspaceOpen,
                                    enableThinkingMode = enableThinkingMode,
                                    thinkingOptionId = thinkingOptionId,
                                    enableMaxContextMode = enableMaxContextMode,
                                    featureStates = featureStates,
                                    enableMemoryAutoUpdate = enableMemoryAutoUpdate,
                                    isAutoReadEnabled = isAutoReadEnabled,
                                    disableStreamOutput = disableStreamOutput,
                                    disableUserPreferenceDescription =
                                            disableUserPreferenceDescription,
                                    onNavigateToMemoryBase = onNavigateToMemoryBase,
                                    onNavigateToPackageManager = onNavigateToPackageManager,
                                    toolPromptVisibility = toolPromptVisibility,
                                    toolPromptOrder = toolPromptOrder,
                                    onSaveToolOrder = { order ->
                                        actualViewModel.saveToolPromptOrder(order)
                                    },
                                    onNavigateToModelConfig = onNavigateToModelConfig,
                                    characterCardBoundChatModelConfigId =
                                            characterCardBoundChatModelConfigId,
                                    characterCardBoundChatModelIndex =
                                            characterCardBoundChatModelIndex,
                                    characterCardBoundMemoryProfileId =
                                            characterCardBoundMemoryProfileId,
                                    onShowMemoryFolderDialog = {
                                        showMemoryFolderDialog = true
                                    },
                                    onRequestAutoScrollToBottom = requestAutoScrollToBottom,
                            )
                            }
                        }

                        VoiceRecordingOverlay(
                            voiceInput = voiceInput,
                            userBubbleColor = userMessageColor,
                            modifier = Modifier.matchParentSize(),
                        )

                        CharacterSelectorPanel(
                            isVisible = showCharacterSelector,
                            onDismiss = { showCharacterSelector = false },
                            onSelectCharacter = onSwitchCharacter,
                            onOpenCharacterSettings = onNavigateToModelPrompts
                        )

                        AnimatedVisibility(
                            visible = showChatHistorySelector,
                            enter = fadeIn(animationSpec = tween(300)),
                            exit = fadeOut(animationSpec = tween(300)),
                            modifier = Modifier.matchParentSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.3f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        actualViewModel.toggleChatHistorySelector()
                                    }
                            )
                        }

                        AnimatedVisibility(
                            visible = showChatHistorySelector,
                            enter = androidx.compose.animation.slideInHorizontally(
                                initialOffsetX = { -it },
                                animationSpec = tween(300)
                            ),
                            exit = androidx.compose.animation.slideOutHorizontally(
                                targetOffsetX = { -it },
                                animationSpec = tween(300)
                            ),
                            modifier = Modifier.matchParentSize()
                        ) {
                            val chatHistorySearchQuery by actualViewModel.chatHistorySearchQuery.collectAsState()
                            Box(modifier = Modifier.fillMaxSize()) {
                                Box(modifier = Modifier.align(Alignment.TopStart)) {
                                    ChatHistorySelectorPanel(
                                        actualViewModel = actualViewModel,
                                        chatHistories = displayedChatHistories,
                                        currentChatId = currentChatId ?: "",
                                        showChatHistorySelector = showChatHistorySelector,
                                        historyListState = historyListState,
                                        onChatScreenGestureConsumed = onChatScreenGestureConsumedChange,
                                        searchQuery = chatHistorySearchQuery,
                                        onSearchQueryChange = actualViewModel::onChatHistorySearchQueryChange,
                                        activePrompt = activePrompt,
                                        historyDisplayMode = historyDisplayMode,
                                        onDisplayModeChange = { historyDisplayMode = it },
                                        autoSwitchCharacterCard = autoSwitchCharacterCard,
                                        onAutoSwitchCharacterCardChange = { autoSwitchCharacterCard = it },
                                        autoSwitchChatOnCharacterSelect = autoSwitchChatOnCharacterSelect,
                                        onAutoSwitchChatOnCharacterSelectChange = {
                                            autoSwitchChatOnCharacterSelect = it
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            MentionSuggestionOverlay(
                actualViewModel = actualViewModel,
                bottomBarHeightPx = bottomBarHeightPx,
                shouldUseChatLocalImeHandling = shouldUseChatLocalImeHandling,
                panelStyle =
                    MentionSuggestionPanelStyle(
                        hasBackgroundImage = effectiveHasBackgroundImage,
                        chatInputTransparent = chatInputTransparent,
                        chatInputFloating = chatInputFloating,
                        chatInputLiquidGlass = chatInputLiquidGlass,
                        chatInputWaterGlass = chatInputWaterGlass,
                    ),
            )

            val isWorkspaceVisible = !embedded && showWebView
            val workspaceOverlayModifier =
                if (isWorkspaceVisible) {
                    Modifier
                        .fillMaxSize()
                        .clipToBounds()
                } else {
                    Modifier
                        .size(0.dp)
                        .clearAndSetSemantics {}
                }

            // Web开发模式作为浮层，现在位于Scaffold外部，可以覆盖整个屏幕
            Layout(
                modifier = workspaceOverlayModifier,
                content = {
                    // The content is composed unconditionally, keeping it "alive"
                    val currentChat = chatHistories.find { it.id == currentChatId }
                    if (hasEverShownWebView && currentChat != null) {
                        WorkspaceScreen(
                            actualViewModel = actualViewModel,
                            currentChat = currentChat,
                            isVisible = isWorkspaceVisible, // Pass visibility state
                            onExportClick = { workDir ->
                                webContentDir = workDir
                                AppLogger.d(
                                    "AIChatScreen",
                                    "正在导出工作区: ${workDir.absolutePath}, 聊天ID: $currentChatId"
                                )
                                showExportPlatformDialog = true
                            }
                        )
                    }
                }
            ) { measurables, constraints ->
                if (measurables.isEmpty()) {
                    layout(0, 0) {}
                } else {
                    if (isWorkspaceVisible) {
                        val placeable = measurables.first().measure(constraints)
                        layout(placeable.width, placeable.height) {
                            placeable.placeRelative(0, 0)
                        }
                    } else {
                        // 当不可见时，我们让布局大小为0，并且完全不测量或放置子项。
                        // 这可以跳过子项昂贵的测量/布局过程，从而解决性能问题，
                        // 同时由于它仍在组合中，因此可以保持其状态。
                        layout(0, 0) {}
                    }
                }
            }

            // AI电脑模式作为浮层：关闭时完全移出组合，确保 SurfaceView 被释放，避免机型相关残影
            if (!embedded && showAiComputer) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                ) {
                    ComputerScreen()
                }
            }

            AnimatedVisibility(
                visible = !embedded && isWorkspacePreparing,
                enter = fadeIn(animationSpec = tween(180)),
                exit = fadeOut(animationSpec = tween(120))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {},
                    contentAlignment = Alignment.Center
                ) {
                    ElevatedCard {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = stringResource(R.string.workspace_opening),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.workspace_opening_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 导出平台选择对话框
            if (showExportPlatformDialog) {
                ExportPlatformDialog(
                        onDismiss = { showExportPlatformDialog = false },
                        onSelectAndroid = {
                            showExportPlatformDialog = false
                            showAndroidExportDialog = true
                        },
                        onSelectWindows = {
                            showExportPlatformDialog = false
                            showWindowsExportDialog = true
                        }
                )
            }

            // Android导出设置对话框
            if (showAndroidExportDialog && webContentDir != null) {
                AndroidExportDialog(
                        workDir = webContentDir!!,
                        onDismiss = { showAndroidExportDialog = false },
                        onExport = { packageName, appName, iconUri, versionName, versionCode ->
                            showAndroidExportDialog = false
                            showExportProgressDialog = true
                            exportProgress = 0f
                            exportStatus = context.getString(R.string.export_starting)

                            // 启动导出过程
                            coroutineScope.launch {
                                exportAndroidApp(
                                        context = context,
                                        packageName = packageName,
                                        appName = appName,
                                        versionName = versionName,
                                        versionCode = versionCode,
                                        iconUri = iconUri,
                                        webContentDir = webContentDir!!,
                                        onProgress = { progress, status ->
                                            exportProgress = progress
                                            exportStatus = status
                                        },
                                        onComplete = { success, filePath, errorMessage ->
                                            showExportProgressDialog = false
                                            exportSuccess = success
                                            exportFilePath = filePath
                                            exportErrorMessage = errorMessage
                                            showExportCompleteDialog = true
                                        }
                                )
                            }
                        }
                )
            }

            // Windows导出设置对话框
            if (showWindowsExportDialog && webContentDir != null) {
                WindowsExportDialog(
                        workDir = webContentDir!!,
                        onDismiss = { showWindowsExportDialog = false },
                        onExport = { appName, iconUri ->
                            showWindowsExportDialog = false
                            showExportProgressDialog = true
                            exportProgress = 0f
                            exportStatus = context.getString(R.string.export_starting)

                            // 启动导出过程
                            coroutineScope.launch {
                                exportWindowsApp(
                                        context = context,
                                        appName = appName,
                                        iconUri = iconUri,
                                        webContentDir = webContentDir!!,
                                        onProgress = { progress, status ->
                                            exportProgress = progress
                                            exportStatus = status
                                        },
                                        onComplete = { success, filePath, errorMessage ->
                                            showExportProgressDialog = false
                                            exportSuccess = success
                                            exportFilePath = filePath
                                            exportErrorMessage = errorMessage
                                            showExportCompleteDialog = true
                                        }
                                )
                            }
                        }
                )
            }

            // 导出进度对话框
            if (showExportProgressDialog) {
                ExportProgressDialog(
                        progress = exportProgress,
                        status = exportStatus,
                        onCancel = {
                            // TODO: 实现取消导出的逻辑
                            showExportProgressDialog = false
                        }
                )
            }

            // 导出完成对话框
            if (showExportCompleteDialog) {
                ExportCompleteDialog(
                        success = exportSuccess,
                        filePath = exportFilePath,
                        errorMessage = exportErrorMessage,
                        onDismiss = { showExportCompleteDialog = false },
                        onOpenFile = { path ->
                            val tool = AITool(
                                name = if (path.endsWith(".apk", ignoreCase = true)) "install_app" else "open_file",
                                parameters = listOf(ToolParameter("path", path))
                            )
                            AIToolHandler.getInstance(context).executeTool(tool)
                        }
                )
            }

            ChatToastHost(
                event = toastEvent,
                onDismiss = actualViewModel::clearToastEvent,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        start = 16.dp,
                        top = padding.calculateTopPadding() + 50.dp,
                        end = 16.dp
                    ),
                maxHeight = 280.dp
            )
            }
        )
        }
    }

    // Show popup message dialog when needed
    popupMessage?.let { message ->
        AlertDialog(
                onDismissRequest = { actualViewModel.clearPopupMessage() },
                title = { Text(stringResource(R.string.dialog_title_prompt)) },
                text = { Text(message ?: "") },
                confirmButton = {
                    TextButton(onClick = { actualViewModel.clearPopupMessage() }) { Text(stringResource(R.string.ok)) }
                }
        )
    }

    // Check for overlay permission on resume
    LaunchedEffect(Unit) {
        canDrawOverlays.value = Settings.canDrawOverlays(context)

        // If floating mode is on but no permission, turn it off
        if (isFloatingMode && !canDrawOverlays.value) {
            actualViewModel.toggleFloatingMode()
            Toast.makeText(
                            context,
                            context.getString(R.string.floating_window_permission_denied),
                            Toast.LENGTH_SHORT
                    )
                    .show()
        }
    }
    
    // 记忆文件夹选择对话框
    MemoryFolderSelectionDialog(
        visible = showMemoryFolderDialog,
        onDismiss = { showMemoryFolderDialog = false },
        onConfirm = { selectedFolders ->
            actualViewModel.captureMemoryFolders(selectedFolders)
        }
    )
}

@Composable
private fun ChatInputBottomBar(
    actualViewModel: ChatViewModel,
    /** 引用预览条的配色：引用用户的话用用户气泡色，引用 AI 的话用 AI 气泡色。 */
    quotedUserBubbleColor: Color,
    quotedAiBubbleColor: Color,
    voiceInput: ChatVoiceInput,
    inputStyle: String,
    currentChatId: String?,
    inputMenuRuntime: String,
    enableEnterToSend: Boolean,
    isLoading: Boolean,
    inputState: InputProcessingState,
    hasBackgroundImage: Boolean,
    chatInputTransparent: Boolean,
    chatInputFloating: Boolean,
    chatInputLiquidGlass: Boolean,
    chatInputWaterGlass: Boolean,
    showInputProcessingStatus: Boolean,
    enableTools: Boolean,
    isWorkspaceOpen: Boolean,
    enableThinkingMode: Boolean,
    thinkingOptionId: String,
    enableMaxContextMode: Boolean,
    featureStates: Map<String, Boolean>,
    enableMemoryAutoUpdate: Boolean,
    isAutoReadEnabled: Boolean,
    disableStreamOutput: Boolean,
    disableUserPreferenceDescription: Boolean,
    onNavigateToMemoryBase: () -> Unit,
    onNavigateToPackageManager: () -> Unit,
    toolPromptVisibility: Map<String, Boolean>,
    toolPromptOrder: List<String> = emptyList(),
    onSaveToolOrder: (List<String>) -> Unit = {},
    onNavigateToModelConfig: () -> Unit,
    characterCardBoundChatModelConfigId: String?,
    characterCardBoundChatModelIndex: Int,
    characterCardBoundMemoryProfileId: String?,
    onShowMemoryFolderDialog: () -> Unit,
    onRequestAutoScrollToBottom: () -> Unit,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val waifuPreferences = remember(context) { WaifuPreferences.getInstance(context) }
    val userPreferences = remember(context) { UserPreferencesManager.getInstance(context) }
    val clipboardManager = remember(context) {
        context.getSystemService(ClipboardManager::class.java)
    }

    val userMessage by actualViewModel.userMessage.collectAsState()
    val attachments by actualViewModel.attachments.collectAsState()
    val attachmentPanelState by actualViewModel.attachmentPanelState.collectAsState()
    val replyToMessage by actualViewModel.replyToMessage.collectAsState()
    val permissionLevel by actualViewModel.masterPermissionLevel.collectAsState()
    val isSummarizing by actualViewModel.isSummarizing.collectAsState()
    val isSendTriggeredSummarizing by actualViewModel.isSendTriggeredSummarizing.collectAsState()
    val isWaifuModeEnabled by waifuPreferences.enableWaifuModeFlow.collectAsState(initial = false)
    val isWaifuMergeSendEnabled by
        waifuPreferences.waifuEnableMergeSendFlow.collectAsState(initial = false)
    val waifuMergeSendDelayMs by
        waifuPreferences.waifuMergeSendDelayMsFlow.collectAsState(
            initial = WaifuPreferences.DEFAULT_WAIFU_MERGE_SEND_DELAY_MS
        )
    val convertLongPastedTextToFile by
        userPreferences.convertLongPastedTextToFile.collectAsState(initial = true)
    val longPastedTextFileThreshold by
        userPreferences.longPastedTextFileThreshold.collectAsState(
            initial = UserPreferencesManager.DEFAULT_LONG_PASTED_TEXT_FILE_THRESHOLD
        )

    val isMessageProcessing =
        isLoading ||
            inputState is InputProcessingState.Connecting ||
            inputState is InputProcessingState.ExecutingTool ||
            inputState is InputProcessingState.ToolProgress ||
            inputState is InputProcessingState.Processing ||
            inputState is InputProcessingState.ProcessingToolResult ||
            inputState is InputProcessingState.Summarizing ||
            inputState is InputProcessingState.Receiving
    val isQueueBlocked = isMessageProcessing || isSummarizing || isSendTriggeredSummarizing

    val pendingQueueStates by actualViewModel.pendingMessageQueueStates.collectAsState()
    val pendingQueueState =
        currentChatId?.let { chatId -> pendingQueueStates[chatId] } ?: PendingMessageQueueState()
    val pendingQueueMessages = pendingQueueState.messages
    val isPendingQueueExpanded = pendingQueueState.isExpanded
    val waifuMergeBuffer = remember(currentChatId) { mutableStateListOf<String>() }
    val latestQueueBlocked = rememberUpdatedState(isQueueBlocked)
    val latestCurrentChatId = rememberUpdatedState(currentChatId)

    fun buildChatInputHookContext(
        eventName: String,
        text: String = userMessage.text,
        selectionStart: Int = userMessage.selection.start,
        selectionEnd: Int = userMessage.selection.end,
        source: String = inputStyle,
        submitSource: String = "",
        chatId: String? = currentChatId,
    ): ChatInputHookContext {
        val normalizedSelectionStart = selectionStart.coerceIn(0, text.length)
        val normalizedSelectionEnd = selectionEnd.coerceIn(0, text.length)
        return ChatInputHookContext(
            context = context,
            eventName = eventName,
            chatId = chatId,
            text = text,
            selectionStart = normalizedSelectionStart,
            selectionEnd = normalizedSelectionEnd,
            hasAttachments = attachments.isNotEmpty(),
            attachmentCount = attachments.size,
            isProcessing = isMessageProcessing,
            inputStyle = inputStyle,
            source = source,
            submitSource = submitSource
        )
    }

    fun commitUserMessageChange(value: TextFieldValue) {
        actualViewModel.updateUserMessage(value)
        ChatInputHookRegistry.dispatchNotification(
            buildChatInputHookContext(
                eventName = ChatInputEvents.INPUT_CHANGED,
                text = value.text,
                selectionStart = value.selection.start,
                selectionEnd = value.selection.end
            )
        )
    }

    fun handleUserMessageChange(value: TextFieldValue) {
        // Gate clipboard access behind a long insertion. Reading primaryClip on every
        // keystroke makes Android show the "app read clipboard" toast and is unused
        // unless the insertion is already long enough to convert into an attachment.
        val insertedText =
            if (convertLongPastedTextToFile && !currentChatId.isNullOrBlank()) {
                extractInsertedText(userMessage, value)
            } else {
                null
            }
        val pastedText =
            if (insertedText != null && insertedText.length > longPastedTextFileThreshold) {
                val clipboardText = clipboardManager.primaryClip?.getItemAt(0)?.text?.toString()
                if (clipboardText != null) {
                    extractClipboardPastedText(userMessage, value, clipboardText)
                } else {
                    null
                }
            } else {
                null
            }

        if (pastedText != null) {
            coroutineScope.launch {
                // Keep the draft unchanged until the attachment has been created, so I/O errors do not lose text.
                if (!actualViewModel.attachPastedText(pastedText)) {
                    commitUserMessageChange(value)
                }
            }
            return
        }

        commitUserMessageChange(value)
    }

    fun showChatInputHookMessage(message: String?) {
        val normalizedMessage = message?.trim().orEmpty()
        if (normalizedMessage.isNotBlank()) {
            actualViewModel.showToast(normalizedMessage)
        }
    }

    LaunchedEffect(
        currentChatId,
        waifuMergeBuffer.size,
        isWaifuModeEnabled,
        isWaifuMergeSendEnabled,
        waifuMergeSendDelayMs
    ) {
        if (!isWaifuModeEnabled || !isWaifuMergeSendEnabled) {
            waifuMergeBuffer.clear()
            return@LaunchedEffect
        }
        if (waifuMergeBuffer.isEmpty()) {
            return@LaunchedEffect
        }

        delay(waifuMergeSendDelayMs.toLong())
        snapshotFlow { latestQueueBlocked.value }.first { blocked -> !blocked }

        val messages = waifuMergeBuffer.toList()
        if (messages.isEmpty()) {
            return@LaunchedEffect
        }

        val chatId = latestCurrentChatId.value
        if (chatId.isNullOrBlank()) {
            Toast.makeText(
                context,
                context.getString(R.string.chat_please_create_new_chat),
                Toast.LENGTH_SHORT,
            ).show()
            return@LaunchedEffect
        }

        val triggerText = messages.last()
        val removedVisibleMessage =
            actualViewModel.removeLastVisibleUserMessageFromCurrentChat(triggerText)
        if (!removedVisibleMessage) {
            return@LaunchedEffect
        }
        waifuMergeBuffer.clear()

        focusManager.clearFocus()
        actualViewModel.sendTextMessage(triggerText)
        onRequestAutoScrollToBottom()
        ChatInputHookRegistry.dispatchNotification(
            buildChatInputHookContext(
                eventName = ChatInputEvents.SUBMITTED,
                text = triggerText,
                selectionStart = triggerText.length,
                selectionEnd = triggerText.length,
                source = "waifu_merge",
                submitSource = "waifu_merge"
            )
        )
    }

    fun restorePendingQueueItem(chatId: String, item: PendingQueueMessageItem) {
        actualViewModel.restorePendingQueueMessage(chatId, item)
    }

    fun removePendingQueueMessageById(id: Long): PendingQueueMessageItem? {
        val chatId = currentChatId ?: return null
        return actualViewModel.removePendingQueueMessage(chatId, id)
    }

    val sendQueuedItemNow: (String, PendingQueueMessageItem, Boolean) -> Unit =
        { queueChatId, item, cancelCurrentConversation ->
            coroutineScope.launch {
                val submitDecision =
                    ChatInputHookRegistry.dispatchSubmitRequested(
                        buildChatInputHookContext(
                            eventName = ChatInputEvents.SUBMIT_REQUESTED,
                            text = item.text,
                            selectionStart = item.text.length,
                            selectionEnd = item.text.length,
                            source = "queue",
                            submitSource = "queue",
                            chatId = queueChatId,
                        )
                    )
                when (submitDecision.action) {
                    ChatInputSubmitActions.BLOCK -> {
                        restorePendingQueueItem(queueChatId, item)
                        showChatInputHookMessage(submitDecision.message)
                        return@launch
                    }
                    ChatInputSubmitActions.CONSUME -> {
                        showChatInputHookMessage(submitDecision.message)
                        return@launch
                    }
                }
                showChatInputHookMessage(submitDecision.noticeMessage)
                val finalText = submitDecision.text ?: item.text
                val shouldWaitForCancel = cancelCurrentConversation && latestQueueBlocked.value
                if (shouldWaitForCancel) {
                    actualViewModel.suppressNextPendingQueueAutoDequeue(queueChatId)
                }
                if (cancelCurrentConversation) {
                    actualViewModel.cancelMessage(queueChatId)
                }
                if (shouldWaitForCancel) {
                    snapshotFlow { latestQueueBlocked.value }.first { !it }
                }

                focusManager.clearFocus()
                actualViewModel.sendTextMessage(finalText, chatId = queueChatId)
                if (latestCurrentChatId.value == queueChatId) {
                    onRequestAutoScrollToBottom()
                }
                ChatInputHookRegistry.dispatchNotification(
                    buildChatInputHookContext(
                        eventName = ChatInputEvents.SUBMITTED,
                        text = finalText,
                        selectionStart = finalText.length,
                        selectionEnd = finalText.length,
                        source = "queue",
                        submitSource = "queue",
                        chatId = queueChatId,
                    )
                )
            }
        }

    LaunchedEffect(isQueueBlocked, pendingQueueMessages.size, currentChatId) {
        val queueChatId = currentChatId ?: return@LaunchedEffect
        if (actualViewModel.consumePendingQueueAutoDequeueSignal(queueChatId, isQueueBlocked)) {
            delay(250)
            val nextMessage = pendingQueueMessages.firstOrNull()
            if (!latestQueueBlocked.value && nextMessage != null) {
                actualViewModel.removePendingQueueMessage(queueChatId, nextMessage.id)?.let { item ->
                    sendQueuedItemNow(queueChatId, item, false)
                }
            }
        }
    }

    fun enqueueDraftToPendingQueue() {
        val draftText = userMessage.text.trim()
        if (draftText.isBlank()) return
        val chatId = currentChatId ?: return

        actualViewModel.enqueuePendingQueueMessage(
            chatId = chatId,
            text = draftText,
            isQueueBlocked = isQueueBlocked,
        )
        actualViewModel.updateUserMessage(TextFieldValue(""))
        actualViewModel.showToast(context.getString(R.string.chat_queue_added))
    }

    // 点飞机到真正进发送之间有几步是挂起调用（落库、查配置）。isLoading 要等请求
    // 真正发出去才置位，这段空窗里连点会重复发送。用一个本地的「正在提交」标志把
    // 整个提交过程罩住：第一次点击立刻置位，重复点击直接忽略，不改变按钮的可用状态
    // （回复生成中仍要能点停止）。
    val sendingInFlight = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    val sendMessage: () -> Unit = send@{
        if (voiceInput.isBusy) return@send
        if (!sendingInFlight.compareAndSet(false, true)) {
            // 被提交锁挡住的重复点击不吞掉编辑框里的内容；放开后再点一次即可。
            Toast.makeText(
                context,
                "正在处理上一条，请稍后再点一次",
                Toast.LENGTH_SHORT,
            ).show()
            return@send
        }
        // 第一次挂起（包括 Hook 挂起）前固定会话与输入身份；之后只用这个 submissionChatId。
        val submissionChatId = currentChatId
        if (isLoading) {
            Toast.makeText(
                context,
                "上一条还在回复中，稍后再发",
                Toast.LENGTH_SHORT,
            ).show()
            sendingInFlight.set(false)
            return@send
        }
        if (submissionChatId.isNullOrBlank()) {
            Toast.makeText(
                context,
                context.getString(R.string.chat_please_create_new_chat),
                Toast.LENGTH_SHORT,
            ).show()
            sendingInFlight.set(false)
            return@send
        }
        val initialSubmission =
            actualViewModel.captureComposerSubmission(submissionChatId)
        coroutineScope.launch {
            try {
                if (actualViewModel.currentChatId.value != submissionChatId) {
                    Toast.makeText(context, "会话已经切换，没有发送", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val submitDecision =
                    ChatInputHookRegistry.dispatchSubmitRequested(
                        buildChatInputHookContext(
                            eventName = ChatInputEvents.SUBMIT_REQUESTED,
                            submitSource = "send"
                        )
                    )
                when (submitDecision.action) {
                    ChatInputSubmitActions.BLOCK -> {
                        if (actualViewModel.currentChatId.value == submissionChatId) {
                            showChatInputHookMessage(submitDecision.message)
                        }
                        return@launch
                    }
                    ChatInputSubmitActions.CONSUME -> {
                        if (submitDecision.clearInput &&
                            actualViewModel.currentChatId.value == submissionChatId
                        ) {
                            actualViewModel.updateUserMessage(TextFieldValue(""))
                            actualViewModel.resetAttachmentPanelState()
                        }
                        if (actualViewModel.currentChatId.value == submissionChatId) {
                            showChatInputHookMessage(submitDecision.message)
                        }
                        return@launch
                    }
                }
                if (actualViewModel.currentChatId.value != submissionChatId) {
                    Toast.makeText(context, "会话已经切换，没有发送", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                showChatInputHookMessage(submitDecision.noticeMessage)

                val finalText = submitDecision.text ?: initialSubmission.text
                val submission = actualViewModel.adoptSubmitHookText(initialSubmission, finalText)
                if (actualViewModel.currentChatId.value != submissionChatId) {
                    Toast.makeText(context, "会话已经切换，没有发送", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                when (val outcome = actualViewModel.submitCapturedComposerSubmission(submission)) {
                    is StagedUserSendOutcome.StagedSent -> {
                        focusManager.clearFocus()
                        onRequestAutoScrollToBottom()
                    }
                    StagedUserSendOutcome.OrdinarySend -> {
                        focusManager.clearFocus()
                        onRequestAutoScrollToBottom()
                        ChatInputHookRegistry.dispatchNotification(
                            buildChatInputHookContext(
                                eventName = ChatInputEvents.SUBMITTED,
                                text = finalText,
                                selectionStart = finalText.length,
                                selectionEnd = finalText.length,
                                submitSource = "send"
                            )
                        )
                    }
                    is StagedUserSendOutcome.SaveFailed,
                    is StagedUserSendOutcome.Blocked,
                    is StagedUserSendOutcome.Failed,
                    StagedUserSendOutcome.ChatChanged,
                    StagedUserSendOutcome.Busy -> Unit
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (e: Exception) {
                com.ai.assistance.operit.util.AppLogger.e(
                    "AIChatScreen",
                    "提交发送失败，编辑框内容保留",
                    e,
                )
                if (actualViewModel.currentChatId.value == submissionChatId) {
                    Toast.makeText(context, "有消息没发出，内容还在", Toast.LENGTH_SHORT).show()
                }
            } finally {
                // 无论这次提交是成功、被 Hook 拦下还是抛异常，都要放开，
                // 否则一次失败之后飞机就再也点不动了。
                sendingInFlight.set(false)
            }
        }
    }

    if (inputStyle == UserPreferencesManager.INPUT_STYLE_AGENT) {
        AgentChatInputSection(
                actualViewModel = actualViewModel,
                quotedUserBubbleColor = quotedUserBubbleColor,
                quotedAiBubbleColor = quotedAiBubbleColor,
                voiceInput = voiceInput,
                userMessage = userMessage,
                onUserMessageChange = { value -> handleUserMessageChange(value) },
                enableEnterToSend = enableEnterToSend,
                onSendMessage = sendMessage,
                onQueueMessage = { enqueueDraftToPendingQueue() },
                onCancelMessage = actualViewModel::cancelCurrentMessage,
                isLoading = isLoading,
                inputState = inputState,
                allowTextInputWhileProcessing = true,
                onAttachmentRequest = actualViewModel::handleAttachment,
                onImageBatchRequest = actualViewModel::handleImageBatch,
                onMoveAttachment = actualViewModel::moveAttachment,
                attachments = attachments,
                onRemoveAttachment = actualViewModel::removeAttachment,
                onInsertAttachment = actualViewModel::insertAttachmentReference,
                onAttachScreenContent = actualViewModel::captureScreenContent,
                onAttachNotifications = actualViewModel::captureNotifications,
                onAttachLocation = actualViewModel::captureLocation,
                onAttachMemory = onShowMemoryFolderDialog,
                onAttachPackage = actualViewModel::attachPackage,
                onTakePhoto = actualViewModel::handleTakenPhoto,
                hasBackgroundImage = hasBackgroundImage,
                chatInputTransparent = chatInputTransparent,
                chatInputFloating = chatInputFloating,
                chatInputLiquidGlass = chatInputLiquidGlass,
                chatInputWaterGlass = chatInputWaterGlass,
                externalAttachmentPanelState = attachmentPanelState,
                onAttachmentPanelStateChange = actualViewModel::updateAttachmentPanelState,
                showInputProcessingStatus = showInputProcessingStatus,
                enableTools = enableTools,
                replyToMessage = replyToMessage,
                onClearReply = actualViewModel::clearReplyToMessage,
                isWorkspaceOpen = isWorkspaceOpen,
                enableThinkingMode = enableThinkingMode,
                onToggleThinkingMode = actualViewModel::toggleThinkingMode,
                thinkingOptionId = thinkingOptionId,
                onThinkingOptionIdChange = actualViewModel::updateThinkingOptionId,
                enableMaxContextMode = enableMaxContextMode,
                onToggleEnableMaxContextMode = actualViewModel::toggleEnableMaxContextMode,
                currentChatId = currentChatId,
                featureStates = featureStates,
                onToggleFeature = actualViewModel::toggleFeature,
                inputMenuRuntime = inputMenuRuntime,
                permissionLevel = permissionLevel,
                onSetPermissionLevel = actualViewModel::setMasterPermissionLevel,
                enableMemoryAutoUpdate = enableMemoryAutoUpdate,
                onToggleMemoryAutoUpdate = actualViewModel::toggleMemoryAutoUpdate,
                isAutoReadEnabled = isAutoReadEnabled,
                onToggleAutoRead = actualViewModel::toggleAutoRead,
                onToggleTools = actualViewModel::toggleTools,
                disableStreamOutput = disableStreamOutput,
                onToggleDisableStreamOutput = actualViewModel::toggleDisableStreamOutput,
                disableUserPreferenceDescription = disableUserPreferenceDescription,
                onToggleDisableUserPreferenceDescription =
                    actualViewModel::toggleDisableUserPreferenceDescription,
                onNavigateToMemoryBase = onNavigateToMemoryBase,
                onNavigateToPackageManager = onNavigateToPackageManager,
                toolPromptVisibility = toolPromptVisibility,
                onSaveToolPromptVisibilityMap = actualViewModel::saveToolPromptVisibilityMap,
                toolOrder = toolPromptOrder,
                onSaveToolOrder = actualViewModel::saveToolPromptOrder,
                onManualMemoryUpdate = actualViewModel::manuallyUpdateMemory,
                onNavigateToModelConfig = onNavigateToModelConfig,
                characterCardBoundChatModelConfigId = characterCardBoundChatModelConfigId,
                characterCardBoundChatModelIndex = characterCardBoundChatModelIndex,
                characterCardBoundMemoryProfileId = characterCardBoundMemoryProfileId,
                pendingQueueMessages = pendingQueueMessages,
                isPendingQueueExpanded = isPendingQueueExpanded,
                onPendingQueueExpandedChange = { expanded ->
                    currentChatId?.let { chatId ->
                        actualViewModel.setPendingQueueExpanded(chatId, expanded)
                    }
                },
                onDeletePendingQueueMessage = { id ->
                    removePendingQueueMessageById(id)
                },
                onEditPendingQueueMessage = { id ->
                    removePendingQueueMessageById(id)?.let { queueItem ->
                        val text = queueItem.text
                        actualViewModel.updateUserMessage(
                            TextFieldValue(
                                text = text,
                                selection = TextRange(text.length),
                            ),
                        )
                    }
                },
                onSendPendingQueueMessage = { id ->
                    removePendingQueueMessageById(id)?.let { queueItem ->
                        currentChatId?.let { chatId ->
                            sendQueuedItemNow(chatId, queueItem, true)
                        }
                    }
                },
        )
    } else {
        ClassicChatInputSection(
                actualViewModel = actualViewModel,
                quotedUserBubbleColor = quotedUserBubbleColor,
                quotedAiBubbleColor = quotedAiBubbleColor,
                voiceInput = voiceInput,
                modelSelector = {
                    ClassicChatModelSelector(
                        onVoiceInput = voiceInput::open,
                        isVoiceInputOpen = voiceInput.isOpen,
                        currentChatId = currentChatId,
                        featureStates = featureStates,
                        onToggleFeature = { featureKey ->
                            actualViewModel.toggleFeature(featureKey)
                        },
                        inputMenuRuntime = inputMenuRuntime,
                        permissionLevel = permissionLevel,
                        onSetPermissionLevel = actualViewModel::setMasterPermissionLevel,
                        enableThinkingMode = enableThinkingMode,
                        onToggleThinkingMode = { actualViewModel.toggleThinkingMode() },
                        thinkingOptionId = thinkingOptionId,
                        onThinkingOptionIdChange = {
                            actualViewModel.updateThinkingOptionId(it)
                        },
                        baseContextLengthInK =
                                actualViewModel.baseContextLengthInK.collectAsState().value,
                        maxContextLengthInK =
                                actualViewModel.maxContextLengthInK.collectAsState().value,
                        enableMemoryAutoUpdate = enableMemoryAutoUpdate,
                        onToggleMemoryAutoUpdate = {
                            actualViewModel.toggleMemoryAutoUpdate()
                        },
                        enableMaxContextMode = enableMaxContextMode,
                        onToggleEnableMaxContextMode = {
                            actualViewModel.toggleEnableMaxContextMode()
                        },
                        onNavigateToMemoryBase = onNavigateToMemoryBase,
                        onNavigateToModelConfig = onNavigateToModelConfig,
                        onNavigateToPackageManager = onNavigateToPackageManager,
                        isAutoReadEnabled = isAutoReadEnabled,
                        onToggleAutoRead = { actualViewModel.toggleAutoRead() },
                        enableTools = enableTools,
                        onToggleTools = { actualViewModel.toggleTools() },
                        toolPromptVisibility = toolPromptVisibility,
                        onSaveToolPromptVisibilityMap = { visibilityMap ->
                            actualViewModel.saveToolPromptVisibilityMap(visibilityMap)
                        },
                        toolOrder = toolPromptOrder,
                        onSaveToolOrder = { order ->
                            actualViewModel.saveToolPromptOrder(order)
                        },
                        disableStreamOutput = disableStreamOutput,
                        onToggleDisableStreamOutput = {
                            actualViewModel.toggleDisableStreamOutput()
                        },
                        disableUserPreferenceDescription =
                                disableUserPreferenceDescription,
                        onToggleDisableUserPreferenceDescription = {
                            actualViewModel.toggleDisableUserPreferenceDescription()
                        },
                        onManualMemoryUpdate = {
                            actualViewModel.manuallyUpdateMemory()
                        },
                        characterCardBoundChatModelConfigId = characterCardBoundChatModelConfigId,
                        characterCardBoundChatModelIndex = characterCardBoundChatModelIndex,
                        characterCardBoundMemoryProfileId = characterCardBoundMemoryProfileId
                    )
                },
                userMessage = userMessage,
                onUserMessageChange = { value -> handleUserMessageChange(value) },
                enableEnterToSend = enableEnterToSend,
                onSendMessage = sendMessage,
                onQueueMessage = { enqueueDraftToPendingQueue() },
                onCancelMessage = actualViewModel::cancelCurrentMessage,
                isLoading = isLoading,
                inputState = inputState,
                allowTextInputWhileProcessing = true,
                onAttachmentRequest = actualViewModel::handleAttachment,
                onImageBatchRequest = actualViewModel::handleImageBatch,
                onMoveAttachment = actualViewModel::moveAttachment,
                attachments = attachments,
                onRemoveAttachment = actualViewModel::removeAttachment,
                onInsertAttachment = actualViewModel::insertAttachmentReference,
                onAttachScreenContent = actualViewModel::captureScreenContent,
                onAttachNotifications = actualViewModel::captureNotifications,
                onAttachLocation = actualViewModel::captureLocation,
                onAttachMemory = onShowMemoryFolderDialog,
                onAttachPackage = actualViewModel::attachPackage,
                onTakePhoto = actualViewModel::handleTakenPhoto,
                hasBackgroundImage = hasBackgroundImage,
                chatInputTransparent = chatInputTransparent,
                chatInputFloating = chatInputFloating,
                chatInputLiquidGlass = chatInputLiquidGlass,
                chatInputWaterGlass = chatInputWaterGlass,
                externalAttachmentPanelState = attachmentPanelState,
                onAttachmentPanelStateChange = actualViewModel::updateAttachmentPanelState,
                showInputProcessingStatus = showInputProcessingStatus,
                enableTools = enableTools,
                replyToMessage = replyToMessage,
                onClearReply = actualViewModel::clearReplyToMessage,
                isWorkspaceOpen = isWorkspaceOpen,
                pendingQueueMessages = pendingQueueMessages,
                isPendingQueueExpanded = isPendingQueueExpanded,
                onPendingQueueExpandedChange = { expanded ->
                    currentChatId?.let { chatId ->
                        actualViewModel.setPendingQueueExpanded(chatId, expanded)
                    }
                },
                onDeletePendingQueueMessage = { id ->
                    removePendingQueueMessageById(id)
                },
                onEditPendingQueueMessage = { id ->
                    removePendingQueueMessageById(id)?.let { queueItem ->
                        val text = queueItem.text
                        actualViewModel.updateUserMessage(
                            TextFieldValue(
                                text = text,
                                selection = TextRange(text.length),
                            ),
                        )
                    }
                },
                onSendPendingQueueMessage = { id ->
                    removePendingQueueMessageById(id)?.let { queueItem ->
                        currentChatId?.let { chatId ->
                            sendQueuedItemNow(chatId, queueItem, true)
                        }
                    }
                },
        )
    }
}

@Composable
private fun MentionSuggestionOverlay(
    actualViewModel: ChatViewModel,
    bottomBarHeightPx: Int,
    shouldUseChatLocalImeHandling: Boolean,
    panelStyle: MentionSuggestionPanelStyle,
) {
    val density = LocalDensity.current
    val imeInsets = WindowInsets.ime
    val showMentionSuggestionPanel by actualViewModel.showMentionSuggestionPanel.collectAsState()
    val bottomPaddingForSelector = with(density) { bottomBarHeightPx.toDp() }

    AnimatedVisibility(
        visible = showMentionSuggestionPanel,
        enter = fadeIn(animationSpec = tween(durationMillis = 180)),
        exit = fadeOut(animationSpec = tween(durationMillis = 150)),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = actualViewModel::hideMentionSuggestionPanel,
                        ),
            )
            MentionSuggestionPanel(
                modifier =
                    Modifier
                        .padding(start = 12.dp, end = 12.dp, bottom = bottomPaddingForSelector + 8.dp)
                        .graphicsLayer { translateForIme(shouldUseChatLocalImeHandling, imeInsets) }
                        .animateEnterExit(
                            enter = slideInVertically(
                                animationSpec = tween(durationMillis = 240),
                            ) { it / 4 },
                            exit = slideOutVertically(
                                animationSpec = tween(durationMillis = 200),
                            ) { it / 4 },
                        ),
                viewModel = actualViewModel,
                panelStyle = panelStyle,
                onFileSelected = { relativePath ->
                    actualViewModel.selectMentionWorkspaceEntry(relativePath)
                },
                onPackageSelected = actualViewModel::selectMentionPackage,
            )
        }
    }
}

/**
 * 把图层往上顶起键盘那么高。
 *
 * 键盘 inset 在 `graphicsLayer` 的闭包里读，不在 composable 里读：这样键盘动画
 * 每一帧变化的只是这个图层的绘制参数，不会让整屏重组。`GraphicsLayerScope`
 * 本身就是 `Density`，可以直接传给 `getBottom`。
 *
 * `enabled` 关掉时一律归零。它取决于嵌入模式、输入法样式这些稳定设置，不是
 * 键盘每帧变化的东西，由外层作为普通参数传进来。
 */
/**
 * 表情面板打开时，聊天区域的点击只用来收面板。
 *
 * 三件事必须同时成立：
 *
 * - **不能顺带点开消息里的东西**：在 `Initial` 阶段就把这次按下消费掉。消息里的图片、
 *   思考过程用的是 `clickable`（`awaitFirstDown()` 要求未被消费），看不见这次按下。
 * - **滑动照常滚消息列表**：位移一概不消费。滚动一旦消费掉位移，这次就不算点击，
 *   面板保持打开。
 * - **只拦面板打开时的那一次**：面板没开时这个循环什么都不做，聊天区域的点击和以前
 *   完全一样。
 *
 * 这个修饰符**常驻**，开关状态在循环里读（`rememberUpdatedState`）：靠 `if (enabled)`
 * 增删修饰符，节点要等下一次组合才挂上，和「面板刚打开就点一下」会错开一拍；而且
 * 手势协程挂在节点上，节点被换掉时正在等的那次按下就丢了。
 *
 * 整个手势在一个循环里读完（不调 `waitForUpOrCancellation`）：那个函数只等**后续**
 * 事件，如果同一个循环已经读过抬起事件，它就永远等不到，协程会挂死。
 */
@Composable
private fun Modifier.dismissChatTapWhileVisible(panelOpen: Boolean, onTap: () -> Unit): Modifier {
    val openState = rememberUpdatedState(panelOpen)
    val tapState = rememberUpdatedState(onTap)
    return pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val down = awaitPointerEvent(PointerEventPass.Initial)
                if (!openState.value) continue
                val first = down.changes.firstOrNull { it.changedToDown() } ?: continue
                // 只消费「按下」这一下：子节点的 clickable 看不到它，滚动不受影响。
                down.changes.forEach { it.consume() }
                var scrolled = false
                var tapped = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == first.id } ?: break
                    if (!change.pressed) {
                        tapped = true
                        change.consume()
                        break
                    }
                    if (change.isConsumed) {
                        // 被滚动拿走了：这次是滑动，不算点击。
                        scrolled = true
                        break
                    }
                }
                if (tapped && !scrolled) tapState.value()
            }
        }
    }
}

private fun GraphicsLayerScope.translateForIme(
    enabled: Boolean,
    imeInsets: WindowInsets,
    reservedSlotPx: Int = 0,
    /**
     * 键盘高度是不是已经由**布局**让出来了（AppContent 给整页加 `Modifier.imePadding()`）。
     *
     * 两种模式算的完全是两回事，见 [StickerBottomSlot.translationPx]：
     * 布局让过位就只补「面板比键盘多出来的那部分」，否则整份位移由这里负责。
     * 把两者混在一起，就是 11-16 上午那次「输入框被顶到屏幕最上方」。
     */
    imeAppliedByLayout: Boolean = false,
) {
    // 键盘 inset 两种模式都要读：布局让位的那种模式下我们靠它算差额。
    val insetPx = imeInsets.getBottom(this)
    val slotPx =
        StickerBottomSlot.translationPx(
            imePx = if (enabled) insetPx else if (imeAppliedByLayout) insetPx else 0,
            reservedPx = reservedSlotPx,
            imeAppliedByLayout = imeAppliedByLayout && !enabled,
        )
    translationY = if (slotPx > 0) -slotPx.toFloat() else 0f
}
