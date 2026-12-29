package com.cxrunner.app.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch as MaterialSwitch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import com.cxrunner.app.ui.theme.LocalUiStyle
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import com.cxrunner.app.ui.theme.UiStyle
import kotlin.math.roundToInt

/**
 * 终端风格日志窗口：右侧带可拖动的滚动条与工具栏。
 *
 * 入参是**按行切好的日志列表**（增量追加，主线程只做列表更新）。
 * ANSI 颜色解析下沉到每个可见行的 item 里（remember(line) 缓存）：
 * LazyColumn 只组合可见行，所以解析成本与日志总量无关——
 * 旧实现把整份文本 split + 全量解析放在重组里，日志一大 UI 就冻住。
 */
@Composable
fun LogConsole(
    lines: List<String>,
    fontSize: Int,
    autoRefresh: Boolean,
    onAutoRefreshChange: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onClear: () -> Unit,
    onExport: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    // 横向滚动状态：内容宽度超过窗口时才会出现底部滚动条
    val hState = rememberScrollState()
    val miuixStyle = LocalUiStyle.current == UiStyle.MIUIX
    val shape = RoundedCornerShape(if (miuixStyle) 16.dp else 10.dp)

    // 日志里的 ANSI 颜色码在渲染时解析成 SpanStyle，控制字符一并清掉。
    val palette = rememberAnsiPalette()
    val fallbackColor = if (lines.isEmpty()) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = modifier.then(
            if (miuixStyle) {
                Modifier
                    .squircleClip(16.dp)
                    .squircleBackground(MaterialTheme.colorScheme.surface, 16.dp)
            } else {
                Modifier
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), shape)
            }
        ),
    ) {
        // 顶部：标题 + 自动刷新
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "运行日志",
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text("自动刷新", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (miuixStyle) {
                MiuixSwitch(
                    checked = autoRefresh,
                    onCheckedChange = onAutoRefreshChange,
                    modifier = Modifier.padding(start = 6.dp),
                )
            } else {
                MaterialSwitch(
                    checked = autoRefresh,
                    onCheckedChange = onAutoRefreshChange,
                    colors = appSwitchColors(),
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }

        Row(modifier = Modifier.fillMaxSize()) {
            // 日志正文
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
            ) {
                if (lines.isEmpty()) {
                    Text(
                        "（暂无日志，点击「开始运行」启动脚本）",
                        fontSize = fontSize.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    SelectionContainer {
                        LazyColumn(
                            state = listState,
                            // 横向滚动：长行（堆栈、URL）不折行，超出窗口宽度后可左右拖动。
                            // 放在 LazyColumn 外层，子项才会以"内容宽度"参与测量。
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalScroll(hState),
                            // 底部留白，避免最后一行被横向滚动条压住
                            contentPadding = PaddingValues(bottom = 10.dp),
                        ) {
                            itemsIndexed(lines) { _, line ->
                                // ANSI 解析只在某行真正被组合（滚到可见）时执行一次并缓存，
                                // 2000 行的日志滚得多快都不会卡。
                                val rendered = remember(line) {
                                    if (line.isEmpty()) AnnotatedString("")
                                    else ansiToAnnotatedString(line, palette, fallbackColor)
                                }
                                Text(
                                    text = rendered,
                                    fontSize = fontSize.sp,
                                    lineHeight = (fontSize + 4).sp,
                                    fontFamily = FontFamily.Monospace,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
                // 右侧可拖动滚动条（自绘，避免依赖版本差异较大的 Scrollbar API）
                SimpleVerticalScrollbar(
                    state = listState,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(vertical = 2.dp),
                )
                // 底部横向滚动条：只有内容比窗口宽时才出现
                if (hState.maxValue > 0) {
                    SimpleHorizontalScrollbar(
                        state = hState,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 2.dp, bottom = 1.dp),
                    )
                }
            }

            // 右侧工具栏
            // IconButton 取的是 LocalContentColor，而这里外层只有 Column + background，
            // 没有 Surface 提供内容色，不显式指定的话黑色主题下图标会是纯黑（看不见）。
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurface
            ) {
                Column(
                    modifier = Modifier
                        .width(40.dp)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(onClick = onExport, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.Download, contentDescription = "导出", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onClear, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.Delete, contentDescription = "清除", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onRefresh, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.Refresh, contentDescription = "刷新", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onZoomIn, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.ZoomIn, contentDescription = "放大", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onZoomOut, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.ZoomOut, contentDescription = "放小", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    // 新日志到来时自动滚动到底部。
    // 只在用户本来就贴着底部时才跟随，向上翻阅历史时不要把人强行拽回底部。
    // LaunchedEffect 的 key 里带上首行内容：行数到达上限后"追加 + 截头"时
    // size 可能不变，只按 size 判断会漏掉这次滚动。
    val atBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= info.totalItemsCount - 2
        }
    }
    LaunchedEffect(lines.size, lines.firstOrNull()) {
        if (atBottom && lines.isNotEmpty()) {
            listState.scrollToItem(lines.lastIndex)
        }
    }
}

/**
 * 极简纵向滚动条。
 *
 * 交互：**点哪儿跳哪儿**，按住可以自由拖动（滑块中心跟随手指），
 * 拖动时滑块高亮。为了让"可以点击"这件事可见，轨道画了一条非常淡的底线。
 *
 * 用 LazyListState 而不是 ScrollState：滚动位置用"首个可见行 / 总行数"
 * 表示，拖动时按比例换算成目标行号。
 */
@Composable
private fun SimpleVerticalScrollbar(
    state: LazyListState,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    val idleColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val activeColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(ScrollbarTouchWidth)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        dragging = true
                        val trackPx = size.height.toFloat().coerceAtLeast(1f)

                        fun jumpTo(y: Float) {
                            val total = state.layoutInfo.totalItemsCount
                            if (total <= 0) return
                            val visibleCount = state.layoutInfo.visibleItemsInfo.size
                            val ratio0 = if (total > 0) {
                                (visibleCount.toFloat() / total).coerceIn(0.08f, 1f)
                            } else 1f
                            val thumb = trackPx * ratio0
                            val maxOffset = (trackPx * (1f - ratio0)).coerceAtLeast(1f)
                            val ratio = ((y - thumb / 2f) / maxOffset).coerceIn(0f, 1f)
                            val target = (ratio * (total - 1)).toInt().coerceIn(0, total - 1)
                            scope.launch { state.scrollToItem(target) }
                        }

                        jumpTo(down.position.y)
                        down.consume()

                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) break
                            jumpTo(change.position.y)
                            change.consume()
                        }
                        dragging = false
                    }
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        val density = LocalDensity.current
        val trackPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val total = state.layoutInfo.totalItemsCount
        val visible = state.layoutInfo.visibleItemsInfo.size
        // 滑块高度 = 可见占比；至少留 30px，保证内容少时也能点到
        val thumbRatio = if (total > 0) (visible.toFloat() / total).coerceIn(0.08f, 1f) else 1f
        val thumbPx = (trackPx * thumbRatio).coerceIn(30f, trackPx)
        val progress = if (total > 1) {
            state.firstVisibleItemIndex.toFloat() / (total - 1)
        } else 0f
        val offsetPx = (progress * (trackPx - thumbPx)).coerceIn(0f, (trackPx - thumbPx).coerceAtLeast(0f))

        // 极淡的轨道底线，提示这里可以点
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(1.dp))
                .background(trackColor),
        )
        Box(
            modifier = Modifier
                .width(8.dp)
                .height(with(density) { thumbPx.toDp() })
                .offset { IntOffset(0, offsetPx.roundToInt()) }
                .clip(RoundedCornerShape(4.dp))
                .background(if (dragging) activeColor else idleColor),
        )
    }
}

/** 滚动条可点击 / 可拖动的触摸区宽度（视觉上滑块仍是 8dp） */
private val ScrollbarTouchWidth = 16.dp

/**
 * 极简横向滚动条。
 *
 * 与 [SimpleVerticalScrollbar] 同一套逻辑与样式，只是方向不同：
 * **点哪儿跳哪儿**，按住可自由拖动，拖动时滑块高亮，轨道画一条很淡的底线。
 *
 * 滑块长度 = 窗口宽度 / 内容宽度；`ScrollState.maxValue` 就是"内容宽度 - 窗口宽度"，
 * 所以不需要额外测量文本宽度。
 */
@Composable
private fun SimpleHorizontalScrollbar(
    state: ScrollState,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    val idleColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val activeColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(ScrollbarTouchWidth)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        dragging = true
                        val trackPx = size.width.toFloat().coerceAtLeast(1f)

                        fun jumpTo(x: Float) {
                            val maxValue = state.maxValue.toFloat().coerceAtLeast(1f)
                            val thumb = thumbLength(trackPx, maxValue)
                            val maxOffset = (trackPx - thumb).coerceAtLeast(1f)
                            val ratio = ((x - thumb / 2f) / maxOffset).coerceIn(0f, 1f)
                            scope.launch { state.scrollTo((ratio * maxValue).toInt()) }
                        }

                        jumpTo(down.position.x)
                        down.consume()

                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) break
                            jumpTo(change.position.x)
                            change.consume()
                        }
                        dragging = false
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val trackPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val maxValue = state.maxValue.toFloat().coerceAtLeast(1f)
        val thumbPx = thumbLength(trackPx, maxValue)
        val offsetPx = (state.value / maxValue * (trackPx - thumbPx))
            .coerceIn(0f, (trackPx - thumbPx).coerceAtLeast(0f))

        // 极淡的轨道底线，提示这里可以点
        Box(
            modifier = Modifier
                .height(2.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(1.dp))
                .background(trackColor),
        )
        Box(
            modifier = Modifier
                .width(with(density) { thumbPx.toDp() })
                .height(8.dp)
                .offset { IntOffset(offsetPx.roundToInt(), 0) }
                .clip(RoundedCornerShape(4.dp))
                .background(if (dragging) activeColor else idleColor),
        )
    }
}

/** 横向滑块长度：窗口占比；至少留 30px，保证内容只多一点时也能点到 */
private fun thumbLength(trackPx: Float, maxValue: Float): Float =
    if (maxValue <= 0f) trackPx else (trackPx * trackPx / (trackPx + maxValue)).coerceIn(30f, trackPx)
