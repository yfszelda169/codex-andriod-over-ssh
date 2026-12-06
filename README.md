# Codex Pad

**在平板上查看、追问和接手电脑上的 Codex 任务。**

Codex Pad 是独立的 Android 平板客户端。Agent、项目文件和工具调用始终留在你的 Codex 主机上；平板负责三栏工作区、审批、终端、Changes、MCP 和临时侧聊。

[**中文**](README.md) | [English](README.en.md)

[![Android CI](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml/badge.svg)](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

> 当前版本：`0.1.0`
>
> 安装包：`com.codex.remote.pad`，可与手机版共存
>
> 基础能力来自：Codex over SSH `0.5.0`

## 它是什么

Codex Pad 通过 SSH 连接你自己的 Codex 主机，并使用官方 `codex app-server` 协议加载项目与会话、发送消息、查看流式输出和处理审批。

| 适合 | 不适合 |
| --- | --- |
| 想在平板横屏上同时查看会话、对话和工具 | 想在没有 Codex 主机的情况下本地运行 Agent |
| 想用临时侧聊追问，而不污染主会话历史 | 只想在手机上完成轻量查看 |
| 需要外接键盘和常驻工具面板 | 不能通过 SSH 或私有网络访问主机 |

- 平板不运行 Agent，不需要安装 Node.js、Codex 或项目依赖。
- 项目与会话来自远端 Codex 历史，并按工作目录归档。
- SSH 凭据由 Android Keystore 加密，不经过第三方云中转。
- Pad 使用独立包名和版本线，不覆盖手机版数据。

## 截图

| 三栏工作区 | 临时侧聊 | 终端 |
| --- | --- | --- |
| <img src="docs/images/pad-01-workspace.png" width="320" alt="三栏工作区"> | <img src="docs/images/pad-02-side-chat.png" width="320" alt="临时侧聊"> | <img src="docs/images/pad-04-terminal.png" width="320" alt="终端"> |

| Changes | MCP |
| --- | --- |
| <img src="docs/images/pad-03-changes.png" width="480" alt="Changes 面板"> | <img src="docs/images/pad-05-mcp.png" width="480" alt="MCP 面板"> |

## 工作方式

```mermaid
flowchart LR
  A[平板三栏工作区] -->|SSH + SFTP| B[你的 Codex 主机]
  A -.->|ephemeral fork| B
  B --> C[codex app-server]
  B -.-> D[官方 daemon<br/>可选]
  C --> E[项目、会话、终端、审批]
  D --> E
```

普通连接会在主机上启动 `codex app-server --listen stdio://`。如果主机已经运行官方 daemon，Pad 会通过 `codex app-server proxy` 重连，使任务在平板断线后继续运行。

## Pad 专属能力

### 三栏工作区

可用宽度达到 `1000dp` 时，工作区固定为：

1. 左侧会话栏，默认 `286dp`。
2. 中间主对话与输入区。
3. 右侧 `380dp` 工具台。

工具台可收成 `52dp` 图标栏。宽度不足 `1000dp` 时，右上角的工具按钮会打开同一套工具台覆盖层；不会丢失终端、Changes、MCP 或侧聊入口。

### 右侧工具台

- **终端**：PTY、实时输出、stdin、Ctrl+C、Tab、方向键、清屏、停止和尺寸同步。
- **Changes**：逐文件 diff、行内评论、暂存、提交、撤销和基线分支审查。
- **MCP**：服务器、工具、资源、OAuth 和工具调用。
- **侧聊**：从当前主会话创建 `ephemeral=true` 的临时 Fork。

### 临时侧聊

侧聊基于当前主会话的上下文创建临时线程。它不会出现在 `thread/list` 中，也不写入主会话历史；关闭或断线后不保留新的侧聊回合。

### 键盘快捷键

| 快捷键 | 操作 |
| --- | --- |
| `Ctrl+N` | 新建任务 |
| `Ctrl+,` | 打开设置 |
| `Ctrl+Shift+T` | 打开终端 |
| `Ctrl+Shift+H` | 打开临时侧聊 |
| `Ctrl+Shift+C` | 打开 Changes |
| `Ctrl+Shift+M` | 打开 MCP |
| `Esc` | 收起工具台或覆盖层 |

## 快速开始

> [!IMPORTANT]
> **先确认平板能访问 Codex 主机。**
>
> - 同一局域网可以直接连接。
> - 跨网络时先配置 Tailscale、Headscale 或 WireGuard。
> - 在中国境内使用 WireGuard 时，Codex 主机也必须在中国境内。
> - 不要把 SSH 的 22 端口直接暴露到公网。

### 1. 一键部署主机（推荐）

Windows 或 macOS 用户可以使用 **Codex Remote Helper** 一键部署 Pad 所需的主机环境：

- 打开 [Codex Remote Helper](https://github.com/yfszelda169/codex-remote-helper)，下载并运行对应平台版本。
- 点击“一键准备”。
- Helper 会检查并按需安装 Codex、开启 SSH 与 SFTP、启动官方 `app-server` daemon，并显示连接地址、端口、用户名和主机指纹。
- 需要密钥时点击“生成手机密钥”，把下载目录中的 `.key` 文件传到平板，在 Pad 中选择“从密钥文件读取”。

Helper 的本机控制台只监听 `127.0.0.1`，不会通过网络发送私钥。没有桌面环境或不想使用 Helper 时，继续按下面的手动步骤配置。

### 2. 主机要求

- macOS 或 Linux（推荐），或可用的 Windows OpenSSH 环境。
- OpenSSH Server，支持密码或 PEM/OpenSSH 私钥登录。
- SFTP 已启用。
- Codex CLI 已安装并登录。

在主机的登录终端中确认：

```bash
codex --version
codex app-server proxy --help
```

### 3. 安装

Pad `0.1.0` 使用独立安装包 `codex-pad-0.1.0-release.apk`。安装后显示为 **Codex Pad**，不会覆盖手机版；当前分支尚未发布 GitHub Release，可先按“从源码构建”生成 APK。

### 4. 连接并开始

填写主机地址、SSH 端口、用户名，以及密码或 OpenSSH/PEM 私钥。

首次连接会显示 SSH 主机的 SHA-256 指纹。确认指纹后，Pad 才会发送认证信息。

连接成功后，左侧会出现项目与会话；选择会话，在中间输入消息。右侧工具台默认打开侧聊页，也可以切到终端、Changes 或 MCP。

## 主要功能

- 三栏工作区、可收起工具台和窄屏工具覆盖层。
- 项目与会话浏览、归档、置顶、重命名、Fork 和上下文压缩。
- 流式输出、运行中追加、Plan、Goals、停止和完整审批。
- 模型、推理强度、服务等级、权限配置和远端回复语言。
- `@` 远端文件模糊搜索、图片输入、文件上传和下载。
- 图片、音频和视频预览，以及 Android 分享入口。
- 临时侧聊、交互式终端、MCP 和 Changes 内嵌在右侧。
- 任务完成与审批通知、今日 Token 统计、主题、字号和流量节省。
- 八种界面语言：简体中文、繁体中文、英语、法语、俄语、德语、西班牙语和日语。

## 断线续跑

普通 stdio 模式下，SSH 断开时 app-server 进程会结束。启用官方 daemon 后，平板锁屏或断网时任务仍会在主机上继续。

macOS/Linux 上启用：

```bash
codex app-server daemon bootstrap
codex app-server daemon version
```

检查控制 socket：

```bash
test -S "$HOME/.codex/app-server-control/app-server-control.sock" && echo ready
```

- `bootstrap` 启动的是托管后台进程，不是 macOS LaunchAgent 或 systemd 开机服务。
- 需要重启后自动运行，请额外配置登录启动项。
- 断线续跑主要在 macOS/Linux 验证。

## 安全与权限

- 密码、私钥和口令使用 Android Keystore 中的 AES-GCM 密钥加密。
- App 数据不进入 Android 备份和设备迁移。
- SSH 主机指纹首次显式确认；密钥变化后连接会被阻止。
- 默认远端权限为 `workspace-write` + `on-request`；完全访问需要明确开启。
- App 只申请网络、网络状态、通知、前台数据同步和唤醒锁权限，不申请广泛存储权限。

使用专用、低权限的远端账号，并优先通过 Tailscale、WireGuard 或内网访问 SSH。

## 系统要求

### 平板

- Android 8.0（API 26）及以上。
- 2GB 内存可运行；4GB 内存更适合三栏、终端和长会话。
- 建议预留 500MB 以上用于缓存、图片和文件。
- 三栏布局建议至少 `1000dp` 可用宽度；更窄窗口使用工具覆盖层。

### 主机

- **推荐：16GB 内存或以上的 Mac mini**，保持 24 小时开机且不休眠。
- 其他 Mac/Linux 主机建议达到同等内存、SSD 和网络稳定性。
- 普通项目至少预留 10GB 可用空间。
- 大型编译、模拟器或机器学习任务按项目本身要求配置。

### 兼容性

当前重点验证基线为 Codex CLI `0.164.0`。其他版本通常可以连接，但跨大版本升级后应先做协议回归测试。

## 常见问题

| 现象 | 处理 |
| --- | --- |
| `codex: command not found` | 确认 Codex 在 SSH 登录 shell 的 `PATH` 中 |
| 提示主机指纹变化 | 先核对主机的 SSH 公钥，不要直接忽略 |
| 不能上传或预览文件 | 确认 SSH 服务启用了 SFTP subsystem |
| 会话被其他客户端占用 | 关闭 Desktop 或其他客户端中的同一会话后重试 |
| 侧聊无法创建 | 先打开一个主会话，并确认远端支持 `thread/fork` 的 `ephemeral` 参数 |
| 窄屏看不到三栏 | 点击右上角工具按钮；侧聊、终端、Changes 和 MCP 仍可用 |

## 从源码构建

要求：

- JDK 17
- Android SDK 35

```bash
git clone --branch pad https://github.com/yfszelda169/codex-andriod-over-ssh.git
cd codex-andriod-over-ssh
./gradlew :app:assembleDebug
```

Debug APK：

```text
app/build/outputs/apk/debug/app-debug.apk
```

签名 release 前设置：

```text
CODEX_REMOTE_KEYSTORE_PATH
CODEX_REMOTE_KEYSTORE_PASSWORD
CODEX_REMOTE_KEY_ALIAS
CODEX_REMOTE_KEY_PASSWORD
```

```bash
./gradlew :app:assembleRelease
```

签名材料和 APK 不要提交到仓库。

## 文档

- [架构与协议边界](docs/ARCHITECTURE.md)
- [Pad 布局与交互](docs/PAD_LAYOUT.zh.md)
- [桌面功能对照](docs/DESKTOP_PARITY.zh.md)
- [Desktop parity matrix](docs/FEATURE_PARITY.md)

## 反馈

请在 [GitHub Issues](https://github.com/yfszelda169/codex-andriod-over-ssh/issues) 提交可复现的问题，并附上 Pad 版本、Android 版本、平板型号和相关日志。

提交前请移除密码、私钥、主机指纹、个人路径和其他敏感信息。

## 致谢

本项目基于 Hao Liu 的 [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android) 修改而来。

也感谢 [OpenAI Codex](https://github.com/openai/codex) 提供的 app-server 协议和开源实现。

- 原项目：Copyright 2026 Hao Liu，Apache License 2.0
- OpenAI Codex：Copyright 2025 OpenAI，Apache License 2.0
- 本分支修改：Copyright 2026 yfszelda169

本项目是非官方社区客户端，与 OpenAI 没有隶属关系，也未获得其背书。

## 许可证

[Apache License 2.0](LICENSE)。版权与归属信息见 [NOTICE](NOTICE)。
