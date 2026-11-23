# Codex Android over SSH

**codex-andriod-over-ssh** — 通过 SSH 连接远程 Codex Desktop 的 Android 客户端。

**中文** | [English](README.en.md)

[![Android CI](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml/badge.svg)](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

> 本仓库：[yfszelda169/codex-andriod-over-ssh](https://github.com/yfszelda169/codex-andriod-over-ssh)
>
> 基于 Hao Liu 的 [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android) 修改。

## 简介

这是一个通过 SSH 连接远程 Codex Desktop 的 Android 客户端。每个保存的连接对应一台主机；连接后，应用会导入该主机上所有可恢复的 Codex 会话，并按每个会话的工作目录对项目进行分组。

应用本身不运行本地 Agent：它通过 SSH 在远端启动 `codex app-server`，并使用 JSONL 协议通信。Agent 执行、仓库访问、认证、工具和审批都由远端 Codex 安装负责。

实现说明与 Codex 源码边界见 [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)；桌面端功能对照和已知差距见 [`docs/FEATURE_PARITY.md`](docs/FEATURE_PARITY.md)。

## 本分支特性

- 中文界面与中文错误提示
- 设置页：齿轮进入设置，可管理远程主机
- 时间线中的命令、思考、工具调用、代码审查等过程块默认折叠
- 远程项目目录选择器
- SSH keep-alive，改善弱网或切网时的连接稳定性

## 远程主机要求

- 可通过密码或 PEM/OpenSSH 私钥访问的 OpenSSH。
- 远端已安装 `codex`，且登录 shell 可直接运行（`codex --version`）。
- 远端主机上有可用的 Codex 账号。应用会复用已有的 API Key/ChatGPT 认证；需要时可通过官方的设备码流程登录。
- 建议使用可信、最小权限的远程用户。

## 工作方式

Android 端不配置项目路径。已存在的项目和会话来自远端 Codex 历史，通过 `thread/list` 返回。

打开会话时，应用会恢复实时的 app-server 订阅，只加载最近五个完整 turn；向上滚动时会继续拉取更早的 turn，并为旧版 Codex Desktop 保留完整的回退读取方式。

模型和推理选择器同样来自远端数据，通过 `model/list` 加载。因此可选模型会跟随远端 Codex 版本和账号配置，而不是写死在 Android 端。

Composer 使用远端 app-server 的同一套能力，包括 Plan 模式、服务等级、权限配置、图片输入、运行中 steering、Goals、上下文压缩、fork、代码审查、MCP 状态、远端技能和已安装插件。任务置顶状态保存在远端 Codex 会话上，而不是只存在 Android 本地。

## 安装

本仓库目前以源码为主，尚未发布 APK。请使用 Android Studio，或运行 `./gradlew assembleDebug` 自行构建。

原项目的 APK 可在 [Hao Liu 的 release](https://github.com/liuhao-labs/codex-remote-android/releases/latest) 下载。安装时 Android 可能要求允许浏览器或文件管理器安装应用。

## 源码

```bash
git clone https://github.com/yfszelda169/codex-andriod-over-ssh.git
```

## 构建

用 Android Studio 打开本目录，或安装 JDK 17 和 Android SDK 35 后运行：

```bash
./gradlew assembleDebug
```

在已连接的模拟器或 Android 设备上运行设备端回归测试：

```bash
./gradlew connectedDebugAndroidTest
```

首次 SSH 握手会要求确认主机的 SHA-256 指纹，确认后才发送密码或私钥。之后主机密钥若发生变化，连接会被阻止，直到手动编辑连接并清除已保存的指纹。

构建签名的 release 版本前，请设置以下环境变量：

```text
CODEX_REMOTE_KEYSTORE_PATH
CODEX_REMOTE_KEYSTORE_PASSWORD
CODEX_REMOTE_KEY_ALIAS
CODEX_REMOTE_KEY_PASSWORD
```

签名材料必须放在仓库之外。APK、keystore、本地 SDK 配置、构建缓存和 QA 截图都已被 `.gitignore` 排除。

## 致谢

本项目基于 Hao Liu 的 [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android) 修改而来，感谢原作者的设计与实现。

同时感谢 [OpenAI Codex](https://github.com/openai/codex) 项目提供的 app-server 协议与开源实现。

- 原项目：Copyright 2026 Hao Liu，Apache License 2.0
- OpenAI Codex：Copyright 2025 OpenAI，Apache License 2.0
- 本分支修改：Copyright 2026 yfszelda169

本项目是非官方社区客户端，与 OpenAI 无隶属或背书关系。Codex 和 OpenAI 是其各自权利人的商标。

## 许可证

本项目使用 [Apache License 2.0](LICENSE)。版权与归属信息见 [NOTICE](NOTICE)。
