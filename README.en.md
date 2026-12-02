# Codex Android over SSH

**codex-andriod-over-ssh** — an Android client that connects to a remote Codex Desktop over SSH.

[中文](README.md) | **English**

[![Android CI](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml/badge.svg)](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

> Repository: [yfszelda169/codex-andriod-over-ssh](https://github.com/yfszelda169/codex-andriod-over-ssh)
>
> Based on Hao Liu's [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android).

## Overview

This is an Android client for connecting to a remote Codex Desktop over SSH. Each saved connection represents one remote host. After connecting, the app imports every resumable Codex conversation on that host and groups them into projects by each conversation's working directory.

The app does not run a local agent. It starts `codex app-server` on the remote host over SSH and communicates with it using the JSONL protocol. Agent execution, repository access, authentication, tool calls, and approvals are all handled by the remote Codex installation.

Implementation details and the scope of Codex source reuse are documented in [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md); the desktop parity matrix and known gaps are tracked in [`docs/FEATURE_PARITY.md`](docs/FEATURE_PARITY.md).

## Fork highlights

- Chinese UI and error messages
- New Settings screen: tap the gear to manage remote hosts
- System, light, and dark appearance modes
- Timeline blocks for commands, reasoning, tool calls, and code review are collapsed by default
- Project directory picker for the remote host
- SSH keep-alive for unstable or changing networks
- Automatic continuation across disconnects when the Codex host already runs the app-server daemon

## Remote host requirements

- An OpenSSH host that accepts password or PEM/OpenSSH private-key authentication.
- `codex` installed and available from the remote login shell (`codex --version`).
- A Codex account on the remote host. The app reuses existing API-key or ChatGPT authentication; when needed, it can start Codex's official device-code login.
- A trusted remote user with the least privileges necessary.

## How it works

You don't configure project paths on Android. Projects and conversations come from the remote Codex history returned by `thread/list`.

When you open a conversation, the app resumes its live app-server subscription and loads the latest five complete turns. As you scroll up, it fetches older turns; for older Codex Desktop versions, it falls back to loading the full history.

The model and reasoning pickers are also populated from the remote host. They load from `model/list`, so the available choices follow the Codex version and account on that SSH host instead of a hard-coded catalog in the Android app.

The composer uses the same app-server capabilities as the desktop client, including Plan mode, service tiers, permission profiles, image input, mid-turn steering, Goals, context compaction, forks, code review, MCP status, remote skills, and installed plugins. Conversation pins are stored on the remote Codex thread, not just locally on Android.

### Optional disconnect continuation

When the Codex host already runs the official app-server daemon, the app connects to its local control socket through Codex's built-in proxy, with no `nc` or other bridge. A task keeps running while the phone is locked, offline, or disconnected, and the result is available after reconnecting.

Without the daemon, the app falls back to ordinary stdio mode and shows an info icon in the conversation header. The icon opens a copyable message that can be sent to Codex on the host to enable continuation. The app never installs or starts a remote service automatically; automatic detection currently supports macOS and Linux hosts.

## Install

This repository currently provides source code only and does not publish an APK. Open the project in Android Studio, or run `./gradlew assembleDebug` to build it yourself.

You can also download the original project's APK from [Hao Liu's release](https://github.com/liuhao-labs/codex-remote-android/releases/latest). Android may ask you to allow installation from your browser or file manager.

## Source

```bash
git clone https://github.com/yfszelda169/codex-andriod-over-ssh.git
```

## Build

Open this directory in Android Studio, or install JDK 17 and Android SDK 35 and run:

```bash
./gradlew assembleDebug
```

Run the device-side regression suite on a connected emulator or Android device:

```text
./gradlew connectedDebugAndroidTest
```

On the first SSH connection, the app asks you to verify the host's SHA-256 fingerprint before sending any password or private key. If the host key changes later, the connection is blocked until you edit the connection and clear the saved fingerprint.

To build a signed release, set the following environment variables before running `./gradlew assembleRelease`:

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

This is an unofficial community client. It is not affiliated with OpenAI and is not endorsed by OpenAI. Codex and OpenAI are trademarks of their respective owners.

## License

Licensed under the [Apache License 2.0](LICENSE). See [NOTICE](NOTICE) for copyright and attribution notices.
