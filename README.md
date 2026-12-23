# Glasmio Music

A local Android music player with Apple Liquid Glass design, built with Kotlin, Jetpack Compose and the
open-source [Glasmio](https://github.com/NEORUAA/Glasmio) Liquid Glass UI library (0.1.7).

- **Landing page:** https://mhamad-code.github.io/Glasmio-Music/
- **Releases (Stable / Beta APK):** https://github.com/mhamad-code/Glasmio-Music/releases
- **Remote Config:** [`config/remote-config.json`](config/remote-config.json)

> The upstream project [NEORUAA/Glasmio](https://github.com/NEORUAA/Glasmio) is the UI library source. It is not modified or replaced by this repository.

## Project layout

| Path | Purpose |
| --- | --- |
| `app/` | Android application (`com.glasmio.music`) |
| `app/src/main/java/com/glasmio/music/ui/screens/SettingsScreen.kt` | Settings home + dedicated section pages |
| `app/src/main/java/com/glasmio/music/ui/screens/UpdateCenter.kt` | Update Center page |
| `app/src/main/java/com/glasmio/music/update/` | GitHub Releases updater, APK verification, WorkManager worker |
| `app/src/main/java/com/glasmio/music/config/` | Remote Config fetch, validation and rollback |
| `config/remote-config.json` | Remote Config served from `main` |
| `docs/` | 3D Liquid Glass landing page (GitHub Pages source: `main` / `/docs`) |
| `.github/workflows/ci.yml` | Build, test and debug APK on every push / PR |
| `.github/workflows/release.yml` | Signed Stable / Beta release publishing from tags |

## Build locally

Requirements: JDK 21 and Android SDK platform `android-37.1` with build-tools 36/37.

```bash
export JAVA_HOME=/path/to/jdk21
export ANDROID_HOME=/path/to/android-sdk
./gradlew :app:assembleDebug --console=plain
```

Release build (local fallback uses the project's original `~/.android/debug.keystore`):

```bash
./gradlew :app:assembleRelease \
  -PglasmioVersionName=1.1.0 -PglasmioVersionCode=101009 --console=plain
```

In CI, signing is injected only through environment variables (`GLASMIO_KEYSTORE_FILE`, `GLASMIO_STORE_PASSWORD`,
`GLASMIO_KEY_ALIAS`, `GLASMIO_KEY_PASSWORD`) that come from GitHub Secrets. No key or password is stored in the repository.

## Settings redesign

Settings is now a home page of section rows (icon, title, short description, disclosure indicator, full-row touch target).
Each row opens its own Liquid Glass page with a back button. All existing settings were moved, none were removed, and
every change is saved immediately to DataStore (`SettingsStore`), so values survive restarts and updates.

| Section ID | Page | Contents |
| --- | --- | --- |
| `appearance` | Appearance & Themes | App theme preset, light/dark mode, dynamic album colors, Liquid Glass, reduce transparency, adaptive appearance, glass diffusion, blur intensity, animation effects, reduce motion, separate search button, always-expanded nav bar, RTL, language |
| `app_icon` | App Icon Studio | 4 built-in icons, custom photo crop → pinned shortcut, remove custom icon |
| `updates` | Update Center | Channel, installed version, last check, update details, changelog, size, manual Download / Install |
| `audio` | Audio Settings | Equalizer, presets, bass boost, bass strength |
| `playback` | Playback Settings | Autoplay on open, shuffle default, repeat all default, playback speed, sleep timer |
| `library` | Library & Song Display | Rescan, music folders (exclude/include), minimum track length, song display size |
| `widgets` | Home Screen Widgets | Real info for Small / Medium / Large widgets and how to add them (no fake toggles) |
| `lockscreen` | Lock Screen | MediaSession lock screen controls info + notification permission status and shortcut to notification settings |
| `lyrics` | Lyrics | Embedded / sidecar LRC / imported lyrics info and import instructions |
| `storage` | Storage & Permissions | Audio & notification permission status, app settings shortcut, indexed tracks, artwork cache + clear, shader support, on-device note |
| `about` | About Glasmio | App info, version, UI library, GitHub repository, landing page |

Features that have no stored setting (widgets, lock screen, lyrics) show only real information and real system-permission
shortcuts; no unsupported switches are shown.

## Update system (GitHub Releases)

Single source of truth: [GitHub Releases](https://github.com/mhamad-code/Glasmio-Music/releases).

- **Stable channel** (default): releases that are not pre-releases and whose tag has no `beta`.
- **Beta channel**: releases marked as pre-release or with a `-beta.N` tag.
- The tag is the version (`v1.1.0` → `1.1.0`). An update is offered only when the candidate version is **newer** than
  `BuildConfig.VERSION_NAME` according to semantic version rules (a final release is newer than its pre-releases).
  Switching channels never offers or installs an older build.
- **Checks:** once when the app opens (throttled to one GitHub request per channel per 24 h), plus a periodic
  WorkManager job every 24 h with a network constraint. Last check time and channel are stored in
  SharedPreferences. Offline or API errors are ignored silently; no dialog appears when no update exists. An
  "Update available" indicator appears on the Update Center row.
- **Manual download:** the APK is downloaded only after the user taps **Download Update** (to
  `Android/data/com.glasmio.music/files/Download/updates/`). Progress is shown live.
- **Verification before install:**
  1. file size matches the asset size,
  2. package name equals `com.glasmio.music`,
  3. package version code is greater than the installed version code and version name matches the release tag,
  4. APK signing certificate SHA-256 matches the installed app's signing certificate.
  Any failure deletes the file and shows localized error text.
- **Install:** opens the Android package installer through `FileProvider` + `ACTION_VIEW`
  (`application/vnd.android.package-archive`). If "install unknown apps" is not allowed yet, the app opens
  `ACTION_MANAGE_UNKNOWN_APP_SOURCES` and the user must allow it and tap Install again. There is no silent install.

## Remote Config

File: [`config/remote-config.json`](config/remote-config.json), fetched from
`https://raw.githubusercontent.com/mhamad-code/Glasmio-Music/main/config/remote-config.json`.

```json
{
  "configVersion": 1,
  "updatedAt": "2026-12-22T00:00:00Z",
  "minAppVersionCode": 1,
  "defaultTheme": "Emerald",
  "features": { "lyrics": true, "sleep_timer": true },
  "texts": {
    "home_tagline": "Your local music, in Liquid Glass.",
    "about_description": "A local music player built with Kotlin, Jetpack Compose and the Glasmio Liquid Glass UI library."
  },
  "sections": [
    { "id": "appearance", "visible": true, "order": 1 }
  ]
}
```

- `sections`: reorder or hide existing settings sections. IDs are the Section IDs in the table above.
- `features`: toggle built-in features: `lyrics` (hides the Lyrics tab in Now Playing) and `sleep_timer`
  (hides the Sleep Timer row in Playback Settings).
- `texts`: overrides a small set of UI copy. English keys: `home_tagline`, `about_description`; Arabic keys: `home_tagline_ar`, `about_description_ar`. Missing language keys fall back to the built-in localized text.
- `defaultTheme`: `Emerald` | `Midnight` | `Frost` | `Rose`. It applies only until the user picks a theme in
  Appearance & Themes (`themeUserSet` flag).
- **It is UI configuration only.** It cannot add code, screens or new features. New behaviour needs a new APK.

**Validation and rollback**

- Fetch happens on app open if the stored copy is older than 6 h, and in the 24 h WorkManager job.
- A file is rejected when JSON is invalid, `configVersion` is missing/not positive, `minAppVersionCode` is higher than
  the installed app's version code, a section ID is unknown or duplicated, a feature value is not boolean, a text is
  longer than 400 chars, or `defaultTheme` is unknown.
- A config whose `configVersion` is lower than the stored version is rejected (no downgrade).
- The last good JSON is kept in `SharedPreferences`; if applying a config throws, state rolls back to the previous good
  config. Without internet, the app keeps using the stored config.

**Publish UI changes without a new APK:** edit `config/remote-config.json` on `main` (increase `configVersion`). The
app applies it automatically on a later open or within the background check interval.

## Publishing a new APK (Stable / Beta)

1. Bump the version and push a tag:
   - Stable: `v1.2.0`
   - Beta: `v1.2.0-beta.1` (beta number 1–8)
   Or run **Actions → Release → Run workflow** and enter the tag.
2. `release.yml` validates the tag, computes the version code, checks that signing secrets exist, builds
   `assembleRelease` with the tag version, runs unit tests, writes `SHA256SUMS.txt` and publishes a GitHub Release
   with the APK attached. Beta tags are published as pre-releases.
3. If signing secrets are missing, the workflow fails **before** building and publishes nothing invalid.
   Add these repository secrets in **Settings → Secrets and variables → Actions**:

   | Secret | Value |
   | --- | --- |
   | `ANDROID_KEYSTORE_BASE64` | `base64 -w0 ~/.android/debug.keystore` (the original project signing key) |
   | `ANDROID_KEYSTORE_PASSWORD` | keystore password (`android` for the original debug key) |
   | `ANDROID_KEY_ALIAS` | `androiddebugkey` |
   | `ANDROID_KEY_PASSWORD` | key password (`android` for the original debug key) |

   Keep the original key: a different key produces an APK that cannot install over the previous build.

**Version code formula** (in `release.yml`): `major*100000 + minor*1000 + patch*10 + suffix`, where suffix is `9` for
Stable and `1..8` for Beta. Example: `v1.1.0` → `101009`, `v1.1.1-beta.1` → `101011`, `v1.1.1` → `101119`.
This keeps every new build higher than the installed one and keeps the final Stable above its Beta builds.

## CI

`.github/workflows/ci.yml` runs on pushes to `main`, pull requests and manual dispatch:
checkout → JDK 21 → Android SDK 37.1 → `assembleDebug` + `testDebugUnitTest` → uploads the debug APK artifact →
scans shipped files for GitHub tokens / private keys.

## Landing page

- Files: `docs/index.html`, `docs/styles.css`, `docs/app.js`, `docs/assets/`.
- Hosted with GitHub Pages from `main` → `/docs`.
- 3D Liquid Glass design: layered glass, perspective phone, rings and floating chips, scroll-linked parallax and
  tilt, IntersectionObserver reveals, `prefers-reduced-motion` support, no external libraries or fonts.
- Bilingual Arabic (RTL) and English (LTR) with a toggle; language choice is remembered.
- Download buttons read the latest stable/beta APK from the GitHub Releases API at runtime and fall back to the
  releases page when offline; no version number is duplicated in the page. Release notes, size and date are shown
  for the latest stable release.
- Open Graph / Twitter meta, canonical URL, JSON-LD, SVG favicon and `og.png`.
- **Note on screens:** the phone screens on the page are HTML/CSS previews rebuilt from the app's real Compose layouts,
  strings and theme colors (sample track names). They are not device screenshots: no Android emulator could run in the
  build environment (no KVM/emulator binary). The page labels them as interface previews.

## Verification status

- Android: `:app:compileDebugKotlin`, `:app:assembleDebug` and `:app:assembleRelease` passed locally. GitHub Actions
  runs `CI`, `Release` and `pages build and deployment` are green on the latest code commit.
- Published releases (built and signed by `release.yml` with the original debug key, certificate SHA-256
  `f7239c77…a836`):
  - `v1.1.0` (Stable): `GlasmioMusic-1.1.0.apk`, versionCode `101009`, SHA-256 `f1a4d3fe24c6849d6b86db0efe820ed0a3f79d0024182f4da4d2894e1bab258b`.
  - `v1.1.1-beta.1` (Beta pre-release): `GlasmioMusic-1.1.1-beta.1.apk`, versionCode `101011`.
- Landing page checks (live GitHub Pages in a headless browser): no console errors; no horizontal scroll at 390, 1024
  and 1440 px; Arabic/English toggle and RTL work; `prefers-reduced-motion` disables animations and shows all
  sections; latest Stable version, size, date and APK links come from the GitHub Releases API.
- Unit tests: the project has no test sources yet; `testDebugUnitTest` runs as NO-SOURCE.
- Runtime tests on a device (settings navigation and back button, persistence, update download/verify/install,
  Remote Config fetch/rollback, widgets, lock screen, lyrics) were **not** executed here because the sandbox has no
  emulator and no physical device. Use the checklist below on a device.

### Manual device checklist

1. Open Settings: all visible sections appear; open each page; system Back and the back button return to Settings home.
2. Change several settings, force-stop the app and reopen: values persist.
3. Update Center: Stable shows the latest stable release; Beta shows the latest beta; switching channels never shows an
   older version as an update. Tap Download Update, wait for verification, tap Install Update and accept Android's installer.
4. Turn on airplane mode and check Update Center: a localized error appears and the app keeps working.
5. Remote Config: edit `config/remote-config.json` on `main` with a higher `configVersion` (for example reorder two
   sections or hide `widgets`), reopen the app twice and confirm the change applies without an APK update. Then push an
   invalid file (broken JSON or `minAppVersionCode: 999999`) and confirm the last good config stays active.

## License

Apache License 2.0 — see [LICENSE](LICENSE). Glasmio UI library © NEORUAA, Apache 2.0.
