# Codex Pad

**View, question, and take over Codex tasks on your computer from a tablet.**

Codex Pad is a standalone Android tablet client. The agent, project files, and tool execution stay on your Codex host; the tablet provides the three-pane workspace, approvals, terminal, Changes, MCP, and temporary side chat.

[中文](README.md) | [**English**](README.en.md)

[![Android CI](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml/badge.svg)](https://github.com/yfszelda169/codex-andriod-over-ssh/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)

> Current version: `0.1.0`
>
> Package: `com.codex.remote.pad`, installable alongside the phone edition
>
> Base capabilities: Codex over SSH `0.5.0`

## What it is

Codex Pad connects to your own Codex host over SSH and uses the official `codex app-server` protocol to load projects and conversations, send messages, stream output, and handle approvals.

| Good fit | Not a good fit |
| --- | --- |
| You want conversations, chat, and tools visible together in tablet landscape | You want an agent to run locally without a Codex host |
| You want temporary side questions without polluting the main conversation | You only need lightweight viewing on a phone |
| You use an external keyboard and a persistent tool panel | You cannot reach the host over SSH or a private network |

- The tablet does not run an agent and does not need Node.js, Codex, or project dependencies.
- Projects and conversations come from remote Codex history and are grouped by working directory.
- SSH credentials are encrypted with Android Keystore and never pass through a third-party cloud relay.
- The Pad edition uses its own package and version line, so it does not overwrite phone data.

## Screenshots

| Three-pane workspace | Temporary side chat | Terminal |
| --- | --- | --- |
| <img src="docs/images/pad-01-workspace.png" width="320" alt="Three-pane workspace"> | <img src="docs/images/pad-02-side-chat.png" width="320" alt="Temporary side chat"> | <img src="docs/images/pad-04-terminal.png" width="320" alt="Terminal"> |

| Changes | MCP |
| --- | --- |
| <img src="docs/images/pad-03-changes.png" width="480" alt="Changes panel"> | <img src="docs/images/pad-05-mcp.png" width="480" alt="MCP panel"> |

## How it works

```mermaid
flowchart LR
  A[Tablet three-pane workspace] -->|SSH + SFTP| B[Your Codex host]
  A -.->|ephemeral fork| B
  B --> C[codex app-server]
  B -.-> D[Official daemon<br/>optional]
  C --> E[Projects, conversations, terminal, approvals]
  D --> E
```

A normal connection starts `codex app-server --listen stdio://` on the host. If the host already runs the official daemon, Pad reconnects through `codex app-server proxy` so a task can continue after the tablet disconnects.

## Pad-only capabilities

### Three-pane workspace

At `1000dp` or wider, the workspace is fixed to:

1. A `286dp` conversation sidebar on the left.
2. The main conversation and composer in the center.
3. A `380dp` tool panel on the right.

The tool panel collapses to a `52dp` icon rail. Below `1000dp`, the tool button in the top-right opens the same panel as an overlay, so terminal, Changes, MCP, and side chat remain reachable.

### Right-side tool panel

- **Terminal**: PTY, live output, stdin, Ctrl+C, Tab, arrow keys, clear, stop, and size synchronization.
- **Changes**: per-file diff, inline comments, staging, commit, revert, and base-branch review.
- **MCP**: servers, tools, resources, OAuth, and tool invocation.
- **Side chat**: an `ephemeral=true` temporary fork of the current main conversation.

### Temporary side chat

Side chat creates a temporary thread from the current main conversation context. It does not appear in `thread/list` and does not write new turns to the main conversation history; new side-chat turns are discarded when the connection closes.

### Keyboard shortcuts

| Shortcut | Action |
| --- | --- |
| `Ctrl+N` | New task |
| `Ctrl+,` | Open settings |
| `Ctrl+Shift+T` | Open terminal |
| `Ctrl+Shift+H` | Open temporary side chat |
| `Ctrl+Shift+C` | Open Changes |
| `Ctrl+Shift+M` | Open MCP |
| `Esc` | Collapse the tool panel or overlay |

## Quick start

> [!IMPORTANT]
> **Confirm that the tablet can reach the Codex host first.**
>
> - A direct connection works when both devices are on the same LAN.
> - For remote access, configure Tailscale, Headscale, or WireGuard first.
> - If WireGuard is used in mainland China, the Codex host must also be in mainland China.
> - Do not expose SSH port 22 directly to the public internet.

### 1. One-click host setup (recommended)

Windows and macOS users can prepare the Pad host with **Codex Remote Helper**:

- Open [Codex Remote Helper](https://github.com/yfszelda169/codex-remote-helper), download the build for your platform, and run it.
- Click **Prepare**.
- The Helper checks and, when needed, installs Codex, enables SSH and SFTP, starts the official `app-server` daemon, and shows the host, port, username, and host fingerprint.
- To create a connection key, click **Generate phone key**, copy the `.key` file from Downloads to the tablet, and choose **Read from key file** in Pad.

The Helper console listens only on `127.0.0.1` and never sends the private key over the network. If you do not have a desktop or prefer manual setup, continue with the steps below.

### 2. Host requirements

- macOS or Linux (recommended), or a working Windows OpenSSH setup.
- OpenSSH Server with password or PEM/OpenSSH private-key authentication.
- SFTP enabled.
- Codex CLI installed and signed in.

Check the host from its login shell:

```bash
codex --version
codex app-server proxy --help
```

### 3. Install

Pad `0.1.0` uses the standalone package `codex-pad-0.1.0-release.apk`. It appears as **Codex Pad** and does not replace the phone edition. This branch does not yet have a GitHub Release, so build the APK using “Build from source” for now.

### 4. Connect and start

Enter the host, SSH port, username, and either a password or an OpenSSH/PEM private key.

On the first connection, Pad displays the host's SHA-256 fingerprint. Credentials are sent only after you confirm it.

After connecting, projects and conversations appear on the left. Select a conversation and type in the center. The right tool panel opens on side chat by default and can switch to terminal, Changes, or MCP.

## Features

- Three-pane workspace, collapsible tool panel, and narrow-screen tool overlay.
- Project and conversation browsing, archive, pin, rename, fork, and context compaction.
- Streaming output, steering, Plan, Goals, stop, and complete approvals.
- Models, reasoning effort, service tiers, permission profiles, and remote reply language.
- Remote `@` file search, image input, file upload, and download.
- Image, audio, and video previews, plus Android share targets.
- Temporary side chat, interactive terminal, MCP, and Changes embedded on the right.
- Completion and approval notifications, daily Token totals, themes, font scaling, and data saver.
- Eight interface languages: Simplified Chinese, Traditional Chinese, English, French, Russian, German, Spanish, and Japanese.

## Continue after disconnect

In ordinary stdio mode, the app-server process ends when SSH disconnects. With the official daemon enabled, a task can continue on the host while the tablet is locked or offline.

Enable it on macOS/Linux:

```bash
codex app-server daemon bootstrap
codex app-server daemon version
```

Check the control socket:

```bash
test -S "$HOME/.codex/app-server-control/app-server-control.sock" && echo ready
```

- `bootstrap` starts a detached managed process, not a macOS LaunchAgent or systemd boot service.
- To start automatically after a reboot, configure a login item separately.
- Continuation is primarily tested on macOS/Linux.

## Security and permissions

- Passwords, private keys, and passphrases use AES-GCM keys generated in Android Keystore.
- App data is excluded from Android backup and device transfer.
- SSH host keys are pinned after explicit confirmation; a changed key blocks the connection.
- The default remote policy is `workspace-write` with `on-request` approval. Full access requires an explicit opt-in.
- The app requests only network, network-state, notification, foreground data-sync, and wake-lock permissions. It does not request broad storage access.

Use a dedicated, least-privilege remote account and prefer Tailscale, WireGuard, or a private network for SSH.

## Requirements

### Tablet

- Android 8.0 (API 26) or newer.
- 2GB RAM can run the app; 4GB is more comfortable for the three-pane layout, terminal, and long conversations.
- At least 500MB free storage is recommended for caches, images, and files.
- The three-pane layout recommends at least `1000dp` of available width; narrower windows use the tool overlay.

### Host

- **Recommended: a Mac mini with 16GB RAM or more**, powered on 24/7 and configured not to sleep.
- Other Mac/Linux hosts should provide equivalent RAM, SSD, and network stability.
- At least 10GB free space for ordinary projects.
- Large builds, emulators, or ML workloads need more resources for the project itself.

### Compatibility

The current primary compatibility baseline is Codex CLI `0.164.0`. Other versions usually connect, but run protocol regression tests after a major Codex upgrade.

## Troubleshooting

| Symptom | Action |
| --- | --- |
| `codex: command not found` | Confirm that Codex is on the SSH login shell's `PATH` |
| Host fingerprint changed | Verify the host SSH public key; do not ignore the warning |
| File upload or preview fails | Confirm the SSH server exposes the SFTP subsystem |
| Conversation is locked by another client | Close the same conversation in Desktop or another client and retry |
| Side chat cannot start | Open a main conversation and confirm the host supports `thread/fork` with `ephemeral` |
| No three-pane layout on a narrow screen | Use the top-right tool button; side chat, terminal, Changes, and MCP remain available |

## Build from source

Requirements:

- JDK 17
- Android SDK 35

```bash
git clone --branch pad https://github.com/yfszelda169/codex-andriod-over-ssh.git
cd codex-andriod-over-ssh
./gradlew :app:assembleDebug
```

Debug APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Set these variables before building a signed release:

```text
CODEX_REMOTE_KEYSTORE_PATH
CODEX_REMOTE_KEYSTORE_PASSWORD
CODEX_REMOTE_KEY_ALIAS
CODEX_REMOTE_KEY_PASSWORD
```

```bash
./gradlew :app:assembleRelease
```

Never commit signing material or APKs.

## Documentation

- [Architecture and protocol boundaries](docs/ARCHITECTURE.md)
- [Pad layout and interaction](docs/PAD_LAYOUT.zh.md)
- [Desktop parity matrix (Chinese)](docs/DESKTOP_PARITY.zh.md)
- [Desktop parity](docs/FEATURE_PARITY.md)

## Feedback

File reproducible bugs in [GitHub Issues](https://github.com/yfszelda169/codex-andriod-over-ssh/issues) and include the Pad version, Android version, tablet model, and relevant logs.

Remove passwords, private keys, host fingerprints, personal paths, and other sensitive data before posting.

## Acknowledgements

This project is based on Hao Liu's [codex-remote-android](https://github.com/liuhao-labs/codex-remote-android).

It also thanks [OpenAI Codex](https://github.com/openai/codex) for the open-source app-server protocol and implementation.

- Original project: Copyright 2026 Hao Liu, Apache License 2.0
- OpenAI Codex: Copyright 2025 OpenAI, Apache License 2.0
- Changes in this branch: Copyright 2026 yfszelda169

This is an unofficial community client. It is not affiliated with or endorsed by OpenAI.

## License

[Apache License 2.0](LICENSE). See [NOTICE](NOTICE) for copyright and attribution details.
