# Cover return and Pocket List — 6.46 migration candidate

- Confirmed Samsung Home signals are handled after 60 ms (220 ms after Overview); duplicate broadcasts no longer extend the pending wait.
- When a Home signal is absent, the eligible, unlocked, awake cover uses a bounded 300 / 450 / 650 ms return-check interval instead of 950 / 1,800 / 2,400 ms. Android 15+ queries only activity resume events. No new permission or screen-off polling is introduced.
- App-launch handoff, entrance motion, and the approved 6.45 release remain untouched.
- Pocket List has an expandable inline card even without a pinned note: New note and Notes in the empty state; Edit note and Notes when pinned; Done next for an incomplete checklist. The quick Done action remains in the compact card.
- Expansion collapses on Back, a different idle/activity card, hidden/locked cover or return from another app.

Verification: Android resources and complete Java source compile; 100 source regression tests, 45 Home-policy checks, battery scheduling checks, and all five Pocket List action states pass. Physical Samsung firmware timing and visual layout require on-device verification. A private 6.46 migration APK was generated with a new persistent signer; Android requires a one-time uninstall/reinstall only after exporting a backup. Restore on the first setup screen. Device permissions and Android widget bindings must be set up again. The older signed 6.45 release remains available.

The original 6.45 APK backup whitelist was inspected, and migration compatibility now accepts the legacy status-bar, grid, Now Playing, bottom-slot and idle-card settings in addition to previous settings. Backup archive round-trip and invalid-file tests passed. No private signing material is committed. This candidate is not yet a public release; physical cover testing is pending.
