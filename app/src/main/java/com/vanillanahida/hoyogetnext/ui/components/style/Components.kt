@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vanillanahida.hoyogetnext.ui.components.style

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.vanillanahida.hoyogetnext.ui.security.SensitiveScreen
import top.yukonga.miuix.kmp.theme.MiuixTheme

// 界面固定为 Material Design 3；这里保留一层轻量封装，统一应用的字体映射、配色与弹层安全策略。

@Composable
fun Text(text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified,
         style: TextStyle = MiuixTheme.textStyles.main, textAlign: TextAlign? = null,
         maxLines: Int = Int.MAX_VALUE, overflow: TextOverflow = TextOverflow.Clip) {
    val typography = MaterialTheme.typography
    val mapped = when (style) {
        MiuixTheme.textStyles.title1 -> typography.headlineLarge
        MiuixTheme.textStyles.title2 -> typography.headlineMedium
        MiuixTheme.textStyles.title3 -> typography.headlineSmall
        MiuixTheme.textStyles.title4 -> typography.titleLarge
        MiuixTheme.textStyles.body1 -> typography.bodyLarge
        MiuixTheme.textStyles.body2 -> typography.bodyMedium
        MiuixTheme.textStyles.footnote1 -> typography.bodyMedium
        MiuixTheme.textStyles.footnote2 -> typography.bodySmall
        MiuixTheme.textStyles.button -> typography.labelLarge
        MiuixTheme.textStyles.main -> typography.bodyLarge
        else -> style
    }
    androidx.compose.material3.Text(text, modifier, color, style = mapped,
        textAlign = textAlign, maxLines = maxLines, overflow = overflow)
}

data class CardColors(val container: Color, val content: Color)
object CardDefaults {
    @Composable
    fun defaultColors(color: Color = MiuixTheme.colorScheme.surfaceContainer,
                      contentColor: Color = MiuixTheme.colorScheme.onSurface) = CardColors(color, contentColor)
}

@Composable
fun Card(modifier: Modifier = Modifier, colors: CardColors = CardDefaults.defaultColors(),
         onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val palette = androidx.compose.material3.CardDefaults.cardColors(
        containerColor = colors.container, contentColor = colors.content)
    // 纯白卡片在纯白背景上需要一个中性细描边来保持层级，不使用任何紫色调表面。
    val border = BorderStroke(1.dp, MiuixTheme.colorScheme.dividerLine)
    if (onClick == null) androidx.compose.material3.Card(
        modifier = modifier, colors = palette, border = border, content = content,
    )
    else androidx.compose.material3.Card(
        onClick = onClick, modifier = modifier, colors = palette, border = border, content = content,
    )
}

enum class ButtonColors { Default, Primary }
object ButtonDefaults {
    fun buttonColorsPrimary() = ButtonColors.Primary
}

@Composable
fun Button(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
           colors: ButtonColors = ButtonColors.Default, content: @Composable RowScope.() -> Unit) {
    if (colors == ButtonColors.Primary) androidx.compose.material3.Button(onClick, modifier, enabled, content = content)
    else androidx.compose.material3.FilledTonalButton(onClick, modifier, enabled, content = content)
}

@Composable
fun TextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    androidx.compose.material3.TextButton(onClick, modifier, enabled) { androidx.compose.material3.Text(text) }
}

@Composable
fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    if (tint == Color.Unspecified) {
        androidx.compose.material3.Icon(imageVector, contentDescription, modifier)
    } else {
        androidx.compose.material3.Icon(imageVector, contentDescription, modifier, tint = tint)
    }
}

@Composable
fun CheckIcon(modifier: Modifier = Modifier, tint: Color = Color.Unspecified) {
    Icon(Icons.Default.Check, contentDescription = null, modifier = modifier, tint = tint)
}

@Composable
fun IconButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    androidx.compose.material3.IconButton(onClick, modifier, content = content)
}

/**
 * 菜单按钮：点击后下拉一组操作。
 * [disabledIndices] 中的项置灰且不可点。
 */
@Composable
fun MenuButton(
    items: List<String>,
    contentDescription: String,
    icon: ImageVector,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    disabledIndices: Set<Int> = emptySet(),
) {
    val expanded = remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(onClick = { expanded.value = true }) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(22.dp))
        }
        MenuPopup(expanded, items, onSelectedIndexChange, disabledIndices)
    }
}

/**
 * 下拉菜单本体：和触发控件放在同一个容器里，展开状态由调用方持有。
 * 弹出位置以所在容器为锚点。
 */
@Composable
fun MenuPopup(
    expanded: MutableState<Boolean>,
    items: List<String>,
    onSelectedIndexChange: (Int) -> Unit,
    disabledIndices: Set<Int> = emptySet(),
) {
    androidx.compose.material3.DropdownMenu(
        expanded = expanded.value,
        onDismissRequest = { expanded.value = false },
    ) {
        items.forEachIndexed { index, item ->
            androidx.compose.material3.DropdownMenuItem(
                text = { androidx.compose.material3.Text(item) },
                enabled = index !in disabledIndices,
                onClick = {
                    expanded.value = false
                    onSelectedIndexChange(index)
                },
            )
        }
    }
}

