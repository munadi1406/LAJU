# Current FOSS audit RC5 — source and license evidence
 
This section describes the current QA branch; the older audit notes below are historical.
The base Laju project remains GPL-3.0-only. Native build uses FFmpeg 7.1.6
with GPL/version3 options; no nonfree option. The actual corresponding
source and notices must accompany any public binary release. See
[audit/foss-rc5/README.md](audit/foss-rc5/README.md) and build evidence.
 
| Native component | License family (review source texts) |
|---|---|
| FFmpeg / source-built FFmpegKit | GPLv3 build; underlying LGPL/GPL and per-file notices |
| libvpx 1.17.0 | BSD-3-Clause plus patent grant |
| OpenH264 2.7.0 | BSD-2-Clause; review patent terms separately |
| dav1d 1.5.5 | BSD-2-Clause |
| LAME 3.100 | Library GPL v2-or-later in checked library headers; preserve original COPYING and source |
| libiconv 1.17 | LGPL-2.1-or-later for library; tools GPL-3.0-or-later |
| libogg 1.3.5 / libvorbis 1.3.7 / Opus 1.4 | BSD-family; preserve copyright and patent notices as applicable |
| cpu-features 0.8.0 | Apache-2.0 (verify exact native compatibility shim separately) |
 
libaom and libwebp are no longer included in FFmpeg's enabled external codecs.
GeckoView separately ships its own media libraries and must be assessed independently.
Guava 33.8.0-android (Apache-2.0): https://github.com/google/guava/tree/v33.8.0.
RC4 excludes libvorbisfile from FFmpeg link inputs; retains Vorbis codec support.
AndroidX, Kotlin and all other resolved runtime dependencies are inventoried by CI.
POM license fields are evidence, not sufficient on their own; inherited/unknown
licenses require manual investigation. No public binary clearance is asserted.
 
--- 
 
## Historical audit notes
 
# Dependency license review — Laju v25.0

The original Laju project contributions are licensed under GPL-3.0-only.
Third-party code and independent assets retain their own licenses. This review
identifies the declared direct dependencies, Smart Exception's transitive
dependency and packaged assets. It is not a completed binary compliance audit.

| Component | License / treatment | Source and evidence |
|---|---|---|
| FFmpegKit Android 16KB 6.1.1 (`com.moizhassan.ffmpeg:ffmpeg-kit-16kb`) | Maven POM declares LGPL-3.0. The actual native build enables GPL and version 3; treat FFmpeg in this build as GPLv3. | [Maven POM](https://central.sonatype.com/artifact/com.moizhassan.ffmpeg/ffmpeg-kit-16kb/6.1.1), [fork and build scripts](https://github.com/moizhassankh/ffmpeg-kit-android-16KB), [FFmpeg legal](https://ffmpeg.org/legal.html), [upstream FFmpegKit](https://github.com/arthenica/ffmpeg-kit). |
| Smart Exception Java and Common 0.2.1 | BSD-3-Clause; compatible with GPLv3 while retaining notices. | [Maven metadata](https://central.sonatype.com/artifact/com.arthenica/smart-exception-java/0.2.1), [source and license](https://github.com/tanersener/smart-exception). |
| Inter font | SIL OFL 1.1, bundled as independent font software; retain its license, do not relicense the font under GPL. | [Inter](https://github.com/rsms/inter), bundled `Inter-LICENSE.txt`. |
| AdAway hosts list | CC BY 3.0, independent data asset; retain attribution, license link and modification notice. | [AdAway hosts](https://github.com/AdAway/adaway.github.io/blob/master/hosts.txt), [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/). |
| Android SDK / Android Gradle Plugin | Build tools and Android platform APIs; not redistributed here as part of Laju's source. | [Android developer documentation](https://developer.android.com/studio). |

## Before distributing an APK

The local FFmpeg AAR's native library configuration contains
`--enable-gpl` and `--enable-version3`. The Maven metadata alone cannot
determine the license of the actual binary. GPLv3 is therefore a suitable
license for the original Laju code, but not sufficient on its own to establish
compliance for distribution of the complete APK.

Before publishing a binary, identify the precise FFmpegKit fork revision,
FFmpeg and every included native library revision, applicable licenses,
patches, and build/install scripts matching the shipped binary. Verify that
there are no incompatible or nonredistributable components and provide the
complete corresponding source as required by GPLv3 section 6. The upstream
links above are leads, not proof of a complete corresponding-source package.
Keep all third-party license and copyright notices. Do not publish a release
APK until this verification is complete. Private signing keys and passwords
are never part of the published source.

See the verbatim [GPLv3 text](LICENSE), and the license files and notice under
[src/main/assets](src/main/assets/). AdAway contributions are credited to
Kicelo, Dominik Schuermann and contributors in its upstream history. Laju
extracts domain names from its hosts list. Inter copyright and original font
license are preserved. Smart Exception is copyright Taner Sener.

## v25 GeckoView pilot (additional dependency)

- `org.mozilla.geckoview:geckoview:162.0.20261218144139` — publisher POM
  identifies MPL-2.0 and source revision
  `b9752a64d66f3a56ba7c6ae2811da23650f41a50`.
  [Maven artifact](https://maven.mozilla.org/maven2/org/mozilla/geckoview/geckoview/162.0.20261218144139/),
  [Mozilla source](https://hg.mozilla.org/releases/mozilla-release/rev/b9752a64d66f3a56ba7c6ae2811da23650f41a50),
  [MPL-2.0 text](https://mozilla.org/MPL/2.0/).
- MPL-2.0-covered files retain their license; a GPL project may combine
  separately licensed components subject to the relevant license provisions.
  Review MPL section 3.3 and any incompatible-with-secondary-licenses notices.
- The published POM also declares Kotlin stdlib, AndroidX annotation, collection,
  core, lifecycle, Media3, Play Services FIDO and SnakeYAML. This inventory is
  not a completed license review of their transitive dependency graph,
  proprietary terms or native Gecko libraries. Audit the resolved graph and
  corresponding source before distribution. FFmpeg release restrictions above
  are unchanged. No public APK is authorized by this pilot.

## v25.0 release audit checkpoint

The ARM64 RC1 binary was inspected: FFmpeg reports `--enable-gpl` and
`--enable-version3`, with `--disable-openssl`; no `--enable-nonfree` was found
in the inspected configure string. This is not proof of full redistributability.
The configuration also lists multiple independently licensed native libraries
(including libaom, dav1d, libass, OpenH264, libvpx, libopus, Tesseract and others).
The APK contains GPL/LGPL, Inter and Smart Exception notices and AndroidX
license resources. The CI build records the resolved runtime dependency tree,
packaged entry list and unsigned APK digest. The exact source revisions, patches
and complete corresponding-source coverage of the native FFmpegKit build
remain unverified. Private installation for the project owner is not a
public distribution clearance; do not publish the APK until this is resolved.

