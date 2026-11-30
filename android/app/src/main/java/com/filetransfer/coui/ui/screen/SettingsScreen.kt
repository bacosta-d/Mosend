package com.filetransfer.coui.ui.screen

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.filetransfer.coui.BuildConfig
import com.filetransfer.coui.settings.SettingsStore
import com.filetransfer.coui.transfer.TransferStore
import com.filetransfer.coui.ui.accentLabel
import com.filetransfer.coui.ui.themeModeLabel
import com.filetransfer.coui.ui.components.MxTextField
import com.filetransfer.coui.ui.components.MxType
import com.filetransfer.coui.ui.components.dockBottomPadding
import io.github.prism.ui.LocalPrismColors
import io.github.prism.ui.PrismAlert
import io.github.prism.ui.PrismButton
import io.github.prism.ui.PrismListFooter
import io.github.prism.ui.PrismListGroup
import io.github.prism.ui.PrismListRow
import io.github.prism.ui.PrismGlyphs
import io.github.prism.ui.PrismModalSheet
import io.github.prism.ui.PrismPressSurface
import io.github.prism.ui.PrismScaffold
import io.github.prism.ui.PrismSectionHeader
import io.github.prism.ui.PrismToggleRow
import io.github.prism.ui.PrismTonalButton
import io.github.prism.ui.PrismType
import io.github.prism.ui.PrismValueRow
import io.github.prism.ui.prismColors

