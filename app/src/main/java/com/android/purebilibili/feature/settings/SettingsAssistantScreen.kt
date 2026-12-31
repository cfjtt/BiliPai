package com.android.purebilibili.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.purebilibili.R
import com.android.purebilibili.core.ai.AiImageAttachment
import com.android.purebilibili.core.ai.AiProviderProfileSnapshot
import com.android.purebilibili.core.ai.AiProviderSlotSnapshot
import com.android.purebilibili.core.ai.AiReasoningEffort
import com.android.purebilibili.core.ai.AiSkill
import com.android.purebilibili.core.ai.ClipboardImageHint
import com.android.purebilibili.core.ai.formatAiModelNativeInlineSummary
import com.android.purebilibili.core.ai.inferAiModelVendor
import com.android.purebilibili.core.ai.inferAiProviderSlotVendor
import com.android.purebilibili.core.ai.peekClipboardImageHint
import com.android.purebilibili.core.ai.readClipboardImageUri
import com.android.purebilibili.core.ai.resolveAiReasoningControlProfile
import com.android.purebilibili.core.plugin.BuiltinPluginIds
import com.android.purebilibili.core.plugin.PluginManager
import com.android.purebilibili.core.ui.AppAlertDialog
import com.android.purebilibili.core.ui.AppContentColors
import com.android.purebilibili.core.ui.AppDialogAction
import com.android.purebilibili.core.ui.AppDialogActionTone
import com.android.purebilibili.core.ui.AppModalBottomSheet
import com.android.purebilibili.core.ui.AppSurfaceTokens
import com.android.purebilibili.core.ui.components.AppButton
import com.android.purebilibili.core.ui.components.AppContentCard
import com.android.purebilibili.core.ui.components.AppFilterChip
import com.android.purebilibili.core.ui.components.AppIcon
import com.android.purebilibili.core.ui.components.AppIconButton
import com.android.purebilibili.core.ui.components.AppLazyColumn
import com.android.purebilibili.core.ui.components.AppOutlinedButton
import com.android.purebilibili.core.ui.components.AppOutlinedTextField
import com.android.purebilibili.core.ui.components.AppPreference
import com.android.purebilibili.core.ui.components.AppPreferenceGroup
import com.android.purebilibili.core.ui.components.AppText
import com.android.purebilibili.core.ui.components.AppTextButton
import com.android.purebilibili.core.ui.foldable.rememberFoldableUnfoldEffectSupported
import com.android.purebilibili.core.ui.rememberAppSettingsIcon
import com.android.purebilibili.core.ui.rememberAppSparklesIcon
import com.android.purebilibili.core.util.LocalAppWindowAdaptiveInfo
import com.android.purebilibili.feature.settings.screen.rememberSettingsSearchResults
import com.android.purebilibili.feature.settings.ui.LocalSettingsTopContentPadding
import com.android.purebilibili.feature.settings.ui.SettingsPageScaffold
import com.android.purebilibili.navigation3.BiliPaiNavKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun settingsAssistantIcon() = rememberSettingsVector(R.drawable.ph_sparkle_24) { rememberAppSparklesIcon() }

@Composable
private fun assistantEnabled(): Boolean? {
    val plugins by PluginManager.pluginsFlow.collectAsStateWithLifecycle()
    return settingsAssistantEnabled(plugins)
}

