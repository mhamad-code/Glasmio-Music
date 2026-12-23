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
| `app/src/main/java/com/glasmio/music/design/` | Remote design system: data models, safe parser, component registry, 5 presets, bounds |
| `app/src/main/java/com/glasmio/music/ui/theme/DesignSystem.kt` | Resolves design tokens (colours, type, shapes, spacing, song style, motion) for Compose |
| `app/src/main/java/com/glasmio/music/ui/components/SongList.kt` | Shared song renderer + `LazyListScope.songList(...)` used by every song list |
| `app/src/main/java/com/glasmio/music/ui/screens/` | Home, Library, Playlists, Favorites, Search, Now Playing, Settings pages |
| `app/src/main/java/com/glasmio/music/ui/screens/UpdateCenter.kt` | Update Center page |
| `app/src/main/java/com/glasmio/music/update/` | GitHub Releases updater, APK verification, WorkManager worker |
| `app/src/main/java/com/glasmio/music/config/` | Remote Config fetch, validation, rollback and design parsing |
| `app/src/test/java/com/glasmio/music/RemoteDesignConfigTest.kt` | 16 JVM unit tests for parser, bounds, presets, registry, song display, version rules |
| `config/remote-config.json` | Remote Config (schema v2) served from `main` |
| `docs/` | Spatial 3D Liquid Glass landing page (GitHub Pages source: `main` / `/docs`) |
| `docs/vendor/` | Web-only vendor files: Three.js r180 (MIT), GLTFLoader, BufferGeometryUtils, refraction.js |
| `docs/assets/models/glass-ring.glb` | Small procedural glass halo model (49 KB) used by the hero WebGL scene |
| `.agents/skills/liquid-glass/` | Liquid Glass Skill (read and used for `docs/` only) |
| `.agents/skills/ui-ux-pro-max/` | UI UX Pro Max Skill and sibling skills (read and used for `docs/` only) |
| `.github/workflows/ci.yml` | Build, unit tests and debug APK on every push / PR |
| `.github/workflows/release.yml` | Signed Stable / Beta release publishing from tags |

## Build locally

Requirements: JDK 21 and Android SDK platform `android-37.1` with build-tools 36/37.

```bash
export JAVA_HOME=/path/to/jdk21
export ANDROID_HOME=/path/to/android-sdk
./gradlew :app:assembleDebug --console=plain
./gradlew :app:testDebugUnitTest --console=plain
```

