# Desktop feature parity audit

Audit baseline:

- Codex Desktop `26.721.4979.0` command registrations and remote-host request bridge.
- Open-source Codex app-server schema from `codex-rs/app-server-protocol`.
- Android remains an SSH client only; agent execution stays on the remote host.

Android `0.4.0` adds:

- Git stage, unstage, commit, per-file revert, base-branch review selection, and
  lightweight syntax highlighting.
- Local completion/approval notifications with thread deep links and a settings
  toggle.
- Persistent failed-composer recovery across process restarts.
- Inbound Android text/image/file shares and in-app audio/video previews.

## Implemented remote workflow

| Area | Android support |
| --- | --- |
| Host discovery | Imports every active remote thread with cursor pagination and no project filter; groups projects by thread `cwd`. |
| Projects | Browse the configured root, create named project folders over SFTP, open a new task in the selected folder, or work without a project. |
| Data saver | Optional off / metered-only / always policy limits the first thread page, initial history to two turns, archived prefetching, and automatic image downloads. |
| Thread lifecycle | Start, paginated resume, rename, pin, archive, browse archived tasks, unarchive, permanently delete, fork, and compact. |
| Turns | Load the latest five full turns first, fetch older pages at the top with `thread/turns/list`, preserve scroll position, start, stream, steer, interrupt, and render every current `ThreadItem` variant. |
| Composer | Desktop-style plus menu, `@` fuzzy workspace file search, remote file/folder references, Android image input, generic Android file upload over SFTP, Goal/Plan actions, remote skill/plugin `$` mentions, slash commands, model, reasoning, service tier, collaboration mode, and permissions. |
| Commands | `/compact`, `/feedback`, `/fork`, `/goal`, `/init`, `/mcp`, `/model`, `/new`, `/plan`, `/reasoning`, `/review-mode`, and `/status`, plus task-management shortcuts. |
| Goals | Desktop-style removable Goal marker for the next composer submission, plus read, create, edit, pause, resume, clear, and continue persisted remote goals. |
| Review and file changes | Render a Changes page with per-file diffs, inline comments, stage/unstage, commit, revert, base-branch review, and syntax highlighting. |
| Remote assets | Resolve `sandbox:`, absolute, home-relative, and thread-relative Markdown paths; fetch images and files over the existing SSH/SFTP connection; render image attachments; and open or share saved files with their original filenames. |
| Long conversations | Open at the latest message, load older turns incrementally while scrolling upward, preserve the visible anchor during prepend, and show a return-to-latest button away from the bottom. |
| MCP | Show server/tool/resource status, start OAuth, observe completion, and reload remote MCP configuration. |
| Authentication | Reuse remote auth and support the ChatGPT device-code flow. |
| Approvals | Command, file-change, permission, and structured user-input requests. |
| Diagnostics | Context and rate-limit status, app-server warnings, feedback upload, and SSH host-key pinning. |

## Remaining gaps

### High priority

- Rich Git review: stage/unstage, commit, per-file revert, base-branch review, and syntax highlighting are available; commit history, graph navigation, and detached review delivery remain.
- Edit or undo a historical turn. The protocol's `thread/rollback` is deprecated and does not restore repository changes; a correct implementation must restore both conversation history and affected files.
- Terminal sessions and interactive input are implemented; richer terminal
  session management and history remain.
- MCP extended-form elicitation, MCP App HTML surfaces, resource browsing, and direct MCP tool invocation.
- Plugin management: marketplace browsing, install/uninstall/update, authentication policy, plugin details, and sharing. Android currently loads installed plugins for `$` mentions only. The public protocol marks several plugin management methods as under development.

### Composer and media

- Fuzzy remote file search is available from the `@` composer menu; inbound
  Android shares now import text, images, and files into the composer.
- Audio/video remote previews are available. Audio attachments, dictation,
  realtime voice, and a complete generated-media library remain.
- Temporary `/side` chats are implemented on the Pad branch with `thread/fork` and
  `ephemeral=true`; the phone edition still omits them because of screen size.
- Memories controls, personality selection, and auto-review-denial approval shortcuts.
- Historical-turn fork selection through `thread/fork.lastTurnId`; current fork copies the complete task.

### Settings and account

- Enable/disable skills, add extra skill roots, view full skill/plugin details, and manage Hooks.
- Full remote config editor, experimental feature switches, account logout, usage history, earned rate-limit resets, and workspace messages.
- Notification completion/approval alerts and a master toggle are available.
  Grouping, quiet hours, desktop automations, app connectors, and Remote Control
  relay pairing remain.
- Today's input, output, and total token counts are available in Settings.
  The values are accumulated from per-thread deltas and persisted across restarts;
  a full account center and historical usage browser remain out of scope.

### SSH and platform integration

- OpenSSH config expansion, ProxyJump, SSH agent or hardware-key authentication, and managed relay pairing.
- Remote file open-in-editor actions, deep links, desktop notifications, and generalized inbound Android share targets.

These gaps should not be represented as working until their app-server request,
notification handling, UI state, error state, and non-destructive verification
are all implemented.