@Composable
fun Scaffold(modifier: Modifier = Modifier, containerColor: Color = MiuixTheme.colorScheme.background,
             topBar: @Composable () -> Unit = {}, content: @Composable (PaddingValues) -> Unit) {
    androidx.compose.material3.Scaffold(modifier = modifier, containerColor = containerColor,
        topBar = topBar, content = content)
}

@Composable
fun TopAppBar(title: String, color: Color = MiuixTheme.colorScheme.background,
              navigationIcon: @Composable () -> Unit = {}, actions: @Composable RowScope.() -> Unit = {}) {
    androidx.compose.material3.TopAppBar(title = { androidx.compose.material3.Text(title) },
        navigationIcon = navigationIcon, actions = actions,
        colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = color))
}

@Composable
fun Switch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    androidx.compose.material3.Switch(checked, onCheckedChange, modifier)
}

@Composable
fun Slider(value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier,
           valueRange: ClosedFloatingPointRange<Float> = 0f..1f) {
    androidx.compose.material3.Slider(value, onValueChange, modifier, valueRange = valueRange)
}

@Composable
fun HorizontalDivider(modifier: Modifier = Modifier) {
    androidx.compose.material3.HorizontalDivider(modifier)
}

@Composable
fun InfiniteProgressIndicator() {
    androidx.compose.material3.CircularProgressIndicator()
}

@Composable
fun TextField(value: String, onValueChange: (String) -> Unit, label: String,
              modifier: Modifier = Modifier, keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
              visualTransformation: VisualTransformation = VisualTransformation.None,
              trailingIcon: (@Composable () -> Unit)? = null) {
    androidx.compose.material3.OutlinedTextField(value, onValueChange, modifier,
        label = { androidx.compose.material3.Text(label) }, keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation, trailingIcon = trailingIcon)
}

@Composable
fun BasicComponent(title: String, summary: String? = null, modifier: Modifier = Modifier,
                   onClick: (() -> Unit)? = null, insideMargin: PaddingValues = PaddingValues(16.dp),
                   rightActions: @Composable RowScope.() -> Unit = {}) {
    // 不用 ListItem：摘要是多行时 ListItem 会按 three-line 处理，把右侧内容顶对齐；
    // 这里自己排一行，右侧内容始终垂直居中。
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
            .padding(insideMargin),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            androidx.compose.material3.Text(title, style = MaterialTheme.typography.bodyLarge)
            if (summary != null) {
                androidx.compose.material3.Text(
                    summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, content = rightActions)
    }
}

@Composable
fun SuperDropdown(items: List<String>, selectedIndex: Int, title: String, summary: String? = null,
                  onSelectedIndexChange: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        BasicComponent(title, summary, onClick = { expanded = true }, rightActions = {
            androidx.compose.material3.Text(items.getOrElse(selectedIndex) { "" }, color = MaterialTheme.colorScheme.primary)
        })
        // Anchor at the trailing inset, not at the start of the full-width settings row.
        // DropdownMenu still handles screen edges and opening above when space is limited.
        Box(Modifier.align(Alignment.BottomEnd).offset(x = (-16).dp)) {
            androidx.compose.material3.DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                items.forEachIndexed { index, item ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                androidx.compose.material3.RadioButton(selectedIndex == index, onClick = null)
                                androidx.compose.material3.Text(
                                    item,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        lineHeightStyle = LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Center,
                                            trim = LineHeightStyle.Trim.None,
                                        ),
                                    ),
                                )
                            }
                        },
                        onClick = { expanded = false; onSelectedIndexChange(index) },
                    )
                }
            }
        }
    }
}

@Composable
fun SuperDialog(show: MutableState<Boolean>, title: String, summary: String? = null,
                backgroundColor: Color = MiuixTheme.colorScheme.surface,
                secure: Boolean = false,
                onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    // 敏感弹层显示期间同时保护所在 Activity 窗口，避免弹层背后的界面被截入。普通弹层不申请。
    SensitiveScreen(owner = "secure-dialog", enabled = secure && show.value)
    if (show.value) androidx.compose.material3.BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            securePolicy = if (secure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit,
        ),
    ) {
        androidx.compose.material3.Surface(shape = MaterialTheme.shapes.extraLarge, color = backgroundColor) {
            Column(Modifier.padding(24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                androidx.compose.material3.Text(title, style = MaterialTheme.typography.headlineSmall)
                summary?.let { androidx.compose.material3.Text(it, style = MaterialTheme.typography.bodyMedium) }
                content()
            }
        }
    }
}

@Composable
fun SuperBottomSheet(show: MutableState<Boolean>, title: String,
                     backgroundColor: Color = MiuixTheme.colorScheme.surface,
                     secure: Boolean = false,
                     onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    SensitiveScreen(owner = "secure-sheet", enabled = secure && show.value)
    if (show.value) androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismissRequest,
        containerColor = backgroundColor,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        properties = ModalBottomSheetProperties(
            securePolicy = if (secure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit,
        )) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            androidx.compose.material3.Text(title, style = MaterialTheme.typography.headlineSmall)
            content()
            Spacer(Modifier.height(24.dp))
        }
    }
}
