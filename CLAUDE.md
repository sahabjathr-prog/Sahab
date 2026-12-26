# سحاب (Sahab): notes for Claude

Arabic Android app that downloads videos and files on the phone itself (yt-dlp, no server). By JATHR STUDIO. Package `app.sahab.video`, version 4.1 (versionCode 15), Android 10+ ARM64. Full guide in Arabic: `README-AR.md`.

## Rules
- Always reply to the owner in Arabic, short and in plain words.
- Problem reported: tell the cause and the planned fix first, and wait for the go-ahead.
- THIS REPOSITORY IS PUBLIC: never commit the signing key, its password, personal details or private notes.
- Read this file at the start of a session; keep NOW up to date and push it after every batch or decision.

## Map
- `android/Main.java`: the whole interface, archive, settings, update check. Plain Java, no Gradle.
- `android/engine.py`: runs yt-dlp. After changing the engine, rename the `ready39` marker in Main.java so phones unpack it again.
- `build.sh`: the build (SDK platform 35, build-tools 35.0.0, bundled ECJ). `tools/`: checks and release data. `tests/`: parallel download test.
- `legacy-web/`: old web prototype, not used by the app.

## Release
- The app reads `releases/latest/download/sahab.json` from this repository. A release carries `Sahab.apk` + `sahab.json` with these exact names.
- Updates install only when signed with the original key (certificate SHA-256 in README-AR.md). The key is with the owner, not here.

## NOW (2026-12-26)
- Source of 4.1 imported here. Nothing built or released from this repository yet.
- `release/Sahab.apk` is NOT in the repository, and `build.sh` + `tools/check.py` need it (they take the engine from it), so the build does not run yet.
- NEXT (proposed, not started): make the build fetch the engine itself: youtubedl-android 0.18.1 `library` + `ffmpeg` from Maven Central (io.github.junkfood02) and yt-dlp; then a GitHub Actions build, with the key as a repository secret.
