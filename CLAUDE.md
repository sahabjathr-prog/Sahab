# سحاب (Sahab): notes for Claude

Arabic Android app that downloads videos and files on the phone itself (yt-dlp, no server). By JATHR STUDIO. Package `app.sahab.video`, version 4.2 (versionCode 16), Android 10+ ARM64. Full guide in Arabic: `README-AR.md`.

## Rules
- Always reply to the owner in Arabic, short and in plain words.
- Problem reported: tell the cause and the planned fix first, and wait for the go-ahead.
- THIS REPOSITORY IS PUBLIC: never commit the signing key, its password, personal details or private notes.
- Read this file at the start of a session; keep NOW up to date and push it after every batch or decision.

## Map
- `android/Main.java`: the whole interface, archive, settings, update check. Plain Java, no Gradle.
- `android/engine.py`: runs yt-dlp. Phones unpack the engine again by themselves when its fingerprint (`assets/engine.id`) changes.
- `tools/fetch_engine.py`: fetches the engine from Maven Central and PyPI, pinned by version + SHA-256 (update yt-dlp here).
- `build.sh`: the build (SDK platform 35, build-tools 35.0.0, bundled ECJ). `tools/`: checks and release data. `tests/`: parallel download test.
- `legacy-web/`: old web prototype, not used by the app.

## Release
- The app reads `releases/latest/download/sahab.json` from this repository. A release carries `Sahab.apk` + `sahab.json` with these exact names.
- Updates install only when signed with the original key (certificate SHA-256 in README-AR.md). The key is with the owner, not here.
- `build` workflow (each push to main, or by hand): tests + APK. With the secrets `SAHAB_KEY_B64` and `SAHAB_KEY_PASS` it signs and keeps the APK 30 days as the run's artifact `Sahab`, for the owner only to try.
- `release` workflow (by hand, input = the build run's number) publishes that same APK to ALL users. Only on the owner's explicit word, after trying it on the phone.
- For a new version: raise versionCode + versionName in AndroidManifest.xml, add a line to the change log in Main.java, write one line in `release/notes.txt`.

## NOW (2026-12-26)
- 4.2 (16) written: the build fetches the engine itself (yt-dlp 2026.12.12). NOT tried on a phone, NOT published.
- Both signing secrets are set and right: build run 52002296890 made the signed 4.2 (artifact `Sahab`, kept until 2027-01-25).
- WAITS for the owner: trying it over 4.1 on the phone. If fine and on the owner's word: run `release` with 52002296890.
