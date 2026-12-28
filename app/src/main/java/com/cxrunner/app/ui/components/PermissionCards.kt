package com.cxrunner.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.cxrunner.app.ui.theme.LocalUiStyle
import com.cxrunner.app.ui.theme.UiStyle

enum class PermissionCardStatus {
    MISSING,
    UNKNOWN,
    GRANTED,
}

data class PermissionCardState(
    val id: String,
    val title: String,
    val detail: String,
    val status: PermissionCardStatus,
    val grantedText: String = "已获取",
    val missingText: String = "去开启",
    val unknownText: String = "无法检测",
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
fun PermissionCardRow(cards: List<PermissionCardState>) {
    if (cards.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        cards.forEach { card -> PermissionCard(card) }
    }
}

@Composable
private fun PermissionCard(state: PermissionCardState) {
    if (LocalUiStyle.current == UiStyle.MIUIX) {
        val accent = when (state.status) {
            PermissionCardStatus.GRANTED -> MiuixTheme.colorScheme.primary
            PermissionCardStatus.MISSING -> MaterialTheme.colorScheme.error
            PermissionCardStatus.UNKNOWN -> MiuixTheme.colorScheme.onSurfaceContainerVariant
        }
        MiuixCard(
            onClick = { state.onClick() },
            modifier = Modifier
                .width(128.dp)
                .height(118.dp),
            cornerRadius = 18.dp,
            insideMargin = PaddingValues(14.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().height(90.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Icon(state.icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    MiuixText(
                        text = state.title,
                        style = MiuixTheme.textStyles.main,
                        color = MiuixTheme.colorScheme.onBackground,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.fillMaxWidth().basicMarquee(),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    MiuixText(
                        text = state.detail,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.fillMaxWidth().basicMarquee(),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        when (state.status) {
                            PermissionCardStatus.GRANTED -> Icons.Filled.CheckCircle
                            PermissionCardStatus.MISSING -> Icons.Filled.RadioButtonUnchecked
                            PermissionCardStatus.UNKNOWN -> Icons.Filled.Help
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    MiuixText(
                        text = when (state.status) {
                            PermissionCardStatus.GRANTED -> state.grantedText
                            PermissionCardStatus.MISSING -> state.missingText
                            PermissionCardStatus.UNKNOWN -> state.unknownText
                        },
                        style = MiuixTheme.textStyles.body2,
                        color = accent,
                    )
                }
            }
        }
    } else {
        val shape = RoundedCornerShape(10.dp)
        val container = when (state.status) {
            PermissionCardStatus.GRANTED -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            PermissionCardStatus.MISSING -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.30f)
            PermissionCardStatus.UNKNOWN -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.30f)
        }
        val border = when (state.status) {
            PermissionCardStatus.GRANTED -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            PermissionCardStatus.MISSING -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            PermissionCardStatus.UNKNOWN -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.50f)
        }
        val accent = when (state.status) {
            PermissionCardStatus.GRANTED -> MaterialTheme.colorScheme.primary
            PermissionCardStatus.MISSING -> MaterialTheme.colorScheme.error
            PermissionCardStatus.UNKNOWN -> MaterialTheme.colorScheme.tertiary
        }
        Column(
            modifier = Modifier
                .width(112.dp)
                .height(104.dp)
                .clip(shape)
                .background(container)
                .border(1.dp, border, shape)
                .clickable { state.onClick() }
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(state.icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                androidx.compose.material3.Text(
                    state.title,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.fillMaxWidth().basicMarquee(),
                )
                Spacer(modifier = Modifier.height(2.dp))
                androidx.compose.material3.Text(
                    state.detail,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.fillMaxWidth().basicMarquee(),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    when (state.status) {
                        PermissionCardStatus.GRANTED -> Icons.Filled.CheckCircle
                        PermissionCardStatus.MISSING -> Icons.Filled.RadioButtonUnchecked
                        PermissionCardStatus.UNKNOWN -> Icons.Filled.Help
                    },
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                androidx.compose.material3.Text(
                    when (state.status) {
                        PermissionCardStatus.GRANTED -> state.grantedText
                        PermissionCardStatus.MISSING -> state.missingText
                        PermissionCardStatus.UNKNOWN -> state.unknownText
                    },
                    fontSize = 10.sp,
                    color = accent,
                )
            }
        }
    }
}
