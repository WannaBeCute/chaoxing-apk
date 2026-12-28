package com.cxrunner.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cxrunner.app.ui.theme.LocalUiStyle
import com.cxrunner.app.ui.theme.UiStyle
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.TabRowWithContour as MiuixTabRowWithContour
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val CardShape = RoundedCornerShape(10.dp)

/**
 * 统一的开关配色。
 *
 * Material3 默认的关闭态是「outline 滑块 + surfaceVariant 轨道」，而在本工程的
 * 黑色 / 白色两套主题里这两个颜色亮度太接近（深色下 #30363D 压 #1C2128，
 * 浅色下 #D0D7DE 压 #EFF2F5），滑块几乎看不出来。
 * 这里把关闭态的滑块换成 onSurfaceVariant、轨道换成 surfaceVariant，
 * 并保留 outline 描边，两个主题下都有足够对比度。
 */
@Composable
fun appSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    checkedBorderColor = MaterialTheme.colorScheme.primary,
    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
    disabledCheckedThumbColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f),
    disabledCheckedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
    disabledUncheckedThumbColor = MaterialTheme.colorScheme.outline,
    disabledUncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
)

@Composable
fun SectionCard(
    title: String,
    subtitle: String? = null,
    collapsible: Boolean = false,
    initiallyExpanded: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val miuix = LocalUiStyle.current == UiStyle.MIUIX
    val header: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (collapsible) Modifier.clickable { expanded = !expanded } else Modifier)
                .padding(horizontal = if (miuix) 14.dp else 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (miuix) {
                    MiuixText(
                        text = title,
                        style = MiuixTheme.textStyles.subtitle,
                        color = MiuixTheme.colorScheme.onBackground,
                    )
                    if (subtitle != null) {
                        MiuixText(
                            text = subtitle,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        )
                    }
                } else {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (trailing != null) trailing()
            if (collapsible) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (miuix) MiuixTheme.colorScheme.onSurfaceContainerVariant else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
    val body: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = !collapsible || expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (miuix) 14.dp else 12.dp)
                    .padding(bottom = if (miuix) 14.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                content()
            }
        }
    }
    if (miuix) {
        MiuixCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            cornerRadius = 18.dp,
            insideMargin = PaddingValues(0.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                header()
                body()
            }
        }
    } else {
        val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(CardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, borderColor, CardShape)
        ) {
            header()
            body()
        }
    }
}

