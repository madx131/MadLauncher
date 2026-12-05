---
name: mad-launcher
description: >-
  MAD / Madl Android launcher (Kotlin, Compose, com.madlauncher) conventions:
  versioning, devices, notifications/badges, QS mirroring, nav shortcuts, adb
  ship workflow. Use when working in S:/projects/MadLauncher, MAD/Madl launcher, HyperOS/Xiaomi
  home, NotificationListener, Quick Settings, nav bar overlays, or ActionBox @ apps.
---

# MAD Launcher

Native Android launcher at `S:/projects/MadLauncher` (`com.madlauncher`). Primary user: Mike. Do not commit unless asked.

## Products

Same codebase, two apps:

| Flavor | applicationId | What it is |
|--------|---------------|------------|
| `launcher` (default) | `com.madlauncher` | MAD home. `assembleLauncherDebug` → also copied to `app/build/outputs/apk/debug/app-debug.apk` |
| `actionbox` | `com.madlauncher.actionbox` | Action Box only — not a home app. `assembleActionboxDebug` → `app/build/outputs/apk/actionbox/debug/app-actionbox-debug.apk` |

Action Box opens a translucent field over the current home. Do not monkey-launch it as HOME.

## Devices and ship

| Device | Serial | Notes |
|--------|--------|--------|
| POCO F5 Pro (primary) | `855db4bc` | Xiaomi / HyperOS |
| Samsung Tab SM-T500 | `R9WNB0PHKVJ` | Secondary |
| Redmi Note 7 (lavender) | `d191ccfb` | **MAD OS** — system default; do not require Accessibility |

```powershell
$sdk = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
# Disconnect / reconnect: kill-server then start-server
& $sdk -s 855db4bc install -r "S:\projects\MadLauncher\app\build\outputs\apk\debug\app-debug.apk"
& $sdk -s 855db4bc shell "am force-stop com.madlauncher; monkey -p com.madlauncher -c android.intent.category.LAUNCHER 1"
```

Build MAD: `cd S:/projects/MadLauncher; .\gradlew.bat :app:assembleLauncherDebug`  
Build Action Box: `.\gradlew.bat :app:assembleActionboxDebug`  
(`:app:assembleDebug` builds both.)

Assemble also writes `versions/{Product}-{versionName}-latest.apk` and demotes the previous `-latest` for that product.

## Versioning (`app/build.gradle.kts`)

- Feature bumps after `0.9.15`: **+0.0.05** on the third segment when appropriate
- Patch / fix: bump **fourth** segment (e.g. `0.9.30.18` → `0.9.30.19`) and `versionCode` +1
- Ship after meaningful fixes: bump → assembleDebug → install on connected device
- Local archive: `versions/` (gitignored APKs). New build = `MAD-0.9.116.11-latest.apk` / `ActionBox-0.9.116.11-latest.apk`. GitHub share file stays `releases/MAD-launcher-latest.apk`.

## Notifications and badges (native-like)

**Source of truth:** status-bar shade for live unread.

- **`@` apps** = `ActionApps` Messaging + Email packages (`installedMessagingPkgs`). Keep them **in the shade** (do **not** long-snooze).
- **Notifications** show on the MadGlance **Badges** row (active shade + `canShowBadge`). There is no MAD notification window and no floating shade mirror. Opening the shade is a shortcut: **Notification shade** in Add shortcut and on a nav button.
- **Badges** = **active** notifications + `Ranking.canShowBadge` + `max(1, number)`; skip group summaries. Do **not** count year-long snooze / `hiddenFromShade` ghosts.
- **Badges follow the shade.** Dismissing or opening a notification in the system shade drops that badge on MadGlance and on app icons. There is no MAD notification list.
- Opening a messaging/email app → `NotificationHub.requestClearPackage` (clear shade + MAD for that package).

Key files: `MadNotificationListener.kt`, `NotificationHub.kt`, `SystemBadgeHub.kt`, `NotifClassifier.kt`, `ShadeFilter.kt`.

**Avoid:** treating snoozed shade-hide as unread; messaging “always unsuppress while snoozed”; counting dismissed keys in badges.
- **Active shade only:** never merge snoozed/`hiddenFromShade` into Messages or System & apps. Legacy year-snooze was removed.

## Quick Settings

System row: `Settings.Secure` `sysui_qs_tiles`. Mirror via `SystemQsMirror`.

On HyperOS, `cmd statusbar click-tile` works for **TileServices**; stock tokens (`mute`, `cell`, `wifi`) often **no-op** (exit 0 but no effect).

- Prefer `QsTileActions` for stock: **Sound/mute** = `AudioManager` ringer cycle (Sound → Vibrate → Mute); **cell** = mobile data toggle (never `ACTION_INTERNET_CONNECTIVITY` — that is Wi‑Fi/Internet).
- Labels: `QsStateReader.liveLabel` for mute/sound.
- Do not fall back Sound → Sound Settings UI for a tap that should cycle profiles.

Key files: `SystemQsMirror.kt`, `QsTileActions.kt`, `QsStateReader.kt`, `LauncherViewModel.toggle`.

## Nav shortcuts

