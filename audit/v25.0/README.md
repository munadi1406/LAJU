# v25.0 private build verification

Build commit: `89371e029d31deea6f227d077998ca12a1120fea`.
[Successful GitHub Actions run](https://github.com/munadi1406/LAJU/actions/runs/52081683062).

- All CI regression checks passed. Full Gradle release build completed.
- Version `25.0`, versionCode `41`, package `id.munadi.laju.axelia.v21.b007`, ARM64/ARMv7, Android 10+.
- APK signature verified, and signing certificate matches RC1. All 58 native libraries match RC1; all 28 FFmpegKit native files match the verified publisher AAR.
- The runtime dependency graph is included here. It resolves Google Play Services FIDO/base/basement/tasks as GeckoView transitive dependencies; redistribution/license compatibility review for them and the rest of the graph remains open. This inventory is evidence, not a complete license clearance.
- No public APK release. No signing secrets included. See ../../DEPENDENCY_SOURCES.md and ../../SIGNING.md.
- Signed ZIP SHA-256: `1a41811c3892c434502e926c5a9b21243fd91c1ec9c583c204c6784e284348c2`.
