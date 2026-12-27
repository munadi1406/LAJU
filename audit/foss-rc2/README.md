# RC2 follow-up
- Direct Gecko HTTPS response transfers, confirmed by user, with no cookie or original URL persisted. Not resumable after interruption; download again through browser. Manual direct-link downloads still support range resume.
- Native MagicYUV decoder disabled at config and checked in actual APK; library codec allowlist retained.
- Optional libwebp omitted: LAJU image conversions use Android ImageDecoder/Bitmap. MediaTools does not output WebP through FFmpeg. Native image support remains subject to device tests.
- Actual native source revisions compared against previously observed verified-build manifest. All Actions pinned to their previously resolved exact commit SHAs. Gradle dependency verification, full CVE review and public corresponding-source / license review remain release gates.
- No release or merge to main.