@Composable
internal fun SettingsAssistantAction() {
    val push = LocalSettingsSectionPush.current ?: return
    val target = BiliPaiNavKey.SettingsAssistant
    if (assistantEnabled() != true || LocalSettingsContainerOwner.current == target) return
    SettingsNavigationContainerOrigin(target = target, shape = CircleShape, onClick = { push(target) }) { source, open ->
        AppIconButton(onClick = open, modifier = source.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
            AppIcon(settingsAssistantIcon(), stringResource(R.string.settings_ai_assistant_label))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsAssistantScreen(
    settings: SettingsViewModel,
    onBack: () -> Unit,
    onNavigate: (BiliPaiNavKey) -> Unit,
    onNavigateToVideo: AssistantVideoNavigation? = null,
    privacyLocked: Boolean = false,
    onRequestPrivacyUnlock: ((onUnlocked: () -> Unit) -> Unit)? = null,
) {
    val enabled = assistantEnabled()
    val assistant = if (enabled == true) viewModel<SettingsAssistantViewModel>() else null
    LaunchedEffect(assistant, privacyLocked) {
        assistant?.updatePrivacyLocked(privacyLocked)
        assistant?.consumePendingEntryRequest()
    }
    val state = assistant?.state?.collectAsStateWithLifecycle()?.value
    var confirmNewChat by remember(state?.generation, state?.config, enabled) { mutableStateOf(false) }
    var showCatalog by rememberSaveable { mutableStateOf(false) }
    var showModelSwitcher by rememberSaveable { mutableStateOf(false) }
    var showSkillPicker by rememberSaveable { mutableStateOf(false) }
    var showReasoningPicker by rememberSaveable { mutableStateOf(false) }
    var showHistorySheet by rememberSaveable { mutableStateOf(false) }
    var showPersonalContextPicker by rememberSaveable { mutableStateOf(false) }
    var personalContextPickerInitialSource by rememberSaveable { mutableStateOf<PersonalContextSource?>(null) }
    var showPersonalContextPreview by rememberSaveable { mutableStateOf(false) }
    var regenerateTargetTurnId by rememberSaveable { mutableStateOf<Long?>(null) }
    var previewImageIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    val configTarget = BiliPaiNavKey.BuiltinPluginSettings(BuiltinPluginIds.SETTINGS_ASSISTANT)
    val foldable = rememberFoldableUnfoldEffectSupported(adaptiveInfo = LocalAppWindowAdaptiveInfo.current)
    val settingsState by settings.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    SettingsPageScaffold(
        title = "BiliPai AI",
        onBack = onBack,
        backContentDescription = stringResource(R.string.common_back),
        bottomContentPadding = 0.dp,
        scrollHost = SettingsPageScrollHost.External,
        actions = {
            if (state != null && state.turns.isNotEmpty()) {
                AppIconButton(
                    onClick = {
                        if (state.generating) confirmNewChat = true
                        else assistant?.newChat()
                    },
                    modifier = Modifier.size(48.dp),
                ) {
                    AppIcon(
                        rememberSettingsVector(R.drawable.ph_plus_24, R.drawable.ms_add_24),
                        stringResource(R.string.settings_ai_assistant_new_chat),
                    )
                }
            } else {
                AppIconButton(onClick = { showCatalog = true }, modifier = Modifier.size(48.dp)) {
                    AppIcon(
                        rememberSettingsVector(R.drawable.ph_book_open_24, R.drawable.ms_list_alt_24),
                        stringResource(R.string.settings_ai_catalog_title),
                    )
                }
            }
            if (state != null) {
                SettingsNavigationContainerOrigin(
                    target = configTarget, shape = CircleShape, onClick = { onNavigate(configTarget) },
                ) { source, open ->
                    AppIconButton(onClick = open, modifier = source.size(48.dp)) {
                        AppIcon(
                            rememberSettingsVector(R.drawable.ph_gear_24) { rememberAppSettingsIcon() },
                            stringResource(R.string.settings_ai_assistant_configure),
                        )
                    }
                }
            }
        },
    ) {
        val inset = Modifier.padding(top = LocalSettingsTopContentPadding.current)
        if (state != null && assistant != null) {
            AssistantChat(
                state = state,
                settingsState = settingsState,
                modifier = inset,
                onEdit = assistant::edit,
                onStop = assistant::stop,
                onAsk = { question, results ->
                    assistant.ask(question, results, results.toContextEntries(settingsState), settingsState)
                },
                onAskPrompt = { question, results ->
                    assistant.askPrompt(question, results, results.toContextEntries(settingsState), settingsState)
                },
                onRetry = { turn, results, entries ->
                    assistant.retry(turn.id, results, entries, settingsState)
                },
                onRegenerate = { turn, results, entries ->
                    assistant.regenerate(turn.id, results, entries, settingsState)
                },
                onOpenRegenerateModelSheet = { turn ->
                    regenerateTargetTurnId = turn.id
                },
                onPreviewNativeSetting = { settingId, targetRaw, turnId ->
                    assistant.requestNativeSettingPreview(settingId, targetRaw, turnId)
                },
                onOpenProposedPlan = { turnId, plan ->
                    assistant.openProposedPlanPreview(turnId, plan)
                },
                onOpenOrganizationPlan = { turnId, plan ->
                    assistant.openOrganizationPlanPreview(turnId, plan)
                },
                onTogglePinnedSkill = assistant::togglePinnedSkill,
                onOpenSkillPicker = { showSkillPicker = true },
                onOpenPersonalContextPicker = {
                    personalContextPickerInitialSource = null
                    showPersonalContextPicker = true
                },
                onOpenPersonalContextShortcut = { source, prompt ->
                    val loggedIn = com.android.purebilibili.core.store.TokenManager.accountIdentity.value.mid?.let { it > 0L } == true
                    if (source == PersonalContextSource.DYNAMIC_DIGEST &&
                        loggedIn && !state.privacyLocked && state.config?.isReady == true && !state.generating
                    ) {
                        assistant.edit(prompt)
                        assistant.attachPersonalContext(
                            source = PersonalContextSource.DYNAMIC_DIGEST,
                            granularity = PersonalContextGranularity.SCOPED_SAMPLE,
                            onAttached = { showPersonalContextPreview = true },
                        )
                    } else {
                        personalContextPickerInitialSource = source
                        showPersonalContextPicker = true
                    }
                },
                onOpenPersonalContextPreview = { showPersonalContextPreview = true },
                onClearPersonalContext = assistant::clearPersonalContext,
                onToggleEphemeralSession = assistant::toggleEphemeralSession,
                onApprovePersonalContextAuth = { turnId, granularity, previewFirst ->
                    assistant.approvePersonalContextAuthRequest(
                        turnId = turnId,
                        granularity = granularity,
                        previewBeforeSend = previewFirst,
                        settingsState = settingsState,
                        onOpenPreview = { showPersonalContextPreview = true },
                    )
                },
                onCancelPersonalContextAuth = assistant::cancelPersonalContextAuthRequest,
                onOpenReasoningPicker = { showReasoningPicker = true },
                onOpenHistorySheet = { showHistorySheet = true },
                onAttachImageUri = assistant::attachImageFromUri,
                onRemoveAttachedImage = assistant::removeAttachedImage,
                onPreviewAttachedImage = { idx -> previewImageIndex = idx },
                onUndoPlan = assistant::undoLastChangePlan,
                onDismissPlanFeedback = assistant::dismissPlanFeedback,
                onOpenModelSwitcher = {
                    if (state.configuredSlots.isNotEmpty() || state.config?.isReady == true) showModelSwitcher = true
                    else onNavigate(configTarget)
                },
                onOpenCatalog = { showCatalog = true },
                onConfigure = { onNavigate(configTarget) },
                onNavigate = onNavigate,
                onNavigateToVideo = onNavigateToVideo,
            )
        } else if (enabled == false) {
            Box(inset) {
                AppPreference(
                    title = stringResource(R.string.settings_ai_assistant_disabled),
                    subtitle = stringResource(R.string.plugins_center_title),
                    onClick = { onNavigate(BiliPaiNavKey.PluginsSettings()) },
                )
            }
        } else {
            AppText(stringResource(R.string.w16a_calculating_dots), modifier = inset.padding(20.dp))
        }
    }
    if (confirmNewChat && assistant != null && !state?.turns.isNullOrEmpty()) {
        AssistantResetDialog(
            onDismiss = { confirmNewChat = false },
            onConfirm = { confirmNewChat = false; assistant.newChat() },
        )
    }
    if (showModelSwitcher && assistant != null && state != null) {
        val fetchedForActive = state.config?.let { cfg ->
            state.fetchedModelsByProfileId[cfg.activeProfileId] ?: state.fetchedModelsByProvider[cfg.provider]
        }.orEmpty()
        AssistantProviderQuickSwitchSheet(
            config = state.config,
            profiles = state.configuredProfiles,
            turns = state.turns,
            draft = state.draft,
            fetchedModels = fetchedForActive,
            fetchingModels = state.fetchingModels,
            busy = state.generating || state.switchingProvider,
            onDismiss = { showModelSwitcher = false },
            onSwitchModel = { modelId ->
                showModelSwitcher = false
                assistant.switchModel(modelId)
            },
            onFetchModels = assistant::fetchModelsForCurrentProvider,
            onSwitchProfile = { profileId ->
                showModelSwitcher = false
                assistant.switchProfile(profileId)
            },
            onOpenCatalog = {
                showModelSwitcher = false
                showCatalog = true
            },
            onOpenFullConfig = {
                showModelSwitcher = false
                onNavigate(configTarget)
            },
        )
    }
    if (showHistorySheet && assistant != null && state != null) {
        AssistantHistorySheet(
            sessions = state.sessions,
            activeSessionId = state.activeSessionId,
            busy = state.generating,
            onDismiss = { showHistorySheet = false },
            onStartNewChat = {
                showHistorySheet = false
                assistant.newChat()
            },
            onOpenSession = { sessionId ->
                showHistorySheet = false
                assistant.openSession(sessionId)
            },
            onRenameSession = assistant::renameSession,
            onTogglePinSession = assistant::togglePinSession,
            onDeleteSession = assistant::deleteSession,
        )
    }
    val regenerateTurn = regenerateTargetTurnId?.let { id -> state?.turns?.firstOrNull { it.id == id } }
    if (regenerateTurn != null && assistant != null && state?.config != null) {
        val activeConfig = state.config
        val fetchedForActive = state.fetchedModelsByProfileId[activeConfig.activeProfileId]
            ?: state.fetchedModelsByProvider[activeConfig.provider].orEmpty()
        AssistantRegenerateModelSheet(
            config = activeConfig,
            profiles = state.configuredProfiles,
            fetchedModels = fetchedForActive,
            busy = state.generating || state.switchingProvider,
            onDismiss = { regenerateTargetTurnId = null },
            onRegenerateWithModel = { targetModel ->
                regenerateTargetTurnId = null
                scope.launch {
                    val matched = withContext(Dispatchers.Default) {
                        resolveSettingsSearchResults(regenerateTurn.question, 6, foldable)
                            .filterNot { it.settingId == SETTINGS_ASSISTANT_SETTING_ID }
                    }
                    assistant.regenerate(
                        turnId = regenerateTurn.id,
                        results = matched,
                        entries = matched.toContextEntries(settingsState),
                        settingsState = settingsState,
                        overrideModel = targetModel,
                    )
                }
            },
            onRegenerateWithProfile = { targetProfileId ->
                regenerateTargetTurnId = null
                scope.launch {
                    val matched = withContext(Dispatchers.Default) {
                        resolveSettingsSearchResults(regenerateTurn.question, 6, foldable)
                            .filterNot { it.settingId == SETTINGS_ASSISTANT_SETTING_ID }
                    }
                    assistant.regenerate(
                        turnId = regenerateTurn.id,
                        results = matched,
                        entries = matched.toContextEntries(settingsState),
                        settingsState = settingsState,
                        overrideProfileId = targetProfileId,
                    )
                }
            },
        )
    }
    val previewIdx = previewImageIndex
    val previewAttachment = previewIdx?.let { state?.attachedImages?.getOrNull(it) }
    if (previewIdx != null && previewAttachment != null && assistant != null && state != null) {
        AssistantImagePreviewDialog(
            attachment = previewAttachment,
            index = previewIdx,
            canRemove = !state.generating,
            onDismiss = { previewImageIndex = null },
            onRemove = { assistant.removeAttachedImage(previewIdx) },
        )
    }
    if (showSkillPicker && assistant != null && state != null) {
        AssistantSkillPickerSheet(
            skills = state.skills.filter { it.enabled },
            pinnedSkillId = state.pinnedSkillId,
            busy = state.generating,
            onDismiss = { showSkillPicker = false },
            onSelectSkill = { skillId ->
                assistant.togglePinnedSkill(skillId)
                showSkillPicker = false
            },
        )
    }
    if (showPersonalContextPicker && assistant != null && state != null) {
        val loggedIn = com.android.purebilibili.core.store.TokenManager.accountIdentity.value.mid?.let { it > 0L } == true
        AssistantPersonalContextPickerSheet(
            endpoint = state.config?.endpoint.orEmpty(),
            isLoggedIn = loggedIn,
            privacyLocked = state.privacyLocked,
            loading = state.loadingPersonalContext,
            errorMessage = state.personalContextError,
            ephemeralSession = state.ephemeralSession,
            currentAttachment = state.personalContext,
            initialSource = personalContextPickerInitialSource,
            publicFolders = state.publicFavoriteFolders,
            loadingFolders = state.loadingFavoriteFolders,
            onLoadPublicFolders = assistant::loadPublicFavoriteFolders,
            onToggleEphemeral = assistant::toggleEphemeralSession,
            onRequestPrivacyUnlock = onRequestPrivacyUnlock?.let { unlock ->
                { unlock { assistant.updatePrivacyLocked(false) } }
            },
            onAttach = { source, granularity, window, folderId, historyQuery ->
                assistant.attachPersonalContext(
                    source = source,
                    granularity = granularity,
                    historyWindow = window,
                    selectedFolderId = folderId,
                    historyQuery = historyQuery,
                    onAttached = {
                        showPersonalContextPicker = false
                        showPersonalContextPreview = true
                    },
                )
            },
            onOpenPreview = {
                showPersonalContextPicker = false
                showPersonalContextPreview = true
            },
            onDismiss = { showPersonalContextPicker = false },
        )
    }
    val attachedPersonal = state?.personalContext
    if (showPersonalContextPreview && attachedPersonal != null && assistant != null && state != null) {
        val canConfirmAndSend = state.config?.isReady == true && !state.generating
        AssistantPersonalContextPreviewDialog(
            attachment = attachedPersonal,
            endpoint = state.config?.endpoint.orEmpty(),
            canEdit = !state.generating,
            onChangeGranularity = assistant::updatePersonalContextGranularity,
            onToggleSampleItem = assistant::togglePersonalContextSampleItem,
            onSetAllSamples = assistant::setAllPersonalContextSampleItems,
            onRemove = assistant::clearPersonalContext,
            onConfirmAndSend = if (canConfirmAndSend) {
                {
                    showPersonalContextPreview = false
                    val effectiveQuestion = state.draft.trim().ifBlank { attachedPersonal.source.defaultPrompt }
                    assistant.askPrompt(effectiveQuestion, emptyList(), emptyList(), settingsState)
                }
            } else null,
            onDismiss = { showPersonalContextPreview = false },
        )
    }
    if (showReasoningPicker && assistant != null && state?.config != null) {
        AssistantReasoningEffortSheet(
            config = state.config,
            busy = state.generating,
            onDismiss = { showReasoningPicker = false },
            onSelectEffort = { effort ->
                assistant.updateReasoningEffort(effort)
                showReasoningPicker = false
            },
        )
    }
    state?.pendingChangeDialog?.let { pending ->
        if (assistant != null) {
            AssistantChangePlanDialog(
                plan = pending.plan,
                busy = state.planBusy,
                onDismiss = assistant::dismissPendingChangePlan,
                onConfirm = assistant::confirmPendingChangePlan,
            )
        }
    }
    state?.pendingOrgDialog?.let { pendingOrg ->
        if (assistant != null) {
            AssistantPersonalOrganizationDialog(
                plan = pendingOrg.plan,
                busy = state.planBusy,
                onDismiss = assistant::dismissPendingOrganizationPlan,
                onConfirm = assistant::confirmPendingOrganizationPlan,
            )
        }
    }
    if (showCatalog) {
        val settingsState by settings.state.collectAsStateWithLifecycle()
        val nearby = com.android.purebilibili.feature.nearby.LocalNearbyHandoff.current
        AssistantCatalogSheet(
            settingsState = settingsState,
            foldable = foldable,
            onDismiss = { showCatalog = false },
            onOpenResult = { result, query ->
                showCatalog = false
                if (result.target == SettingsSearchTarget.NEARBY_HANDOFF) {
                    nearby?.openDeviceManager?.invoke()
                } else {
                    openAssistantResult(result, query, onNavigate)
                }
            },
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AssistantCatalogSheet(
    settingsState: SettingsUiState,
    foldable: Boolean,
    onDismiss: () -> Unit,
    onOpenResult: (SettingsSearchResult, String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<SettingsRootCategory?>(null) }
    var loadedGroups by remember(foldable) { mutableStateOf<List<SettingsCatalogGroup>?>(null) }
    LaunchedEffect(foldable) {
        loadedGroups = withContext(Dispatchers.Default) {
            groupSettingsCatalogByCategory(listSettingsSearchCatalog(includeFoldableUnfoldSettings = foldable))
        }
    }
    val groups = loadedGroups
    val filteredGroups = remember(groups, selectedCategory, query) {
        groups?.let { filterSettingsCatalogGroups(it, selectedCategory, query) }.orEmpty()
    }
    AppModalBottomSheet(
        onDismissRequest = onDismiss,
        visible = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AppText(stringResource(R.string.settings_ai_catalog_title), style = MaterialTheme.typography.titleMedium)
                AppTextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    AppText(stringResource(R.string.settings_ai_action_dismiss))
                }
            }
            AppText(
                stringResource(R.string.settings_ai_catalog_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = AppContentColors.secondaryText(),
            )
            AppOutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholderText = stringResource(R.string.settings_ai_catalog_filter_hint),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (groups != null) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "all", contentType = "cat_chip") {
                        AppFilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { AppText(stringResource(R.string.settings_ai_catalog_all)) },
                        )
                    }
                    items(groups, key = { it.category.name }, contentType = { "cat_chip" }) { group ->
                        AppFilterChip(
                            selected = selectedCategory == group.category,
                            onClick = { selectedCategory = group.category },
                            label = { AppText(group.category.title, maxLines = 1) },
                        )
                    }
                }
            }
            AppLazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                when {
                    groups == null -> item(key = "loading", contentType = "hint") {
                        AppText(stringResource(R.string.w16a_calculating_dots), color = AppContentColors.secondaryText())
                    }
                    filteredGroups.isEmpty() -> item(key = "empty", contentType = "hint") {
                        AppText(stringResource(R.string.settings_ai_assistant_empty), color = AppContentColors.secondaryText())
                    }
                    else -> filteredGroups.forEach { group ->
                        item(key = "hdr_${group.category.name}", contentType = "cat_header") {
                            Column(modifier = Modifier.padding(top = 6.dp)) {
                                AppText(
                                    group.category.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AppContentColors.accent(),
                                )
                                AppText(
                                    group.category.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AppContentColors.secondaryText(),
                                )
                            }
                        }
                        items(
                            items = group.items,
                            key = { "item_${group.category.name}_${it.settingId}" },
                            contentType = { "setting" },
                        ) { result ->
                            SettingsSearchResultRow(result, settingsState, query) {
                                onOpenResult(result, query)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantChangePlanDialog(
    plan: AssistantChangePlan,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val actionableCount = plan.actionableItems.size
    AppAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            val baseTitle = plan.title.ifBlank { stringResource(R.string.settings_ai_action_preview_title) }
            val titleText = if (actionableCount > 1) "$baseTitle（$actionableCount 项）" else baseTitle
            AppText(titleText)
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (plan.title.isNotBlank() && plan.summary.isNotBlank()) {
                    AppText(
                        text = plan.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppContentColors.secondaryText(),
                    )
                }
                plan.items.forEach { item ->
                    AssistantChangeItemSummaryRow(item = item)
                }
                if (actionableCount > 0) {
                    AppText(
                        text = "应用后将自动回读校验真实值，并支持在底部一键撤销。",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppContentColors.secondaryText(),
                    )
                }
            }
        },
        confirmButton = {
            if (actionableCount > 0) {
                AppDialogAction(onClick = onConfirm, enabled = !busy) {
                    AppText(
                        if (actionableCount > 1) "确认应用（$actionableCount 项）"
                        else stringResource(R.string.settings_ai_action_apply)
                    )
                }
            }
        },
        dismissButton = {
            AppDialogAction(onClick = onDismiss, enabled = !busy) {
                AppText(stringResource(if (actionableCount > 0) R.string.common_cancel else R.string.settings_ai_action_dismiss))
            }
        },
    )
}

@Composable
private fun AssistantChangeItemSummaryRow(item: AssistantSettingChangeItem) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            AppText(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f),
            )
            if (item.categoryTitle.isNotBlank()) {
                AppText(
                    text = item.categoryTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = AppContentColors.secondaryText(),
                )
            }
        }
        when {
            item.unavailableReason != null -> AppText(
                text = "暂不可用：${item.unavailableReason}",
                style = MaterialTheme.typography.bodySmall,
                color = AppContentColors.error(),
            )
            item.alreadyAtTarget -> AppText(
                text = "当前已为「${item.targetDisplayValue}」，无需修改",
                style = MaterialTheme.typography.bodySmall,
                color = AppContentColors.secondaryText(),
            )
            else -> {
                AppText(
                    text = "${item.currentDisplayValue} → ${item.targetDisplayValue}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = AppContentColors.accent(),
                )
                AppText(
                    text = item.effectDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppContentColors.secondaryText(),
                )
                if (item.reason.isNotBlank() && item.reason != item.effectDescription) {
                    AppText(
                        text = "理由：${item.reason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppContentColors.secondaryText(),
                    )
                }
                item.coupledHint?.let { hint ->
                    AppText(
                        text = "联动影响：$hint",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppContentColors.accent(),
                    )
                }
            }
        }
    }
}

