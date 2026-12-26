# سحاب (Sahab): notes for Claude

Arabic Android app that downloads videos and files on the phone itself (yt-dlp, no server). By JATHR STUDIO. Package `app.sahab.video`, version 4.3 (versionCode 17), Android 10+ ARM64. Full guide in Arabic: `README-AR.md`.

## Rules
- Always reply to the owner in Arabic, short and in plain words.
- Problem reported: tell the cause and the planned fix first, and wait for the go-ahead.
- THIS REPOSITORY IS PUBLIC: never commit the signing key, its password, personal details or private notes.
- Read this file at the start of a session; keep NOW up to date and push it after every batch or decision.

## Map
- `android/Main.java`: the whole interface, settings, update check. Plain Java, no Gradle. Every question or list is `Sheet` (the glass window), never a system dialog.
- `android/Work.java`: the one job (state, engine, foreground service, notifications, cancel, causes of failure). The screen only shows its state (`Main.sync`).
- `android/engine.py`: runs yt-dlp. Phones unpack the engine again by themselves when its fingerprint (`assets/engine.id`) changes.
- `tools/fetch_engine.py`: fetches the engine from Maven Central and PyPI, pinned by version + SHA-256 (update yt-dlp here).
- `build.sh`: the build (SDK platform 35, build-tools 35.0.0, bundled ECJ). `tools/`: checks and release data. `tests/run.sh`: downloads, causes of failure, cancel. `tests/screens/run.sh`: draws the real screens (Robolectric): look at them after every interface change.
- `legacy-web/`: old web prototype, not used by the app.

## Release
- The app reads `releases/latest/download/sahab.json` from this repository. A release carries `Sahab.apk` + `sahab.json` with these exact names.
- Updates install only when signed with the original key (certificate SHA-256 in README-AR.md). The key is with the owner, not here.
- `build` workflow (each push to main, or by hand): tests + APK. With the secrets `SAHAB_KEY_B64` and `SAHAB_KEY_PASS` it signs and keeps the APK 30 days as the run's artifact `Sahab`, for the owner only to try.
- `release` workflow (by hand, input = the build run's number) publishes that same APK to ALL users. Only on the owner's explicit word, after trying it on the phone.
- For a new version: raise versionCode + versionName in AndroidManifest.xml, add a line to the change log in Main.java, write one line in `release/notes.txt`.

## Owner's style (from Doob)
- Nothing jumps; one look everywhere (glass, radii, buttons); plain words, no technical terms; app icons, never emoji.
- One main action to a page; what can be undone acts at once with «تراجع»; a new pattern is drawn before it is written.
- Digits 1 2 3 in the interface. Names stay whole with a large font.

## NOW (2026-12-26)
- 4.3 (17) written: goes on after leaving the app with a notification, cancel button, clear causes, glass windows, no jump in settings, whole tab names, theme button back to automatic. Signing secrets are set, so each push makes the signed APK. NOT tried on a phone.
- 4.2 was installed over 4.1 by the owner; a real download is not confirmed yet. NOTHING is published: `release` only on the owner's word.
- The signed 4.3 = build run 52005689626 (artifact 17934392225), waits for the trial on the phone.
- WAITS for the owner: the drawing docs/mockups/pages_44_day.png + _night.png of the home page and the archive (4.4: one main button, three pages without «التحميلات», archive with picture/size/date/delete + undo, plain words in settings, smaller logo, one radius). Then: sound only / other files?
