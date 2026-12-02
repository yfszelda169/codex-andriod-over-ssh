# Codex over SSH

**codex-andriod-over-ssh** — 一个通过 SSH 连接远端 Codex Desktop 的 Android 客户端。

**中文** | [English](README.en.md)

[![Android CI](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml/badge.svg)](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

> 本仓库：[yfszelda169/codex-andriod-over-ssh](https://github.com/yfszelda169/codex-andriod-over-ssh)
>
> 基于 Hao Liu 的 [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android) 修改。

## 简介

这是一个 Android 客户端，用来通过 SSH 连接远端 Codex Desktop。每个保存的连接对应一台远程主机；连接成功后，应用会把该主机上所有可继续的 Codex 会话导入进来，并按会话的工作目录自动归类到不同项目。

应用本身不运行本地 Agent。它通过 SSH 在远端启动 `codex app-server`，再用 JSONL 协议与之通信；真正的 Agent 运行、代码仓库访问、登录认证、工具调用和审批，都由远端安装的 Codex 处理。

No project path is configured on Android. Existing projects and conversations
come from the remote Codex history returned by `thread/list`.
The project picker can browse the configured remote root, create a named project
folder over SFTP, and start a new task directly in that folder.
Opening a conversation resumes its live app-server subscription while loading
only the latest five full turns; older turns are fetched as the chat is scrolled
to the top, with a legacy full-history fallback for older Codex hosts.

## 本分支的主要改动

- 界面和错误提示已中文化
- 新增设置页：点击齿轮进入设置，可在其中管理远程主机
- 支持跟随系统、白色主题和黑色主题
- 时间线里的命令、思考过程、工具调用和代码审查等过程块默认收起
- 支持在远端选择项目目录
- 启用 SSH keep-alive，弱网或切换网络时连接更稳定
- Codex 主机已有常驻 app-server daemon 时，自动启用断线续跑

Final answers can reference files on the Codex host with normal Markdown image
and link syntax. Remote images are fetched over the existing SSH/SFTP connection
and rendered inline; other linked files can be fetched into the app cache, then
opened or handed to Android's share/save sheet with their original filename.

The local settings include an optional mobile-data saver with three policies:
off, metered networks only (default), or always. While active it loads only the
first thread-list page, keeps the initial history to two turns, skips archived
thread prefetching, and requires an explicit tap before fetching remote images.

Each app launch begins with a half-second "Codex over SSH" splash. When a previous
host is configured, the app probes SSH in parallel; failures open a dedicated
connection-failure screen with retry and connection-settings actions.

## Install

- 一台支持密码或 PEM/OpenSSH 私钥登录的 OpenSSH 主机。
- 远端已安装 `codex`，并且能在登录 shell 中直接运行（`codex --version`）。
- 远端主机上有可用的 Codex 账号。应用会复用已有的 API Key 或 ChatGPT 登录状态；需要登录时，会走官方的设备码流程。
- 建议使用可信、权限尽量小的远程用户。

## 工作方式

Android 端不需要配置项目路径。项目和会话都来自远端 Codex 的历史记录，由 `thread/list` 返回。

打开会话后，应用会恢复与 app-server 的实时订阅，先加载最近 5 轮完整对话；向上滚动时再继续加载更早的轮次。连接旧版 Codex Desktop 时，则回退为读取完整历史。

模型和推理强度选项也来自远端，通过 `model/list` 获取。因此可选模型会跟随远端 Codex 的版本和账号配置，而不是在 Android 端硬编码。

输入区（Composer）调用的也是远端 app-server 的同一套能力，包括 Plan 模式、服务等级、权限配置、图片输入、运行中转向（steering）、目标（Goals）、上下文压缩、Fork 会话、代码审查、MCP 状态、远端技能和已安装插件。会话置顶状态保存在远端 Codex 的线程记录里，而不是只存在 Android 本地。

### 断线续跑（可选）

如果 Codex 主机已经运行官方的常驻 app-server daemon，应用会通过 Codex 自带的代理连接本机控制 socket，不需要 `nc` 或其他 bridge。手机锁屏、断网或 SSH 断开时，任务仍由主机继续执行；重新连接后可以接着查看进度和最终结果。

没有检测到常驻服务时，应用会自动回退到普通的 stdio 模式，并在会话顶部显示信息图标。点开图标可以复制一段发给 Codex 主机的说明，让主机上的 Codex 协助开启断线续跑。应用不会自动安装或启动远端常驻服务；目前自动识别 macOS 和 Linux 主机。

## 安装

本仓库目前只提供源码，还没有发布 APK。请用 Android Studio 打开本目录，或运行 `./gradlew assembleDebug` 自行构建。

也可以从 [Hao Liu 的 release](https://github.com/liuhao-labs/codex-remote-android/releases/latest) 下载原项目的 APK。安装时，Android 可能会提示允许浏览器或文件管理器安装应用。

## 源码

```bash
git clone https://github.com/yfszelda169/codex-andriod-over-ssh.git
```

## 构建

在 Android Studio 中打开本目录，或安装 JDK 17 和 Android SDK 35 后运行：

```bash
./gradlew assembleDebug
```

在已连接的模拟器或 Android 设备上运行设备端回归测试：

```bash
./gradlew connectedDebugAndroidTest
```

首次通过 SSH 连接时，应用会要求你确认主机的 SHA-256 指纹，确认后才会发送密码或私钥。此后如果主机密钥发生变化，连接会被阻止，直到你编辑该连接并清除已保存的指纹。

构建签名 release 版本前，请先设置以下环境变量：

```text
CODEX_REMOTE_KEYSTORE_PATH
CODEX_REMOTE_KEYSTORE_PASSWORD
CODEX_REMOTE_KEY_ALIAS
CODEX_REMOTE_KEY_PASSWORD
```

签名材料必须放在仓库之外。APK、keystore、本地 SDK 配置、构建缓存和 QA 截图都已被 `.gitignore` 排除。

## 致谢

本项目基于 Hao Liu 的 [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android) 修改而来，感谢原作者的设计和实现。

也感谢 [OpenAI Codex](https://github.com/openai/codex) 项目提供的 app-server 协议和开源实现。

- 原项目：Copyright 2026 Hao Liu，Apache License 2.0
- OpenAI Codex：Copyright 2025 OpenAI，Apache License 2.0
- 本分支修改：Copyright 2026 yfszelda169

本项目是非官方社区客户端，与 OpenAI 没有隶属关系，也未获得其背书。Codex 和 OpenAI 是各自权利人的商标。

## 许可证

本项目使用 [Apache License 2.0](LICENSE)。版权与归属信息见 [NOTICE](NOTICE)。