private fun List<SettingsSearchResult>.toContextEntries(
    settingsState: SettingsUiState,
): List<SettingsAssistantContextEntry> = map {
    SettingsAssistantContextEntry(
        title = it.title,
        subtitle = it.subtitle,
        currentValue = resolveSettingsAssistantContextValue(it, settingsState),
        settingId = it.settingId,
    )
}

@Composable
private fun AssistantResetDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { AppText(stringResource(R.string.settings_ai_assistant_new_chat)) },
        text = { AppText(stringResource(R.string.settings_ai_assistant_reset_hint)) },
        confirmButton = {
            AppDialogAction(onClick = onConfirm, tone = AppDialogActionTone.DESTRUCTIVE) {
                AppText(stringResource(R.string.common_clear))
            }
        },
        dismissButton = {
            AppDialogAction(onClick = onDismiss) { AppText(stringResource(R.string.common_cancel)) }
        },
    )
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AssistantProviderQuickSwitchSheet(
    config: SettingsAssistantModelConfig?,
    profiles: List<AiProviderProfileSnapshot>,
    turns: List<AssistantTurn>,
    draft: String,
    fetchedModels: List<String>,
    fetchingModels: Boolean,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSwitchModel: (String) -> Unit,
    onFetchModels: () -> Unit,
    onSwitchProfile: (String) -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenFullConfig: () -> Unit,
) {
    val activeModels = remember(config?.provider, config?.model, config?.savedModels, fetchedModels) {
        if (config == null) emptyList()
        else (listOf(config.model) + config.savedModels + fetchedModels + config.provider.recommendedModels)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(12)
    }
    val activeSpec = if (config != null && config.isReady) {
        rememberAiModelNativeSpec(
            modelId = config.model,
            provider = config.provider,
            endpoint = config.endpoint,
        )
    } else null
    val contextUsage = remember(turns, draft, activeSpec?.contextWindowTokens) {
        if (activeSpec != null) {
            estimateAssistantSessionContextUsage(
                turns = turns,
                draft = draft,
                nativeContextWindowTokens = activeSpec.contextWindowTokens,
            )
        } else null
    }
    AppModalBottomSheet(
        onDismissRequest = onDismiss,
        visible = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AppText(
                    text = "切换模型与服务商",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                AppTextButton(
                    onClick = onOpenFullConfig,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    AppText("模型与密钥配置")
                }
            }
            if (activeSpec != null) {
                AiModelNativeSpecCard(
                    spec = activeSpec,
                    contextUsage = contextUsage,
                )
            }
            if (config != null && config.isReady && activeModels.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AppText(
                        text = "${config.profileName.ifBlank { config.provider.displayName() }} 模型快切",
                        style = MaterialTheme.typography.labelLarge,
                        color = AppContentColors.secondaryText(),
                    )
                    AppTextButton(
                        enabled = !busy && !fetchingModels,
                        onClick = onFetchModels,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.heightIn(min = 36.dp),
                    ) {
                        AppIcon(
                            imageVector = rememberSettingsVector(R.drawable.ph_arrows_clockwise_24, R.drawable.ms_refresh_24),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        AppText(if (fetchingModels) "拉取中…" else "刷新列表", style = MaterialTheme.typography.labelMedium)
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    activeModels.forEach { modelId ->
                        val chipSpec = rememberAiModelNativeSpec(
                            modelId = modelId,
                            provider = config.provider,
                            endpoint = config.endpoint,
                        )
                        AppFilterChip(
                            selected = modelId == config.model,
                            enabled = !busy,
                            onClick = {
                                if (modelId == config.model) onDismiss()
                                else onSwitchModel(modelId)
                            },
                            leadingIcon = { AiProviderLogoBadge(vendor = chipSpec.vendor, size = 16.dp) },
                            label = {
                                AppText(
                                    formatAiModelChipLabel(modelId, chipSpec),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
            if (profiles.isNotEmpty()) {
                AppText(
                    text = "已配置服务商（${profiles.size}）",
                    style = MaterialTheme.typography.labelLarge,
                    color = AppContentColors.secondaryText(),
                )
                AppPreferenceGroup {
                    profiles.forEach { snap ->
                        val p = snap.profile
                        val vendor = inferAiProviderSlotVendor(p.provider, p.endpoint, p.model)
                        val slotSpec = rememberAiModelNativeSpec(
                            modelId = p.model,
                            provider = p.provider,
                            endpoint = p.endpoint,
                        )
                        val specSummary = remember(slotSpec) {
                            formatAiModelNativeInlineSummary(slotSpec, includeOutput = false, maxFeatureCount = 3)
                        }
                        val subtitle = buildString {
                            append(p.apiFormat.shortLabel)
                            append(" · ")
                            append(p.model)
                            if (specSummary.isNotEmpty()) append(" · ").append(specSummary)
                            if (snap.isActive) append(" · 当前使用")
                        }
                        AppPreference(
                            title = snap.displayName,
                            subtitle = subtitle,
                            leadingContent = {
                                AiProviderLogoBadge(vendor = vendor, size = 26.dp)
                            },
                            trailingContent = if (snap.isActive) {
                                {
                                    AppIcon(
                                        imageVector = rememberSettingsVector(R.drawable.ph_check_24, R.drawable.ms_check_24),
                                        contentDescription = "当前使用",
                                        tint = AppContentColors.accent(),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            } else null,
                            showChevron = false,
                            onClick = if (busy) null else {
                                {
                                    if (snap.isActive) onDismiss()
                                    else onSwitchProfile(snap.id)
                                }
                            },
                        )
                    }
                }
            }
            AppPreferenceGroup {
                AppPreference(
                    icon = rememberSettingsVector(R.drawable.ph_book_open_24, R.drawable.ms_list_alt_24),
                    title = stringResource(R.string.settings_ai_catalog_title),
                    subtitle = stringResource(R.string.settings_ai_catalog_entry_summary),
                    onClick = onOpenCatalog,
                )
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AssistantSkillPickerSheet(
    skills: List<AiSkill>,
    pinnedSkillId: String?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSelectSkill: (String) -> Unit,
) {
    AppModalBottomSheet(
        onDismissRequest = onDismiss,
        visible = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AppText(
                    text = "选择对话技能（Skill）",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                AppTextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    AppText(stringResource(R.string.settings_ai_action_dismiss))
                }
            }
            AppText(
                text = "固定某项 Skill 后，AI 会优先按该技能的工作流回复；再次点击可取消固定。",
                style = MaterialTheme.typography.bodySmall,
                color = AppContentColors.secondaryText(),
            )
            AppPreferenceGroup {
                skills.forEach { skill ->
                    val selected = skill.id == pinnedSkillId
                    AppPreference(
                        title = skill.name,
                        subtitle = skill.description,
                        trailingContent = if (selected) {
                            {
                                AppIcon(
                                    imageVector = rememberSettingsVector(R.drawable.ph_check_24, R.drawable.ms_check_24),
                                    contentDescription = "已固定",
                                    tint = AppContentColors.accent(),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else null,
                        showChevron = false,
                        onClick = if (busy) null else {
                            { onSelectSkill(skill.id) }
                        },
                    )
                }
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AssistantReasoningEffortSheet(
    config: SettingsAssistantModelConfig,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSelectEffort: (AiReasoningEffort) -> Unit,
) {
    val profile = remember(config.provider, config.endpoint, config.model) {
        resolveAiReasoningControlProfile(config.provider, config.endpoint, config.model)
    }
    AppModalBottomSheet(
        onDismissRequest = onDismiss,
        visible = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AppText(
                    text = "思考强度控制",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                AppTextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    AppText(stringResource(R.string.settings_ai_action_dismiss))
                }
            }
            AppText(
                text = profile.officialParamSummary,
                style = MaterialTheme.typography.bodySmall,
                color = AppContentColors.secondaryText(),
            )
            AppPreferenceGroup {
                profile.supportedEfforts.forEach { effort ->
                    val selected = config.reasoningEffort == effort
                    AppPreference(
                        title = effort.label,
                        subtitle = effort.description,
                        trailingContent = if (selected) {
                            {
                                AppIcon(
                                    imageVector = rememberSettingsVector(R.drawable.ph_check_24, R.drawable.ms_check_24),
                                    contentDescription = "当前档位",
                                    tint = AppContentColors.accent(),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else null,
                        showChevron = false,
                        onClick = if (busy) null else {
                            { onSelectEffort(effort) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantChat(
    state: SettingsAssistantUiState,
    settingsState: SettingsUiState,
    modifier: Modifier,
    onEdit: (String) -> Unit,
    onStop: () -> Unit,
    onAsk: (String, List<SettingsSearchResult>) -> Unit,
    onAskPrompt: (String, List<SettingsSearchResult>) -> Unit,
    onRetry: (AssistantTurn, List<SettingsSearchResult>, List<SettingsAssistantContextEntry>) -> Unit,
    onRegenerate: (AssistantTurn, List<SettingsSearchResult>, List<SettingsAssistantContextEntry>) -> Unit,
    onOpenRegenerateModelSheet: (AssistantTurn) -> Unit,
    onPreviewNativeSetting: (String, String?, Long?) -> Unit,
    onOpenProposedPlan: (Long, AssistantChangePlan) -> Unit,
    onOpenOrganizationPlan: (Long, PersonalOrganizationPlan) -> Unit,
    onTogglePinnedSkill: (String) -> Unit,
    onOpenSkillPicker: () -> Unit,
    onOpenPersonalContextPicker: () -> Unit,
    onOpenPersonalContextShortcut: (PersonalContextSource, String) -> Unit,
    onOpenPersonalContextPreview: () -> Unit,
    onClearPersonalContext: () -> Unit,
    onToggleEphemeralSession: () -> Unit,
    onApprovePersonalContextAuth: (Long, PersonalContextGranularity, Boolean) -> Unit,
    onCancelPersonalContextAuth: (Long) -> Unit,
    onOpenReasoningPicker: () -> Unit,
    onOpenHistorySheet: () -> Unit,
    onAttachImageUri: (Uri) -> Unit,
    onRemoveAttachedImage: (Int) -> Unit,
    onPreviewAttachedImage: (Int) -> Unit,
    onUndoPlan: () -> Unit,
    onDismissPlanFeedback: () -> Unit,
    onOpenModelSwitcher: () -> Unit,
    onOpenCatalog: () -> Unit,
    onConfigure: () -> Unit,
    onNavigate: (BiliPaiNavKey) -> Unit,
    onNavigateToVideo: AssistantVideoNavigation? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var clipboardImageHint by remember { mutableStateOf<ClipboardImageHint?>(null) }
    var dismissedClipboardTs by rememberSaveable { mutableStateOf(-1L) }
    DisposableEffect(lifecycleOwner, context) {
        val refresh: () -> Unit = {
            val hint = peekClipboardImageHint(context)
            clipboardImageHint = if (hint != null && hint.timestampMs != dismissedClipboardTs) hint else null
        }
        refresh()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val question = state.draft.trim()
    val last = state.turns.lastOrNull()
    val search = question.ifBlank { last?.question.orEmpty() }
    val foldable = rememberFoldableUnfoldEffectSupported(adaptiveInfo = LocalAppWindowAdaptiveInfo.current)
    val rawMatches = rememberSettingsSearchResults(search, foldable, maxResults = 6)
    val results = remember(rawMatches) {
        rawMatches?.filterNot { it.settingId == SETTINGS_ASSISTANT_SETTING_ID }
    }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val nearby = com.android.purebilibili.feature.nearby.LocalNearbyHandoff.current
    val configured = state.config?.isReady == true
    val typing = question.isNotEmpty()
    val hasPersonalContext = state.personalContext != null
    val canSend = configured && (typing || hasPersonalContext) && !state.generating
    val hasLocalMatches = !results.isNullOrEmpty()
    val showQuickSettingsStrip = typing && hasLocalMatches && !state.generating
    val send: () -> Unit = {
        if (canSend) {
            keyboard?.hide()
            val effectiveQuestion = question.ifBlank { state.personalContext?.source?.defaultPrompt.orEmpty() }
            if (effectiveQuestion.isNotBlank()) {
                onAsk(effectiveQuestion, results.orEmpty())
            }
        }
    }
    val sendStarterPrompt: (String) -> Unit = { prompt ->
        keyboard?.hide()
        if (configured && !state.generating) {
            scope.launch {
                val matched = withContext(Dispatchers.Default) {
                    resolveSettingsSearchResults(prompt, 6, foldable)
                        .filterNot { it.settingId == SETTINGS_ASSISTANT_SETTING_ID }
                }
                onAskPrompt(prompt, matched)
            }
        } else {
            onEdit(prompt)
        }
    }
    val openResult: (SettingsSearchResult) -> Unit = { result ->
        keyboard?.hide()
        if (result.target == SettingsSearchTarget.NEARBY_HANDOFF) {
            nearby?.openDeviceManager?.invoke()
        } else {
            openAssistantResult(result, search, onNavigate)
        }
    }
    val handleIntelligentUiAction: (Long, IntelligentUiAction) -> Unit = { turnId, action ->
        when (action) {
            is IntelligentUiAction.PreviewSetting -> {
                onPreviewNativeSetting(action.settingId, action.targetValue, turnId)
            }
            is IntelligentUiAction.OpenSetting -> {
                val targetItem = listSettingsSearchCatalog(includeFoldableUnfoldSettings = foldable)
                    .firstOrNull { it.settingId == action.settingId }
                if (targetItem != null) {
                    openResult(targetItem)
                }
            }
            is IntelligentUiAction.AskFollowup -> {
                sendStarterPrompt(action.prompt)
            }
            is IntelligentUiAction.SeekVideo -> {
                // 设置页对话无当前播放会话，忽略视频时间跳转动作。
            }
            is IntelligentUiAction.OpenVideo -> {
                keyboard?.hide()
                onNavigateToVideo?.invoke(action.bvid, 0L, "", null)
            }
            is IntelligentUiAction.OpenSpace -> {
                keyboard?.hide()
                onNavigate(BiliPaiNavKey.Space(action.mid))
            }
            is IntelligentUiAction.OpenPersonalPage -> {
                keyboard?.hide()
                val selfMid = com.android.purebilibili.core.store.TokenManager.accountIdentity.value.mid ?: 0L
                when (action.page) {
                    "history" -> onNavigate(BiliPaiNavKey.History)
                    "favorite" -> onNavigate(BiliPaiNavKey.Favorite)
                    "following" -> if (selfMid > 0L) onNavigate(BiliPaiNavKey.Following(selfMid))
                    "liked_videos" -> onNavigate(BiliPaiNavKey.LikedVideos(mid = selfMid))
                    "favorite_folder" -> {
                        val fid = action.folderId
                        if (fid != null && fid > 0L && selfMid > 0L) {
                            onNavigate(
                                BiliPaiNavKey.SeasonSeriesDetail(
                                    type = "favorite",
                                    id = fid,
                                    mid = selfMid,
                                    title = action.label,
                                )
                            )
                        }
                    }
                }
            }
        }
    }
    val retryTurn: (AssistantTurn) -> Unit = { turn ->
        if (configured && !state.generating) {
            keyboard?.hide()
            if (turn.question == search && results != null) {
                onRetry(turn, results, results.toContextEntries(settingsState))
            } else {
                scope.launch {
                    val matched = withContext(Dispatchers.Default) {
                        resolveSettingsSearchResults(turn.question, 6, foldable)
                            .filterNot { it.settingId == SETTINGS_ASSISTANT_SETTING_ID }
                    }
                    onRetry(turn, matched, matched.toContextEntries(settingsState))
                }
            }
        }
    }
    val regenerateTurn: (AssistantTurn) -> Unit = { turn ->
        if (configured && !state.generating) {
            keyboard?.hide()
            scope.launch {
                val matched = withContext(Dispatchers.Default) {
                    resolveSettingsSearchResults(turn.question, 6, foldable)
                        .filterNot { it.settingId == SETTINGS_ASSISTANT_SETTING_ID }
                }
                onRegenerate(turn, matched, matched.toContextEntries(settingsState))
            }
        }
    }
    var visibleTurn by rememberSaveable { mutableStateOf<Long?>(null) }
    LaunchedEffect(last?.id) {
        if (last != null && visibleTurn != last.id) list.scrollToItem(0)
        visibleTurn = last?.id
    }
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onAttachImageUri(uri)
    }
    val enabledSkills = remember(state.skills) { state.skills.filter { it.enabled } }
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom)),
    ) {
        AssistantChatHeaderBar(
            config = state.config,
            turns = state.turns,
            draft = state.draft,
            configuredCount = state.configuredSlots.size,
            historyCount = state.sessions.size,
            switching = state.switchingProvider,
            onClickModel = onOpenModelSwitcher,
            onClickHistory = onOpenHistorySheet,
        )
        AppLazyColumn(
            state = list,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            reverseLayout = last != null,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.Top),
        ) {
            if (last != null) {
                val reversedTurns = state.turns.asReversed()
                itemsIndexed(reversedTurns, key = { _, t -> t.id }, contentType = { _, _ -> "turn" }) { idx, turn ->
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        AssistantTurnCard(
                            turn = turn,
                            config = state.config,
                            ephemeralSession = state.ephemeralSession,
                            canRetry = configured && !state.generating,
                            canSwitchModel = configured && !state.generating &&
                                (state.configuredSlots.size > 1 || (state.config?.provider?.recommendedModels?.size ?: 0) > 1),
                            planBusy = state.planBusy,
                            onRetry = { retryTurn(turn) },
                            onRegenerate = { regenerateTurn(turn) },
                            onSwitchModelRegenerate = { onOpenRegenerateModelSheet(turn) },
                            onRestore = if (!state.generating) onEdit else null,
                            onOpenSetting = { result -> openResult(result) },
                            onPreviewNativeSetting = { settingId, targetRaw ->
                                onPreviewNativeSetting(settingId, targetRaw, turn.id)
                            },
                            onOpenProposedPlan = { plan -> onOpenProposedPlan(turn.id, plan) },
                            onOpenOrganizationPlan = { plan -> onOpenOrganizationPlan(turn.id, plan) },
                            onToggleEphemeralSession = onToggleEphemeralSession,
                            onApprovePersonalContextAuth = { granularity, previewFirst ->
                                onApprovePersonalContextAuth(turn.id, granularity, previewFirst)
                            },
                            onCancelPersonalContextAuth = { onCancelPersonalContextAuth(turn.id) },
                            onPlayVideos = { videos, replaceQueue ->
                                keyboard?.hide()
                                onNavigateToVideo?.let { openAssistantVideos(videos, replaceQueue, state.generation, it) }
                            },
                            onIntelligentUiAction = { action -> handleIntelligentUiAction(turn.id, action) },
                        )
                        if (idx > 0) {
                            HorizontalDivider(
                                color = AppSurfaceTokens.divider().copy(alpha = 0.35f),
                                thickness = 0.75.dp,
                            )
                        }
                    }
                }
            } else {
                item(key = "welcome", contentType = "welcome") {
                    AssistantEmptyWelcomeState(
                        configured = configured,
                        onPickPrompt = sendStarterPrompt,
                        onPickPersonalShortcut = { source, prompt ->
                            keyboard?.hide()
                            if (configured && !state.generating) {
                                onOpenPersonalContextShortcut(source, prompt)
                            } else {
                                onEdit(prompt)
                            }
                        },
                        onConfigure = onConfigure,
                        onOpenCatalog = onOpenCatalog,
                    )
                }
            }
        }
        if (showQuickSettingsStrip) {
            AssistantQuickSettingsStrip(
                results = results.orEmpty(),
                settingsState = settingsState,
                onOpen = openResult,
            )
        }
        state.inlineWarning?.let { warn ->
            AppText(
                text = warn,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = AppContentColors.error(),
            )
        }
        state.planFeedback?.let { feedback ->
            AssistantPlanFeedbackBanner(
                feedback = feedback,
                busy = state.planBusy,
                onUndo = onUndoPlan,
                onDismiss = onDismissPlanFeedback,
            )
        }
        if (state.loadFailed) {
            AppText(
                stringResource(R.string.settings_ai_assistant_load_error),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                color = AppContentColors.error(),
            )
        }
        val activeClipHint = clipboardImageHint
        if (activeClipHint != null && configured && !state.generating && state.attachedImages.size < 2) {
            AssistantClipboardImagePill(
                onAttach = {
                    val uri = readClipboardImageUri(context)
                    dismissedClipboardTs = activeClipHint.timestampMs
                    clipboardImageHint = null
                    if (uri != null) onAttachImageUri(uri)
                },
                onDismiss = {
                    dismissedClipboardTs = activeClipHint.timestampMs
                    clipboardImageHint = null
                },
            )
        }
        AssistantComposerCapsule(
            draft = state.draft,
            generating = state.generating,
            configured = configured,
            canSend = canSend,
            attachedImages = state.attachedImages,
            attachingImage = state.attachingImage,
            canAttachMoreImages = state.attachedImages.size < 2,
            personalContext = state.personalContext,
            loadingPersonalContext = state.loadingPersonalContext,
            ephemeralSession = state.ephemeralSession,
            reasoningEffort = state.config?.reasoningEffort ?: AiReasoningEffort.AUTO,
            hasSkills = enabledSkills.isNotEmpty(),
            pinnedSkill = state.pinnedSkill,
            onEdit = onEdit,
            onPickImage = {
                imagePicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemoveAttachedImage = onRemoveAttachedImage,
            onPreviewAttachedImage = onPreviewAttachedImage,
            onOpenPersonalContextPicker = onOpenPersonalContextPicker,
            onOpenPersonalContextPreview = onOpenPersonalContextPreview,
            onClearPersonalContext = onClearPersonalContext,
            onToggleEphemeralSession = onToggleEphemeralSession,
            onOpenReasoningPicker = onOpenReasoningPicker,
            onOpenSkillPicker = onOpenSkillPicker,
            onClearPinnedSkill = { state.pinnedSkill?.let { onTogglePinnedSkill(it.id) } },
            onSend = send,
            onStop = onStop,
            onConfigure = onConfigure,
        )
    }
}

