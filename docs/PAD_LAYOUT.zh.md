# Pad 布局与交互

状态：Pad `0.1.0` 已实现并完成平板模拟器验证。

Pad 版从 Codex over SSH `0.5.0` 分出独立 `pad` 分支，使用独立包名
`com.codex.remote.pad`，不与手机版共用安装包或版本号。

## 断点

| 可用宽度 | 布局 |
| --- | --- |
| `< 600dp` | 单栏对话，会话列表使用抽屉 |
| `600–999dp` | 左侧会话栏 + 主对话；工具台通过右上角按钮覆盖打开 |
| `>= 1000dp` | 左侧会话栏 + 主对话 + 右侧工具台 |

三栏断点为 `1000dp`，逻辑位于
`ui/layout/ResponsiveLayout.kt`。窗口旋转、分屏和自由窗口缩放都会重新计算。

## 三栏规格

- 左侧会话栏沿用 `286dp`。
- 右侧工具台 `380dp`，收起后为 `52dp` 图标栏。
- 中间对话保持适合阅读的最大宽度，输入区不会被三栏拉满。
- 每个栏位独立处理状态栏和导航栏安全区。
- 窄屏只隐藏常驻栏，不删除功能；工具台以右侧覆盖层呈现。

## 右侧工具台

| 工具 | 实现 |
| --- | --- |
| 侧聊 | `thread/fork` + `ephemeral=true`，使用独立临时 thread id 分流事件 |
| 终端 | PTY、实时输出、stdin、快捷键、停止、清屏和尺寸同步 |
| Changes | 逐文件 diff、行内评论、暂存、提交、撤销和基线审查 |
| MCP | 服务器、工具、资源、OAuth、资源读取和工具调用 |

侧聊拥有独立的状态机：

- `padSideChatThreadId` 保存临时线程。
- `padSideChatTurnId` 保存当前回合。
- 侧聊的文本、审批和运行状态不会写入主会话 timeline。
- 主线程与侧聊可以同时运行，事件按 thread id 分流。
- 关闭面板不会删除临时线程；断线后临时线程不可恢复。

## 键盘

工作区根节点使用 `onPreviewKeyEvent`，支持：

| 快捷键 | 操作 |
| --- | --- |
| `Ctrl+N` | 新建任务 |
| `Ctrl+,` | 设置 |
| `Ctrl+Shift+T` | 工具台切到终端 |
| `Ctrl+Shift+H` | 工具台切到侧聊 |
| `Ctrl+Shift+C` | 工具台切到 Changes |
| `Ctrl+Shift+M` | 工具台切到 MCP |
| `Esc` | 收起工具台；窄屏时关闭覆盖层 |

Compose 默认焦点遍历继续负责输入框和按钮之间的 Tab 移动。

## 已验证

- `:app:testDebugUnitTest`
- `:app:connectedDebugAndroidTest`（`CodexRemote_Tablet`）
- Pad 三栏边界、工具台收起/展开、窄屏覆盖层
- 侧聊消息渲染与发送
- 终端、Changes、MCP 内嵌渲染
- 外接键盘快捷键与 `Esc`

验证设备为 `2560×1600`、`320dpi`（横屏 `1280×800dp`）Android 平板模拟器。
