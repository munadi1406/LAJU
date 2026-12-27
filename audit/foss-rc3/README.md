# RC3: native security and license evidence (private QA)
 
## Selected changes
- libvpx 1.13.0 -> 1.17.0, upstream commit 6df3ec34557879fff673706f4a1d9fbd0f3a6f0e.
  The earlier 1.16.0 was itself affected by CVE-2026-2447. See
  https://security-tracker.debian.org/tracker/source-package/libvpx and
  https://security-tracker.debian.org/tracker/CVE-2026-2447.
- OpenH264 2.3.1 -> 2.7.0, upstream commit 1bca62311e447fd9c39fc93de2c4b96cd5ce971c.
  CVE-2025-27091 affects 2.5.0 and older; upstream advisory:
  https://github.com/cisco/openh264/security/advisories/GHSA-m99q-5j7x-7m9x.
- dav1d 1.2.1 -> 1.5.5, upstream commit 6c7bee685677fd997a431302be4fea8ea4017606.
  Addresses the older branch's CVE-2024-1580; see
  https://security-tracker.debian.org/tracker/source-package/dav1d.
- Remove libaom 3.6.1 rather than ship another AV1 decoder and encoder that LAJU does not use.
  AV1 remains available via dav1d and FFmpeg native support; AV1 encoding was not offered.
  https://security-tracker.debian.org/tracker/source-package/aom.
- FFmpeg 7.1.6 exact upstream release retained; matching kit's security patch records retained.
  Native builds remain separate from Gecko's embedded codecs.
- Actual binary verification requires dav1d and excludes libaom, WebP native, MagicYUV, nonfree flags.
- CI exports CycloneDX inventory, all resolved Maven artifact SHA256 digests, POM license evidence,
  native source license files, and OSV API results. No-match results are not safety clearance.
 
## Release blockers
- Inspect actual scan results, investigate any advisory including non-Maven Gecko dependencies,
  and verify exact published Gecko source and MPL notices. OSV may lack native commit coverage.
- Review unchanged codec and bundled asset licenses and any applicable patent terms. Review
  license declarations against original license texts, including all transitive packages.
- Independently verify Gradle hashes before enforcing a dependency lock. Current records are
  observations, not proof of independent provenance.
- Provide complete corresponding source for any public GPL binary, including source archive,
  all relevant native build patches and scripts, and durable access for recipients. CI artifacts
  are temporary and not a public source distribution solution.
- Test media conversion (H264, VP8/9, AV1, audio), browser, vault, storage and downloads on devices.
- No main merge or public release until these gates pass. No credentials or signing secrets are
  part of the source artifacts. Disposable QA signing remains separate from Stable.
