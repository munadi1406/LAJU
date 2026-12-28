# Laju 26.0 FOSS browser beta 1

Based on audit RC5. Preview branch only, not a stable release.

- Home and displayed address now share an explicit state; hidden pages do not overwrite the home address.
- Local suggestions, editable HTTPS shortcuts, local site monograms, and recent history.
- Tab search, truthful tab titles, asynchronous page previews for eligible normal tabs only; private tab thumbnails are never captured or stored.
- Saved pages and history use searchable full-screen panels. Bookmarks have editable titles and folder labels; history deletion can be per item or all, without implying cookie deletion.
- Reopen recently closed normal pages (in memory only); browser menu, settings, desktop mode, local Gecko find-in-page.
- Session restore migrates older URL arrays to structured records with home/desktop state, excluding private tabs and URL query/fragment. It does not serialize page DOM, form contents or back/forward session state.
- Existing TLS restrictions, Gecko tracking protection, DoH, extension, FFmpeg and FOSS audit/signing workflow carried forward.

Test gates: existing JVM regression suite plus BrowserWorkspace rules, dependency/license and APK audit, signed private CI artifact. Physical-device verification required for rendering, navigation, thumbnails, fullscreen, media, other browser and downloader workflows. Reader, translation, tab grouping, account sync and password manager are out of scope. No credentials or keystores included.
