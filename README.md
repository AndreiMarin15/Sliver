# Sliver

Sliver is a launcher for the Samsung Galaxy Z Flip cover display. Direct Cover is opt-in and does not replace Android’s inner Home. The Samsung cover widget and optional inner Home remain separate choices.

Sliver supports Continuous List, Favorites + Scrub, and Tap Pages. It also has app search, cover themes and clocks, an agenda, and optional notification and playback controls. Samsung decides which third-party activities can open while the device is folded.

## Downloads

| Build | Release |
| --- | --- |
| **5.18 · Stable** | [Release notes and signed APK](https://github.com/AndreiMarin15/Sliver/releases/tag/v5.18) |
| **5.36 · Preview** | [Showcase build, release notes, and signed APK](https://github.com/AndreiMarin15/Sliver/releases/tag/v5.36) |

Download the `.apk` under **Assets**. Open Sliver after installing and follow its cover widget setup. Calendar and notification access are optional. If Play Protect blocks a first install, keep protection enabled.

This repository contains the maintained Android Java source reconstructed for the 6.45-era release (version code 281). See [Source reconciliation](SOURCE-RECONCILIATION.md) for provenance, verification, and the distinction between a local build and the independently signed release.

## Build from source

Use a Java Development Kit (JDK 17 recommended), Android SDK Platform 35, Android SDK Build-Tools 35.0.1, [Eclipse ECJ 3.38.0](https://central.sonatype.com/artifact/org.eclipse.jdt/ecj/3.38.0), Bash, and Zip. Install the SDK packages with Android Studio or `sdkmanager "platforms;android-35" "build-tools;35.0.1"`.

```sh
export ANDROID_SDK_ROOT="/path/to/android/sdk"
export ECJ_JAR="/path/to/ecj-3.38.0.jar"
bash build-apk.sh
```

The output is `build/Sliver-6.45-reconciled.apk`. The script creates a local debug key under `build/signing/`. A local debug APK cannot update the official APK in place because the signing keys differ. Use a separate test device or profile if you want to preserve your existing install and its settings.

## Layout

- `src/me/arc/sliver/`: Java app, widget, cover panels, and settings
- `res/` and `assets/`: Android resources and third-party font notices
- `tests/`: Widget layout and Java regression tests. Run the layout tests with `python3 -m unittest discover -s tests -p 'test_*.py'`.

Sliver’s own source is available under the [MIT License](LICENSE). The bundled Manrope, Doto, and Silkscreen fonts are distributed separately under the SIL Open Font License; their original notices are in [`assets/licenses/`](assets/licenses/).

## 5.40 Direct Cover beta

Settings → Direct Cover · beta → grant Sliver **Appear on top** → Start Direct Cover. Fold and unlock the phone, and Sliver draws a cover-sized overlay when the unlocked cover becomes active. The right-edge tab reopens it after closing. It opens the overlay A–Z scrub, using regular Sliver Favorites, clock, icon packs, fonts, search and cover app filters. Widget navigation, clocks and live tools remain as before; the direct surface does not yet duplicate all widget features. It requests no Accessibility, Usage Access, or default Home role. The shortcut is off by default, starts only on request, and stops on reboot. Stop the separate Cover Trial before testing.

To make an update with an authorized existing signing key, point SLIVER_SIGNING_KEY at the existing private PKCS#12 key on the build machine. Do not include a key in any archive.

## 5.41 Direct Cover home

Start Direct Cover from regular Sliver Settings with Appear on top enabled. It attaches a full-size scrub when the covered display is active and unlocked, with no edge tab or Close button. Direct Cover is still opt-in and does not change Android’s Home role. Stop it in Sliver Settings to restore Samsung’s cover panels. It steps aside when launching an app. If you separately grant Usage Access, it checks for a recognized Samsung cover Home return while that cover session is active. It does not retain or transmit usage data. If the device does not report a recognizable cover Home event, sleep and wake the cover to show Sliver again. Physical Flip behavior requires validation.

## 5.42 return and warm reopen

On handoff from the cover overlay to an app, Sliver keeps its own view and app list in memory until Home or the cover session ends. It observes a trusted system Home signal when available. The optional Usage Access path also recognizes system components registered as Android secondary Home, and known Samsung cover Home activity patterns. It does not change the device Home role, send Home events, or retain usage history. If the Samsung firmware exposes neither return signal, go to Direct Cover settings and note the status after testing; 5.41's wake fallback remains.

## 5.43 Direct Cover first

Settings and onboarding lead with Direct Cover, with the existing widget kept as an optional secondary surface. Direct Cover Wallpaper selects a local photo for Sliver alone, with a visibility control and reset. Shared cover options now support agenda and Glance, Now Playing, notification summaries/details, Favorites groups, quick actions, clock and battery, and Halo in the launcher. Favorites stays unlabeled; app names in Favorites have an independent setting under Appearance → App rows. Direct Cover snapshots are allowed where the phone permits them; the private notification sheet keeps its secure window.

From Favorites, swipe up in the list to search or down for Notifications. The A–Z rail does not trigger these gestures. The Recents button shows apps opened via Sliver; Android's system task switcher remains separate and the overlay yields if Android reports the overview gesture. Verify the gestures, notification route, wallpaper crop, home return and capture on a physical Galaxy Z Flip.

## 5.44 startup and updates

Direct Cover now stores its opt-in separately from backupable app settings. Android replaces and stops the process when updating; a private package-replacement receiver restores an enabled service. If Android refuses the background restart, opening regular Sliver resumes the pending update. Stop Direct Cover or revoke Appear on top to disable it. No phone-boot receiver was added. Upgrading from 5.43 or earlier still needs one Start because those versions did not store opt-in.

Optional live tools initialize after the cover window is attached. Startup does not let an overview signal hide the new window during the first two seconds, and repeats startup without enhancements if the normal window fails. Window diagnostics distinguish construction from attachment. Physical startup and the upgrade restart still require a handset test.

## 5.45 Continuous List layout and update continuity

Direct Cover uses the widget’s actual app and alphabet-header resources, shared favorite and drawer dimensions, stock action icon artwork, and the clock's compact event slot. Quick Capture and quick actions live in the header; the old full-width Note bar is gone. The A–Z rail is invisible until dragged. Direct Cover remains the main settings section; the widget is optional. In-memory app inventory prewarms as the service starts, is reused on subsequent cover wakes, and refreshes after package changes. App launches still recheck the cover display.

Enabled Direct Cover now restarts on APK replacement, independent of the theme backup. Loss of overlay permission or an explicit Stop clears the stored opt-in. The one-time private legacy migration restores a previously configured session only if both Appear on top and Usage Access are still granted; otherwise Start once. Opening Sliver resumes a pending upgrade when Android refuses a background service start. Boot does not start Direct Cover.

## 5.46 fit and recovery

Favorites rows fit the measured list viewport, until they reach the shared minimum touch-row size; longer lists still scroll. The calendar has a wider label, and persistent header icons are removed. Long-press the clock/header for Cover actions, or swipe sideways in Favorites for Sliver Recents. The photo defaults to original colors with no dim or blur; optional Dim wallpaper appears in Direct Cover wallpaper settings. Android may restart the enabled service if it is killed; opening Sliver can resume it if necessary. Physical Flip startup and crop remain unverified for this build.

## 5.47 Favorites gestures and in-place notifications

Direct Cover starts with Favorites only. Swipe a finger up in the left list for Search or down for the grouped notification popup. Apps are a separate drawer reached by the edge rail; scrub back to the star for Favorites. Use Settings → Direct Cover or the clock's long-press menu to show or hide Favorite names. The left list no longer loses its bottom to the right-hand camera inset; the right rail stays camera-safe. Event labels are shortened and their time is kept separate. Notification details are shown in place behind a temporary secure window flag, and supported replies require an explicit Send. Test gestures, panel focus, screenshot transitions and physical cutouts on a Flip.

## 5.48 motion, Settings and scrub clearance

Sliver Settings is at the bottom of Favorites. Settings leads with the launcher; its page transitions and notification sheet enter/exit honor Android's animation setting. Favorites pulls use diminishing movement and a spring return, with Search and Notifications still mapped to the same directions. The rail ends higher, especially on the camera side. The prior Home-return and start policies are unchanged. Layout, animation and cutout behavior require a physical Flip test.

## 5.49 cover wake and gestures

Direct Cover rechecks only briefly while Samsung settles display and unlock state, verifies that the cover window attached, and retries after a missed attach. Foreground Sliver settings can recover an enabled service without re-enabling it. The Settings shortcut sits under the alphabet without shortening the Favorites list. Favorites swipes are captured over blank list space, retain spring feedback, and open Search upward or notifications downward on commit.

## 5.50 Direct Cover navigation

Favorites stays separate from the A–Z list. The edge index previews a single letter under the finger, then returns to the continuous list, anchored at the selection, on release. The index stays visible while browsing; its last stop opens Sliver's tools below the final app group. Search hides the home header and starts with just the search field, wallpaper and keyboard. The clock and next-event label open the secure Agenda sheet. Swiping down on Favorites brings down Sliver's notification popup rather than relying on Samsung Quick Settings.

## 5.51 notification gestures and cover layout

Notifications fill the cover without leaving Home. The all-app shade opens and closes at the top; app-specific previews move from the bottom. Drag the header back the way it entered to close, or swipe a clearable card sideways to dismiss it. Taps, explicit replies, and private-window protection still apply. Favorites use more of the measured left-column height while the alphabet retains separate camera clearance.

## 5.52 swipe-first notifications and settings

Notification cards no longer show per-card close buttons. They follow horizontal drags, and dismissal is committed on release before the exit animation. TalkBack retains its Dismiss action. On an unlocked cover, Sliver offers inline text/choice replies and app-provided actions such as Mark as read or Archive when the original notification publishes them. The first Settings screen includes Show Favorite names. Scrub commits the last previewed letter and preserves the anchor during a catalog refresh.

Tap unoccupied space in the notification shade to return to Favorites. Tapping a notification, menu, reply, or action remains separate from leaving.

## 5.53 UX audit and recovery

The cover verifies the actual A–Z landing after layout and keeps the chosen section if Android overrides native positioning. Sliver Settings adds Restart launcher without resetting preferences, lighter category pages, and more restrained motion. Long-press the clock for Cover controls. Empty Favorites gives a direct picker and Browse apps. The notification shade distinguishes permissions, disabled alerts, and reconnection, with pagination for long lists. Settings follows the selected theme, with non-gesture TalkBack routes for key cover actions.

## 5.54 scrub release and cover surfaces

Releasing the alphabet rail keeps the selected group at the preview's on-screen height. The previous group's apps appear above it; Favorites remains separate. An app-specific notification opens a compact sheet over the current list, while swiping down from Favorites still opens the full notifications shade. The wallpaper editor now previews the selected cover clock and Favorites, groups photo/theme and dimming controls, and enables one bottom Apply button only when there are unsaved changes.

## 5.55 cover gestures and notifications

Scrub from either edge. The single alphabet rail follows the side used, with separate camera clearance on each side. In the full shade, swiping down with nothing below returns to Favorites; clearing the last notice closes the panel rather than leaving an empty screen. The Android warning for Sliver’s own overlay is omitted from Sliver’s notification list only. Replies use a dedicated composer and eligible app-provided actions can appear even when apps omit the optional semantic tag.

## 5.56 notification previews

Tap a current single alert’s preview to open its app-provided destination on the cover. The separate chevron expands app notifications in a small panel anchored by that row; multiple notifications open the panel instead of guessing which to launch. Quick actions align right. The all-app shade and secure-window behavior remain unchanged.

## 5.57 notification shade exits

Swipe up or down from the body at the end of Sliver’s full notification shade to return to Favorites. While there are rows below, an upward drag scrolls normally; after reaching the bottom, only additional pull counts toward leaving. The shade closes when Android confirms no visible notifications remain, whether they disappeared in Sliver or elsewhere. App-specific sheets close back to the list. Connection and permission errors are not treated as empty inboxes.

## 5.58 empty shade and Clear all

Opening the full notification shade while empty keeps it visible until you swipe up, tap blank space, or go back. Clearing the final alert in an already-open shade still returns to Favorites. **Clear all** at the top of the full shade dismisses the currently displayed set of dismissible notifications, including beyond the first page, after a fresh status check. Ongoing alerts and groups with protected children are preserved.

## 5.59 Direct Cover workspace

Optional lower-left shortcuts open Search, Notifications and Sliver Recent apps. They leave the Favorites rows in reach and hide when space is tight. Next event sits higher alongside the clock; an optional shortcut underneath opens the pinned note without exposing its contents on Home. Added six wallpaper choices and three optional Cover Editions. Existing theme/pack identifiers and an existing photo are preserved; choose a preset or change your photo independently. Samsung Overview now yields sooner on the trusted system Recents signal, with stale Home returns guarded.

## 5.60 app menu and cover polish

Long-press an app for its icon, cover name and Android App info. The sheet supports Favorites, folders, editing the cover name or icon, and an expandable More section for search tags and app-list visibility. Android still owns any uninstall confirmation. The next-event baseline follows the clock’s time row. Optional Notifications under Agenda shows only a tappable count. Direct Cover retries edge-to-edge sizing once if Samsung accepts the fallback window but clips the bottom.

## 5.61 visible cover shortcuts

When enabled, the Favorites dock now fits in a shorter band and keeps showing on normal cover widths. If the cover has less vertical space, Favorites use a tighter row height instead of silently dropping the dock. Includes the app sheet, Agenda and notification-count changes, and the covered-window repair above.

### Phone Editions and Grid Home (5.84 preview)

Choose **Sliver Settings → Appearance → Themes → Phone Editions**. The four original editions pair app-owned wallpaper art with a clock, accent, panel palette, interface font, and built-in app icon treatment. The Customize tab lets you mix their pieces or save your combination. Per-app icon overrides still win; the Phone icons and installed-pack choices remain available. Your custom cover photo is retained, and applying a preset doesn't change Samsung's wallpaper. The optional inner launcher can follow the edition or keep its own wallpaper.

**Sliver Settings → Direct Cover → Grid Home** is off by default. It uses your existing favorites and can display up to two compact Android Home widgets. Choose **Manage widgets** while unfolded to search, add, reorder, or remove them. Widget IDs are device-specific and don't migrate with Sliver backups. Android handles binding and optional provider setup. Third-party widgets draw themselves and some actions can require unfolding. Grid Home does not add a polling loop or replace your inner launcher.

Design references: Samsung One UI icon backgrounds, Nothing OS design, Google Material You, and Apple’s app icon guidance. Sliver contains original art and uses apps’ existing icon artwork; it does not ship vendor icon packs or modify One UI.

### Gesture-first Grid Home (5.85 preview)

Grid Home no longer has a button dock. Swipe up for Apps and swipe down for notifications by default; swipe down at the top of the drawer to return. Sliver Settings → Direct Cover setup → Customize Grid Home gestures lets you change the swipes. A–Z Home keeps its previous gesture behavior. Press and hold an empty part of Grid Home (including the clock area) for Edit Home, Add widgets, Wallpaper, or Sliver Settings.

In Edit Home, hold and drag an app onto another to reorder Grid Home without changing A–Z’s order. Hold and drag a widget’s handle to reorder widgets. Swipe up from Edit Home and tap an app to add it to Favorites. Tap Done to leave editing; drops are saved as you make them. Pinning adds to shared Favorites. Widget cards keep their own touch behavior outside edit mode.

The Add widgets picker lets you search and browse widget sizes/styles before asking Android to bind anything. It shows the provider preview when available, otherwise a labeled size sample. Android/One UI can require unfolding for widget permission or configuration, and some third-party widgets cannot fit a small cover.

### Frosted drawer, built-in widgets, and notification images (5.86 preview)

All Apps scrolling owns its entire touch stream. Back or a downward swipe starting on the drawer title returns Home; scrolling within the grid, even at its top edge, does not. An alphabet fast-scroll thumb appears only while browsing long lists. Search, Grid drawer surfaces, the Home menu, widgets and the cover picker share the panel-frost setting.

Clock and Now Playing are Sliver-owned Grid Home widgets available under Add widgets, without requesting a platform widget binding. They use the same two slots and drag handles as Android widgets. Now Playing uses the existing Sliver setting, notification access and MediaSession events; it does not poll in the background.

Notification panels display thumbnails for supported pictures embedded directly in the notification. Tap a thumbnail to expand the picture inline while keeping the alert actions. Secret and cross-profile pictures are excluded. Sliver does not open remote, file or content URIs to retrieve pictures; some messaging apps' images won't render. Physical Flip behavior remains to be checked.

### Actual translucent frost and drawer return (5.87 preview)

The shared frost material blends a softened sample of Sliver’s wallpaper with translucent color over the actual wallpaper. When there is no wallpaper sample, the fallback still lets the background show through. This affects the drawer, search, menus and sheets, widget cards/picker, and notification surfaces using the shared frost treatment. The 0 setting remains solid.

A new swipe down beginning at the top of Grid All Apps (or on the title) returns Home. A scroll that began farther down doesn't turn into a Home gesture after reaching the top. Existing system Back remains available.

### Live panel transparency (5.88 preview)

Panel frost now previews the selected Sliver wallpaper. The slider changes real translucency continuously, from solid on the left to more visible wallpaper on the right. Existing visible frosted surfaces subscribe to the same preference, so they do not need to be reopened. A smoked tint and softer edge keep text readable at the usual settings.

Pink Cream, Strawberry, Rosewater, and other light themes retain their own hues. They keep a little more colored glass over very dark photos so dark text stays readable. Existing themes, wallpapers, and slider values are preserved.
