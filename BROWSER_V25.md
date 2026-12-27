# Laju Browser 2.0 — v25.0 Stable (private build)

Private stable build, not a public binary release. v25.0 uses the Beta07 Preview
app ID `id.munadi.laju.axelia.v21.b007` to preserve its existing data when signed
with the same local key. It installs beside 24.3 and the older beta package.
No signing keys or passwords are included.

## Pilot scope

- Mozilla GeckoView stable 162.0.20261218144139, pinned from its Maven release metadata.
- Each tab owns a GeckoSession; the view attaches to the selected session.
  Maximum eight tabs for the pilot. Inactive tabs remain open but Gecko may
  suspend or kill content processes according to memory pressure.
- Normal tab URLs (without query/fragment) are saved on pause. On cold start,
  pages are reloaded; forms, video position, and back stack are not guaranteed.
  Private tabs are not persisted.
- Native fullscreen delegate with immersive system bars and back to exit.
  Beta07 removes Beta06’s forced landscape orientation; Android auto-rotate
  and rotation lock determine orientation. Single/multiple file upload through Android's file picker.
- Desktop viewport/user agent, progress and stop/reload, explicit retry,
  context menu (foreground/background tab, copy, download).
- Gecko tracking protection and a basic AdAway/Shield domain restriction for
  automatic top-level ad navigations and known ad subframes. Ordinary user
  navigation and normal cross-domain redirects allowed. This is not yet full
  resource-level AdBlock or EasyList; the old WebView browser is accessible
  from the beta menu while parity work proceeds.
- Browser history, simple bookmarks and Google/DuckDuckGo picker.
- Direct URL handoff to the existing download manager; authenticated
  downloads, blob streams, full media detection, permission prompts and
  browser-extension filter engine are not yet ported.
- Private GeckoSession mode, no app-level history persistence, and Android
  secure-window flag while private tab is active. This is not an anonymity tool.

## Build

Use JDK 17+, Gradle 9.6.0, Android SDK platform 37.2, and compatible Android
Gradle Plugin 9.4.0. Download prerequisites via Android Studio SDK Manager.
From repository root, run `gradle assembleDebug` for ARM64, ARMv7 and x86_64.
For a smaller phone APK use `gradle -PphoneOnly assembleDebug` (ARM64 and ARMv7).
The beta package uses a local debug key, not the original distribution key.

The native libraries use Gradle legacy JNI packaging to retain native extraction
without the deprecated manifest attribute. Both build configurations completed
with AGP 9.4.0, Gradle 9.6.0 and SDK 37.2; phone APK signature and library
contents were verified. No physical-device test has been performed. Do not upload keystores,
passwords, or APKs publicly until the third-party source audit is complete.

## Regression and device acceptance

Run `bash verify.sh` on JDK 17+ to exercise navigation policy (including
DuckDuckGo, ordinary redirects, tap vs automatic popup, blocked schemes,
and sanitized session URLs) and existing transfer/SmartLink tests.

Device testing still required:
1. Default search Google → DuckDuckGo; search and follow normal results with protection on.
2. Follow a normal cross-domain link; test user-targeted new tabs and reject an unsolicited popup.
3. Play a lawfully accessible HTML5 video; enter fullscreen, rotate, exit via Back, ensure position is retained.
4. Open several tabs and switch with a form/scroll position maintained while renderer is alive.
5. Exit to Laju Downloads, return to Browser, check selected tab; force-stop and check normal URLs reopen.
6. Upload one and multiple non-sensitive files through HTTPS test pages; cancel picker.
7. Open private tab, navigate, close, restart; confirm history/session storage and screenshots do not contain private pages.
8. Fail a connection, verify retry, and check invalid certificate cannot be bypassed.
9. Test public direct downloads and all stable modules (download/pause/resume, converter, player, File Saya).
10. Record memory use, application size, screen accessibility and Android versions tested.

Do not merge into main without successful full Gradle build, device acceptance,
and license review. Subsequent v26–v30 tasks remain on the roadmap.

## Beta 02: HTTPS diagnostic hotfix

