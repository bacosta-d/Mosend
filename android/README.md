# Mosend — 局域网聊天式文件互传（Android / prism 界面）

零配置、无账号、无云端的局域网直传 App。手机与手机、手机与电脑在同一 Wi-Fi 下即可互相发现，并以**聊天会话**的形式发送文本与文件。

## 功能

- **自动发现**：UDP 广播 + 4 秒心跳，20 秒无心跳自动下线；含在线/离线状态。
- **聊天式会话**：每个设备一个会话，文本消息即时双向投递（无需确认、不落 txt），文件消息以气泡呈现。
- **文件互传**：TCP 长连接，64 KiB 分片，实时进度/速度；接收可弹窗确认或自动接受。
- **按类型打开**：接收到的文件通过 FileProvider + `ACTION_VIEW` 交给系统合适应用打开。
- **前台常驻**：前台 Service 保证退到后台/锁屏仍可发现设备、接收消息与文件（实测切后台后仍响应）。
- **持久化**：会话消息与传输记录分别 JSON 落盘，重启恢复。
- **保存目录**：支持系统文件夹选择器（SAF）指定任意可写目录；也可一键恢复为应用私有目录。

## 技术架构

```
service/TransferForegroundService.kt  # 前台常驻 + 常驻通知（connectedDevice，无时长限制）
model/
  Device.kt        # Device / DeviceType / Capability / DeviceInfo
  Transfer.kt      # TransferItem / 状态枚举
  Message.kt       # ChatMessage（TEXT/FILE 气泡）
network/
  DiscoveryService.kt  # UDP 38671 发现，StateFlow<List<Device>>
  Protocol.kt          # NetworkMessage 密封类 + 端口/分片配置
transfer/
  TransferEngine.kt    # TCP 38672 收发；文本→会话，文件→落盘+气泡
  TransferStore.kt     # 文件传输记录仓库
  MessageStore.kt      # 会话消息仓库（StateFlow + JSON）
  FileUtils.kt         # URI 复制 / 按 MIME 打开 / 分享（FileProvider）
ui/
  AppRoot.kt              # prism 浮动 Dock 三个根页面（会话 / 传输 / 设置）+ 会话详情
  screen/HomeScreen.kt    # 会话列表（在线 / 历史两个分组卡）
  screen/TransfersScreen.kt   # 传输记录（进行中 / 已完成，行内进度条）
  screen/ChatScreen.kt    # 聊天界面（实心主色出站气泡、表面层入站气泡、长按操作表）
  screen/SettingsScreen.kt
  components/CommonComponents.kt  # prism 度量的行 / 进度 / 输入框 / 格式化工具
```

## 界面（prism）

界面按 FlClash 的 prism 设计系统重写（源码见 `/workspace/prism-compose`，本项目以 Gradle 模块 `:prism` 引用同一份）：4 级表面层级代替边框、分组卡片 + 发丝线、iOS Dynamic Type 字号刻度、连续圆角、浮动 Dock + 8% 透镜选中态、无涟漪按压（10% 墨层）。原来的 COUI + 液态玻璃（kyant backdrop）已整体移除。

