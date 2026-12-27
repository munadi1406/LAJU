# FOSS audit RC1 — QA only
Baseline: audit preview commit a4f09e414b1f80048c6a351fcdd78e2e9d57adb5.
Do not publish as Stable or merge to main until Android-device acceptance and license reviews pass.

| ID | Implementation / remaining gate |
| --- | --- |
| K1 | Previous preview linked Gecko settings; device test outstanding. |
| K2, K7, B9 | Auth-bound Android Keystore AES-GCM wraps per-file key; authenticated chunk format; explicit legacy migration only; secure dialogs, pending export restored. Filenames remain visible in app-private storage; Keystore, export and migration need device tests. |
| K3 | Legacy browser menu and manifest entry points removed; source classes still retained for compatibility until parity and migration are verified. |
| K4, K6 | Source-built pinned FFmpegKit and decoder allowlist from prior preview. RC2 also disables MagicYUV at configure time, drops unused external libwebp (image conversion uses Android), checks source revisions against the archived prior build, and pins Actions to observed SHAs. Complete CVE review, dependency verification, full action provenance review and license/source-distribution review remain release gates. |
| K5 | Query/fragment redaction for export and completed jobs. Active jobs need URL parameters to continue; path-embedded secrets may remain. |
| B1, B2 | Single scheduled queue with progress notification and shared concurrency limit. Automatic jobs remain subject to Android quotas and cancellation; no-validator downloads may need restart. Manual foreground downloads remain supported. Device-level reboot, screen-off and large-file tests required. |
| B3, B6, B12 | HLS segment rollback/retry for transient errors including Retry-After; HTTP 416 accepted only for equal size and validator; retry budget resets on forward progress. Local tests. |
| B4 | RC2 consumes Gecko's existing HTTPS status-200 response directly after explicit confirmation. Cookies are never copied or stored. Session streams cannot resume after interruption; direct-link downloader remains separate; Android-device login tests pending. |
| B5 | Entry-by-entry loading with one original corrupt-queue backup, no silently discarded trailing entries. |
| B7 | Preserve extension in truncated names. |
| B8 | Explain HTTPS-only navigation, not falsely label HTTP as ads. |
| B10 | Cancel-all UI, interrupt background work, FFmpeg cancellation and reset UI state; test document/media cancellation on Android. |
| B11 | Display non-verified source length when unknown. |
| B13/B14 | Native cached AdAway list loaded off UI thread; manual refresh updates native list as well as Gecko extension. |
| Documentation | Corrected 8-tab limit. Target SDK 35 unchanged pending Android behavior testing. |
| CI | Regression tests added; release check still needs independent dependency provenance audit and instrumented tests. |

Test acceptance: Android 10 and 14+, pause/resume with and without validators, concurrent jobs, reboot, 429, file >1 GB, HLS partial segment, cancellation, private save/export/rotation/legacy migration, browser tabs and filter, converters and download/add flow.
