package com.filetransfer.coui.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.filetransfer.coui.transfer.TransferEngine
import io.github.prism.ui.PrismAlert

/**
 * 全局接收确认：挂在 NavHost 之外，任何页面（会话 / 传输 / 设置）都能收到提示。
 *
 * PrismAlert 在确认后也会走 onDismiss，所以用 acted 区分「接收」与「拒绝」，
 * 否则点了接收还会再拒绝一次。
 */
@Composable
fun PendingTransferHost() {
    val engine = remember { TransferEngine.get() }
    val pending by engine.pendingRequests.collectAsStateWithLifecycle()
    val p = pending.firstOrNull() ?: return
    var acted by remember(p.request.transferId) { mutableStateOf(false) }

    PrismAlert(
        title = "收到文件",
        message = "${p.request.sender.name} 想发送「${p.request.fileName}」（${formatSize(p.request.fileSize)}），是否接收？",
        onDismiss = {
            if (!acted) engine.rejectPending(p.request.transferId)
        },
        confirmText = "接收",
        dismissText = "拒绝",
        onConfirm = {
            acted = true
            engine.acceptPending(p.request.transferId)
        },
    )
}
