package com.filetransfer.coui.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.filetransfer.coui.settings.SettingsStore
import com.filetransfer.coui.ui.components.PendingTransferHost
import com.filetransfer.coui.ui.screen.ChatScreen
import com.filetransfer.coui.ui.screen.HomeScreen
import com.filetransfer.coui.ui.screen.SettingsScreen
import com.filetransfer.coui.ui.screen.TransfersScreen
import io.github.prism.ui.PrismDock
import io.github.prism.ui.PrismDockItem
import io.github.prism.ui.PrismPalette
import io.github.prism.ui.PrismPalettes
import io.github.prism.ui.PrismTheme
import io.github.prism.ui.prismColors

/** 主题色 key → prism 预设调色板（与设置页的四颗色点一一对应）。 */
fun accentPalette(accent: String): PrismPalette = when (accent) {
    "purple" -> PrismPalettes.Purple
    "pink" -> PrismPalettes.Pink
    "green" -> PrismPalettes.Green
    else -> PrismPalettes.iOSBlue
}

/** 主题模式的中文名。 */
fun themeModeLabel(mode: String): String = when (mode) {
    "light" -> "浅色"
    "dark" -> "深色"
    else -> "跟随系统"
}

/** 主题色的中文名，设置页行尾显示。 */
fun accentLabel(accent: String): String = when (accent) {
    "purple" -> "紫色"
    "pink" -> "粉色"
    "green" -> "绿色"
    else -> "蓝色"
}

/**
 * 主题在这一层收口：设置里换主题色 / 系统换明暗，整套调色板即时重算，
 * 三个根页面与会话详情都在同一个 PrismTheme 之下。
 */
@Composable
fun AppRoot() {
    val context = LocalContext.current
    val settings = remember(context) { SettingsStore.get() }
    val accent by settings.accentFlow.collectAsStateWithLifecycle()
    val themeMode by settings.themeModeFlow.collectAsStateWithLifecycle()
    val dark = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }

    PrismTheme(palette = accentPalette(accent), dark = dark) {
        val colors = prismColors()
        val view = LocalView.current
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !colors.dark
                isAppearanceLightNavigationBars = !colors.dark
            }
        }
        RootContent()
    }
}

/**
 * 三个根页面 —— 会话 / 传输 / 设置 —— 由 prism 的浮动 Dock 切换；会话详情整页推入，
 * 这时不显示 Dock。接收确认弹窗挂在最外层，任何页面都能收到。
 */
@Composable
private fun RootContent() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var chatDeviceId by rememberSaveable { mutableStateOf<String?>(null) }
    var chatName by rememberSaveable { mutableStateOf("") }

    // 返回手势：会话详情 → 回会话列表；非会话 tab → 回会话页；会话页再返回才退出应用
    if (chatDeviceId != null) {
        BackHandler { chatDeviceId = null }
    } else if (tab != 0) {
        BackHandler { tab = 0 }
    }

    val colors = prismColors()
    val dockItems = remember(colors) {
        listOf(
            PrismDockItem(label = "会话") { selected ->
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = null,
                    tint = if (selected) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.fillMaxSize(),
                )
            },
            PrismDockItem(label = "传输") { selected ->
                Icon(
                    imageVector = Icons.Outlined.SwapVert,
                    contentDescription = null,
                    tint = if (selected) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.fillMaxSize(),
                )
            },
            PrismDockItem(label = "设置") { selected ->
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = null,
                    tint = if (selected) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.fillMaxSize(),
                )
            },
        )
    }

    Box(Modifier.fillMaxSize()) {
        val chat = chatDeviceId
        if (chat != null) {
            ChatScreen(
                deviceId = chat,
                fallbackName = chatName,
                onBack = { chatDeviceId = null },
            )
        } else {
            Box(Modifier.fillMaxSize()) {
                when (tab) {
                    0 -> HomeScreen(
                        onOpenChat = { deviceId, name ->
                            chatDeviceId = deviceId
                            chatName = name
                        },
                    )
                    1 -> TransfersScreen()
                    else -> SettingsScreen()
                }
            }
            PrismDock(
                items = dockItems,
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
            )
        }
        PendingTransferHost()
    }
}
