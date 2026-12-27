# RC5 – license evidence and in-app notices (private QA)

## Verified evidence before RC5 build
- RC3 source artifact 18003981942, SHA-256
  731195640a8f7326693137ed8304275cdfaab7bbcd8e5f6c4c89aefd37dcdf23,
  verified against GitHub's artifact digest. All 11 native source archives
  were inspected for designated original license files; 21 notice files
  can be generated without altering their text.
- LAME exact revision b8f6b9e0fdbfb6fecfc106e8d24af240eac44b22:
  the missing license was at lame/COPYING and lame/LICENSE, not archive root.
  The checked public header and encoder source headers allow Library GPL v2
  or later. Preserve those files, patches, and corresponding source. This is
  not a determination that every vendored tool is under identical terms.
- libiconv exact source lib/iconv.c permits LGPL 2.1 or later; CLI source
  src/iconv.c permits GPL 3 or later. Keep both texts.
- RC3 Guava POM entries missing direct licenses: parent Guava 26.0-android
  for failureaccess/listenablefuture, and upstream Guava parent Android POM
  from tag v26.0 declares Apache-2.0. Guava v33.8.0 Android POM and LICENSE
  also declare Apache-2.0. RC4/RC5 actual dependency resolution remains
  subject to the build's strict Guava version check.
  https://github.com/google/guava/blob/v26.0/android/pom.xml
  https://github.com/google/guava/blob/v33.8.0/android/pom.xml
- The verified local RC2 APK's Gecko omni.ja AppConstants reported
  162.0.2 / build 20261218144139 / source revision
  b9752a64d66f3a56ba7c6ae2811da23650f41a50, matching the current pinned
  coordinate's POM. Mozilla's latest retrieved security advisory for this
  release line is MFSA 2026-142 (Firefox 162.0.1, CVE-2026-151049).
  https://www.mozilla.org/en-US/security/advisories/mfsa2026-142/
  RC5 verifies this identity directly inside its own APK. A release version
  number and a published POM do not prove patch ancestry or security of all
  embedded dependencies. Exact Mozilla source checkout remains unverified.
- Gecko's embedded upstream license page exists inside omni.ja. RC5 reads
  the local page via the About/Lisensi menu; no external connection needed.

## RC5 changes
- Generate native notices from the actual source archives for each build,
  including the nested LAME files. Bundle the source-derived texts and a
  per-file SHA-256 manifest. Check the actual APK contents, byte for byte.
- Collect per-artifact license/NOTICE/COPYING/COPYRIGHT text from resolved
  Maven archives, including nested classes.jar and libs/*.jar. Record
  entries that are absent or skipped; POM declarations are not clearance.
  Bundle the extracted notices with their provenance and make them
  accessible in About > Lisensi. Retain Gecko's own upstream notice.
- RC4 security mitigations remain unchanged; raw OSV results are retained.
- Add actual APK check of the Gecko version, build ID, source URL and
  license page hash. New CI must pass before candidate delivery.

## Remaining release gates
- Review actual RC5 scan results, embedded component licenses and skipped
  notices. Independently verify artifact provenance and dependency hashes.
- GPLv3 corresponding source distribution must be complete and durable:
  the application commit, pinned source archives, modifications and build
  scripts necessary to reproduce them. CI artifacts expire; a private
  signing key is not part of source and must never be uploaded.
- The Laju project remains GPL-3.0-only. Mozilla MPL 2.0 has a conditional
  secondary-license mechanism; preserve original notices and review any
  incompatible file-level terms before claiming whole-binary compliance.
  https://www.mozilla.org/en-US/MPL/2.0/FAQ/
- OpenH264 source is BSD-2-Clause, but Cisco's patent coverage for binaries
  distributed by Cisco is distinct from the self-built module. Do not
  claim that BSD licensing alone clears AVC/H.264 patent issues.
  https://www.openh264.org/faq.html
  FFmpeg 7.1.6 source contains h264_mediacodec encoder support, which is
  a possible platform-based alternative. It is not a blanket patent
  exemption, and conversion on actual Android devices must be tested
  before substituting it for libopenh264. RC5 does not remove features.
- Device regression tests (browser/Gecko, download, video/audio conversion,
  document conversion, file vault). No public release or main merge until
  the remaining gates have been reviewed.