private const val REPO_URL = "https://github.com/bacosta-d/Mosend"

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val settings = remember { SettingsStore.get() }
    val store = remember { TransferStore.get() }
    val colors = prismColors()

    val deviceName by settings.deviceNameFlow.collectAsStateWithLifecycle()
    val autoAccept by settings.autoAcceptFlow.collectAsStateWithLifecycle()
    val treeUri by settings.downloadTreeUriFlow.collectAsStateWithLifecycle()
    val accent by settings.accentFlow.collectAsStateWithLifecycle()
    val themeMode by settings.themeModeFlow.collectAsStateWithLifecycle()

    var showNameSheet by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            val ok = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }.isSuccess
            settings.updateDownloadTreeUri(uri.toString())
            notice = if (ok) "已设置保存目录" else "目录已设置，但系统未授予持久权限"
        }
    }

    PrismScaffold(modifier = modifier, title = "设置") { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = dockBottomPadding(),
            ),
        ) {
            item { PrismSectionHeader(title = "本机", titleStyle = MxType.SecondaryEmphasized, first = true) }
            item {
                PrismListGroup {
                    PrismValueRow(
                        titleStyle = MxType.Primary,
                        subtitleStyle = MxType.Secondary,
                        title = "设备名称",
                        value = deviceName,
                        leading = { SettingGlyph(Icons.Outlined.Devices, colors.primary) },
                        showDivider = true,
                        onClick = { showNameSheet = true },
                    )
                    PrismValueRow(
                        titleStyle = MxType.Primary,
                        subtitleStyle = MxType.Secondary,
                        title = "设备 ID",
                        value = settings.deviceId,
                        leading = { SettingGlyph(Icons.Outlined.Fingerprint, colors.onSurfaceVariant) },
                    )
                }
            }
            item { PrismListFooter("设备 ID 在同一网络内标识本机，重装应用会生成新的 ID。") }

            item { PrismSectionHeader(title = "界面", titleStyle = MxType.SecondaryEmphasized) }
            item {
                PrismListGroup {
                    PrismValueRow(
                        titleStyle = MxType.Primary,
                        subtitleStyle = MxType.Secondary,
                        title = "主题模式",
                        value = themeModeLabel(themeMode),
                        showDivider = true,
                        onClick = { showThemeSheet = true },
                    )
                    PrismListRow(
                        titleStyle = MxType.Primary,
                        subtitleStyle = MxType.Secondary,
                        title = "主题色",
                        subtitle = accentLabel(accent),
                        trailing = {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ACCENT_OPTIONS.forEach { option ->
                                    AccentDot(
                                        color = option.color,
                                        selected = accent == option.key,
                                        onClick = { settings.updateAccent(option.key) },
                                    )
                                }
                            }
                        },
                    )
                }
            }
            item { PrismListFooter("主题色只换主色与选中态，表面层级和状态色不跟着变。") }

            item { PrismSectionHeader(title = "传输", titleStyle = MxType.SecondaryEmphasized) }
            item {
                PrismListGroup {
                    PrismToggleRow(
                        titleStyle = MxType.Primary,
                        subtitleStyle = MxType.Secondary,
                        title = "自动接受",
                        subtitle = "直接接收对方发来的文件",
                        checked = autoAccept,
                        onCheckedChange = { settings.updateAutoAccept(it) },
                        leading = { SettingGlyph(Icons.Outlined.Download, colors.primary) },
                        showDivider = true,
                    )
                    PrismValueRow(
                        titleStyle = MxType.Primary,
                        subtitleStyle = MxType.Secondary,
                        title = "保存目录",
                        value = folderLabel(treeUri) ?: "应用私有 Download",
                        leading = { SettingGlyph(Icons.Outlined.FolderOpen, colors.primary) },
                        showDivider = treeUri.isNotBlank(),
                        onClick = { pickFolder.launch(null) },
                    )
                    if (treeUri.isNotBlank()) {
                        PrismListRow(
                            titleStyle = MxType.Primary,
                            subtitleStyle = MxType.Secondary,
                            title = "恢复默认目录",
                            subtitle = "改回应用私有 Download 目录",
                            leading = { SettingGlyph(Icons.Outlined.Restore, colors.onSurfaceVariant) },
                            showDivider = true,
                            onClick = {
                                settings.updateDownloadTreeUri("")
                                notice = "已恢复默认保存目录"
                            },
                        )
                    }
                    PrismListRow(
                        titleStyle = MxType.Primary,
                        subtitleStyle = MxType.Secondary,
                        title = "清空传输历史",
                        subtitle = "删除已完成、失败与取消的记录",
                        leading = { SettingGlyph(Icons.Outlined.DeleteSweep, colors.destructive) },
                        onClick = {
                            store.clearHistory()
                            notice = "已清空传输历史"
                        },
                    )
                }
            }
            item { PrismListFooter("接收的文件会先写入保存目录，再登记到系统媒体库。") }

            item { PrismSectionHeader(title = "关于", titleStyle = MxType.SecondaryEmphasized) }
            item {
                PrismListGroup {
                    PrismListRow(
                        titleStyle = MxType.Primary,
                        subtitleStyle = MxType.Secondary,
                        title = "版本",
                        trailing = {
                            Text(
                                text = BuildConfig.VERSION_NAME,
                                style = MxType.Secondary,
                                color = colors.onSurfaceVariant,
                            )
                        },
                        showDivider = true,
                    )
                    PrismValueRow(
                        titleStyle = MxType.Primary,
                        subtitleStyle = MxType.Secondary,
                        title = "开源仓库",
                        value = "GitHub",
                        showDivider = true,
                        onClick = { openUrl(context, REPO_URL) },
                    )
                    PrismListRow(
                        titleStyle = MxType.Primary,
                        subtitleStyle = MxType.Secondary,
                        title = "作者",
                        trailing = {
                            Text(
                                text = "酷安@赵信金",
                                style = MxType.Secondary,
                                color = colors.onSurfaceVariant,
                            )
                        },
                        showDivider = true,
                    )
                    PrismListRow(
                        titleStyle = MxType.Primary,
                        subtitleStyle = MxType.Secondary,
                        title = "协议",
                        subtitle = "局域网 UDP 发现 + TCP 直传，无账号无云端",
                    )
                }
            }
            item { PrismListFooter("Mosend · 手机与电脑在同一 Wi-Fi 下互传文件") }
        }
    }

    if (showThemeSheet) {
        PrismModalSheet(
            onDismissRequest = { showThemeSheet = false },
            skipPartiallyExpanded = true,
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Text(
                    text = "主题模式",
                    style = PrismType.Footnote,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
                )
                PrismListGroup {
                    THEME_MODES.forEachIndexed { index, mode ->
                        PrismListRow(
                            titleStyle = MxType.Primary,
                            subtitleStyle = MxType.Secondary,
                            title = themeModeLabel(mode),
                            showDivider = index != THEME_MODES.lastIndex,
                            onClick = {
                                settings.updateThemeMode(mode)
                                showThemeSheet = false
                            },
                            trailing = {
                                if (themeMode == mode) {
                                    PrismGlyphs.Check(color = colors.primary, size = 18.dp)
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showNameSheet) {
        var input by remember { mutableStateOf(deviceName) }
        PrismModalSheet(
            onDismissRequest = { showNameSheet = false },
            skipPartiallyExpanded = true,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    text = "设备名称",
                    style = PrismType.Headline,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(12.dp))
                MxTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "其他设备看到的名称",
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                ) {
                    PrismTonalButton(text = "取消", onClick = { showNameSheet = false })
                    PrismButton(
                        text = "保存",
                        enabled = input.isNotBlank(),
                        onClick = {
                            settings.updateDeviceName(input)
                            showNameSheet = false
                        },
                    )
                }
            }
        }
    }

    notice?.let { message ->
        PrismAlert(
            title = "提示",
            message = message,
            onDismiss = { notice = null },
            confirmText = "好",
        )
    }
}

private val THEME_MODES = listOf("system", "dark", "light")

private data class AccentOption(val key: String, val color: Color)

private val ACCENT_OPTIONS = listOf(
    AccentOption("blue", Color(0xFF007AFF)),
    AccentOption("purple", Color(0xFFCB30E0)),
    AccentOption("pink", Color(0xFFFF2D55)),
    AccentOption("green", Color(0xFF34C759)),
)

/** 一颗色点：选中打白勾，跟 ADM 的主题色一行一致。 */
@Composable
private fun AccentDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    PrismPressSurface(
        shape = CircleShape,
        modifier = Modifier.size(28.dp),
        fill = color,
        delay = false,
        onClick = onClick,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (selected) PrismGlyphs.Check(color = Color.White, size = 15.dp)
        }
    }
}

@Composable
private fun SettingGlyph(icon: ImageVector, tint: Color) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(20.dp),
    )
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

/** 从 SAF tree uri 中提取人类可读的目录名 */
private fun folderLabel(treeUri: String): String? {
    if (treeUri.isBlank()) return null
    return runCatching {
        val uri = Uri.parse(treeUri)
        val docId = uri.lastPathSegment ?: return null
        val raw = docId.substringAfterLast(':')
        val name = if (raw.isBlank()) {
            Uri.decode(docId).substringAfterLast(':').ifBlank { "所选目录" }
        } else raw
        if (name.isBlank()) "所选目录" else name
    }.getOrNull() ?: "所选目录"
}