Release build (local fallback uses the project's original `~/.android/debug.keystore`):

```bash
./gradlew :app:assembleRelease \
  -PglasmioVersionName=1.2.0-beta.1 -PglasmioVersionCode=102001 --console=plain
```

In CI, signing is injected only through environment variables (`GLASMIO_KEYSTORE_FILE`, `GLASMIO_STORE_PASSWORD`,
`GLASMIO_KEY_ALIAS`, `GLASMIO_KEY_PASSWORD`) that come from GitHub Secrets. No key or password is stored in the repository.

## Settings redesign

Settings is a home page of section rows (icon, title, short description, disclosure indicator, full-row touch target).
Each row opens its own Liquid Glass page with a back button. All existing settings were moved, none were removed, and
every change is saved immediately to DataStore (`SettingsStore`), so values survive restarts and updates.

| Section ID | Page | Contents |
| --- | --- | --- |
| `appearance` | Appearance & Themes | App theme preset, light/dark mode, dynamic album colors, Liquid Glass, reduce transparency, adaptive appearance, glass diffusion, blur intensity, animation effects, reduce motion, separate search button, always-expanded nav bar, RTL, language |
| `app_icon` | App Icon Studio | 4 built-in icons, custom photo crop → pinned shortcut, remove custom icon |
| `updates` | Update Center | Channel, installed version, last check, update details, changelog, size, manual Download / Install |
| `audio` | Audio Settings | Equalizer, presets, bass boost, bass strength |
| `playback` | Playback Settings | Autoplay on open, shuffle default, repeat all default, playback speed, sleep timer |
| `library` | Library & Song Display | Rescan, music folders (exclude/include), minimum track length, song display style (Auto follows Remote Config; Compact List, Card List, Grid, Large List) |
| `widgets` | Home Screen Widgets | Real info for Small / Medium / Large widgets and how to add them (no fake toggles) |
| `lockscreen` | Lock Screen | MediaSession lock screen controls info + notification permission status and shortcut to notification settings |
| `lyrics` | Lyrics | Embedded / sidecar LRC / imported lyrics info and import instructions |
| `storage` | Storage & Permissions | Audio & notification permission status, app settings shortcut, indexed tracks, artwork cache + clear, shader support, on-device note |
| `about` | About Glasmio | App info, version, UI library, GitHub repository, landing page |

## Song display redesign (Lark-style, Glasmio glass)

All song lists use one shared renderer, `ui/components/SongList.kt`; no screen has its own copy of a song row.

- **Screens using the shared list:** Home (Recently Played, Recently Added, Most Played, Favorites), Library
  (all songs, recently added, most played, album song lists), Playlists (playlist detail), Favorites, Search results.
- **Default style — `compact_list`:** songs sit directly on the page backdrop with no white boxes, no heavy per-item
  background and no heavy separators. The cover is at the logical start (right side in RTL, left side in LTR), the
  title and artist are next to it, secondary metadata is shown when available, and the row keeps a full touch target
  with the existing tap, long-press and trailing actions. The currently playing song gets the theme accent (title
  colour, optional tinted row) and a playing badge over the cover.
- **Real variants:** `compact_list` (transparent Lark-style rows), `card_list` (the previous glass card row, kept),
  `grid` (cover grid, columns configurable), `large_list` (larger covers and larger type).
- **Resolution:** user choice in Settings (`SongStylePreference`, default `Auto`) wins. In `Auto`, Remote Config
  decides: `songDisplay.screens[screen]` override, else `globalPreset` when `applyToAllScreens` is true, else the
  built-in `compact_list`. Legacy `SongDisplaySize` is still stored for compatibility and is not removed.

## Remote Config 2.0 — remote design system

File: [`config/remote-config.json`](config/remote-config.json), fetched from
`https://raw.githubusercontent.com/mhamad-code/Glasmio-Music/main/config/remote-config.json`.

The original keys (`configVersion`, `minAppVersionCode`, `defaultTheme`, `features`, `texts`, `sections`) still work.
Schema v2 adds two optional blocks: `design` and `songDisplay`. Older app builds ignore them; new builds accept old
configs with no `design` block and resolve the `liquid_glass` preset, so old files keep working.

```json
{
  "configVersion": 2,
  "updatedAt": "2026-12-23T20:00:00Z",
  "minAppVersionCode": 1,
  "defaultTheme": "Emerald",
  "features": { "lyrics": true, "sleep_timer": true },
  "texts": { "home_tagline": "…", "home_tagline_ar": "…", "about_description": "…", "about_description_ar": "…" },
  "sections": [ { "id": "appearance", "visible": true, "order": 1 } ],
  "design": {
    "preset": "liquid_glass",
    "colors": {
      "gradientDirection": "vertical",
      "light": {
        "primary": "#0E9F6E", "secondary": "#0E9F6E", "accent": "#0E9F6E",
        "background": { "top": "#F4FBF7", "mid": "#E3F4EA", "bottom": "#D2EBDD" },
        "surface": "#F8F8FA", "surfaceElevated": "#FFFFFF",
        "text": { "primary": "#000000", "secondary": "#94000000", "tertiary": "#4D3C3C43" },
        "icon": "#000000", "border": "#A3FFFFFF", "separator": "#E6E6E6",
        "active": "#0E9F6E", "selected": "#0E9F6E", "success": "#34C759", "error": "#FF383C"
      },
      "dark": {
        "primary": "#34D399", "secondary": "#34D399", "accent": "#34D399",
        "background": { "top": "#07130F", "mid": "#0C1F18", "bottom": "#050B09" },
        "surface": "#1C1C1E", "surfaceElevated": "#1C1C1E",
        "text": { "primary": "#FFFFFF", "secondary": "#B2EBEBF5", "tertiary": "#4DEBEBF5" },
        "icon": "#FFFFFF", "border": "#2BFFFFFF", "separator": "#2BFFFFFF",
        "active": "#34D399", "selected": "#34D399", "success": "#30D158", "error": "#FF4245"
      }
    },
    "typography": {
      "fontFamily": "default", "scale": 1.0, "lineHeightScale": 1.0, "letterSpacing": 0.0,
      "titleWeight": 700, "bodyWeight": 400, "captionWeight": 400,
      "align": "start", "maxLines": 2, "overflow": "ellipsis"
    },
    "spacing": {
      "screenPadding": 16, "sectionGap": 24, "itemSpacing": 12, "cardPadding": 14,
      "buttonGap": 12, "groupGap": 20, "compactGap": 8, "iconSize": 20, "coverSize": 52,
      "rowHeight": 64, "buttonHeight": 48, "touchTarget": 48, "gridColumns": 2
    },
    "shapes": {
      "cornerRadius": 16, "cardRadius": 18, "sheetRadius": 38,
      "borderWidth": 1.0, "borderOpacity": 0.2, "backgroundOpacity": 0.6,
      "glassTransparency": 0.5, "blur": 0.5,
      "shadowElevation": 8, "shadowOpacity": 0.2, "gradientDirection": "vertical"
    },
    "motion": { "durationMs": 220, "easing": "standard", "fade": true, "scale": true, "slide": true, "blurTransition": false },
    "components": {
      "buttons": "prominent", "iconButtons": "glass", "songItems": "compact_list",
      "albumItems": "glass", "playlistItems": "glass", "navigationBar": "floating",
      "bottomSheets": "glass", "dialogs": "glass", "searchBars": "glass",
      "chips": "prominent", "tabs": "segmented", "sectionHeaders": "standard", "miniPlayer": "glass_capsule"
    },
    "layout": {
      "alignment": "start",
      "showSectionSubtitles": true,
      "screens": {
        "home": { "sections": [
          { "id": "recently_played", "visible": true },
          { "id": "recently_added", "visible": true },
          { "id": "most_played", "visible": true },
          { "id": "albums", "visible": true },
          { "id": "artists", "visible": true },
          { "id": "playlists", "visible": true },
          { "id": "favorites", "visible": true }
        ] }
      }
    }
  },
  "songDisplay": {
    "enabled": true,
    "globalPreset": "compact_list",
    "applyToAllScreens": true,
    "screens": {
      "home": "compact_list", "library": "compact_list", "albums": "compact_list",
      "playlists": "compact_list", "favorites": "compact_list", "search": "compact_list",
      "recently_played": "compact_list", "recently_added": "compact_list", "most_played": "compact_list"
    },
    "appearance": {
      "coverSize": 52, "rowHeight": 64, "rowSpacing": 16,
      "showArtist": true, "showAlbum": false, "showMetadata": true, "showFavorite": true,
      "showMenu": true, "showIndex": false,
      "showItemBackground": false, "showItemBorder": false, "selectedItemAccent": true,
      "selectedBackgroundAlpha": 0.12, "cornerRadius": 12, "gridColumns": 2, "coverShape": "rounded",
      "titleSize": 15, "artistSize": 13, "metadataSize": 12,
      "titleWeight": 600, "artistWeight": 400, "titleMaxLines": 1,
      "infoOrder": ["title", "artist", "album", "metadata"],
      "itemPaddingH": 4, "itemPaddingV": 6
    }
  }
}
```

### What JSON can control

- **Colours (semantic tokens, separate `light` and `dark`):** `primary`, `secondary`, `accent`, app gradient
  `background.top/mid/bottom` (or `gradient.start/end`), `surface`, `surfaceElevated`, text `primary/secondary/tertiary`,
  `icon`, `border`, `separator`, `active`, `selected`, `success`, `error`, and `gradientDirection`
  (`vertical`, `horizontal`, `diagonal`, `radial`). Colours accept `#RRGGBB` or `#AARRGGBB`.
- **Typography:** `fontFamily` (`default`, `sans`, `serif`, `monospace`), `scale`, `lineHeightScale`,
  `letterSpacing`, `titleWeight`, `bodyWeight`, `captionWeight`, `align` (`start`, `center`, `end`),
  `maxLines`, `overflow` (`ellipsis`, `clip`, `visible`). Start/end follow RTL and LTR.
- **Spacing and dimensions:** `screenPadding`, `sectionGap`, `itemSpacing`, `cardPadding`, `buttonGap`, `groupGap`,
  `compactGap`, `iconSize`, `coverSize`, `rowHeight`, `buttonHeight`, `touchTarget` (min 44 dp), `gridColumns` (1–4).
- **Shapes and materials:** `cornerRadius`, `cardRadius`, `sheetRadius`, `borderWidth`, `borderOpacity`,
  `backgroundOpacity`, `glassTransparency`, `blur` (0–1, clamped to supported range), `shadowElevation`,
  `shadowOpacity`, `gradientDirection`.
- **Motion:** `durationMs` (0–800), `easing` (`standard`, `decelerate`, `accelerate`, `spring`),
  `fade`, `scale`, `slide`, `blurTransition`. Reduce Motion and system accessibility win over all of these.
- **Component variants:** `buttons` (`prominent`, `glass`, `quiet`), `iconButtons` (`glass`, `soft`),
  `songItems` (`compact_list`, `card_list`, `grid`, `large_list`), `albumItems` / `playlistItems`
  (`glass`, `flat`, `outlined`), `navigationBar` (`floating`, `compact`), `bottomSheets` (`glass`),
  `dialogs` (`glass`), `searchBars` (`glass`), `chips` (`prominent`, `glass`, `quiet`),
  `tabs` (`segmented`, `filled`), `sectionHeaders` (`standard`, `minimal`, `accent`),
  `miniPlayer` (`glass_capsule`, `solid_bar`).
- **Layout:** `alignment`, `showSectionSubtitles`, and `layout.screens.home.sections` order + `visible` flags.
- **Song display:** style per screen, global preset, and every `appearance` property listed above (`coverSize`,
  `rowHeight`, `rowSpacing`, colours inherit from the design system, info order, show/hide artist/album/metadata/
  favorite/menu/index/background/border, selected accent + alpha, corner radius, grid columns, cover shape, title/
  artist/metadata font sizes, weights, max lines, row padding).

### Presets and Component Registry

- **Presets:** `liquid_glass`, `minimal`, `compact`, `immersive`, `classic`. Each preset defines colours, typography,
  spacing, shapes, motion, component variants and song display defaults together, so one word changes the whole look.
  Individual keys in the same JSON override the chosen preset.
- **Registry:** `DesignRegistry` (in `design/DesignConfig.kt`) lists 13 components with fixed IDs, known variants,
  editable properties, defaults and bounds. Unknown components, variants, presets, colours, screens or section IDs are
  ignored; out-of-range numbers are clamped to their bounds.

### Priority, validation and rollback

1. System and accessibility settings (Reduce Motion, Reduce Transparency, system font scale, RTL/locale).
2. Personal user choices (user-selected theme keeps accent/backdrop, user glass diffusion/blur values that differ
   from the default win over remote values, chosen song style, language, navigation layout).
3. Remote Config design and song display values.
4. Local defaults and presets.

Validation rules kept from v1 and extended: invalid JSON, missing/non-positive `configVersion`, a lower
`configVersion` than the stored copy (downgrade), `minAppVersionCode` higher than the installed version code, unknown
section IDs or duplicate IDs, non-boolean features, text over 400 chars and unknown `defaultTheme` reject the whole
file. Inside `design` / `songDisplay`, invalid individual values are ignored or clamped instead of breaking the UI
(`enabled` / flags must be real booleans, numbers clamped, unknown enum values fall back to the preset/default).
The last good JSON is kept in `SharedPreferences`; a rejected or failed fetch keeps the stored config, a failure while
applying rolls back to the previous good config, and offline mode keeps working with the stored or local values.

**Security:** JSON is data only. It selects existing components, variants and tokens; it cannot run Kotlin, Java or
JavaScript from GitHub, and it cannot add screens or features. New components or behaviour still need a new APK.

### Practical examples

Change the look of the whole app without an APK — edit `config/remote-config.json` on `main`:

```json
{
  "configVersion": 3,
  "design": {
    "preset": "minimal",
    "colors": {
      "light": { "accent": "#7C3AED", "primary": "#7C3AED" },
      "dark": { "accent": "#A78BFA", "primary": "#A78BFA" }
    },
    "shapes": { "cornerRadius": 24, "cardRadius": 28, "glassTransparency": 0.35 },
    "typography": { "scale": 1.08, "letterSpacing": 0.2 },
    "components": { "miniPlayer": "solid_bar", "sectionHeaders": "accent", "navigationBar": "compact" },
    "motion": { "durationMs": 320, "easing": "spring" }
  }
}
```

Change how songs are displayed everywhere (or per screen) without an APK:

```json
{
  "configVersion": 4,
  "songDisplay": {
    "enabled": true,
    "globalPreset": "large_list",
    "applyToAllScreens": true,
    "screens": { "search": "compact_list", "favorites": "card_list" },
    "appearance": {
      "coverSize": 60, "rowHeight": 72, "rowSpacing": 12,
      "showItemBackground": false, "showItemBorder": false, "selectedItemAccent": true,
      "infoOrder": ["title", "artist", "metadata", "album"], "titleSize": 16, "gridColumns": 2
    }
  }
}
```

`songDisplay` also supports the simpler form used in the request (`globalPreset`, `applyToAllScreens`, `screens`,
`appearance.coverSize`, `rowSpacing`, `showArtist`, `showAlbum`, `showMetadata`, `showItemBackground`,
`showItemBorder`, `selectedItemAccent`, `cornerRadius`).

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
Stable and `1..8` for Beta. Example: `v1.1.0` → `101009`, `v1.1.1-beta.1` → `101011`, `v1.2.0-beta.1` → `102001`.
This keeps every new build higher than the installed one and keeps the final Stable above its Beta builds.

## CI

`.github/workflows/ci.yml` runs on pushes to `main`, pull requests and manual dispatch:
checkout → JDK 21 → Android SDK 37.1 → `assembleDebug` + `testDebugUnitTest` → uploads the debug APK artifact →
scans shipped files for GitHub tokens / private keys.

## Landing page — Spatial 3D Liquid Glass

- **Files:** `docs/index.html`, `docs/styles.css`, `docs/app.js`, `docs/spatial.js`, `docs/vendor/`,
  `docs/assets/` (`icon.svg`, `og.png`, `models/glass-ring.glb`). Hosted with GitHub Pages from `main` → `/docs`.
- **Skills (web only):** `.agents/skills/liquid-glass/` (read `SKILL.md`, references, examples and assets;
  `tokens.css` tokens were adapted into the dark emerald Glasmio material and `assets/refraction.js` is vendored as
  `docs/vendor/refraction.js`) and `.agents/skills/ui-ux-pro-max/` (installed with `uipro init --ai universal`;
  used its design-system, typography, colour, landing-page and Three.js guidance). The UI UX style search returned
  "Brutalism" as top style, which did not fit the brief, so the glassmorphism/immersive results and Three.js
  guidance were followed instead. Neither skill is used inside the Android app.
- **Web libraries (web only, never in the APK):** Three.js r180 (`three.module.min.js`, `three.core.min.js`,
  MIT), `GLTFLoader.js` and `BufferGeometryUtils.js` (MIT), all vendored locally in `docs/vendor/` — no CDN at
  runtime. No GSAP was added; scroll motion uses CSS + rAF.
- **Spatial scene (`docs/spatial.js`):** WebGL: glass halo loaded from `docs/assets/models/glass-ring.glb`,
  three glass spheres, two glass music notes built from primitives, and one Points dust field (~15 draw calls,
  ~14k triangles, DPR capped at 1.6). Scroll and pointer parallax orbit the camera; the fixed canvas fades out
  after the hero. WebGL starts immediately, pauses when the hero is off-screen or the tab is hidden, and stops on
  `pagehide`. `prefers-reduced-motion` renders one static frame and disables CSS animation, parallax and reveals.
  Without WebGL (or on context loss) the page adds `.no-webgl`, hides the canvas and keeps the CSS aurora fallback.
- **GLB source and licence:** `glass-ring.glb` (49 KB; torus ring, 64×20 segments) was generated procedurally in this
  repository for the hero scene; it is original project content, not a third-party model.
- **UI previews:** the phone in the hero and the gallery screens are HTML/CSS previews rebuilt from the app's real
  Compose layouts, strings and theme colours (sample track names); the new Song Display wide card mirrors the
  compact-list design and flips to cover-on-right in Arabic. They are not device screenshots: no Android emulator
  could run in this environment (no KVM/emulator binary), and the page labels them as interface previews.
- **Sections:** Hero, About / Music Experience, Features, Music Player, Liquid Glass Design + Remote Config 2.0
  example, Themes, Widgets, Screens Gallery (including the new Song Display), Download, GitHub, Footer.
- **Bilingual and accessible:** English LTR / Arabic RTL toggle (remembered), logical CSS properties, reduced
  motion, reduced transparency, ARIA labels on the canvas and hero stage, keyboard focus styles, no horizontal page
  overflow at 390 / 1440 px. Download, Stable size/date/notes and the Beta link come from the GitHub Releases API
  at runtime with static fallbacks.
- **SEO / metadata:** canonical, Open Graph / Twitter cards, JSON-LD, SVG favicon, `og.png`, robots.txt, sitemap.xml.

## Verification status

- **Android local:** `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (16 tests, 0 failures) and
  `:app:assembleDebug` passed in this environment with JDK 21 and Android SDK 37.1.
- **Release:** Beta `v1.2.0-beta.1` is published through the existing `release.yml` workflow as a pre-release
  (Release run success; CI on the same commit success). Asset `GlasmioMusic-1.2.0-beta.1.apk` is 86,749,963 bytes
  (82.7 MB), versionCode `102001`, versionName `1.2.0-beta.1`, SHA-256
  `fe765e16c80466beab4337202a144394949efe624d553ed4c8daee3a9581d84f` (matches `SHA256SUMS.txt`), signed with the
  original key (certificate SHA-256 `f7239c77…a836`). `aapt2` shows `com.glasmio.music`; the APK contains no web
  libraries, GLB or `docs/` files. Stable was **not** published because no device tests were run; `v1.1.0` remains
  the latest Stable.
- **Landing page:** tested locally in a headless Chromium browser at 1440×900 and 390×844, then on live GitHub
  Pages (`https://mhamad-code.github.io/Glasmio-Music/?v=spatial1`): WebGL scene ready, `glass-ring.glb` loaded,
  15 draw calls, no console entries on the live tab (only the headless GPU `ReadPixels` performance warning locally),
  no page overflow, AR/RTL toggle switches direction and mirrors the Song Display phone, `prefers-reduced-motion`
  renders a static frame with all 38 reveals visible, and a simulated no-WebGL context falls back with the canvas
  hidden. Every vendor script, `spatial.js`, `styles.css`, `app.js` and the GLB returned HTTP 200 on Pages; the
  Download section loaded Stable and Beta data from the GitHub Releases API (Beta link resolves to
  `v1.2.0-beta.1`).
- **Unit tests cover:** legacy config compatibility, invalid JSON, version rules (downgrade / `minAppVersionCode`),
  unknown default theme and section IDs, all 5 presets, the 13-component registry + default variants, clamping and
  ignoring invalid values, hex colour parsing, home section reordering, the full `songDisplay` schema, global preset
  with `applyToAllScreens`, disabled fallback, invalid song display values, and combined design + song display.
- **Not run here:** runtime UI tests on a device/emulator (compact-list rendering, playback functions, RTL/LTR
  layouts in Compose, Remote Config fetch/rollback on device, update download/verify/install, widgets, lock screen,
  lyrics) — the sandbox has no emulator or physical device. Use the checklist below on a device with the Beta APK.

### Manual device checklist

1. Install the Beta APK, open Home / Library / Playlists / Favorites / Search: songs appear as transparent compact
   rows with the cover on the leading side, no white boxes, and the playing song highlighted with a wave badge.
2. Play, pause, seek, add to queue, favorite and open the track menu from the new rows; repeat in Arabic (RTL) and
   English (LTR); check that the cover moves to the right in Arabic.
3. Settings → Library & Song Display: switch between Auto, Compact List, Card List, Grid and Large List; force-stop
   and reopen to confirm the choice persists and still wins over Remote Config.
4. Remote Config: set `songDisplay.globalPreset` to `grid` with `applyToAllScreens: true` and raise `configVersion`;
   reopen twice and confirm all lists change without a new APK. Then set a per-screen override for `search` and check
   only Search changes. Push an invalid file (broken JSON or `minAppVersionCode: 999999`) and confirm the last good
   design stays active.
5. Change `design.preset` (for example `minimal` or `immersive`) and a few colours/shapes in JSON; confirm the app
   updates after a refresh. If you picked your own theme, motion or language, confirm those choices are kept.
6. Update Center: Beta shows `v1.2.0-beta.1` (or newer); Stable still shows the latest stable release. Test manual
   download, verification and install, and test airplane mode for offline behaviour.

## License

Apache License 2.0 — see [LICENSE](LICENSE). Glasmio UI library © NEORUAA, Apache 2.0.
Three.js © three.js authors, MIT. Liquid Glass Skill and UI UX Pro Max Skill are design-time references for `docs/`.
