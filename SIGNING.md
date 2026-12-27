# Signing and private release procedure — Laju v25

The v25 package is `id.munadi.laju.axelia.v21.b007`. Preserve this package and the signing certificate for all in-place updates to v25. RC1 used certificate SHA-256 `ae212d0f1f96fdcca64001e696146731361660ca35946334d2f40d9023c88315`. The signing keystore and its password are deliberately excluded from this repository, CI, and distribution archives.

## Build and verify

1. Use JDK 21, Gradle 9.6.0, AGP 9.4.0, Android SDK 37.2. Run `bash verify.sh`, `node TestLajuShield.js`, and `gradle -PphoneOnly assembleRelease`.
2. On the private signing machine, use SDK build-tools: `zipalign -f -P 16 4 Laju-release-unsigned.apk Laju-release-aligned.apk`.
3. Sign with `apksigner sign --ks /private/path/to/laju-signing.p12 --out Laju-release.apk Laju-release-aligned.apk`. Enter the password interactively. Never put it in a command line, Git, chat, CI logs, or a public artifact.
4. Run `apksigner verify --min-sdk-version 29 --print-certs Laju-release.apk`, `zipalign -c -P 16 4 Laju-release.apk`, and `aapt dump badging Laju-release.apk`. Compare package, versionCode, and certificate to the preceding release.
5. Test in-place update on a real phone. The next versionCode must exceed the old one. Do not uninstall or migrate user data merely to work around a signing mismatch.

## Key custody

The owner must keep an encrypted offline backup of the original signing keystore and password in separate secure storage under their control. A temporary build workspace is not an archival backup. Verify recovery before future updates. Losing the key prevents ordinary signed updates to the same app ID. Do not publish or email private keys or passwords. The public CI transfer encryption certificate is not the APK signing key; rotate its key pair if the transfer recipient changes.

Public binary release remains gated by the third-party licensing audit. CI artifacts are encrypted for the project owner's private test transfer.
