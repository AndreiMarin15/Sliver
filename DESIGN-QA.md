# Sliver design review checklist

Make the next useful action obvious. On the cover, the job is to launch an app, act on a notification, or glance at useful information without unfolding. Settings should let someone find and change one thing without having to learn Sliver's implementation.

- Preserve two mental models: Favorites + edge A–Z for Scrub; pages, scroll-only All Apps, and a clear route home for Grid. Keep drag alternatives for keyboard and accessibility. Keep Now Bar out of scrubbing and respect the cover's camera and flashlight exclusion.
- Establish hierarchy with type, contrast, and spacing before introducing another background. Verify page gutters, field padding, section gaps, and touch-target separation in both cover modes. Use existing Sliver theme roles; preview dark OLED, pink, and light/translucent themes with a bright wallpaper. Don't change a user's selected theme.
- Prefer reachable 48 dp controls, visible focus, and understandable spoken labels. Check narrow cover dimensions, keyboard/IME insets, larger system font, and long labels before calling the layout done.
- Use minimal, interruptible motion and system reduced-motion settings. Specify the behavior for loading, no content, no matches, error and retry, and overlapping gestures. Avoid unnecessary work while the cover is asleep.
- Do not call a build visually verified from unit checks alone. Check actual coverscreen startup, gestures, keyboard, and wallpaper when a Flip is available.

## 6.15 search acceptance

- Open search from A–Z and Grid Finder: no Favorites section or proposed apps before typing; typing a pinned app still finds it. Clear returns to the same prompt, not a list. Hidden apps remain filtered. Math and search tags still work. Leaving search does not change Favorites or enable scrubbing in Grid.
- Open Settings → Search settings: page gutter, internal field padding, visible focus, separated status and results; clear remains reachable at 48 dp. An unmatched query offers example terms, while applying a result opens the correct setting. Back returns to the typed query.

## 6.16 Settings and Grid acceptance

- Settings landing: Search has its own breathing room; Cover Home, Appearance, Setup, and optional surfaces have separate sections. Restart is inside Direct Cover setup. Permissions are shown only where needed. Check narrow cover, large system text, and a long category description.
- Cover Home settings: choosing Grid exposes widgets and gesture options; choosing A–Z exposes its scrub controls. Shared haptics remain easy to find. Preview expands on demand and updates when changing layouts. Frost and Grid Gestures open straight to the requested controls. Application visibility explains the separate Direct Cover bypass.
- Grid: the app icons and captions sit on the wallpaper, not in a single frosted container; Finder and actual overlays still use frost. Tap anywhere in Finder to open the same query-first app search. Start halfway and scroll to the top or bottom: do not close. Start a fresh swipe down at the top or up at the bottom: return Home. Reverse directions or interrupt a fling: do not dismiss. A short grid fits both edges. Tapping the All Apps heading still returns Home.
- Scrub: edge drag and landing order are unchanged. Test the rail's previous/next accessibility actions and keyboard at both ends. Grid never mounts a scrub entry gesture.

## 6.18 dashboard and cover workspace

- Settings search is on the dashboard itself. Type, open a result, then Back to the same query. Clear restores the dashboard. Enter on a narrow cover with the keyboard open, and verify an empty result offers useful alternatives.
- Compare A–Z and Grid in the layout chooser. Preview selection alone may not write the saved mode; Apply does. Check that mode-specific options follow the saved mode and permission prompts are unchanged.
- In Grid, measure Finder against the Now Bar on the same cover: left edge, bottom edge, and safe width should match. Finder does not consume a separate drawer row. Camera/flashlight and system gestures must stay unaffected. With the same font, icon size and installed apps, compare complete rows visible with 6.17.
- In Grid Home use long press to edit. Try a move to an existing tile, an empty drop slot, and another page. Try a widget while the workspace is full and returning from the widget picker. Verify usual Grid Home is not painted with editing chrome and A–Z still scrubs normally.

## 6.19 deeper settings and Studio Collection

- Try each editor on a small cover and at large font size. The footer stays visible without stealing the preview, and collapsed controls restore without a preference write. Cancel, Back, Apply, and returning to a Settings search result should behave consistently.
- Clock faces and clock details are independent. Preview a new face and time of day, then Cancel; reopen and Apply. Compare Favorites and A–Z rows without exposing any private notifications or calendar titles.
- In Themes, browse Studio Collection, apply each of the three looks, and use the optional custom controls. Verify wallpaper choices against an existing custom photo, icon overrides, and a backup made before 6.19. Confirm the three archived presets stay accessible without appearing under All.
- On the cover, open quick controls, an app’s long-press sheet, the notifications shade, and one app’s alert sheet. Verify narrow-width targets, no outside dim, exact dismiss/reply behavior, and custom frost.

## 6.20 thumb arc

- Hold the rail on Direct Cover. Look for a broad inward bow around the thumb and a distinct filled bubble beside the active letter. Check at G, the first letter, and the last letter. It should follow motion without moving the touch targets, then straighten; changing the rail side should mirror both. Try 0%, default, and 100% depth and the bubble-less mode.
- Confirm Settings → Cover Home → A–Z rail & quick tools preview matches the cover at the same slider values. Settings preview does not launch apps or change saved preferences before Apply.
- On a physical Flip, check left/right thumb reach near the camera, app-label contrast with real wallpaper, and that releasing preserves the selected letter and adjacent preceding rows. Repeat with the optional Samsung cover widget and reduced motion. Do not expect stock Samsung restrictions to change.
