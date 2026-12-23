# Sliver

Sliver is a launcher for the Samsung Galaxy Z Flip cover display. Direct Cover is opt-in and does not replace Android’s inner Home. The Samsung cover widget and optional inner Home remain separate choices.

Sliver supports Continuous List, Favorites + Scrub, and Tap Pages. It also has app search, cover themes and clocks, an agenda, and optional notification and playback controls. Samsung decides which third-party activities can open while the device is folded.

## Downloads

| Build | Release |
| --- | --- |
| **6.45 · Latest** | [Release notes and signed APK](https://github.com/AndreiMarin15/Sliver/releases/tag/v6.45) |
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

- `app/src/main/java/me/arc/sliver/`: Android Activity, Service, Receiver and widget entry points, plus tightly coupled launcher hosts and their adapters. These keep their existing fully qualified names for platform compatibility.
- `app/src/main/java/me/arc/sliver/appearance/`: themes, surfaces, wallpaper and typography.
- `app/src/main/java/me/arc/sliver/backup/`: profile and backup archive formats.
- `app/src/main/java/me/arc/sliver/calendar/`: calendar occurrence data and actions.
- `app/src/main/java/me/arc/sliver/clock/`: clock layouts, battery indicators and day phases.
- `app/src/main/java/me/arc/sliver/cover/`: Direct Cover lifecycle, display handoff and unlock policies.
- `app/src/main/java/me/arc/sliver/favorites/`: Favorites groups, shortcuts and app matching.
- `app/src/main/java/me/arc/sliver/icons/`: icon pack mapping, override files and rendering.
- `app/src/main/java/me/arc/sliver/navigation/`: A–Z scrub, grid, gestures and navigation policies.
- `app/src/main/java/me/arc/sliver/notifications/`: notification grouping, expansion, presentation and dismissal.
- `app/src/main/java/me/arc/sliver/nowbar/`: media, glance and idle card selection.
- `app/src/main/java/me/arc/sliver/settings/`: settings search, layout and first-run policy.
- `app/src/main/java/me/arc/sliver/ui/`: shared glyphs, haptics, surfaces and interaction motion.
- `app/src/main/java/me/arc/sliver/widget/`: widget status and refresh policy.
- `app/src/main/res/` and `app/src/main/assets/`: Android resources and third-party font notices
- `app/src/test/java/me/arc/sliver/`: JVM regression classes, colocated by feature package under the test source set where possible.
- `tests/regression/`: Python layout and source regression tests. Run them from repository root with `python3 -m unittest discover -s tests/regression -p 'test_*.py'`.
- `docs/`: changelog and design QA.

The directory layout follows the Android source-set convention. This repository still uses the documented ECJ/AAPT2/D8 shell build, not Gradle; it does not require Android Studio project generation.

Sliver’s own source is available under the [MIT License](LICENSE). The bundled Manrope, Doto, and Silkscreen fonts are distributed separately under the SIL Open Font License; their original notices are in [`app/src/main/assets/licenses/`](app/src/main/assets/licenses/).

## More documentation
- [Latest signed release, 6.45](https://github.com/AndreiMarin15/Sliver/releases/tag/v6.45)
- [Historical changelog](docs/CHANGELOG.md)
- [Design QA](docs/DESIGN-QA.md)
- [Source reconciliation](SOURCE-RECONCILIATION.md)
