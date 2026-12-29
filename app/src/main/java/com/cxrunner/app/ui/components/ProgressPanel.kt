package com.cxrunner.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cxrunner.app.data.ProgressItem
import com.cxrunner.app.ui.theme.LocalUiStyle
import com.cxrunner.app.ui.theme.UiStyle
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import com.cxrunner.app.data.ProgressStore

/**
 * 实时进度面板。
 *
 * 脚本里每个视频任务对应一个 tqdm 进度条，Python 侧把帧解析成
 * {name, pct, cur, total} 写进 progress.json，这里每秒刷新一次。
 * 这样日志区只保留"开始任务 / 任务完成"这类一次性行，不会被进度帧刷屏。
 */
@Composable
fun ProgressPanel(
    items: List<ProgressItem>,
    maxVisible: Int = 4,
    modifier: Modifier = Modifier,
) {
    // 同名任务合并成一行：视频回退音频、章节重试都会让同一个视频被处理两次，
    // 不合并就会看到同一个文件在列表里出现好几条
    val rows = remember(items) { ProgressStore.distinctByName(items) }
    AnimatedVisibility(
        visible = rows.isNotEmpty(),
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier,
    ) {
        val miuixStyle = LocalUiStyle.current == UiStyle.MIUIX
        val shape = RoundedCornerShape(if (miuixStyle) 16.dp else 10.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (miuixStyle) {
                        Modifier
                            .squircleClip(16.dp)
                            .squircleBackground(MaterialTheme.colorScheme.surface, 16.dp)
                    } else {
                        Modifier
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), shape)
                    }
                )
                .padding(horizontal = if (miuixStyle) 14.dp else 10.dp, vertical = if (miuixStyle) 10.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "实时进度",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    " ${rows.size} 个任务进行中",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            rows.take(maxVisible).forEach { item ->
                ProgressRow(item)
            }
            if (rows.size > maxVisible) {
                Text(
                    "另有 ${rows.size - maxVisible} 个任务进行中…",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ProgressRow(item: ProgressItem) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                item.name,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                // 100% 之后脚本还在等服务端判定，显示「提交ing...」而不是干等着的 100%
                item.percentLabel,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
            )
            if (item.current.isNotBlank() && item.total.isNotBlank()) {
                Text(
                    "  ${item.current}/${item.total}",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        // 高度给 4dp，太细了在深色主题下几乎看不见
        LinearProgressIndicator(
            progress = { item.percent / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 3.dp)
                .height(4.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            drawStopIndicator = {},
        )
    }
}