# سحاب (Sahab): notes for Claude

Arabic Android app that downloads videos and files on the phone itself (yt-dlp, no server). By JATHR STUDIO. Package `app.sahab.video`, version 5.4.2 (versionCode 26), Android 10+ ARM64. Full guide in Arabic: `README-AR.md`.

## Rules
- Always reply to the owner in Arabic, short and in plain words.
- Problem reported: tell the cause and the planned fix first, and wait for the go-ahead.
- THIS REPOSITORY IS PUBLIC: never commit the signing key, its password, personal details or private notes.
- Read this file at the start of a session; keep NOW up to date and push it after every batch or decision.

## Map
- `android/Look.java`: what every page shares: colours, sky, logo (`Mark`), signs, buttons, `Sheet`, `seg`, `snack`. `Main`, `Watch` and `Read` extend it.
- `android/Main.java`: home, archive, settings, update check. One head for all pages (`head`): the word and the look button never move. Plain Java, no Gradle. Every question or list is `Sheet` (the glass window), never a system dialog.
- `android/Archive.java`: what was saved (base of `Main` and `Space`): cards, options, groups, search, choosing several, deleting with «تراجع». `Space.java`: the page of the phone's room. `Ask.java`: asks what is wanted of a shared link.
- `android/Work.java`: the list of downloads (`Job`: wait / run / fail / done, kept in prefs `queue`, files in `files/jobs/<id>`), the foreground service, notifications. The screen only shows it (`Main.sync`).
- `android/Play.java`: the only player (static, one track) + its service for sounds with the screen off, sleep timer, place of each file (prefs `places`). `Watch.java`: its page (gestures in `Finger`; the time runs from the right, so a pull to the left = forward). `Words.java`: what is said (`files/words/`, by link), as text or .srt. `Read.java`: the reader.
- `android/Carry.java`: files over any network (4 streams, 2 MB pieces with a CRC, goes on after a cut; tested over a real connection that is cut). `Near.java`: the radios: the receiver makes its own Wi-Fi (Wi-Fi Direct, name and key from six digits, 5 GHz first), called out by Bluetooth LE and on the home network; the sender goes in. `Send.java`: its page.
- `android/Engine.java`: unpacks and runs yt-dlp, causes of failure in plain words, renews yt-dlp by itself (`renew`, signed with the app's key).
- `android/Share.java`: «مشاركة ← سحاب» starts a download without opening the app.
- `android/engine.py`: runs yt-dlp. Phones unpack the engine again by themselves when its fingerprint (`assets/engine.id`) changes.
- `tools/fetch_engine.py`: fetches the engine from Maven Central and PyPI, pinned by version + SHA-256 (update yt-dlp here).
- `build.sh`: the build (SDK platform 35, build-tools 35.0.0, bundled ECJ). `tools/`: checks and release data. `tests/run.sh`: downloads, causes of failure, cancel. `tests/screens/run.sh`: draws the real screens (Robolectric): look at them after every interface change.
- `legacy-web/`: old web prototype, not used by the app.

## Release
- The app reads `releases/latest/download/sahab.json` from this repository. A release carries `Sahab.apk` + `sahab.json` with these exact names.
- Updates install only when signed with the original key (certificate SHA-256 in README-AR.md). The key is with the owner, not here.
- `build` workflow (each push to main, or by hand): tests + APK. With the secrets `SAHAB_KEY_B64` and `SAHAB_KEY_PASS` it signs and keeps the APK 30 days as the run's artifact `Sahab`, for the owner only to try.
- `release` workflow (by hand, input = the build run's number) publishes that same APK to ALL users. Only on the owner's explicit word, after trying it on the phone.
- `engine` workflow (by hand): renews yt-dlp on ALL phones without a new app version (release tag `engine`, a prerelease; signed). First raise the pins in tools/fetch_engine.py and let `build` pass. Only on the owner's word. Never run yet.
- For a new version: raise versionCode + versionName in AndroidManifest.xml, add a line to the change log in Main.java, write one line in `release/notes.txt`.

## Owner's style (from Doob)
- Nothing jumps; one look everywhere (glass, corner `R`=22, buttons); plain words, no technical terms; app icons (`symbol`), never emoji.
- NO menus: a choice among a few is `seg` (cells side by side, one touch, no window); signs instead of words where they are clear (speed = 1/2/3 bolts, look = auto/sun/moon) with the chosen name under the title. `Sheet` only for a video's options and a question.
- One main action to a page; what can be undone acts at once with «تراجع» (`snack`); a new pattern is drawn before it is written.
- The bar at the foot (`Bar`, from Doob): floats over the content, only the open page says its name in a gliding pill, a ring round the home sign shows a running download.
- Digits 1 2 3. Names stay whole with a large font.

## Plan (approved 2026-12-26, one after another)
1. Trust: buttons instead of menus, new home + archive, engine that renews itself, «أبلغنا» (mail to support@jathr.studio). WRITTEN in 4.5.
2. One touch: share = download at once, a list of links, continue after an interruption. WRITTEN in 4.5.
3. (5.0) sound only (WRITTEN in 4.6: fifth quality cell, a note), playlists, subtitles, pictures and other files.
4. (5.x) library: search, folders, a player that remembers the place, shrinking for WhatsApp, storage reminder.
5. Reach: own page (Google Play forbids YouTube downloaders), a line on content rights, no ads. Check Google's developer verification for apps outside the store.
NOT: a browser inside, accounts, breaking a site's protection. Measure: 9 of 10 shared links saved at the first try before stage 3.

## NOW (2026-12-26)
- 4.5 (18) PUBLISHED on the owner's word (release v4.5 from build 52008518897), the first public release, to try the update button. Checked: file, SHA-256 and signature are right.
- A real download on the owner's phone is still not confirmed. The `engine` workflow was never run.
- 4.6 (19) PUBLISHED (release v4.6). The owner confirmed on his phone: the update button works and a download works.
- 5.0 (20) PUBLISHED on the owner's word (release v5.0, build 52013823516) = stage 3 done: lists (`Job` state ASK, `choice`, `Work.take/news`, `Main.choose`; first 200), a list a single video was shared from (`Engine.list`, «القائمة كلها»), several links at once (`Engine.links`), sites of songs, files (Download/Sahab) and pictures (Pictures/Sahab, only offered when a page has no video), subtitles inside the video (switch `subs`, off; Arabic first). engine.py takes ONE JSON argument now (protocol 3).
- The dot of the word (`Mark.dot`) = the icon's two arrows: falling, its way round it and a roll round the ball while downloading, a tick when saved, a tremble with lightning. Sparks (`Coil`, way of the letters in assets/letters.txt) coil round the word by chance. FILM=<folder> makes the tests write it as pictures.
- The logo's lightning comes out of its own folds (`tools/lightning.py` -> assets/bolts.png) and means something: a flash = accepted, now and then = a download is running (alone or two in a row), soft light in all folds = saved.
- YouTube and SoundCloud themselves are blocked here: lists were tried on made-up pages only.
- WAITS for the owner: his try of 5.0 (the update bar, a YouTube list, a SoundCloud list, how smooth the logo moves). Then stage 4 (library).
- Stage 4 DRAWN 2026-12-26 (docs/mockups/pages_51.py + pages_51_day/night.png), accepted by the owner with additions (steady word and look button, gestures for light, sound and time): player for video and sound with subtitles and the text walking with it, a small bar when leaving it, full screen; the words alone (sixth quality cell: text to read or a subtitle file, also for a saved video), reader; library: search also inside the text, groups, storage hint, shrinking for sending. Order offered: 5.1 player + words, 5.2 library.
- 5.1 (21) PUBLISHED 2026-12-27 on the owner's word (release v5.1 from build 52020729991; file, hash and certificate checked), waits for his try on a real phone: player, gestures, text that follows, the words alone (quality `text`: job `lang` + `form` txt/srt, or no form = only for the player), small bar, place in the archive. Checked with drawn screens and a pretend player only: the REAL playing of video, its smoothness and YouTube's own captions are not seen until his phone.
- 5.1 also (asked by the owner, 27 Dec): small window over other apps (`window/params`, auto when leaving), sound of a video goes on with the screen locked (`behind`) or by the headphones sign (`Track.heard`, small bar), ways to show the picture in full screen (`SHAPES`: original, fill, stretch, 16:9, 4:3) + two-finger zoom (out of the page = full screen, back = page), another screen (`Television` = Presentation; the button opens the phone's own cast settings; no Google Cast or DLNA), small picture over the bar while it is pulled (`Peek`; the film itself moves only when the finger lifts). NOT seen on a real phone: all of them.
- 5.1 also: a subtitle file from the phone (`Words.add`: srt, vtt, ass; UTF or windows-1256) and its time moved by half seconds (`Words.shift`). Offered, no answer yet: chapters, turning the picture, television through DLNA/Chromecast; advised against: HD choice inside the player, a night button, a mute button.
- 5.2 (22) PUBLISHED 2026-12-27 on the owner's word (release v5.2 from build 52079623667; file, hash and certificate checked), waits for his try with two phones: repeat a part (`Play.part`; holding a line of the text repeats it), the next of a list by itself (`Job.list/place` → archive; only lists downloaded from 5.2 on; 5 s to say no), a still picture (`Watch.shot`), sending from Sahab to Sahab (drawing send_52; a number of six digits instead of the drawn QR, so no camera is needed). The radios were NEVER tried: they need two phones, both with 5.2.
- 5.3 (23) PUBLISHED 2026-12-27 on the owner's word (release v5.3 from build 52124996554; file, hash and certificate checked), waits for his try: the library as drawn (docs/mockups/library_53.py), approved by the owner, WITHOUT shrinking. Groups: archive entry `group` (by hand, "" = taken out) or a list's own (`list` + `listed`, from two files on; shown by `place`, «أكمل المقطع N»). Search folds letters (`Words.fold`) and opens the film at the word (`at`). `places` now holds [at, all, last opened, finished]. Short lists (up to 5) are chosen from in their own card, longer ones in the window, both with pictures (`Row`).
- 5.3 also, asked by the owner the same day («examples, not the letter»): the first row of the home page is what is wanted (pref `kind`: video, audio, text, files), the second the quality; `files` = everything a page links to (`page_files` in engine.py, up to 300), chosen by kind of file (`Main.types`); only what the page itself holds, not what a script or a login brings. «عند المشاركة»: `Ask` (the owner made it the default) or at once.
- 5.4 (24) PUBLISHED 2026-12-27 on the owner's word (release v5.4 from build 52134721114), he confirmed TikTok videos download: (1) `Edit.java` makes a new file of a saved one with the shipped FFmpeg (libx264, aac): smaller (`Archive.shrink`: 16 / 50 MB / half; bitrate from the length, never over the limit, up to 3 turns; from the film's menu, the select bar and the share sheet above 16 MB) or a part of it (`Watch.Cutter`, the scissors at the head of the player); a Work.Job with q "edit", `src`, `from`, `to`, `limit`, `send`. The saved file is never touched. Speed and heat on a real phone are NOT known.
- 5.4 also: sites that refuse (owner's shot: TikTok failed; which refusal it was is not known, old versions kept no detail). For EVERY site, in this order: the next form of the video on 403/404 (`fetch` in engine.py), once more from the start, Android's own connection (`DIRECT`, `Engine.direct`), then the page is opened unseen in the phone's WebView (`Browse.java`: nothing typed, no sign-in) and its text, cookies and media addresses go to the engine (`page`, `use_page`). «أبلغنا» now carries the engine's own words (`Job.detail`). PROTOCOL is 4. Tested against local servers and TikTok's page structure, NOT against the real sites (blocked from the build machine).
- 5.4.1 (25) PUBLISHED 2026-12-27 on the owner's word (release v5.4.1 from build 52145257158), he confirmed TikTok's words: the words of TikTok and other sites (yt-dlp calls `extract_subtitles` only when `writesubtitles` is set BEFORE the page is read: now it is set from the start for `text` and `subs`), three-letter languages (`tongue`), forms json/ttml, TikTok's words are said to be automatic (`by_machine`). Also every form of words (`read_words`: vtt, srt, ttml, ass, lrc, scc, json of any shape), and the words a browser was given while the page was open (`caught`).
- GENERAL RULE (owner, 2026-12-27): a fault seen on one site is looked for in ALL similar sites (scan the yt-dlp extractors for the same cause) and cured in the shared path, never for that site alone.
- 5.4.2 (26) WRITTEN 2026-12-27, not published: the owner found that TikTok gives the MUSIC beside the film: «sound only» fetched it, and the clearest picture (mute, `media-video-hvc1`) was joined with it. `own_sound` in engine.py: a loose sound beside a film that has its own is not used (for every site, except YouTube and parts of one stream); music never goes into a film. When a link has both, he is asked (`pick` own / music, `Main.sounds`, `Work.pick`; not in lists, not for «original sound»). «حفظ الصوت وحده» cuts the sound out of the saved film without the network (`Edit` limit -1, `Work.saved`), except TikTok's, whose saved films may carry the wrong sound.
- NEXT: stage 5.
