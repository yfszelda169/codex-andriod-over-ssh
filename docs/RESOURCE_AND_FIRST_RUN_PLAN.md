# Resource Optimization and First-Run Plan

Last updated: 2026-11-27

This document records the agreed optimization backlog from the data-usage,
battery, memory, and first-run discussions. It is a working plan, not a claim
that every item is implemented.

## Current baseline

- SSH keepalive is 15 seconds.
- Initial thread discovery follows every page with a page size of 100.
- Initial thread history is five turns.
- Archived threads are fetched during connection bootstrap.
- Remote images are fetched automatically when an answer renders.
- Composer images allow up to 20 MB and are transferred as Base64 inside JSON.
- Remote images allow up to 30 MB and decode to a maximum side of 2048 pixels.
- Streaming deltas copy the UI state and re-render Markdown frequently.
- Thread refresh can repeat full paginated discovery after turn or thread events.

## Implemented in the first data-saver pass

- Three persisted policies: off, metered networks only, always.
- Metered-network detection through Android `ConnectivityManager`.
- First thread-list page only while data saver is active.
- Archived threads are not prefetched while data saver is active.
- New conversations request two history turns instead of five while data saver
  is active; older turns still load on demand.
- Remote images require an explicit tap while data saver is active.
- Thread refreshes use the first page and merge it with already loaded threads.

## Detailed data-saver settings to add

### Network policy

- Off.
- Metered networks only.
- Always.
- Per-host override for WireGuard or VPN networks that report the wrong metered
  state.
- Optional "ask when the active network changes" prompt.

### Conversation list

- First-page size: 30 / 50 / 100.
- Automatic full-history discovery: never, Wi-Fi only, always.
- Archived thread loading: on demand only or automatic.
- Refresh policy: local merge, first page, or complete pagination.
- Cached metadata TTL with stale-while-revalidate behavior.

### Conversation history

- Initial turns on metered networks: 1 / 2 / 3 / 5.
- Initial turns on Wi-Fi: 3 / 5 / 10.
- Load older turns automatically only when the user scrolls upward.
- Optional text-only history prefetch; defer images and attachments.

### Images and files

- Automatic remote-image loading: never, Wi-Fi only, always.
- Maximum automatic inline image size.
- Thumbnail-first mode with an explicit "open original" action.
- File preflight showing remote size before transfer.
- Wi-Fi-only download policy for large files.
- Resize and compress outgoing images before Base64 encoding.

### Catalogs and settings

- Cache model, permission, collaboration-mode, skill, and plugin catalogs.
- Refresh in the background only on Wi-Fi or after an explicit invalidation.
- Do not fetch composer catalogs until the composer needs them.

### Transport

- Benchmark SSH zlib compression for JSONL and command output.
- Keep one SFTP client per connection instead of opening one per file.
- Add transfer progress, cancellation, and size limits.

## Battery plan

- Adaptive keepalive: foreground 30-45 seconds, background 60-120 seconds.
- Optional background disconnect after a configurable idle period.
- Reconnect and replay history when returning to the foreground.
- Coalesce streaming deltas before updating Compose and Markdown.
- Pause expensive UI updates while the activity is stopped.
- Avoid periodic polling; retain event-driven updates.

## Memory plan

- Compress composer images to 2-4 MB before creating a data URL.
- Lower remote-image decode size to the device width or at most 1280 pixels.
- Prefer RGB_565 for opaque images and ARGB_8888 only when alpha is required.
- Configure bounded Glide memory and disk caches.
- Cap very large command/diff bodies and load older content on demand.
- Keep only the selected thread timeline in memory.
- Release decoded bitmaps when attachments leave composition.

## Measurement and acceptance

- Add start-up, connection, thread-switch, and first-token timing measurements.
- Add data counters for thread-list, history, catalog, and asset transfers.
- Add macrobenchmark or equivalent jank tests for long streaming replies.
- Test on Wi-Fi, cellular, and WireGuard-over-cellular.
- Verify that toggling data saver requires no app restart.
- Verify that the active policy is visible in settings.

## First-run onboarding specification

Initial installs should use a dedicated full-screen wizard instead of the normal
connection-list screen:

1. Welcome and prerequisites.
   - Remote computer stays online.
   - SSH is enabled and reachable.
   - Codex is installed and signed in on the remote host.
   - Explain encrypted credentials and SSH host-key verification.
2. SSH connection.
   - Display name, host, port, username.
   - Password or private-key authentication.
   - Optional private-key passphrase.
   - Automatic remote-platform detection.
3. First preferences.
   - Data-saver policy.
   - Optional default project root.
   - Explain first-page sessions, two-turn history, and manual image downloads.
4. Review and connect.
   - Show a concise summary.
   - Explain that host-key verification happens on the first connection.
   - Save, connect, and enter the workspace.
5. Connected confirmation.
   - Show imported project/thread counts when available.
   - Suggest creating a project folder or opening an existing task.

The wizard should be keyboard-aware, support back navigation between steps, and
remain visible until the connection is saved successfully.
