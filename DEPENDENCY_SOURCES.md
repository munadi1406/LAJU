# v25.0 dependency source inventory

## FFmpegKit evidence

The local Maven AAR `com.moizhassan.ffmpeg:ffmpeg-kit-16kb:6.1.1` SHA-256 is `5b8da42b87d2e63292112f81c2611d4c208bade75c591426cae0d4c5c959d522`. Its Git blob SHA `a4f85371fc0025879b26dcee26535447d5e065d8` matches the publisher’s AAR at commit [`0ea7de70ceb270dadb15e4468d94a7648babe1b3`](https://github.com/moizhassankh/ffmpeg-kit-android-16KB/commit/0ea7de70ceb270dadb15e4468d94a7648babe1b3). All 28 ARM64/ARMv7 native `.so` files in that AAR matched the RC1 APK byte-for-byte.

Publisher build inputs: [android.sh](https://github.com/moizhassankh/ffmpeg-kit-android-16KB/blob/0ea7de70ceb270dadb15e4468d94a7648babe1b3/android.sh), [source.sh](https://github.com/moizhassankh/ffmpeg-kit-android-16KB/blob/0ea7de70ceb270dadb15e4468d94a7648babe1b3/scripts/source.sh). The following are declared source pins, not a verified list of what was linked or complete corresponding source. Some are optional, not enabled in this build. The upstream tag-to-commit mapping and local patches remain to be verified before public binary distribution.

| Library | Source repository | Ref type | Ref |
|---|---|---|---|
| config | https://github.com/arthenica/gnu-config | TAG | v20210814 |
| chromaprint | https://github.com/arthenica/chromaprint | TAG | v1.5.1 |
| cpu-features | https://github.com/arthenica/cpu_features | TAG | v0.8.0 |
| dav1d | https://github.com/arthenica/dav1d | TAG | 1.2.1 |
| expat | https://github.com/arthenica/libexpat | TAG | R_2_5_0 |
| ffmpeg | https://github.com/arthenica/FFmpeg | TAG | n6.0 |
| fontconfig | https://github.com/arthenica/fontconfig | TAG | 2.14.2 |
| freetype | https://github.com/arthenica/freetype2 | TAG | VER-2-13-0 |
| fribidi | https://github.com/arthenica/fribidi | TAG | v1.0.13 |
| giflib | https://github.com/arthenica/giflib | TAG | 5.2.1 |
| gmp | https://github.com/arthenica/gmp | TAG | v6.2.1 |
| gnutls | https://github.com/arthenica/gnutls | TAG | 3.7.9 |
| harfbuzz | https://github.com/arthenica/harfbuzz | TAG | 8.0.1 |
| jpeg | https://github.com/arthenica/libjpeg-turbo | TAG | 3.0.0 |
| kvazaar | https://github.com/arthenica/kvazaar | TAG | v2.2.0 |
| lame | https://github.com/arthenica/lame | TAG | RELEASE__3_100 |
| leptonica | https://github.com/arthenica/leptonica | TAG | 1.83.1 |
| libaom | https://github.com/arthenica/libaom | TAG | v3.6.1 |
| libass | https://github.com/arthenica/libass | TAG | 0.17.1 |
| libiconv | https://github.com/arthenica/libiconv | TAG | v1.17 |
| libilbc | https://github.com/arthenica/libilbc | TAG | v3.0.4 |
| libogg | https://github.com/arthenica/ogg | TAG | v1.3.5 |
| libpng | https://github.com/arthenica/libpng | TAG | v1.6.40 |
| libsamplerate | https://github.com/arthenica/libsamplerate | TAG | 0.2.2 |
| libsndfile | https://github.com/arthenica/libsndfile | TAG | 1.2.0 |
| libtheora | https://github.com/arthenica/theora | TAG | v1.1.1 |
| libuuid | https://github.com/arthenica/libuuid | TAG | libuuid-1.0.3 |
| libvidstab | https://github.com/arthenica/vid.stab | TAG | v1.1.1 |
| libvorbis | https://github.com/arthenica/vorbis | TAG | v1.3.7 |
| libvpx | https://github.com/arthenica/libvpx | TAG | v1.13.0 |
| libwebp | https://github.com/arthenica/libwebp | TAG | v1.3.1 |
| libxml2 | https://github.com/arthenica/libxml2 | TAG | v2.11.4 |
| nettle | https://github.com/arthenica/nettle | TAG | nettle_3.8.1_release_20220727 |
| opencore-amr | https://github.com/arthenica/opencore-amr | TAG | v0.1.6 |
| openh264 | https://github.com/arthenica/openh264 | TAG | v2.3.1 |
| openssl | https://github.com/arthenica/openssl | TAG | openssl-3.1.1 |
| opus | https://github.com/arthenica/opus | TAG | v1.4 |
| rubberband | https://github.com/arthenica/rubberband | TAG | v1.8.2 |
| sdl | https://github.com/arthenica/SDL | TAG | release-2.0.8 |
| shine | https://github.com/arthenica/shine | TAG | 3.1.1 |
| snappy | https://github.com/arthenica/snappy | TAG | 1.1.9 |
| soxr | https://github.com/arthenica/soxr | TAG | 0.1.3 |
| speex | https://github.com/arthenica/speex | TAG | Speex-1.2.1 |
| srt | https://github.com/arthenica/srt | TAG | v1.5.2 |
| tesseract | https://github.com/arthenica/tesseract | TAG | 5.3.2 |
| tiff | https://github.com/arthenica/libtiff | TAG | v4.1.0 |
| twolame | https://github.com/arthenica/twolame | TAG | 0.4.0 |
| vo-amrwbenc | https://github.com/arthenica/vo-amrwbenc | TAG | v0.1.3 |
| x264 | https://github.com/arthenica/x264 | COMMIT | eaa68fad9e5d201d42fde51665f2d137ae96baf0 |
| x265 | https://github.com/arthenica/x265 | TAG | 3.4 |
| xvidcore | https://github.com/arthenica/xvidcore | TAG | release-1_3_7 |
| zimg | https://github.com/arthenica/zimg | TAG | release-3.0.5 |

## Remaining public-release checks

- Verify native source inputs/patches and reconstruct complete corresponding source for the exact shipped build.
- Review GeckoView and resolved transitive dependencies, including separately licensed libraries and any proprietary terms.
- Ensure all notices, license texts, and source availability accompany public binaries. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and [FFmpeg's licensing checklist](https://ffmpeg.org/legal.html).
- No signing keys, passwords, or unencrypted APKs are published by CI.