A physical-device report showed Gecko TLS errors even with tracking protection off.
The previous generic message and blank page did not identify the underlying failure.
Beta 02 keeps strict TLS and Safe Browsing, renders a native error panel with Gecko
error code/category, retries the actual URL and offers an opt-in Android HTTPS HEAD
probe at the same origin (no query, path, cookies or redirects). Initial blank
window events are distinguished from normal navigation. The root TLS cause has
not been confirmed and device retesting is required.

## Beta 03: Secure DNS

Browser menu → DNS aman, also accessible from the error panel. Default Automatic
uses Gecko's region-specific DoH rollout and network heuristics; System uses
Android's resolver. Cloudflare, Google Public DNS, Quad9, AdGuard and custom
HTTPS resolver URLs select Gecko's TRR-only mode without native fallback for
ordinary DNS lookups. Presets and custom choice persist across restarts. All
Gecko tabs share this setting, including private tabs. Existing connections
may need a reload or app restart. The Android HTTPS diagnostic continues to
use the system resolver; legacy WebView and download-manager DNS are unchanged.
TLS validation and Safe Browsing are unchanged. DNS selection does not guarantee
site access. Test each mode and restart persistence on a physical device.

## Beta 04: Laju Shield, page tools and lazy restoration

- Built-in local WebExtension (Manifest V2) adds blocking of third-party
  requests to domains in the existing bundled AdAway hosts list. Network
  blocking covers scripts, images, frames, XHR, fonts, media and stylesheets.
  Top-level intentional navigation and same-host resources are not blocked
  by the extension, while existing native popup guards and Gecko tracking
  protection remain available. A narrow cosmetic filter hides common explicit
  advertising elements. No remote code or bypass of site authentication/DRM.
- Android UI controls network and cosmetic filtering, persists exact-host
  exceptions (only editable from normal tabs), and shows extension readiness
  and runtime-only counts. Changes are applied after extension acknowledgement
  or a timeout; existing pages may need reload. Users can manually update the
  original AdAway domain list over HTTPS; validation retains the previous list
  on error. No browsing history or request URLs are persisted by the extension.
- Secure DNS settings and strict certificate validation from beta03 remain.
- SmartLink scans the active top-level document on explicit request, including
  visible DOM direct file links and HTML5 media sources. Results must be valid
  HTTPS URLs and user-confirmed; authenticated/DRM/blob media and arbitrary
  script URLs are not exported. The existing manager re-fetches direct URLs
  using its own network stack; session cookies are not transferred.
- HTML5 top-level media speed, seek and internal text-track controls.
  Direct, compatible media may open the existing Laju Player for quality
  variants, external subtitles, PiP and playback controls. HTML5 widgets in
  cross-origin frames and proprietary adaptive players may not expose these
  controls; the separate player does not inherit browser cookies or Gecko DNS.
  Private playback requires confirmation and does not save resume position.
- Lazy session restore: only selected tab loads at startup. Other restored
  tabs load on selection. Live tabs retain existing session behavior and
  the eight-tab cap. Improved toolbar icons and fullscreen media entry.
- AdAway list attribution stays under CC BY 3.0, separate from GPL-3.0-only
  Laju code. No new external binary or library dependency introduced.

Run `node TestLajuShield.js` for simulated extension request/exception/CSS
and media behavior, alongside `bash verify.sh src/main/assets/adaway.txt`.
Device acceptance is still required: confirm extension-ready state and a
nonzero network-block count, compare known advertising pages with exceptions
on/off, update list, test private tabs, DNS settings, full-screen media,
SmartLink, and restored tab selection. This is domain filtering with a limited
cosmetic rule set, not complete EasyList/uBlock Origin parity.

## Beta 05: Forced-navigation guard

- Strict navigation mode is enabled by default and configurable in Laju Shield.
  A gesture on a web page does not automatically authorize ad-domain navigation.
  Known cross-domain ad destinations and unsolicited new windows are denied.
  Unknown cross-domain script jumps without user activation are denied; other
  cross-domain navigations (including HTTP redirects and gesture pop-ups) require
  explicit one-time approval in strict mode. Same-host/subdomain navigation,
  explicit address entry and native back/forward remain usable. Legitimate
  cross-site login/payment/download redirects can require approval. The mode
  can be turned off or a site excepted without disabling TLS validation.
