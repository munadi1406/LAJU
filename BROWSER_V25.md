# Laju Browser 2.0 — v25.0-beta03

Experimental branch, not the stable release. Android app ID is
`id.munadi.laju.axelia.v21.beta`: install beside 24.3, do not overwrite the
stable app. No data migration or signing key is included.

## Pilot scope

- Mozilla GeckoView stable 162.0.20261218144139, pinned from its Maven release metadata.
- Each tab owns a GeckoSession; the view attaches to the selected session.
  Maximum eight tabs for the pilot. Inactive tabs remain open but Gecko may
  suspend or kill content processes according to memory pressure.
- Normal tab URLs (without query/fragment) are saved on pause. On cold start,
  pages are reloaded; forms, video position, and back stack are not guaranteed.
  Private tabs are not persisted.
- Native fullscreen delegate with landscape on phones, immersive system bars,
  and back to exit. Single/multiple file upload through Android's file picker.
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
