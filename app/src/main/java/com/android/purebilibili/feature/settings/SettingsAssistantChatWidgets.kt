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
internal fun AssistantClipboardImagePill(
    onAttach: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onAttach,
            shape = RoundedCornerShape(14.dp),
            color = AppContentColors.accent().copy(alpha = 0.12f),
            border = BorderStroke(0.75.dp, AppContentColors.accent().copy(alpha = 0.32f)),
            modifier = Modifier.heightIn(min = 36.dp),
        ) {
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppIcon(
                    imageVector = rememberSettingsVector(R.drawable.ph_image_24, R.drawable.ms_image_24),
                    contentDescription = null,
                    tint = AppContentColors.accent(),
                    modifier = Modifier.size(16.dp),
                )
                AppText(
                    text = "粘贴剪贴板截图",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = AppContentColors.accent(),
                )
                AppIcon(
                    imageVector = rememberSettingsVector(R.drawable.ph_x_24, R.drawable.ms_close_24),
                    contentDescription = "忽略剪贴板图片",
                    tint = AppContentColors.secondaryText(),
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .padding(2.dp),
                )
            }
        }
    }
}

@Composable
internal fun AssistantChatHeaderBar(
    config: SettingsAssistantModelConfig?,
    turns: List<AssistantTurn>,
    draft: String,
    configuredCount: Int,
    historyCount: Int,
    switching: Boolean,
    onClickModel: () -> Unit,
    onClickHistory: () -> Unit,
) {
    val ready = config?.isReady == true
    val vendor = remember(config?.provider, config?.endpoint, config?.model) {
        if (config != null) inferAiProviderSlotVendor(config.provider, config.endpoint, config.model) else null
    }
    val nativeSpec = if (ready && config != null) {
        rememberAiModelNativeSpec(
            modelId = config.model,
            provider = config.provider,
            endpoint = config.endpoint,
        )
    } else null
    val contextUsage = remember(turns, draft, nativeSpec?.contextWindowTokens) {
        if (nativeSpec != null && turns.isNotEmpty()) {
            estimateAssistantSessionContextUsage(
                turns = turns,
                draft = draft,
                nativeContextWindowTokens = nativeSpec.contextWindowTokens,
            )
        } else null
    }
    val specLine = remember(nativeSpec, contextUsage) {
        if (nativeSpec == null) {
            ""
        } else {
            val base = formatAiModelNativeInlineSummary(
                spec = nativeSpec,
                includeOutput = false,
                maxFeatureCount = 3,
            )
            if (contextUsage != null && contextUsage.activeHistoryTurns > 0) {
                if (nativeSpec.contextWindowLabel != null) {
                    "约 ${contextUsage.estimatedLabel}/${nativeSpec.contextWindowLabel} 上下文"
                } else {
                    "约 ${contextUsage.estimatedLabel} tokens"
                }
            } else {
                base
            }
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            onClick = onClickModel,
            enabled = !switching,
            shape = RoundedCornerShape(14.dp),
            color = AppSurfaceTokens.surfaceContainer(),
            border = BorderStroke(0.75.dp, AppSurfaceTokens.outline().copy(alpha = 0.25f)),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 42.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (ready && vendor != null) {
                    AiProviderLogoBadge(vendor = vendor, size = 20.dp)
                } else {
                    AppIcon(
                        imageVector = settingsAssistantIcon(),
                        contentDescription = null,
                        tint = AppContentColors.accent(),
                        modifier = Modifier.size(16.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f, fill = true),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    AppText(
                        text = when {
                            switching -> "切换模型中…"
                            ready && config != null -> "${config.profileName.ifBlank { config.provider.displayName() }} · ${config.model}"
                            else -> "尚未配置模型 · 点此配置"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = if (ready) AppContentColors.primaryText() else AppContentColors.accent(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!switching && ready && specLine.isNotEmpty()) {
                        AppText(
                            text = specLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = AppContentColors.secondaryText(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                AppIcon(
                    imageVector = rememberSettingsVector(R.drawable.ph_caret_down_24, R.drawable.ms_keyboard_arrow_down_24),
                    contentDescription = if (configuredCount > 1) "切换模型或服务商" else "切换模型",
                    tint = AppContentColors.secondaryText(),
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Surface(
            onClick = onClickHistory,
            shape = RoundedCornerShape(14.dp),
            color = AppSurfaceTokens.surfaceContainer(),
            border = BorderStroke(0.75.dp, AppSurfaceTokens.outline().copy(alpha = 0.22f)),
            modifier = Modifier.heightIn(min = 42.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                AppIcon(
                    imageVector = rememberSettingsVector(R.drawable.ph_clock_counter_clockwise_24, R.drawable.ms_history_24),
                    contentDescription = null,
                    tint = AppContentColors.secondaryText(),
                    modifier = Modifier.size(15.dp),
                )
                AppText(
                    text = if (historyCount > 0) "历史 $historyCount" else "历史",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppContentColors.secondaryText(),
                    maxLines = 1,
                )
            }
        }
    }
}

internal data class AssistantStarterPrompt(
    val title: String,
    val subtitle: String,
    val prompt: String,
    val phosphorIcon: Int,
    val fallbackIcon: Int,
    val personalShortcut: PersonalContextSource? = null,
)

@Composable
internal fun AssistantEmptyWelcomeState(
    configured: Boolean,
    onPickPrompt: (String) -> Unit,
    onPickPersonalShortcut: (PersonalContextSource, String) -> Unit,
    onConfigure: () -> Unit,
    onOpenCatalog: () -> Unit,
) {
    val starters = remember {
        listOf(
            AssistantStarterPrompt(
                title = "查看当前外观与播放配置",
                subtitle = "读取本机真实设置值并汇总说明",
                prompt = "查一下我现在的外观和播放设置是怎么配的",
                phosphorIcon = R.drawable.ph_sliders_24,
                fallbackIcon = R.drawable.ms_tune_24,
            ),
            AssistantStarterPrompt(
                title = "智能搜索",
                subtitle = "按发布时间、时长和热度找视频",
                prompt = "搜一下最近 7 天发布的摄影教程，每条不超过 20 分钟，按收藏量排序",
                phosphorIcon = R.drawable.ph_magnifying_glass_24,
                fallbackIcon = R.drawable.ms_search_24,
            ),
            AssistantStarterPrompt(
                title = "历史寻回",
                subtitle = "在最近看过的视频里找标题或 UP 主",
                prompt = "帮我找近 30 天看过的标题里有「教程」的视频",
                phosphorIcon = R.drawable.ph_clock_counter_clockwise_24,
                fallbackIcon = R.drawable.ms_history_24,
                personalShortcut = PersonalContextSource.WATCH_HISTORY,
            ),
            AssistantStarterPrompt(
                title = "生成播放列表",
                subtitle = "预览后再替换当前队列",
                prompt = "站内搜索适合通勤听的科普视频，排成总时长不超过 40 分钟的播放列表",
                phosphorIcon = R.drawable.ph_play_circle_24,
                fallbackIcon = R.drawable.ms_video_settings_24,
            ),
            AssistantStarterPrompt(
                title = "动态日报",
                subtitle = "审阅今天的关注动态，归纳更新重点",
                prompt = "整理今天关注的 UP 主动态日报，按作者归纳图文和视频更新",
                phosphorIcon = R.drawable.ph_book_open_24,
                fallbackIcon = R.drawable.ms_list_alt_24,
                personalShortcut = PersonalContextSource.DYNAMIC_DIGEST,
            ),
            AssistantStarterPrompt(
                title = "切到纯黑夜间并精简动画",
                subtitle = "生成可一键确认与撤销的修改方案",
                prompt = "帮我切到夜间纯黑模式并关闭列表卡片动画",
                phosphorIcon = R.drawable.ph_sparkle_24,
                fallbackIcon = R.drawable.ms_settings_suggest_24,
            ),
            AssistantStarterPrompt(
                title = "开启后台播放与画中画",
                subtitle = "组合调整多条播放与小窗选项",
                prompt = "开启后台播放并把小窗模式改成画中画",
                phosphorIcon = R.drawable.ph_play_circle_24,
                fallbackIcon = R.drawable.ms_video_settings_24,
            ),
            AssistantStarterPrompt(
                title = "通俗讲讲什么是 AV1 编码",
                subtitle = "不限话题自由对话，随时发图或追问",
                prompt = "用通俗的话讲讲什么是 AV1 视频编码",
                phosphorIcon = R.drawable.ph_book_open_24,
                fallbackIcon = R.drawable.ms_list_alt_24,
            ),
        )
    }
    val useTwoColumns = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 360 &&
        androidx.compose.ui.platform.LocalDensity.current.fontScale <= 1.2f
    val starterRows = remember(starters, useTwoColumns) {
        if (useTwoColumns) starters.chunked(2) else starters.map { listOf(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppSurfaceTokens.primaryContainer()),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = settingsAssistantIcon(),
                    contentDescription = null,
                    tint = AppSurfaceTokens.onPrimaryContainer(),
                    modifier = Modifier.size(26.dp),
                )
            }
            AppText(
                text = if (configured) "有什么我可以帮你的？" else "欢迎使用 BiliPai AI",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = AppContentColors.primaryText(),
                textAlign = TextAlign.Center,
            )
            AppText(
                text = "搜视频、找回观看历史、安排片单、读动态日报，也能看图问答和调整设置",
                style = MaterialTheme.typography.bodySmall,
                color = AppContentColors.secondaryText(),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }

        if (!configured) {
            AppContentCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = AppSurfaceTokens.surfaceContainer(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppText(
                        text = "尚未配置模型与 API Key",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    AppText(
                        text = "支持 DeepSeek、OpenAI、Claude、Gemini、OpenRouter、通义千问、智谱、Kimi、Grok、硅基流动及本地 Ollama，密钥仅保存在本机。",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppContentColors.secondaryText(),
                    )
                    AppButton(
                        onClick = onConfigure,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    ) {
                        AppText("前往配置模型")
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AppText(
                    text = if (configured) "点一下直接开聊" else "你可以这样提问",
                    style = MaterialTheme.typography.labelLarge,
                    color = AppContentColors.secondaryText(),
                )
                AppTextButton(
                    onClick = onOpenCatalog,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.heightIn(min = 36.dp),
                ) {
                    AppText(stringResource(R.string.settings_ai_catalog_title))
                }
            }
            starterRows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { starter ->
                        AssistantStarterPromptCard(
                            starter = starter,
                            compact = useTwoColumns,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val shortcut = starter.personalShortcut
                                if (shortcut != null) onPickPersonalShortcut(shortcut, starter.prompt)
                                else onPickPrompt(starter.prompt)
                            },
                        )
                    }
                    if (useTwoColumns && rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun AssistantStarterPromptCard(
    starter: AssistantStarterPrompt,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    AppContentCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = AppSurfaceTokens.surfaceContainer(),
        contentPadding = PaddingValues(horizontal = if (compact) 12.dp else 14.dp, vertical = if (compact) 10.dp else 12.dp),
        onClick = onClick,
    ) {
        if (compact) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AppSurfaceTokens.surfaceContainerHigh()),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppIcon(
                            imageVector = rememberSettingsVector(starter.phosphorIcon, starter.fallbackIcon),
                            contentDescription = null,
                            tint = AppContentColors.accent(),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    AppText(
                        text = starter.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = AppContentColors.primaryText(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                AppText(
                    text = starter.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppContentColors.secondaryText(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppSurfaceTokens.surfaceContainerHigh()),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        imageVector = rememberSettingsVector(starter.phosphorIcon, starter.fallbackIcon),
                        contentDescription = null,
                        tint = AppContentColors.accent(),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AppText(
                        text = starter.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = AppContentColors.primaryText(),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    AppText(
                        text = starter.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppContentColors.secondaryText(),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AppIcon(
                    imageVector = rememberSettingsVector(R.drawable.ph_caret_right_24, R.drawable.ms_keyboard_arrow_right_24),
                    contentDescription = null,
                    tint = AppContentColors.secondaryText(),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
internal fun AssistantQuickSettingsStrip(
    results: List<SettingsSearchResult>,
    settingsState: SettingsUiState,
    onOpen: (SettingsSearchResult) -> Unit,
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "quick_label", contentType = "label") {
            AppText(
                text = "直达设置",
                style = MaterialTheme.typography.labelSmall,
                color = AppContentColors.secondaryText(),
            )
        }
        items(results, key = { "quick_${it.settingId}" }, contentType = { "quick_setting" }) { result ->
            AssistantQuickSettingChip(
                result = result,
                settingsState = settingsState,
                onClick = { onOpen(result) },
            )
        }
    }
}

@Composable
internal fun AssistantQuickSettingChip(
    result: SettingsSearchResult,
    settingsState: SettingsUiState,
    onClick: () -> Unit,
) {
    val visual = rememberSettingsEntryVisual(result.target)
    val currentValue = rememberSettingsSearchCurrentValue(result, settingsState)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = AppSurfaceTokens.surfaceContainer(),
        border = BorderStroke(0.75.dp, AppSurfaceTokens.outline().copy(alpha = 0.22f)),
        modifier = Modifier.heightIn(min = 40.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            val iconResId = visual.iconResId
            val iconVector = visual.icon
            if (iconResId != null) {
                AppIcon(
                    painter = painterResource(id = iconResId),
                    contentDescription = null,
                    tint = visual.iconTint,
                    modifier = Modifier.size(16.dp),
                )
            } else if (iconVector != null) {
                AppIcon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = visual.iconTint,
                    modifier = Modifier.size(16.dp),
                )
            }
            AppText(
                text = result.title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = AppContentColors.primaryText(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (currentValue.isNotBlank()) {
                AppText(
                    text = "· $currentValue",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppContentColors.secondaryText(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AppIcon(
                imageVector = rememberSettingsVector(R.drawable.ph_caret_right_24, R.drawable.ms_keyboard_arrow_right_24),
                contentDescription = null,
                tint = AppContentColors.secondaryText(),
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

@Composable
internal fun AssistantAttachedImagesStrip(
    images: List<AiImageAttachment>,
    enabled: Boolean,
    onPreview: (Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(images, key = { idx, img -> "${idx}_${img.byteSize}_${img.width}" }) { index, attachment ->
            val bitmap = remember(attachment.base64Data) {
                runCatching {
                    val bytes = Base64.decode(attachment.base64Data, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }.getOrNull()
            }
            Box(modifier = Modifier.size(56.dp)) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "预览已附带图片 ${index + 1}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .border(0.75.dp, AppSurfaceTokens.outline().copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .clickable(role = Role.Image) { onPreview(index) },
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.68f))
                        .clickable(enabled = enabled, role = Role.Button, onClick = { onRemove(index) })
                        .semantics { contentDescription = "移除图片 ${index + 1}" },
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        imageVector = rememberSettingsVector(R.drawable.ph_x_24, R.drawable.ms_close_24),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun AssistantComposerCapsule(
    draft: String,
    generating: Boolean,
    configured: Boolean,
    canSend: Boolean,
    attachedImages: List<AiImageAttachment>,
    attachingImage: Boolean,
    canAttachMoreImages: Boolean,
    personalContext: PersonalContextAttachment?,
    loadingPersonalContext: Boolean,
    ephemeralSession: Boolean,
    reasoningEffort: AiReasoningEffort,
    hasSkills: Boolean,
    pinnedSkill: AiSkill?,
    onEdit: (String) -> Unit,
    onPickImage: () -> Unit,
    onRemoveAttachedImage: (Int) -> Unit,
    onPreviewAttachedImage: (Int) -> Unit,
    onOpenPersonalContextPicker: () -> Unit,
    onOpenPersonalContextPreview: () -> Unit,
    onClearPersonalContext: () -> Unit,
    onToggleEphemeralSession: () -> Unit,
    onOpenReasoningPicker: () -> Unit,
    onOpenSkillPicker: () -> Unit,
    onClearPinnedSkill: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onConfigure: () -> Unit,
) {
    val accent = AppContentColors.accent()
    val placeholder = when {
        !configured -> "先配置模型与 API Key 即可开始自由对话…"
        personalContext != null -> "直接发送将解读「${personalContext.source.title}」，或输入你想问的…"
        else -> "随便问、附带个人数据解读，或让我查改设置…"
    }

    AiChatComposerShell(
        draft = draft,
        onEditDraft = onEdit,
        placeholder = placeholder,
        enabled = true,
        canSend = canSend,
        generating = generating,
        onSend = onSend,
        onStop = onStop,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        maxLines = 5,
        imeAction = if (configured) ImeAction.Send else ImeAction.Done,
        stopLabel = stringResource(R.string.settings_ai_assistant_stop),
        headerContent = {
            AssistantPersonalContextStrip(
                attachment = personalContext,
                loading = loadingPersonalContext,
                ephemeralSession = ephemeralSession,
                enabled = !generating,
                onPreview = onOpenPersonalContextPreview,
                onClearAttachment = onClearPersonalContext,
                onToggleEphemeral = onToggleEphemeralSession,
            )
            if (attachedImages.isNotEmpty()) {
                AssistantAttachedImagesStrip(
                    images = attachedImages,
                    enabled = !generating,
                    onPreview = onPreviewAttachedImage,
                    onRemove = onRemoveAttachedImage,
                )
            }
        },
        toolbarContent = {
            if (configured) {
                AppIconButton(
                    onClick = onPickImage,
                    enabled = !generating && !attachingImage && canAttachMoreImages,
                    modifier = Modifier.size(40.dp),
                ) {
                    AppIcon(
                        imageVector = rememberSettingsVector(R.drawable.ph_image_24, R.drawable.ms_image_24),
                        contentDescription = if (attachingImage) "正在处理图片" else "添加图片",
                        tint = if (!generating && canAttachMoreImages) AppContentColors.secondaryText() else AppContentColors.disabled(),
                        modifier = Modifier.size(20.dp),
                    )
                }
                AiChatComposerPill(
                    label = personalContext?.source?.shortLabel ?: "个人数据",
                    selected = personalContext != null,
                    enabled = !generating,
                    icon = rememberSettingsVector(R.drawable.ph_user_circle_24, R.drawable.ms_person_24),
                    onClick = onOpenPersonalContextPicker,
                )
                AiChatComposerPill(
                    label = "思考·${reasoningEffort.shortLabel}",
                    selected = reasoningEffort != AiReasoningEffort.AUTO,
                    enabled = !generating,
                    icon = rememberSettingsVector(R.drawable.ph_sliders_24, R.drawable.ms_tune_24),
                    onClick = onOpenReasoningPicker,
                )
                if (hasSkills) {
                    AiChatComposerPill(
                        label = pinnedSkill?.name ?: "技能",
                        selected = pinnedSkill != null,
                        enabled = !generating,
                        icon = settingsAssistantIcon(),
                        onClick = onOpenSkillPicker,
                        trailingContent = if (pinnedSkill != null && !generating) {
                            {
                                AppIcon(
                                    imageVector = rememberSettingsVector(R.drawable.ph_x_24, R.drawable.ms_close_24),
                                    contentDescription = "取消固定技能",
                                    tint = accent,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable(role = Role.Button, onClick = onClearPinnedSkill),
                                )
                            }
                        } else null,
                    )
                }
            }
        },
        trailingAction = if (!configured) {
            {
                AppButton(
                    onClick = onConfigure,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                    modifier = Modifier.heightIn(min = 38.dp),
                ) {
                    AppText(stringResource(R.string.settings_ai_assistant_configure))
                }
            }
        } else null,
    )
}

@Composable
internal fun AssistantPlanFeedbackBanner(
    feedback: AssistantPlanFeedback,
    busy: Boolean,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
) {
    val text = feedback.rawMessage?.takeIf { it.isNotBlank() }
        ?: if (feedback.messageRes != 0) stringResource(feedback.messageRes) else ""
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (feedback.isError) {
            AppContentColors.error().copy(alpha = 0.12f)
        } else {
            AppSurfaceTokens.surfaceContainer()
        },
        border = BorderStroke(
            0.75.dp,
            if (feedback.isError) AppContentColors.error().copy(alpha = 0.3f)
            else AppSurfaceTokens.outline().copy(alpha = 0.22f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppText(
                text = text,
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodySmall,
                color = if (feedback.isError) AppContentColors.error() else AppContentColors.primaryText(),
            )
            if (feedback.canUndo) {
                AppTextButton(
                    onClick = onUndo,
                    enabled = !busy,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.heightIn(min = 40.dp),
                ) {
                    AppText(stringResource(R.string.settings_ai_action_undo))
                }
            }
            AppIconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                AppIcon(
                    imageVector = rememberSettingsVector(R.drawable.ph_x_24, R.drawable.ms_close_24),
                    contentDescription = stringResource(R.string.settings_ai_action_dismiss),
                    tint = AppContentColors.secondaryText(),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AssistantTurnCard(
    turn: AssistantTurn,
    config: SettingsAssistantModelConfig?,
    ephemeralSession: Boolean,
    canRetry: Boolean,
    canSwitchModel: Boolean,
    planBusy: Boolean,
    onRetry: () -> Unit,
    onRegenerate: () -> Unit,
    onSwitchModelRegenerate: () -> Unit,
    onRestore: ((String) -> Unit)?,
    onOpenSetting: (SettingsSearchResult) -> Unit,
    onPreviewNativeSetting: (String, String?) -> Unit,
    onOpenProposedPlan: (AssistantChangePlan) -> Unit,
    onOpenOrganizationPlan: (PersonalOrganizationPlan) -> Unit,
    onToggleEphemeralSession: () -> Unit,
    onApprovePersonalContextAuth: (PersonalContextGranularity, Boolean) -> Unit,
    onCancelPersonalContextAuth: () -> Unit,
    onPlayVideos: (List<AssistantVideo>, Boolean) -> Unit,
    onIntelligentUiAction: (IntelligentUiAction) -> Unit,
) {
    val context = LocalContext.current
    val accent = AppContentColors.accent()
    val codeBg = AppSurfaceTokens.surfaceContainerHigh()
    var copied by remember(turn.id, turn.answer) { mutableStateOf(false) }
    var showToolTrace by remember(turn.id) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(2000)
            copied = false
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            modifier = Modifier.align(Alignment.End).widthIn(max = 460.dp),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp),
            color = AppSurfaceTokens.primaryContainer(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (turn.attachedImageCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AppIcon(
                            imageVector = rememberSettingsVector(R.drawable.ph_image_24, R.drawable.ms_image_24),
                            contentDescription = null,
                            tint = AppSurfaceTokens.onPrimaryContainer().copy(alpha = 0.78f),
                            modifier = Modifier.size(14.dp),
                        )
                        AppText(
                            text = "已附带 ${turn.attachedImageCount} 张图片",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppSurfaceTokens.onPrimaryContainer().copy(alpha = 0.78f),
                        )
                    }
                }
                turn.attachedPersonalContextLabel?.takeIf { it.isNotBlank() }?.let { personalLabel ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AppIcon(
                            imageVector = rememberSettingsVector(R.drawable.ph_shield_check_24, R.drawable.ms_shield_24),
                            contentDescription = null,
                            tint = AppSurfaceTokens.onPrimaryContainer().copy(alpha = 0.82f),
                            modifier = Modifier.size(14.dp),
                        )
                        AppText(
                            text = personalLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = AppSurfaceTokens.onPrimaryContainer().copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                AppText(
                    text = turn.question,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AppSurfaceTokens.onPrimaryContainer(),
                )
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AssistantReplyHeader(turn = turn, config = config)
            if (turn.reasoning.isNotBlank()) {
                AiChatReasoningBlock(
                    reasoning = turn.reasoning,
                    isStreamingReasoning = turn.status == AssistantStatus.GENERATING && turn.answer.isEmpty(),
                    stateKey = turn.id,
                )
            }
            if (turn.toolActivities.isNotEmpty()) {
                AssistantToolTraceCard(
                    activities = turn.toolActivities,
                    expanded = showToolTrace,
                    onToggle = { showToolTrace = !showToolTrace },
                )
            }
            if (turn.answer.isNotEmpty() || turn.status == AssistantStatus.GENERATING) {
                AssistantMarkdownContent(
                    markdown = turn.answer,
                    accentColor = accent,
                    codeBgColor = codeBg,
                    isStreaming = turn.status == AssistantStatus.GENERATING && turn.answer.isNotEmpty(),
                    turnStateKey = "turn_${turn.id}",
                    planBusy = planBusy,
                    onIntelligentUiAction = onIntelligentUiAction,
                )
            }
            turn.videoCard?.let { card ->
                AssistantVideoResults(card, onPlayVideos)
            } ?: if (turn.personalVideoCardOmitted) {
                AppText(
                    text = "本轮个人明细视频卡片未写入本地历史",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppContentColors.secondaryText(),
                )
            } else Unit
            if (turn.liveWidgets.isNotEmpty()) {
                turn.liveWidgets.forEachIndexed { idx, spec ->
                    AssistantIntelligentUiCard(
                        spec = spec,
                        stateKey = "turn_${turn.id}_tool_widget_$idx",
                        planBusy = planBusy,
                        onAction = onIntelligentUiAction,
                    )
                }
            }
            if (turn.status != AssistantStatus.GENERATING) {
                val plans = turn.effectiveProposedPlans
                when {
                    plans.size > 1 -> AssistantMultiPlanSelectorCard(
                        turnId = turn.id,
                        plans = plans,
                        statusForPlan = { turn.statusForPlan(it) },
                        planBusy = planBusy,
                        onOpenPlan = onOpenProposedPlan,
                    )
                    plans.size == 1 -> {
                        val singlePlan = plans.first()
                        AssistantProposedPlanCard(
                            plan = singlePlan,
                            planStatus = turn.statusForPlan(singlePlan.planId),
                            planBusy = planBusy,
                            onOpenPlan = { onOpenProposedPlan(singlePlan) },
                        )
                    }
                }
            }
            if (turn.status != AssistantStatus.GENERATING && turn.proposedOrganizationPlan != null) {
                AssistantPersonalOrganizationPlanCard(
                    plan = turn.proposedOrganizationPlan,
                    status = turn.organizationPlanStatus,
                    busy = planBusy,
                    onOpenPlan = { onOpenOrganizationPlan(turn.proposedOrganizationPlan) },
                )
            }
            if (turn.status != AssistantStatus.GENERATING && turn.pendingPersonalContextRequest != null) {
                AssistantPersonalContextAuthCard(
                    request = turn.pendingPersonalContextRequest,
                    endpoint = config?.endpoint.orEmpty(),
                    ephemeralSession = ephemeralSession,
                    busy = planBusy || !canRetry,
                    onToggleEphemeral = onToggleEphemeralSession,
                    onApprove = onApprovePersonalContextAuth,
                    onCancel = onCancelPersonalContextAuth,
                )
            }
            if (turn.truncated) {
                AppText(
                    stringResource(R.string.settings_ai_assistant_truncated_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppContentColors.secondaryText(),
                )
            }
            if (turn.includedPluginSummary) {
                AppText(
                    stringResource(R.string.settings_ai_assistant_plugin_context_used),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppContentColors.secondaryText(),
                )
            }
            turn.errorRes?.let { AppText(stringResource(it), style = MaterialTheme.typography.bodySmall, color = AppContentColors.error()) }
            if (turn.status != AssistantStatus.GENERATING && turn.relatedActions.isNotEmpty()) {
                AssistantTurnActionsRow(
                    question = turn.question,
                    actions = turn.relatedActions,
                    hasProposedPlan = turn.proposedPlan != null,
                    planBusy = planBusy,
                    onOpenSetting = onOpenSetting,
                    onPreviewNativeSetting = onPreviewNativeSetting,
                )
            }
            if (turn.status != AssistantStatus.GENERATING) {
                val turnModelSpec = if (config != null) {
                    rememberAiModelNativeSpec(
                        modelId = turn.modelLabel.ifBlank { config.model },
                        provider = config.provider,
                        endpoint = config.endpoint,
                    )
                } else null
                turn.usage?.takeIf { it.hasAnyData }?.let { usage ->
                    AiChatUsageMetaRow(
                        usage = usage,
                        contextWindowTokens = turnModelSpec?.contextWindowTokens,
                    )
                }
            }
            AssistantTurnFooterBar(
                turn = turn,
                copied = copied,
                canRetry = canRetry,
                canSwitchModel = canSwitchModel,
                canRestore = onRestore != null,
                onCopy = {
                    if (copyAssistantAnswer(context, turn.answer)) copied = true
                },
                onRetry = onRetry,
                onRegenerate = onRegenerate,
                onSwitchModelRegenerate = onSwitchModelRegenerate,
                onRestore = { onRestore?.invoke(turn.question) },
            )
        }
    }
}

@Composable
internal fun AssistantReplyHeader(
    turn: AssistantTurn,
    config: SettingsAssistantModelConfig?,
) {
    val accent = AppContentColors.accent()
    val vendor = remember(turn.modelLabel, config?.provider, config?.endpoint, config?.model) {
        val labelModel = turn.modelLabel.substringAfter("·", "").trim()
        when {
            labelModel.isNotEmpty() -> inferAiModelVendor(labelModel, config?.provider ?: AssistantProvider.CUSTOM)
            config?.isReady == true -> inferAiProviderSlotVendor(config.provider, config.endpoint, config.model)
            else -> null
        }
    }
    val statusLabel = when {
        turn.status == AssistantStatus.GENERATING && !turn.activeToolHint.isNullOrBlank() ->
            turn.activeToolHint
        turn.status == AssistantStatus.GENERATING && turn.thinking && turn.answer.isEmpty() ->
            stringResource(R.string.settings_ai_assistant_thinking)
        turn.status == AssistantStatus.GENERATING -> stringResource(R.string.settings_ai_assistant_asking)
        turn.status == AssistantStatus.STOPPED -> stringResource(R.string.settings_ai_assistant_stopped)
        turn.status == AssistantStatus.FAILED -> stringResource(R.string.settings_ai_assistant_interrupted)
        turn.modelLabel.isNotBlank() -> turn.modelLabel
        else -> "BiliPai AI"
    }
    val statusColor = when (turn.status) {
        AssistantStatus.FAILED -> AppContentColors.error()
        AssistantStatus.STOPPED -> AppContentColors.secondaryText()
        AssistantStatus.GENERATING -> accent
        AssistantStatus.COMPLETE -> AppContentColors.primaryText()
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (vendor != null) {
            AiProviderLogoBadge(vendor = vendor, size = 20.dp)
        } else {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(AppSurfaceTokens.primaryContainer()),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = settingsAssistantIcon(),
                    contentDescription = null,
                    tint = AppSurfaceTokens.onPrimaryContainer(),
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        AppText(
            text = statusLabel,
            modifier = Modifier
                .weight(1f)
                .semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = statusColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (turn.loadedSkills.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = AppSurfaceTokens.surfaceContainerHigh(),
            ) {
                AppText(
                    text = turn.loadedSkills.joinToString("·"),
                    style = MaterialTheme.typography.labelSmall,
                    color = AppContentColors.secondaryText(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
internal fun AssistantToolTraceCard(
    activities: List<String>,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(12.dp),
        color = AppSurfaceTokens.surfaceContainer(),
        border = BorderStroke(0.75.dp, AppSurfaceTokens.outline().copy(alpha = 0.18f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppIcon(
                    imageVector = rememberSettingsVector(R.drawable.ph_sliders_24, R.drawable.ms_tune_24),
                    contentDescription = null,
                    tint = AppContentColors.secondaryText(),
                    modifier = Modifier.size(15.dp),
                )
                AppText(
                    text = "原生设置工具已核对 ${activities.size} 步",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppContentColors.secondaryText(),
                    modifier = Modifier.weight(1f),
                )
                AppIcon(
                    imageVector = if (expanded) {
                        rememberSettingsVector(R.drawable.ph_caret_up_24, R.drawable.ms_keyboard_arrow_up_24)
                    } else {
                        rememberSettingsVector(R.drawable.ph_caret_down_24, R.drawable.ms_keyboard_arrow_down_24)
                    },
                    contentDescription = if (expanded) "收起" else "展开",
                    tint = AppContentColors.secondaryText(),
                    modifier = Modifier.size(15.dp),
                )
            }
            if (expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    activities.forEach { step ->
                        AppText(
                            text = "· $step",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppContentColors.secondaryText(),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AssistantTurnFooterBar(
    turn: AssistantTurn,
    copied: Boolean,
    canRetry: Boolean,
    canSwitchModel: Boolean,
    canRestore: Boolean,
    onCopy: () -> Unit,
    onRetry: () -> Unit,
    onRegenerate: () -> Unit,
    onSwitchModelRegenerate: () -> Unit,
    onRestore: () -> Unit,
) {
    val showCopy = turn.answer.isNotEmpty() && turn.status != AssistantStatus.GENERATING
    val showRetry = canRetry && (turn.status == AssistantStatus.FAILED || turn.status == AssistantStatus.STOPPED)
    val showRegenerate = canRetry && turn.status == AssistantStatus.COMPLETE
    val showSwitchModel = canSwitchModel && turn.status != AssistantStatus.GENERATING
    val showRestore = canRestore && turn.status != AssistantStatus.GENERATING
    if (!showCopy && !showRetry && !showRegenerate && !showSwitchModel && !showRestore) return
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (showCopy) {
            AiChatMiniActionButton(
                icon = if (copied) {
                    rememberSettingsVector(R.drawable.ph_check_24, R.drawable.ms_check_24)
                } else {
                    rememberSettingsVector(R.drawable.ph_copy_24, R.drawable.ms_content_copy_24)
                },
                label = stringResource(
                    if (copied) R.string.settings_ai_assistant_copied
                    else R.string.settings_ai_assistant_copy,
                ),
                tint = if (copied) AppContentColors.accent() else AppContentColors.secondaryText(),
                onClick = onCopy,
            )
        }
        if (showRetry) {
            AiChatMiniActionButton(
                icon = rememberSettingsVector(R.drawable.ph_arrows_clockwise_24, R.drawable.ms_refresh_24),
                label = stringResource(R.string.settings_ai_assistant_retry),
                tint = AppContentColors.accent(),
                onClick = onRetry,
            )
        }
        if (showRegenerate) {
            AiChatMiniActionButton(
                icon = rememberSettingsVector(R.drawable.ph_arrows_clockwise_24, R.drawable.ms_refresh_24),
                label = "重新生成",
                tint = AppContentColors.secondaryText(),
                onClick = onRegenerate,
            )
        }
        if (showSwitchModel) {
            AiChatMiniActionButton(
                icon = rememberSettingsVector(R.drawable.ph_arrows_left_right_24, R.drawable.ms_swap_horiz_24),
                label = "换模型重答",
                tint = AppContentColors.secondaryText(),
                onClick = onSwitchModelRegenerate,
            )
        }
        if (showRestore) {
            AiChatMiniActionButton(
                icon = rememberSettingsVector(R.drawable.ph_pencil_line_24, R.drawable.ms_edit_note_24),
                label = if (turn.status == AssistantStatus.COMPLETE) "重新编辑提问" else stringResource(R.string.settings_ai_assistant_restore),
                tint = AppContentColors.secondaryText(),
                onClick = onRestore,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AssistantMultiPlanSelectorCard(
    turnId: Long,
    plans: List<AssistantChangePlan>,
    statusForPlan: (String) -> AssistantChangePlanStatus,
    planBusy: Boolean,
    onOpenPlan: (AssistantChangePlan) -> Unit,
) {
    val defaultIndex = remember(turnId, plans.size) {
        plans.indexOfFirst { it.recommended }.takeIf { it >= 0 } ?: 0
    }
    var selectedIndex by rememberSaveable(turnId, plans.size) { mutableIntStateOf(defaultIndex) }
    val safeIndex = selectedIndex.coerceIn(0, (plans.size - 1).coerceAtLeast(0))
    val activePlan = plans[safeIndex]
    val activeStatus = statusForPlan(activePlan.planId)
    val actionableCount = activePlan.actionableItems.size
    val statusBadge = when (activeStatus) {
        AssistantChangePlanStatus.PROPOSED -> if (actionableCount > 0) "待确认" else "无需变更"
        AssistantChangePlanStatus.APPLIED -> "已应用"
        AssistantChangePlanStatus.UNDONE -> "已撤销"
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AppSurfaceTokens.surfaceContainer(),
        border = BorderStroke(0.75.dp, AppSurfaceTokens.outline().copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AppText(
                    text = "可选配置方案（${plans.size} 套）",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                )
                AppText(
                    text = statusBadge,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (activeStatus == AssistantChangePlanStatus.APPLIED) AppContentColors.accent() else AppContentColors.secondaryText(),
                )
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                plans.forEachIndexed { index, plan ->
                    val chipStatus = statusForPlan(plan.planId)
                    val baseLabel = plan.title.ifBlank { "方案 ${index + 1}" }
                    val decoratedLabel = when {
                        chipStatus == AssistantChangePlanStatus.APPLIED -> "$baseLabel · 已应用"
                        plan.recommended -> "推荐 · $baseLabel"
                        else -> baseLabel
                    }
                    AppFilterChip(
                        selected = index == safeIndex,
                        onClick = { selectedIndex = index },
                        label = { AppText(decoratedLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            if (activePlan.summary.isNotBlank()) {
                AppText(
                    text = activePlan.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppContentColors.secondaryText(),
                )
            }
            AssistantProposedPlanItemsList(items = activePlan.items)
            val applyTitle = activePlan.title.ifBlank { "方案 ${safeIndex + 1}" }
            if (actionableCount > 0 && activeStatus != AssistantChangePlanStatus.APPLIED) {
                AppButton(
                    enabled = !planBusy,
                    onClick = { onOpenPlan(activePlan) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                ) {
                    AppText("确认并应用「$applyTitle」（$actionableCount 项）", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else if (activeStatus == AssistantChangePlanStatus.APPLIED) {
                AppOutlinedButton(
                    enabled = !planBusy,
                    onClick = { onOpenPlan(activePlan) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                ) {
                    AppText("查看「$applyTitle」当前差异", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
internal fun AssistantProposedPlanCard(
    plan: AssistantChangePlan,
    planStatus: AssistantChangePlanStatus,
    planBusy: Boolean,
    onOpenPlan: () -> Unit,
) {
    val actionableCount = plan.actionableItems.size
    val statusBadge = when (planStatus) {
        AssistantChangePlanStatus.PROPOSED -> if (actionableCount > 0) "待确认" else "无需变更"
        AssistantChangePlanStatus.APPLIED -> "已应用"
        AssistantChangePlanStatus.UNDONE -> "已撤销"
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AppSurfaceTokens.surfaceContainer(),
        border = BorderStroke(0.75.dp, AppSurfaceTokens.outline().copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AppText(
                    text = plan.title.ifBlank { "建议的设置变更（${plan.items.size} 项）" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                )
                AppText(
                    text = statusBadge,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (planStatus == AssistantChangePlanStatus.APPLIED) AppContentColors.accent() else AppContentColors.secondaryText(),
                )
            }
            if (plan.title.isNotBlank() && plan.summary.isNotBlank()) {
                AppText(
                    text = plan.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppContentColors.secondaryText(),
                )
            }
            AssistantProposedPlanItemsList(items = plan.items)
            if (actionableCount > 0 && planStatus != AssistantChangePlanStatus.APPLIED) {
                AppButton(
                    enabled = !planBusy,
                    onClick = onOpenPlan,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                ) {
                    AppText(
                        if (actionableCount > 1) "确认并应用 $actionableCount 项设置"
                        else "确认并应用修改"
                    )
                }
            } else if (planStatus == AssistantChangePlanStatus.APPLIED) {
                AppOutlinedButton(
                    enabled = !planBusy,
                    onClick = onOpenPlan,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                ) {
                    AppText("查看当前设置差异")
                }
            }
        }
    }
}

@Composable
internal fun AssistantProposedPlanItemsList(
    items: List<AssistantSettingChangeItem>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val valueLine = when {
                    item.unavailableReason != null -> "${item.title} · 暂不可用（${item.unavailableReason}）"
                    item.alreadyAtTarget -> "${item.title} · 已是「${item.targetDisplayValue}」"
                    else -> "${item.title}：${item.currentDisplayValue} → ${item.targetDisplayValue}"
                }
                AppText(
                    text = valueLine,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = if (item.unavailableReason != null) AppContentColors.error() else AppContentColors.primaryText(),
                )
                item.coupledHint?.let { hint ->
                    AppText(
                        text = "联动：$hint",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppContentColors.accent(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AssistantTurnActionsRow(
    question: String,
    actions: List<SettingsSearchResult>,
    hasProposedPlan: Boolean,
    planBusy: Boolean,
    onOpenSetting: (SettingsSearchResult) -> Unit,
    onPreviewNativeSetting: (String, String?) -> Unit,
) {
    val intentBool = remember(question) { detectAssistantToggleIntent(question) }
    val primaryNativeControl = remember(actions, hasProposedPlan) {
        if (hasProposedPlan) null
        else actions.firstNotNullOfOrNull { NativeSettingsAssistantRegistry.findControl(it.settingId) }
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (primaryNativeControl != null) {
            val targetRaw = if (primaryNativeControl.valueKind is NativeSettingValueKind.BooleanKind && intentBool != null) {
                intentBool.toString()
            } else {
                null
            }
            AppButton(
                enabled = !planBusy,
                onClick = { onPreviewNativeSetting(primaryNativeControl.settingId, targetRaw) },
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                AppText(
                    "修改「${primaryNativeControl.title}」",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        actions.take(3).forEach { result ->
            AppOutlinedButton(
                onClick = { onOpenSetting(result) },
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                AppText(
                    stringResource(R.string.settings_ai_action_open_fmt, result.title),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

internal fun copyAssistantAnswer(context: Context, text: String): Boolean {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    clipboard.setPrimaryClip(ClipData.newPlainText("BiliPai AI Assistant", text))
    return true
}

internal fun openAssistantResult(result: SettingsSearchResult, question: String, navigate: (BiliPaiNavKey) -> Unit) {
    if (result.settingId == SETTINGS_ASSISTANT_SETTING_ID) return
    val target = resolveSettingsSearchNavigation(result) ?: return
    if (result.settingId == PROCESS_MEMORY_SETTING_ID) SettingsSearchFocusController.clear()
    else SettingsSearchFocusController.submit(
        result.target, result.focusId, result.settingId.takeUnless { it.startsWith("legacy.") }, query = question,
    )
    navigate(target)
}