Nav shortcuts are a hub row, not an Experimental toggle. The on/off toggle is the only control — there is no Classic / Nav bar mode picker. Turning it on uses the nav-bar seats; turning it off leaves the system nav bar alone and keeps saved placements. On phones that are not MAD OS, the settings row and the page say accessibility access is required.

When on: each seat runs a shortcut from Add shortcut, plus every gesture action (drawer, search, notification shade, Quick Settings, recents, edit home, lock). The button reads the saved action at the moment it is tapped. On **MAD OS** (Note 7 / priv-app), do **not** send the user to Accessibility settings — the system draws the buttons. Sideloaded installs draw them with the Mad Launcher accessibility service. **Power** and **Lock** also need that service. Permissions and the setup wizard list Accessibility as optional for the nav bar and the power menu shortcut. Do not make it required.

Nav-bar buttons sit on the black system bar with a transparent background. The glyph follows the look: hard pixels for 8-bit, 16-bit, and 32-bit, a smooth white icon for the other looks. The accessibility service name is **Mad Launcher**.

Open panels via:

1. `MadApp.openLauncherPanel(panel)` — no-op if nav shortcuts experimental is off; otherwise the system shade
2. `MainActivity` extras `open=notifications|quicksettings|systemnotifs`

Home race: opening a panel suppresses `goHome` / `homePressed` briefly (`LauncherCommands.isHomeSuppressed`). `homePressed` closes open MAD panels (intentional for real Home).

Do not reopen BootBurst-style boot paths that made cold start slower.

## Recents

**Off by default** (`experimentalMadRecents`). Pinch-out / Recents actions open the **system Overview**. Settings → Extras → MAD Recents window turns it on (needs Usage access). There is no Experimental page. The drawer Recent row is unrelated.

## ActionBox

- Action Box is a search field: apps, web search, DuckDuckGo `!` shortcuts, and instant answers. Home shortcuts are made on the launcher (long-press the page, Add shortcut), not as a typed-command list in settings.
- Installed apps in the browser category get a search bang even when DuckDuckGo has no bang for them (Vivaldi and the rest). `!` and the long-press Search row open a web search in that browser.
- **ActionBox Settings** is the pill (size, font, buttons, colors), the search engine, offline modules, the help menu, and — while the engine is DuckDuckGo — **Search shortcuts** (instant answers and your `!` words). Do not put the old msg / post / call / symbol catalog back on that screen.
- The old typed commands (words, symbols, short names, Hebrew and Russian) are archived at `archive/old-actionbox-commands.json` for later ideas. The pill can still match those words; they are not a settings surface.
- Green check means the words stay inside the app: **X**, **YouTube**, **YouTube Music**, **LibreTube**, **VLC**, **Spotify**, **Play Store**, **Maps**, **Gmail**, **Translate**, **Photos**, **Drive**, **Chrome**, the **Google** app, and **Amazon**. Photos is also a blue empty search screen. Calendar's search activity is not exported, so it gets no check. A website link is not a green check. `!` uses that in-app handoff when the app is installed, and the website otherwise. How it works was removed; do not restore it.
- There is no Current software limitations page. Badges, opening the system shade, and nav shortcuts are working features. Do not add that page back, and do not put dropped command paths on a limitations list (posts, in-app DMs, recent people, contact lookup, Ask AI, translate, notes, navigation, calls in other apps).
- Icons (shape, badges, styles, packs) are a row under **Themes**. Back from Icons returns to Themes.
- `update` / `updates` opens GetApps or Play Store on the updates list. Hidden: type **do a barrel roll** for a 360° spin.

## Language packs and reports

- Overlay JSON lives in GitHub `lang/` (ISO 639-2/T names: `heb.json`, `rus.json`). English is bundled `strings.xml`; `eng.json` is the translator master and is not shipped in the APK.
- Packs are copied into `assets/lang` at build so public APKs can apply Hebrew and others without a GitHub token.
- The repo is public. Listing and downloading `lang/` works without a token. Uploads (`reports/`) still need `MAD_REPO_TOKEN`. Do not use Google Drive.
- Share MAD: the GitHub repo is public (Apache 2.0). The raw APK URL works without a login. Send APK from Settings → Extras → Share MAD still shares the file.
- There is no Not working row and no compatibility-report upload from settings. Do not add one.
- Bug / free-word: Settings → Extras message form → `reports/messages/`.

## Contracts

Before changing notifs / QS / nav / icons / widgets, read [CONTRACTS.md](CONTRACTS.md). Prefer fixing contract breaks over open-ended HyperOS debugging.

## Wallpaper theme

The whole-image matcher is approved. Before changing `WallpaperColorExtractor`, read [wallpaper-theme/SKILL.md](../wallpaper-theme/SKILL.md).

## After non-trivial changes

1. Bump patch version + versionCode  
2. `assembleDebug`  
3. `adb install -r` on the connected target (phone if present, else tablet)  
4. Smoke the area touched (nav tap, QS sound/cell, WhatsApp badge) — full list in CONTRACTS.md

## Deeper reference

See [reference.md](reference.md) for file map and anti-patterns.
