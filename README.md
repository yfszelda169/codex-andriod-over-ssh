# Codex Android over SSH

**Codex Remote for Android** — 通过 SSH 连接远程 Codex 主机的 Android 客户端。

[![Android CI](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml/badge.svg)](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

> 本仓库：[yfszelda169/codex-andriod-over-ssh](https://github.com/yfszelda169/codex-andriod-over-ssh)  
> 基于 Hao Liu 的 [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android) 修改。

An Android client for Codex hosts reached over SSH. A saved connection represents
one host; after connecting, the app imports every resumable remote Codex
conversation and groups projects from each thread's working directory. The app
does not run a local agent: it starts `codex app-server` remotely and speaks its
JSONL protocol over SSH.

Implementation notes and the audited Codex source boundary are documented in
[`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).
The current Desktop parity matrix and known gaps are tracked in
[`docs/FEATURE_PARITY.md`](docs/FEATURE_PARITY.md).

## 本分支特性

- 中文界面与中文错误提示
- 设置页：齿轮进入设置，可管理远程主机
- 时间线中的命令、思考、工具调用、代码审查等过程块默认折叠
- 远程项目目录选择器
- SSH keep-alive，改善弱网或切网时的连接稳定性

## Remote host requirements

- OpenSSH access with a password or PEM/OpenSSH private key.
- `codex` installed and available from the remote login shell (`codex --version`).
- A Codex account on the remote host. Existing API-key/ChatGPT auth is reused;
  when required, the app can start Codex's remote ChatGPT device-code login.
- A trusted, least-privilege remote user.

No project path is configured on Android. Existing projects and conversations
come from the remote Codex history returned by `thread/list`.
Opening a conversation resumes its live app-server subscription while loading
only the latest five full turns; older turns are fetched as the chat is scrolled
to the top, with a legacy full-history fallback for older Codex hosts.

The model and reasoning pickers are also remote data. They are loaded from
`model/list`, so the choices follow the Codex version and account configured on
that SSH host rather than a hard-coded Android catalog.

The composer uses the same remote app-server surfaces for Plan mode, service
tiers, permission profiles, image input, running-turn steering, Goals, context
compaction, forks, code review, MCP status, remote skills and installed plugins.
Task pins are stored on the remote Codex thread rather than only on Android.

## Install

本仓库目前以源码为主，尚未发布 APK。请使用 Android Studio，或运行
`./gradlew assembleDebug` 自行构建。

原项目的 APK 可在
[Hao Liu 的 release](https://github.com/liuhao-labs/codex-remote-android/releases/latest)
下载。安装时 Android 可能要求允许浏览器或文件管理器安装应用。

The project is an unofficial community client. It is not affiliated with or
endorsed by OpenAI. Codex and OpenAI are trademarks of their respective owner.

## 源码

```bash
git clone https://github.com/yfszelda169/codex-andriod-over-ssh.git
```

## Build

Open this directory in Android Studio, or run `./gradlew assembleDebug` with
JDK 17 and Android SDK 35 installed.

Run the device-side regression suite on a connected emulator or Android device:

```text
./gradlew connectedDebugAndroidTest
```

The first SSH handshake asks you to verify its SHA-256 host-key fingerprint
before any password or private key is sent. Subsequent key changes are blocked
until the saved fingerprint is explicitly cleared by editing the connection.

To produce a signed release build, provide these environment variables before
running `./gradlew assembleRelease`:

```text
CODEX_REMOTE_KEYSTORE_PATH
CODEX_REMOTE_KEYSTORE_PASSWORD
CODEX_REMOTE_KEY_ALIAS
CODEX_REMOTE_KEY_PASSWORD
```

Signing material must remain outside the repository. APKs, keystores, local SDK
configuration, build caches, and QA captures are excluded by `.gitignore`.

## 致谢

本项目基于 Hao Liu 的
[codex-remote-android](https://github.com/liuhao-labs/codex-remote-android)
修改而来，感谢原作者的设计与实现。

同时感谢 [OpenAI Codex](https://github.com/openai/codex) 项目提供的
app-server 协议与开源实现。

- 原项目：Copyright 2026 Hao Liu，Apache License 2.0
- OpenAI Codex：Copyright 2025 OpenAI，Apache License 2.0
- 本分支修改：Copyright 2026 yfszelda169

本项目是非官方社区客户端，与 OpenAI 无隶属或背书关系。Codex 和 OpenAI
是其各自权利人的商标。

## License

Licensed under the [Apache License 2.0](LICENSE). See [NOTICE](NOTICE) for
copyright and attribution notices.
