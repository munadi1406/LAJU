# Laju v25.0 — public distribution audit decision (2026-12-27)

**Decision: source release approved; existing APK/ZIP not cleared for public distribution.** This is a technical license-compliance review, not legal advice. Original Laju contributions remain GPL-3.0-only, credited to Fathullah Munadi and Axelia. Third-party code and assets retain their licenses.

## Evidence from the actual signed APK

Build commit `89371e029d31deea6f227d077998ca12a1120fea`, CI run [52081683062](https://github.com/munadi1406/LAJU/actions/runs/52081683062).

- APK SHA-256: `6d6fb41c60c33cfa583342c5fe5749582fc049bd723208766a24a53c96ac6cce`.
- APK-in-ZIP SHA-256: `1a41811c3892c434502e926c5a9b21243fd91c1ec9c583c204c6784e284348c2`.
- Parsed DEX class definitions (not just dependency declarations): 194 in `com.google.android.gms.fido`, 612 in `common`, 48 in `tasks`, 7 in `base`, 895 in `internal`. Packaged properties identify FIDO 21.3.1, base 18.7.2, basement 18.9.0, tasks 18.3.2. The audit therefore cannot treat Google Play Services as merely an external Android system service.
- All three FFmpeg libavutil variants (ARM64, ARMv7 and ARMv7 NEON) contain `--enable-gpl --enable-version3`, `--disable-openssl`, and no `--enable-nonfree` in the inspected configuration. The flags identify NDK r25c, target API 24; they enable fontconfig, freetype, fribidi, GMP, LAME, libass, iconv, theora, vorbis, vpx, webp, libxml2, opencore-amrnb, shine, speex, dav1d, kvazaar, ilbc, opus, soxr, aom, chromaprint, twolame, SDL2, tesseract, openh264, vo-amrwbenc, zimg, zlib and MediaCodec. Indirect static inputs also require review; these flags are not a complete linked-library manifest.
- Gecko's omni.ja contains `chrome/toolkit/content/global/license.html` and PDF.js font/CMap license resources. This is useful attribution evidence, not proof of complete source availability.

## License disposition

| Component | Assessment | Release disposition |
| --- | --- | --- |
| Laju original Java, JS, build and documentation | GPL-3.0-only | Publish source, preserve credits and LICENSE |
| Inter, AdAway, Smart Exception | OFL-1.1, CC-BY-3.0, BSD-3-Clause respectively | Preserve their independent licenses and attribution |
| AndroidX/Media3, Kotlin/coroutines, Guava, SnakeYAML, JSpecify, annotations | Open-source families with primarily permissive licenses; Apache-2.0 is compatible with GPLv3 | Exact resolved artifact notices, source coverage and exceptions still to be checked before shipping the combined binary |
| GeckoView | MPL-2.0 at identified source revision with independently licensed embedded code | Verify exact shipped source, notices and secondary-license status |
| Google Play Services | Proprietary client dependencies are physically present; redistribution under GPL terms not demonstrated | Block public binary until replaced/excluded via a tested compatible upstream build, or documented legal permission/compatibility |
| FFmpegKit and its statically linked inputs | Actual GPLv3 configuration differs from Maven LGPL metadata; publisher AAR hash and source pins identified | Block until exact matching source, patches, build scripts, licenses and dependency closure are available |

## Required remediation before publishing APK or APK ZIP

1. Produce a GeckoView build that does not package proprietary Google Play Services libraries, or obtain documented compatible rights. Use an upstream supported no-GMS build if available; do not silently exclude FIDO/classes and risk crashing authentication or passkeys. Test WebAuthn, login, playback, browsing, downloads and TLS.
2. Rebuild FFmpegKit from pinned, auditable source, using a verified dependency manifest and build scripts. Record every linked source revision, patch, license and configure flag. Retain the corresponding source and provide equivalent access alongside any binary under GPLv3 §6. Verify codecs, conversion, ABI and 16 KiB alignment.
3. Collect exact Maven artifact notices and any embedded licenses; retain MPL and other license notices, provide source access as required, ensure no incompatible components remain. Record source archive/digests and full dependency graph.
4. Run Gradle and regression tests, sign locally with the existing authorized key, verify signature and update on an Android device. Publish only the newly verified artifact with its matching corresponding-source package and hashes. Do not publish signing keys/passwords.

## References

- [GNU GPLv3 — project copy, section 6](../../LICENSE)
- [FFmpeg licensing](https://ffmpeg.org/legal.html) and [publisher build inputs](../../DEPENDENCY_SOURCES.md)
- [Mozilla MPL 2.0](https://www.mozilla.org/en-US/MPL/2.0/) and [MPL/GPL guidance](https://www.mozilla.org/en-US/MPL/2.0/combining-mpl-and-gpl/)
- [Google Play services open-source notice guidance](https://developers.google.com/android/guides/opensource)
- [F-Droid developer FAQ on proprietary Google Play Services libraries](https://f-droid.org/en/docs/FAQ_-_App_Developers/) (independent policy/guidance, not itself a license grant)
- [Runtime dependency graph](releaseRuntimeClasspath.txt) and [packaged inventory](packaged-files.txt)

No dependency versions or executable code have been altered by this audit. The existing privately delivered build is unchanged. A source-only GitHub release does not imply that the APK is cleared for redistribution.
