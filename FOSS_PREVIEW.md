# Laju 25.0 FOSS beta01 — development preview

This branch is based on stable commit 624d3ac80d9f10db60baca96b1f74ad070e4f861. It does not change main or the v25.0 tag.

- Android 10+, ARM64 preview. Separate app ID `id.munadi.laju.axelia.v21.b007.foss` for side-by-side testing; Stable app and private database are not replaced. Shared public Downloads may be visible to both.
- GeckoView stays at 162.0.20261218144139. Replace proprietary Google Play Services Maven artifacts with the Apache-2.0 microG FIDO client 0.3.16.252432 ([source tag](https://github.com/microg/GmsCore/tree/9a206ae115d6f4d99300def2aea447332ac84260)). Fennec uses a similar substitution with upstream Gecko patches; the unmodified GeckoView + microG combination still requires device test for passkeys/WebAuthn. No certificate bypass.
- Old opaque FFmpegKit AAR replaced with fresh FFmpegKit source build at [pinned revision](https://github.com/ffmpegkit-maintained/ffmpeg/tree/32dfb2eb9b4ba48ee07e2e0876775bd20d152c0b), FFmpeg n7.1.6, NDK r27c. Required Laju media output encoders retained. The preview does not enable unrelated optional third-party OCR, fingerprint or streaming libraries unused by MediaTools; niche source codecs may differ.
- Build captures actual native source revisions and source snapshots, patch diffs, flags, licenses in AAR, dependency graph, and APK digests. This is not full public-license clearance until exact GeckoView, microG, remaining transitive licenses/source and corresponding-source archive are reviewed.
- Build is private, with encrypted artifacts. No signing keys/passwords uploaded.

## Physical-device acceptance

Install alongside Stable. Test browser navigation, tabs, reload, back gesture, AdBlock allowed/blocked redirects, Secure DNS, TLS, video fullscreen and rotation, normal and incognito sessions, form login/password/passkey; pause/resume, parallel downloads, SmartLink, 429 behavior; MP4/MKV/MOV/WebM, MP3/M4A/WAV/FLAC/OGG, compression, document, PDF, image, archive workflows; file open/share, private vault, restart and settings. Compare known-good fixtures with Stable. Native compile and static codec checks do not establish real-device passkey or conversion success.
