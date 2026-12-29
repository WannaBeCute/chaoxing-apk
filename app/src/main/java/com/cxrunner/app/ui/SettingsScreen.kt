package com.cxrunner.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cxrunner.app.data.AppConfig
import com.cxrunner.app.data.AppFiles
import com.cxrunner.app.data.AppSettings
import com.cxrunner.app.data.CourseItem
import com.cxrunner.app.data.InputRequest
import com.cxrunner.app.data.LOG_FONT_SIZE_MAX
import com.cxrunner.app.data.LOG_FONT_SIZE_MIN
import com.cxrunner.app.data.NOTIFY_PROVIDERS
import com.cxrunner.app.data.RunMode
import com.cxrunner.app.data.TIKU_PROVIDERS
import com.cxrunner.app.data.UpdateCheckResult
import com.cxrunner.app.data.UpdateManager
import com.cxrunner.app.data.UpdateSource
import com.cxrunner.app.data.parseConfigIni
import com.cxrunner.app.data.renderConfigIni
import com.cxrunner.app.ui.components.ActionButton
import com.cxrunner.app.ui.theme.ThemeMode
import com.cxrunner.app.ui.components.CollapsibleGroupHeader
import com.cxrunner.app.ui.components.ConfirmDialog
import com.cxrunner.app.ui.components.DangerButton
import com.cxrunner.app.ui.components.DropdownItem
import com.cxrunner.app.ui.components.InputPromptDialog
import com.cxrunner.app.ui.components.MonoText
import com.cxrunner.app.ui.components.MultiSelectChips
import com.cxrunner.app.ui.components.SectionCard
import com.cxrunner.app.ui.components.SliderItem
import com.cxrunner.app.ui.components.StepperItem
import com.cxrunner.app.ui.components.SwitchItem
import com.cxrunner.app.ui.components.TextEditorDialog
import com.cxrunner.app.ui.components.TextFieldItem
import com.cxrunner.app.ui.components.TimeStepperItem
import com.cxrunner.app.ui.components.UiStyleSelector
import com.cxrunner.app.ui.components.UpdateAvailableDialog
import com.cxrunner.app.ui.components.UpdateFailedDialog
import com.cxrunner.app.ui.components.UpdateSourceDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
    onToast: (String) -> Unit,
    onEditCookies: () -> Unit,
    tikuExpanded: Boolean = false,
    onFactoryReset: () -> Unit = {},
) {
    val config = settings.config
    val schedule = settings.schedule

    fun update(mutator: AppConfig.() -> Unit) {
        val next = config.copy().apply(mutator)
        onChange(settings.copy(config = next))
    }

    var showPreview by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var showFactoryReset by remember { mutableStateOf(false) }
    var showCoursePicker by remember { mutableStateOf(false) }
    var cachedCourses by remember { mutableStateOf(loadCachedCourses()) }

    // ---------------- 检查更新 ----------------
    var checking by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var showSourcePicker by remember { mutableStateOf(false) }
    // 「不再提醒」的开关：读的是 UpdateManager 的持久化状态
    var muteUpdate by remember { mutableStateOf(UpdateManager.isMuted()) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    fun runCheck() {
        if (checking) return
        checking = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                UpdateManager.checkIfDue(UpdateManager.currentVersionLabel, force = true)
            }
            checking = false
            updateResult = result
            if (result is UpdateCheckResult.UpToDate) {
                onToast("已是最新版本（${result.latest}）")
            }
        }
    }

    // 「配置文件参数」收纳栏：默认收起；切到「按配置文件运行」时自动展开。
    // 从主页「大模型配置」卡片跳进来时（tikuExpanded）也直接展开。
    var configGroupExpanded by remember { mutableStateOf(tikuExpanded) }
    LaunchedEffect(settings.runMode) {
        if (settings.runMode == RunMode.CONFIG) configGroupExpanded = true
    }
    LaunchedEffect(tikuExpanded) {
        if (tikuExpanded) configGroupExpanded = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // 避让状态栏 / 刘海 / 导航栏 / 键盘
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // 顶部栏
        // 注意：IconButton / Text 默认取 LocalContentColor，这里外层只有 Column +
        // background，没有 Surface 提供内容色，不显式指定的话黑色主题下图标会是纯黑（看不见）。
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.onBackground,
                ),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
            }
            Text(
                "设置",
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    val ini = renderConfigIni(AppFiles.readTemplate(AppFiles.context), config)
                    AppFiles.configFile.writeText(ini)
                    onToast("已生成 ${AppFiles.configFile.name}")
                },
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.onBackground,
                ),
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = "生成配置文件")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            // ---------------- 界面 / 运行 ----------------
            SectionCard(title = "界面与运行", subtitle = "主题、日志字号、运行模式") {
                DropdownItem(
                    label = "UI 主题",
                    options = ThemeMode.entries.map { it.label },
                    selected = settings.themeMode.label,
                    onSelect = { label ->
                        val mode = ThemeMode.entries.first { it.label == label }
                        onChange(settings.copy(themeMode = mode))
                    },
                )
                UiStyleSelector(
                    selected = settings.uiStyle,
                    onSelect = { onChange(settings.copy(uiStyle = it)) },
                )
                StepperItem(
                    label = "日志字号",
                    value = settings.fontSize,
                    range = LOG_FONT_SIZE_MIN..LOG_FONT_SIZE_MAX,
                    onValueChange = { onChange(settings.copy(fontSize = it)) },
                )
                DropdownItem(
                    label = "运行模式",
                    options = RunMode.entries.map { it.label },
                    selected = settings.runMode.label,
                    onSelect = { label ->
                        val mode = RunMode.entries.first { it.label == label }
                        onChange(settings.copy(runMode = mode))
                    },
                    desc = "直接运行则每次运行都要填写账号和密码；按配置文件运行则直接按照当前设置里的配置参数运行",
                )
            }

            // ---------------- 定时启动 ----------------
            // 只对「按配置文件运行」有意义：直接运行每次都要现填账号密码，
            // 定时触发时没人输入，脚本会一直卡在输入框上。
            if (settings.runMode == RunMode.CONFIG) {
                SectionCard(
                    title = "定时启动",
                    subtitle = "到点自动开始刷课（仅「按配置文件运行」模式下有效）",
                ) {
                    SwitchItem(
                        label = "启用定时启动",
                        desc = if (schedule.enabled) {
                            "每天 ${schedule.startText} — ${schedule.endText} 自动运行"
                        } else {
                            "关闭时不会自动运行脚本"
                        },
                        checked = schedule.enabled,
                        onCheckedChange = { enabled ->
                            onChange(
                                settings.copy(
                                    schedule = schedule.copy(enabled = enabled),
                                    // 重新开启时清零「空课程列表」提示，让它下次进主页再提醒一次；
                                    // 关闭时清零则是为了下次开启时状态干净。
                                    scheduleEmptyNoticeAck = false,
                                )
                            )
                            onToast(if (enabled) "已开启定时启动" else "已关闭定时启动")
                        },
                    )
                    if (schedule.enabled) {
                        TimeStepperItem(
                            label = "开始时间",
                            minuteOfDay = schedule.startMinute,
                            onValueChange = { m ->
                                onChange(settings.copy(schedule = schedule.copy(startMinute = m.coerceIn(0, 1439))))
                            },
                        )
                        TimeStepperItem(
                            label = "结束时间",
                            minuteOfDay = schedule.endMinute,
                            allow24 = true,
                            onValueChange = { m ->
                                onChange(settings.copy(schedule = schedule.copy(endMinute = m.coerceIn(1, 1440))))
                            },
                        )
                        MonoText(
                            "生效时段：${schedule.startText} — ${schedule.endText}" +
                                    if (schedule.spansNextDay) "（跨天）" else ""
                        )
                        MonoText("提示：定时启动需要「精确闹钟」与「开机自启」权限")
                    }
                }
            }

            // ---------------- 配置文件参数（收纳栏） ----------------
            // 账号区 / 课程区 / 行为区 / 题库区 / 通知区 / 配置文件参数 这些设置
            // 只有「按配置文件运行」时才会被读取（直接运行只透传倍速/并发/重试等少数参数），
            // 所以统一收进一个可折叠的收纳栏，默认收起，切到该模式时自动展开。
            CollapsibleGroupHeader(
                title = "配置文件参数",
                subtitle = if (configGroupExpanded) {
                    "仅在「按配置文件运行」模式下生效 · 点击收起"
                } else {
                    "仅在「按配置文件运行」模式下生效 · 点击展开"
                },
                expanded = configGroupExpanded,
                onToggle = { configGroupExpanded = !configGroupExpanded },
            )

            if (configGroupExpanded) {

            // ---------------- 账号区 ----------------
            SectionCard(title = "账号区", subtitle = "[common] 登录方式") {
                SwitchItem(
                    label = "使用 Cookie 登录",
                    desc = "跳过账号密码，直接读取 cookies.txt 登录",
                    checked = config.useCookies,
                    onCheckedChange = { update { useCookies = it } },
                )
                if (!config.useCookies) {
                    TextFieldItem(
                        label = "手机号",
                        value = config.username,
                        onValueChange = { update { username = it } },
                        placeholder = "请输入手机号",
                    )
                    TextFieldItem(
                        label = "密码",
                        value = config.password,
                        onValueChange = { update { password = it } },
                        password = true,
                        placeholder = "请输入密码",
                    )
                    MonoText("注意：要先让本程序成功登录一次，下次使用才能直接用Cookie进行登录")
                } else {
                    ActionButton(text = "编辑 cookies.txt", onClick = onEditCookies, modifier = Modifier.fillMaxWidth())
                    MonoText("路径：${AppFiles.cookiesFile.absolutePath}")
                }
            }

            // ---------------- 课程区 ----------------
            SectionCard(title = "课程区", subtitle = "[common] 课程与播放") {
                TextFieldItem(
                    label = "课程 ID 列表（逗号分隔）",
                    value = config.courseList,
                    onValueChange = { update { courseList = it } },
                    desc = "留空表示运行时再选择 / 全部课程",
                    mono = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionButton(
                        text = if (cachedCourses.isEmpty()) "选择课程（需先运行一次）" else "选择课程（${cachedCourses.size}）",
                        onClick = {
                            cachedCourses = loadCachedCourses()
                            if (cachedCourses.isEmpty()) onToast("暂无缓存课程，先运行一次脚本即可缓存")
                            else showCoursePicker = true
                        },
                        icon = Icons.Filled.School,
                        enabled = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                SliderItem(
                    label = "播放倍速",
                    value = config.speed,
                    range = 1.0f..2.0f,
                    steps = 9,
                    onValueChange = { update { speed = it } },
                    format = { "%.1fx".format(it) },
                )
                StepperItem(
                    label = "同时进行章节数 (jobs)",
                    value = config.jobs,
                    range = 1..16,
                    onValueChange = { update { jobs = it } },
                )
            }

            // ---------------- 行为区 ----------------
            SectionCard(title = "行为区", subtitle = "[common] 刷课行为") {
                DropdownItem(
                    label = "关闭任务点行为",
                    options = listOf("retry", "continue"),
                    selected = config.notopenAction,
                    onSelect = { update { notopenAction = it } },
                    desc = "retry=重试，continue=继续",
                )
                TextFieldItem(
                    label = "重试等待时间（秒）",
                    value = config.retryInterval.toString(),
                    onValueChange = { update { retryInterval = it.toFloatOrNull() ?: retryInterval } },
                    mono = true,
                )
                SwitchItem(
                    label = "提交答题",
                    desc = "关闭则只保存搜到的答案不提交",
                    checked = config.submit,
                    onCheckedChange = { update { submit = it } },
                )
                SliderItem(
                    label = "最低题库覆盖率",
                    value = config.coverRate,
                    range = 0.0f..1.0f,
                    steps = 19,
                    onValueChange = { update { coverRate = it } },
                    format = { "%.2f".format(it) },
                )
                SwitchItem(
                    label = "增加章节学习次数",
                    checked = config.addLearningCount,
                    onCheckedChange = { update { addLearningCount = it } },
                )
                if (config.addLearningCount) {
                    StepperItem(
                        label = "目标总次数",
                        value = config.targetCount,
                        range = 1..1000,
                        onValueChange = { update { targetCount = it } },
                    )
                }
                StepperItem(
                    label = "章节检测最大重做次数",
                    value = config.workMaxRetries,
                    range = 0..10,
                    onValueChange = { update { workMaxRetries = it } },
                )
            }

            // ---------------- 题库区 ----------------
            SectionCard(
                title = "题库区",
                subtitle = "[tiku] 题库与答题",
                collapsible = true,
                initiallyExpanded = tikuExpanded,
            ) {
                MultiSelectChips(
                    label = "provider（多选，按选择顺序回退）",
                    options = TIKU_PROVIDERS,
                    selected = config.tikuProvider,
                    onToggle = { name ->
                        update {
                            val list = tikuProvider.toMutableList()
                            if (list.contains(name)) list.remove(name) else list.add(name)
                            tikuProvider = list
                        }
                    },
                )

                if (config.tikuProvider.contains("TikuYanxi") || config.tikuProvider.contains("TikuLike")) {
                    TextFieldItem(
                        label = "tokens（言溪 / LIKE，逗号分隔）",
                        value = config.tokens,
                        onValueChange = { update { tokens = it } },
                        mono = true,
                        singleLine = false,
                    )
                }
                if (config.tikuProvider.contains("TikuLike")) {
                    SwitchItem("likeapi_search 联网搜索", checked = config.likeapiSearch, onCheckedChange = { update { likeapiSearch = it } })
                    SwitchItem("likeapi_vision 视觉识别", checked = config.likeapiVision, onCheckedChange = { update { likeapiVision = it } })
                    TextFieldItem("likeapi_model", value = config.likeapiModel, onValueChange = { update { likeapiModel = it } }, mono = true)
                    SwitchItem("likeapi_retry 自动重试", checked = config.likeapiRetry, onCheckedChange = { update { likeapiRetry = it } })
                    StepperItem("likeapi_retry_times", value = config.likeapiRetryTimes, range = 0..10, onValueChange = { update { likeapiRetryTimes = it } })
                }
                if (config.tikuProvider.contains("TikuAdapter")) {
                    TextFieldItem("TikuAdapter url", value = config.tikuUrl, onValueChange = { update { tikuUrl = it } }, mono = true)
                }
                if (config.tikuProvider.contains("AI")) {
                    TextFieldItem("endpoint", value = config.endpoint, onValueChange = { update { endpoint = it } }, mono = true, placeholder = "https://example.com/v1")
                    TextFieldItem("key", value = config.key, onValueChange = { update { key = it } }, mono = true, password = true)
                    TextFieldItem("model", value = config.model, onValueChange = { update { model = it } }, mono = true)
                    StepperItem("min_interval_seconds", value = config.minIntervalSeconds, range = 0..60, onValueChange = { update { minIntervalSeconds = it } })
                    TextFieldItem("http_proxy", value = config.httpProxy, onValueChange = { update { httpProxy = it } }, mono = true, placeholder = "http://example.com")
                }
                if (config.tikuProvider.contains("SiliconFlow")) {
                    TextFieldItem("siliconflow_key", value = config.siliconflowKey, onValueChange = { update { siliconflowKey = it } }, mono = true, password = true)
                    TextFieldItem("siliconflow_model", value = config.siliconflowModel, onValueChange = { update { siliconflowModel = it } }, mono = true)
                    TextFieldItem("siliconflow_endpoint", value = config.siliconflowEndpoint, onValueChange = { update { siliconflowEndpoint = it } }, mono = true)
                }
                if (config.tikuProvider.contains("TikuGo")) {
                    TextFieldItem("go_authorization", value = config.goAuthorization, onValueChange = { update { goAuthorization = it } }, mono = true)
                    TextFieldItem("go_min_interval", value = config.goMinInterval.toString(), onValueChange = { update { goMinInterval = it.toFloatOrNull() ?: goMinInterval } }, mono = true)
                    StepperItem("go_retry_times", value = config.goRetryTimes, range = 0..10, onValueChange = { update { goRetryTimes = it } })
                    TextFieldItem("go_retry_backoff", value = config.goRetryBackoff.toString(), onValueChange = { update { goRetryBackoff = it.toFloatOrNull() ?: goRetryBackoff } }, mono = true)
                }
                if (config.tikuProvider.contains("TikuManual")) {
                    DropdownItem(
                        label = "manual_mode_default",
                        options = listOf("batch", "single"),
                        selected = config.manualModeDefault,
                        onSelect = { update { manualModeDefault = it } },
                        desc = "batch=一次性输入全部，single=一题一输入",
                    )
                    TextFieldItem(
                        "manual_mode_separator",
                        value = config.manualModeSeparator,
                        onValueChange = { update { manualModeSeparator = it } },
                        mono = true,
                    )
                }

                SwitchItem(
                    label = "check_llm_connection",
                    desc = "启动时检查大模型连接（AI / SiliconFlow 生效）",
                    checked = config.checkLlmConnection,
                    onCheckedChange = { update { checkLlmConnection = it } },
                )
                TextFieldItem(
                    label = "delay（搜索题目间隔秒）",
                    value = config.delay.toString(),
                    onValueChange = { update { delay = it.toFloatOrNull() ?: delay } },
                    mono = true,
                )
                TextFieldItem("true_list", value = config.trueList, onValueChange = { update { trueList = it } }, mono = true)
                TextFieldItem("false_list", value = config.falseList, onValueChange = { update { falseList = it } }, mono = true)
            }

            // ---------------- 通知区 ----------------
            SectionCard(
                title = "通知区",
                subtitle = "[notification] 外部推送",
                collapsible = true,
                initiallyExpanded = false,
            ) {
                DropdownItem(
                    label = "provider",
                    options = NOTIFY_PROVIDERS,
                    selected = config.notifyProvider,
                    onSelect = { update { notifyProvider = it } },
                )
                TextFieldItem(
                    label = "url",
                    value = config.notifyUrl,
                    onValueChange = { update { notifyUrl = it } },
                    mono = true,
                    singleLine = false,
                    desc = "Server酱 / Qmsg / Bark / Telegram 的推送地址",
                )
                if (config.notifyProvider == "Telegram") {
                    TextFieldItem("tg_chat_id", value = config.tgChatId, onValueChange = { update { tgChatId = it } }, mono = true)
                }
            }

            // ---------------- 配置文件 ----------------
            SectionCard(title = "配置文件", subtitle = "可预览当前配置文件。若配置文件发生错误，可点击恢复默认重新配置") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ActionButton(
                        text = "预览文本",
                        onClick = { showPreview = true },
                        modifier = Modifier.weight(1f),
                    )
                    ActionButton(
                        text = "恢复默认",
                        onClick = { showReset = true },
                        modifier = Modifier.weight(1f),
                    )
                }
                MonoText("生成路径：${AppFiles.configFile.absolutePath}")
            }

            } // end of if (configGroupExpanded)

            // ---------------- 检查更新 ----------------
            SectionCard(
                title = "检查更新",
                subtitle = "当前版本 ${UpdateManager.currentVersionLabel.ifBlank { "未知" }}",
            ) {
                ActionButton(
                    text = if (checking) "正在检查…" else "检查更新",
                    onClick = { runCheck() },
                    enabled = !checking,
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Filled.Refresh,
                )
                Spacer(Modifier.height(6.dp))
                MonoText("自动检查更新：每天一次，发现新版本时启动 APP 会提醒")
                Spacer(Modifier.height(4.dp))
                SwitchItem(
                    label = "接收更新提醒",
                    desc = "关闭后不再自动弹窗提醒，可随时在这里重新打开",
                    checked = !muteUpdate,
                    onCheckedChange = { enabled ->
                        muteUpdate = !enabled
                        UpdateManager.setMuted(!enabled)
                        onToast(if (enabled) "已开启更新提醒" else "已关闭更新提醒")
                    },
                )
            }

            // ---------------- 危险区 ----------------
            SectionCard(
                title = "恢复出厂设置",
                subtitle = "清空全部设置、日志与运行产物，回到首次安装状态",
            ) {
                DangerButton(
                    text = "恢复出厂设置",
                    onClick = { showFactoryReset = true },
                    modifier = Modifier.fillMaxWidth(),
                )
                MonoText("将清除所有设置项、运行日志、config.ini、cookies.txt、课程缓存、交互临时文件")
            }
        }
    }

    if (showPreview) {
        TextEditorDialog(
            title = "config.ini 预览 / 编辑",
            initialText = renderConfigIni(AppFiles.readTemplate(AppFiles.context), config),
            onDismiss = { showPreview = false },
            onSave = { text ->
                val parsed = parseConfigIni(text)
                if (parsed.isEmpty()) {
                    onToast("未能解析配置内容，已放弃保存")
                } else {
                    update { applyIniValues(parsed) }
                    onToast("已按文本更新配置")
                }
                showPreview = false
            },
        )
    }

    if (showReset) {
        ConfirmDialog(
            title = "恢复默认配置",
            message = "将把「配置文件参数」全部恢复为模板默认值，账号密码也会被重置。是否继续？",
            confirmText = "恢复",
            onConfirm = {
                onChange(settings.copy(config = AppConfig.defaults()))
                showReset = false
                onToast("已恢复默认配置")
            },
            onDismiss = { showReset = false },
        )
    }

    if (showFactoryReset) {
        ConfirmDialog(
            title = "⚠ 恢复出厂设置",
            message = "此操作不可撤销！\n\n将会清除：\n• 全部设置项（主题、账号、课程、行为、题库、通知）\n" +
                "• 运行日志 chaoxing.log / run.log\n" +
                "• 生成的 config.ini\n" +
                "• cookies.txt\n" +
                "• 课程缓存与交互临时文件\n\n" +
                "APP 将回到首次安装后的初始状态，是否继续？",
            confirmText = "确认清除",
            onConfirm = {
                showFactoryReset = false
                onFactoryReset()
            },
            onDismiss = { showFactoryReset = false },
        )
    }

    if (showCoursePicker && cachedCourses.isNotEmpty()) {
        InputPromptDialog(
            request = InputRequest(
                id = -1,
                kind = "courses",
                prompt = "选择要写入配置文件的课程（留空=全部课程）",
                courses = cachedCourses,
            ),
            onSubmit = { value ->
                update { courseList = value }
                showCoursePicker = false
                onToast("已选择 ${value.split(",").count { it.isNotBlank() }} 门课程")
            },
            onCancel = { showCoursePicker = false },
        )
    }

    // ---------------- 更新相关弹窗 ----------------
    when (val r = updateResult) {
        is UpdateCheckResult.Available -> {
            if (!showSourcePicker) {
                UpdateAvailableDialog(
                    currentVersion = r.current,
                    latestVersion = r.latest,
                    notes = r.notes,
                    // 手动检查时不提供「不再提醒」，避免误触就永久静音
                    canMute = false,
                    onOpenSourcePicker = {
                        UpdateManager.markNotified(r.latest)
                        showSourcePicker = true
                    },
                    onMuteAndClose = {
                        UpdateManager.setMuted(true)
                        muteUpdate = true
                        updateResult = null
                    },
                    onClose = { updateResult = null },
                )
            } else {
                UpdateSourceDialog(
                    githubUrl = r.githubUrl,
                    lanzou = r.lanzou,
                    onOpen = { source ->
                        runCatching { uriHandler.openUri(source.url) }
                            .onFailure { onToast("无法打开浏览器：${it.message}") }
                        showSourcePicker = false
                        updateResult = null
                    },
                    onDismiss = {
                        showSourcePicker = false
                        updateResult = null
                    },
                )
            }
        }

        is UpdateCheckResult.Failed -> {
            UpdateFailedDialog(
                reason = r.reason,
                repoUrl = UpdateManager.REPO_URL,
                onOpenRepo = {
                    runCatching { uriHandler.openUri(UpdateManager.REPO_URL + "/releases") }
                        .onFailure { onToast("无法打开浏览器：${it.message}") }
                },
                onDismiss = { updateResult = null },
            )
        }

        else -> Unit
    }
}

private fun loadCachedCourses(): List<CourseItem> {
    return try {
        val file = AppFiles.coursesCacheFile
        if (!file.exists()) return emptyList()
        val arr = JSONArray(file.readText())
        val list = mutableListOf<CourseItem>()
        for (i in 0 until arr.length()) {
            val o: JSONObject = arr.optJSONObject(i) ?: continue
            list.add(
                CourseItem(
                    id = o.optString("id"),
                    clazzId = o.optString("clazzId"),
                    title = o.optString("title"),
                )
            )
        }
        list
    } catch (e: Exception) {
        emptyList()
    }
}