@Composable
fun CollapsibleGroupHeader(
    title: String,
    subtitle: String? = null,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val miuix = LocalUiStyle.current == UiStyle.MIUIX
    val inner: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (miuix) 14.dp else 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (miuix) {
                    MiuixText(title, style = MiuixTheme.textStyles.subtitle, color = MiuixTheme.colorScheme.onBackground)
                    if (subtitle != null) {
                        MiuixText(subtitle, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
                    }
                } else {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    if (subtitle != null) {
                        Text(subtitle, fontSize = 11.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (expanded) "收起" else "展开",
                tint = if (miuix) MiuixTheme.colorScheme.onSurfaceContainerVariant else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
    if (miuix) {
        MiuixCard(
            onClick = onToggle,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            cornerRadius = 18.dp,
            insideMargin = PaddingValues(0.dp),
        ) { inner() }
    } else {
        val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(CardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, borderColor, CardShape)
                .clickable { onToggle() }
        ) { inner() }
    }
}

@Composable
fun UiStyleSelector(
    selected: UiStyle,
    onSelect: (UiStyle) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("界面风格", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.size(6.dp))
        if (LocalUiStyle.current == UiStyle.MIUIX) {
            MiuixTabRowWithContour(
                tabs = UiStyle.entries.map { it.label },
                selectedTabIndex = UiStyle.entries.indexOf(selected).coerceAtLeast(0),
                onTabSelected = { onSelect(UiStyle.entries[it]) },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(3.dp),
            ) {
                UiStyle.entries.forEach { style ->
                    val active = style == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { onSelect(style) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            style.label,
                            fontSize = 13.sp,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.size(4.dp))
        Text(
            "Miuix 使用澎湃风格组件，Material 使用 Material 3 风格",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun SwitchItem(
    label: String,
    desc: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val miuix = LocalUiStyle.current == UiStyle.MIUIX
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (miuix) {
                MiuixText(label, style = MiuixTheme.textStyles.main, color = MiuixTheme.colorScheme.onBackground)
                if (desc != null) MiuixText(desc, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
            } else {
                Text(label, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                if (desc != null) Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (miuix) {
            MiuixSwitch(checked = checked, onCheckedChange = onCheckedChange)
        } else {
            Switch(checked = checked, onCheckedChange = onCheckedChange, colors = appSwitchColors())
        }
    }
}

@Composable
fun TextFieldItem(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    desc: String? = null,
    mono: Boolean = false,
    password: Boolean = false,
    singleLine: Boolean = true,
    placeholder: String? = null,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(if (LocalUiStyle.current == UiStyle.MIUIX) 14.dp else 4.dp),
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 3,
            maxLines = if (singleLine) 1 else 8,
            textStyle = androidx.compose.ui.text.TextStyle(
                fontSize = 14.sp,
                fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
                color = MaterialTheme.colorScheme.onSurface,
            ),
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            placeholder = if (placeholder != null) {
                { Text(placeholder, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else null,
        )
        if (desc != null) {
            Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SliderItem(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    format: (Float) -> String = { it.toString() },
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 13.sp, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                format(value),
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun StepperItem(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    desc: String? = null,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (desc != null) Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Surface(
            shape = CardShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (value > range.first) onValueChange(value - 1) }) {
                    Icon(Icons.Filled.Remove, contentDescription = "减少", modifier = Modifier.size(18.dp))
                }
                Text(
                    value.toString(),
                    modifier = Modifier.width(38.dp),
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(onClick = { if (value < range.last) onValueChange(value + 1) }) {
                    Icon(Icons.Filled.Add, contentDescription = "增加", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun DropdownItem(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    desc: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            Surface(
                shape = CardShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        selected.ifBlank { "未选择" },
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = { onSelect(option); expanded = false },
                    )
                }
            }
        }
        if (desc != null) Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * 时间选择器（时 + 分，以 5 分钟为步进）。
 *
 * 定时启动的开始 / 结束时间都要用到，两个独立的 StepperItem 会把设置页撑得很长，
 * 这里合成一行：左侧标签，中间显示 HH:MM，右侧分别是小时 / 分钟的加减。
 *
 * @param minuteOfDay 自 00:00 起的分钟数；1440 表示 24:00（仅结束时间用得到）
 * @param allow24 是否允许选到 24:00（=次日 00:00）
 */
@Composable
fun TimeStepperItem(
    label: String,
    minuteOfDay: Int,
    onValueChange: (Int) -> Unit,
    allow24: Boolean = false,
    desc: String? = null,
) {
    val hour = if (minuteOfDay >= 1440) 24 else minuteOfDay / 60
    val minute = if (minuteOfDay >= 1440) 0 else minuteOfDay % 60
    val hourRange = if (allow24) 0..24 else 0..23

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 13.sp, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "%02d:%02d".format(hour, minute),
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MiniStepper(
                text = "时",
                value = hour,
                range = hourRange,
                onValueChange = { h ->
                    val base = if (minuteOfDay >= 1440) 1440 else minuteOfDay / 60 * 60
                    onValueChange((base + minuteOfDay % 60).let { h * 60 + it % 60 }.coerceIn(0, 1440))
                },
                modifier = Modifier.weight(1f),
            )
            MiniStepper(
                text = "分",
                // value / range / 回调都仍以「步长」为单位（0..11，每步 5 分钟），
                // 只有显示的数字换算成分钟，否则会出现「加减一次只动 1 分钟」的错觉。
                value = minute / 5,
                range = 0..11,
                display = { step -> (step * 5).toString() },
                onValueChange = { step ->
                    val base = if (minuteOfDay >= 1440) 1440 else minuteOfDay / 60 * 60
                    onValueChange((base + step * 5).coerceIn(0, 1440))
                },
                modifier = Modifier.weight(1f),
            )
        }
        if (desc != null) Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** TimeStepperItem 内部用的迷你加减器 */
@Composable
private fun MiniStepper(
    text: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** 显示值；不传就直接显示 value（需要"步长→实际值"换算时用它，例如分钟） */
    display: (Int) -> String = { it.toString() },
) {
    Surface(shape = CardShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = { if (value > range.first) onValueChange(value - 1) }) {
                Icon(Icons.Filled.Remove, contentDescription = "减少", modifier = Modifier.size(16.dp))
            }
            Text(
                display(value),
                modifier = Modifier.width(24.dp),
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
            IconButton(onClick = { if (value < range.last) onValueChange(value + 1) }) {
                Icon(Icons.Filled.Add, contentDescription = "增加", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun MultiSelectChips(
    label: String,
    options: List<String>,
    selected: List<String>,
    onToggle: (String) -> Unit,
    desc: String? = null,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEachIndexed { index, option ->
                val order = selected.indexOf(option)
                val active = order >= 0
                AssistChip(
                    onClick = { onToggle(option) },
                    label = {
                        Text(
                            if (active && selected.size > 1) "${order + 1}. $option" else option,
                            fontSize = 12.sp,
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (active) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        labelColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    border = null,
                )
            }
        }
        if (desc != null) Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun MonoText(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant, size: Int = 11) {
    Text(text, fontSize = size.sp, fontFamily = FontFamily.Monospace, color = color)
}

@Composable
fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    enabled: Boolean = true,
) {
    if (LocalUiStyle.current == UiStyle.MIUIX) {
        MiuixButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            colors = MiuixButtonDefaults.buttonColorsPrimary(),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = MiuixTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(6.dp))
            }
            MiuixText(text, style = MiuixTheme.textStyles.main, color = MiuixTheme.colorScheme.onPrimary)
        }
    } else {
        Surface(
            shape = CardShape,
            color = if (enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            modifier = modifier
                .clip(CardShape)
                .clickable(enabled = enabled) { onClick() },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                }
                Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

@Composable
fun VerticalSpacer(height: Int) {
    androidx.compose.foundation.layout.Spacer(modifier = Modifier.heightIn(min = height.dp))
}

/** 危险操作按钮：用于「恢复出厂设置」这类不可逆动作 */
@Composable
fun DangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    if (LocalUiStyle.current == UiStyle.MIUIX) {
        MiuixButton(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(6.dp))
            }
            MiuixText(text, style = MiuixTheme.textStyles.main, color = MaterialTheme.colorScheme.error)
        }
    } else {
        Surface(
            shape = CardShape,
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
            modifier = modifier
                .clip(CardShape)
                .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f), CardShape)
                .clickable { onClick() },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                }
                Text(text, fontSize = 14.sp, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
