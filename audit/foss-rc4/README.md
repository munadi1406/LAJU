# RC4 — follow-up to the observed RC3 dependency scan

RC3 commit 59ac8d0ac14e9eed353b12917ff2349e57543f72,
run https://github.com/munadi1406/LAJU/actions/runs/52178642336,
completed successfully. Its actual OSV report enumerated 68 components,
66 without known matches, 2 with findings, and zero failed queries.
This is not a security clearance.

| Finding | RC4 remediation |
|---|---|
| GHSA-xxph-c9ww-hj94 / CVE-2026-102554 in Guava 33.3.1-android | Strictly select 33.8.0-android; assert the actual resolved inventory. This also includes the upstream fix for CVE-2026-118042. |
| CVE-2026-137078 and CVE-2026-137079 in libvorbis 1.3.7 | Both reports concern lib/vorbisfile.c. Exclude the separate libvorbisfile archive from FFmpeg link inputs, preserve libvorbis and libvorbisenc, and verify the AAR/APK. Do not suppress the raw OSV findings. |

References:
- https://github.com/google/guava/releases/tag/v33.8.0
- https://github.com/androidx/media/issues/3645
- https://security-tracker.debian.org/tracker/CVE-2026-137078
- https://github.com/advisories/GHSA-72cw-j4fw-c9xj
- https://github.com/FFmpeg/FFmpeg/blob/n7.1.6/configure

The libvorbis mitigation concerns the source-built **FFmpeg** component only.
Its status is pending evidence from the RC4 pipeline. Gecko's independent
embedded media libraries require a separate review. Native source scan results
remain visible even where code has been excluded from the linked binary.
No assertion of a fixed upstream Vorbis release is made.

Other RC3 gates remain active: license text and notices, corresponding source,
patent considerations, independent artifact provenance, physical-device
regression tests. Do not merge main or publish a Stable APK based solely on the
CI result. RC4 is a disposable-key ARM64 private QA candidate.