- 分组间距：组与组之间 35 dp（`PrismSectionHeader` 的上边距）；页面第一个分组传 `first = true` 去掉这 35 dp，否则栏下会多出一段空白。
- 顶栏：72 dp，标题 `PageTitle` 24/30 600，副标题 `Footnote`；右侧刷新是一颗 44 dp 圆底按钮。
- 会话卡片与传输行的行首字形都用 `onSurfaceVariant` 中性灰（主色只留给选中态与唯一动作），不跟标题抢注意力。
- 会话卡片：**一个会话一张卡**（不在一张卡里堆多行），卡内一行 —— 24 dp 设备字形（手机 / 平板 / 电脑 / 笔记本 / 未知）+ 名称 + 预览 + 相对时间；在线用 7 dp 绿点，不用文字徽章。设备类型在发现时记进 `device_types`（SharedPreferences），离线后仍按记住的类型出图标。
- 长按会话卡片 = 删除会话（底部确认：`PrismAlert(destructive)`），删本机聊天记录 + 该设备的传输记录，不动已接收的文件；进行中的传输保留。
- 字体：`ui/components/MxType.kt` 把 prism 刻度收成四级 —— `Primary` Headline 17/22 **w600**（会话名、文件名、设置项标题）、`Body` 17/22 w400（气泡正文）、`Secondary` Footnote 13/18 w400（预览、详情、副标题）、`Meta` Caption2 11/13 w400（时间、状态词）。分组标题用 `SecondaryEmphasized` 13/18 w600 灰（`PrismSectionHeader(titleStyle=…)`），确保它比行标题小一号。主信息一律比次信息更大更粗，不用 500 这种中间字重。
- 主题模式：跟随系统 / 深色 / 浅色（设置 →「主题模式」→ 底部选择表，当前项打勾），存 `SettingsStore.themeMode`；`AppRoot` 据此决定 `PrismTheme` 的 `dark`，系统栏图标同步切换。
- 主题色：设置 → 界面 → 主题色，四颗色点（蓝 / 紫 / 粉 / 绿，选中打白勾），对应 `PrismPalettes` 的 iOSBlue / Purple / Pink / Green，整包调色板实时重绘并落盘，重启保持。
- 传输行：文件类型字形用中性灰（`onSurfaceVariant`），状态只由行尾短词（失败红、待确认橙）和 3 dp 进度条表达；已完成行的「打开」是行尾 40 dp 圆底图标按钮（`Icons.AutoMirrored.Filled.OpenInNew`，20 dp，主色），不再写文字。
- 聊天：出站气泡实心 `primary` + `onPrimary` 文字（尾部 6 dp 小圆角），入站气泡取上一级表面；长按弹 `PrismModalSheet` 操作表（复制 / 重发 / 删除），删除确认用 `PrismAlert`（destructive = 系统红）。
- 设置：`PrismSectionHeader` + `PrismListGroup`，行用 `PrismValueRow` / `PrismToggleRow`；设备改名走 `PrismModalSheet`。

## 网络协议

| 端口 | 协议 | 用途 |
|------|------|------|
| 38671 | UDP | 设备发现（Discover / DiscoverResponse） |
| 38672 | TCP | 文本与文件传输 |

分帧：`4 字节大端长度 + UTF-8 JSON`。

- 文本：`TransferRequest(isText)→ TransferAck → TextMessage → TransferFinished`，接收端直接生成聊天消息气泡。
- 文件：`TransferRequest → TransferAck → FileChunk×N(Base64) → TransferFinished`，接收端落盘并生成可点击的文件气泡。

## 构建

```bash
cd file-transfer

# Debug
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk

# Release（已配置签名，密钥在 keystore/，密码在 keystore.properties）
./gradlew assembleRelease
# 产物：app/build/outputs/apk/release/app-release.apk
# 已复制为 Mosend-release.apk
```

签名证书：CN=Mosend（SHA-256 `cfdf6b242abab2c01ba0fdea8cd88bbd846ee8a671ca669a5ef7de7483575d99`）。
请妥善保管 `keystore/mosend-release.jks` 与 `keystore.properties`，后续升级必须使用同一密钥。

本机（ARM64 + aapt2 经 qemu-x86_64 包装）已构建通过。

## 实测记录（真机 + Python 模拟对端）

1. **前台常驻**：`dumpsys activity services` 显示 `isForeground=true`、类型 `connectedDevice`（0x10，无时长限制；旧版 `dataSync` 会撞 Android 15+ 的 6 小时配额被杀）、常驻通知；进程 cgroup 为 `/foreground`；在应用退到后台后，UDP 发现仍即时响应。
2. **聊天文本**：Python 以 `isText` 方式发送两条文本，接收端 ack 通过，会话列表显示最后一条预览，会话内呈现左右气泡（无 txt 文件生成）。
3. **文件 + 打开**：Python 发送 509 B PNG，应用弹「收到文件」→ 接收 → 文件落盘为合法 `PNG 240x160`；会话中出现文件气泡「test_chat.png · 509 B · 点击打开」；点击后系统弹出「打开方式」选择器（按 MIME 分发）。

## 电脑端对接

已提供可用的 Windows 桌面客户端（Go 实现，协议完全一致）：
`/workspace/ft-desktop/dist/`
- 安装包：`Mosend-Setup-1.2.0-amd64.exe` / `-arm64.exe`
- 免安装：`Mosend-windows-amd64.exe`、`Mosend-1.2.0-portable.zip`
- 详见 `ft-desktop/README.md`（支持会话持久化与离线消息队列）。

也可以按上述分帧自行实现：`ft_chat.py`、`ft_probe.py` 为最小参考。

## 已知限制 / 后续

- 会话为一对一、基于设备 ID；暂不支持群发与消息撤回。
- 离线设备可查看历史但无法发送（需要对方在线）。
- 可继续扩展：断点续传、多线程分片、桌面端完整客户端、剪贴板同步、未读角标。