- One outstanding approval, deny on cancel, timeout, background or tab change,
  and cap chained approvals. New sessions require a short-lived exact-URI
  permission when protection is active; do not focus a popup from a background
  tab. A brief status strip shows when navigation is held.
- The extension additionally blocks known ad-domain main-frame requests with
  an attributable web origin, including updated blocklists. Direct or unknown
  origins are left to native navigation guard. No URL history or query logging.
- DNS settings and beta04 network/cosmetic filtering are unchanged. Same-origin
  attacks, newly disguised destinations, and some client-side navigation can
  still evade filters. Test actual websites and legitimate cross-domain login
  and links on a phone before stable release.

## Beta 06: Tab manager and Android Back

- Full-screen two-column tab manager with separate normal/private categories,
  active-tab indication, close one/all (confirmation), new tabs and compact
  host/title cards. Normal visible-page previews are best-effort, downscaled
  and in-memory only; private tabs never capture thumbnails. Restored and
  unavailable pages have explicit placeholders. No new dependencies.
- Android 13+ Back invokes browser history via OnBackInvokedCallback; older
  devices retain onBackPressed. Both use live Gecko history, with session-state
  index fallback. If there is no previous page, system Back returns to the Laju
  application while preserving the live browser and tab. The browser Back arrow
  is disabled when there's no history; the Home icon remains explicit. Back
  first dismisses overlays/confirmation or exits fullscreen.
- Device verification: test navigation via direct address, ordinary links and
  Back gesture (including Android 15), tab switch, private categories, close all,
  and returning from Downloads. Test best-effort previews on actual rendering.

## Beta 07: Fullscreen orientation

- Fullscreen no longer requests an orientation change. Android rotation lock
  and auto-rotate apply before, during and after fullscreen. The live GeckoSession
  remains attached through orientation configuration changes.
- Device verification pending: portrait entry, rotate both directions, exit via
  Back, and repeat with auto-rotate disabled. Verify playback position.

### Isolated Beta 07 rotation preview

The original Beta06 signing key/toolchain was not available in the recovery
workspace. A separate **Laju B007 by Axelia** (`id.munadi.laju.axelia.v21.b007`)
preview can be produced from the *exact* original Beta06 ARM APK. It is not a
normal Gradle rebuild, does not upgrade Beta06, and cannot access its stored
data. `scripts/package_rotation_preview.py` validates the input SHA-256,
changes only the fullscreen method and version string in classes3.dex, and
changes the manifest and resource package identifiers. All other APK entries
are preserved. Align and sign with a separate local test key; never commit
keys or passwords. Example (Android SDK build-tools on PATH):

```sh
python3 scripts/package_rotation_preview.py Laju-beta06.apk preview-unsigned.apk
zipalign -f -P 16 4 preview-unsigned.apk preview-aligned.apk
apksigner sign --ks /private/path/to/preview-keystore.p12 --out preview.apk preview-aligned.apk
apksigner verify --min-sdk-version 29 --verbose preview.apk
```

Device testing is still required. For a normal Beta07 update the original
Beta06 key and full Gradle environment must be recovered.

## Release candidate acceptance

- Version 25.0-rc1, versionCode 40; preserve preview package identity and signing key.
- Full release build: `gradle -PphoneOnly assembleRelease` (unsigned).
- Align and sign locally with the previously retained preview key. Never publish or
  commit signing keys, passwords, or unencrypted CI binaries while the dependency
  audit is incomplete.
- Public stable release is gated on full Gradle build, physical-device acceptance,
  and the corresponding-source audit in THIRD_PARTY_NOTICES.md.

## v25.0 private stable build

- RC1 accepted by the project owner on their device; no new browser or downloader logic.
- Version 25.0, versionCode 41, unchanged package identity and local signing key.
- Build from source using the pinned Gradle, AGP, SDK and dependency versions; record
  resolved releaseRuntimeClasspath and file inventory in CI. Keep unsigned APK encrypted
  for private transfer; sign locally using the same certificate as RC1.
- The project owner should retain an offline backup of the signing key; it is excluded
  from Git, CI and APK artifacts. Public binary distribution remains blocked until
  matching corresponding source and third-party licensing obligations are verified.
- The new binary still requires installation/update verification on the owner's device.
