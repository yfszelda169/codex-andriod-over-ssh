# Codex Android over SSH

**codex-andriod-over-ssh** — an Android client for Codex Desktop reached over SSH.

[中文](README.md) | **English**

[![Android CI](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml/badge.svg)](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

> Repository: [yfszelda169/codex-andriod-over-ssh](https://github.com/yfszelda169/codex-andriod-over-ssh)
>
> Based on Hao Liu's [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android).

## Overview

An Android client for Codex Desktop reached over SSH. A saved connection represents one host; after connecting, the app imports every resumable remote Codex conversation and groups projects from each thread's working directory.

The app does not run a local agent: it starts `codex app-server` remotely and speaks its JSONL protocol over SSH. Agent execution, repository access, authentication, tools, and approvals remain owned by the remote Codex installation.

Implementation notes and the audited Codex source boundary are documented in [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md). The current Desktop parity matrix and known gaps are tracked in [`docs/FEATURE_PARITY.md`](docs/FEATURE_PARITY.md).

## Fork features

- Chinese UI and translated error messages
- Settings screen: the gear opens Settings, where remote hosts are managed
- Timeline process blocks (commands, reasoning, tool calls, code review) are collapsed by default
- Remote project directory picker
- SSH keep-alive for unstable or changing networks

## Remote host requirements

- OpenSSH access with a password or PEM/OpenSSH private key.
- `codex` installed and available from the remote login shell (`codex --version`).
- A Codex account on the remote host. Existing API-key/ChatGPT auth is reused; when required, the app can start Codex's remote ChatGPT device-code login.
- A trusted, least-privilege remote user.

## How it works

No project path is configured on Android. Existing projects and conversations come from the remote Codex history returned by `thread/list`.

Opening a conversation resumes its live app-server subscription while loading only the latest five full turns; older turns are fetched as the chat is scrolled to the top, with a legacy full-history fallback for older Codex Desktop versions.

The model and reasoning pickers are also remote data. They are loaded from `model/list`, so the choices follow the Codex version and account configured on that SSH host rather than a hard-coded Android catalog.

The composer uses the same remote app-server surfaces for Plan mode, service tiers, permission profiles, image input, running-turn steering, Goals, context compaction, forks, code review, MCP status, remote skills and installed plugins. Task pins are stored on the remote Codex thread rather than only on Android.

## Install

This repository is currently source-first and does not publish an APK. Use Android Studio, or run `./gradlew assembleDebug` to build it yourself.

The original project's APK is available from [Hao Liu's release](https://github.com/liuhao-labs/codex-remote-android/releases/latest). Android may ask you to allow installation from your browser or file manager.

## Source

```bash
git clone https://github.com/yfszelda169/codex-andriod-over-ssh.git
```

## Build

Open this directory in Android Studio, or run the following with JDK 17 and Android SDK 35 installed:

```bash
./gradlew assembleDebug
```

Run the device-side regression suite on a connected emulator or Android device:

```text
./gradlew connectedDebugAndroidTest
```

The first SSH handshake asks you to verify its SHA-256 host-key fingerprint before any password or private key is sent. Subsequent key changes are blocked until the saved fingerprint is explicitly cleared by editing the connection.

To produce a signed release build, provide these environment variables before running `./gradlew assembleRelease`:

```text
CODEX_REMOTE_KEYSTORE_PATH
CODEX_REMOTE_KEYSTORE_PASSWORD
CODEX_REMOTE_KEY_ALIAS
CODEX_REMOTE_KEY_PASSWORD
```

Signing material must remain outside the repository. APKs, keystores, local SDK configuration, build caches, and QA captures are excluded by `.gitignore`.

## Acknowledgements

This project is based on Hao Liu's [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android). Thanks to the original author for the design and implementation.

Thanks also to the [OpenAI Codex](https://github.com/openai/codex) project for the app-server protocol and open-source implementation.

- Original project: Copyright 2026 Hao Liu, Apache License 2.0
- OpenAI Codex: Copyright 2025 OpenAI, Apache License 2.0
- Fork modifications: Copyright 2026 yfszelda169

This is an unofficial community client. It is not affiliated with or endorsed by OpenAI. Codex and OpenAI are trademarks of their respective owners.

## License

Licensed under the [Apache License 2.0](LICENSE). See [NOTICE](NOTICE) for copyright and attribution notices.
