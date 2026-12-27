# Private audit preview

Partial audit mitigation only; not stable or public release clearance.
- Applies input decoder allowlist including common formats; MagicYUV excluded. Unlisted uncommon codecs intentionally rejected.
- Main browser honors JavaScript preference; strict redirect setting is stored where GeckoShield reads it; reset clears Gecko exceptions and refreshes configuration on resume.
- FOSS 7.1.6 native dependency vulnerability audit remains open; K6 mitigation does not establish absence of vulnerabilities. B1–B14 (except any changes explicitly documented), K2–K5, K7 remain to be reviewed. No device tests yet.
- Temporary QA signing key generated only inside CI and never uploaded. This experimental APK cannot be expected to upgrade in place with a later signing identity. The stable app ID is separate. No public release.
