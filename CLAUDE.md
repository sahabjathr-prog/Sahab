# سحاب (Sahab): notes for Claude

Arabic Android app that downloads videos and files on the phone itself (yt-dlp, no server). By JATHR STUDIO. Package `app.sahab.video`, version 4.1 (versionCode 15), Android 10+ ARM64. Full guide in Arabic: `README-AR.md`.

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

## NOW (2026-12-26)
- Source of 4.1 imported; the build now fetches the engine itself (yt-dlp 2026.12.12) and works on Linux without `Sahab.apk`. `tests/run.sh` passes.
- NOT tried on a phone yet. Nothing released from this repository.
- NEXT (proposed): GitHub Actions build, with the signing key as a repository secret; then the owner tries it over the installed 4.1. Raise versionCode before any release.
