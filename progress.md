# progress.md

> Append-only log of what actually happened, newest at top. One entry per working session or
> meaningful change. Record: date, what changed, verification result (build/tests), and decisions.
> This is how a future session knows the true state without re-deriving it.

---

## 2026-12-24 - 1.1.0 failed F-Droid's rebuild check; 1.1.1 prepared

1.1.0 was published on GitHub and Google Play on 2026-12-23. F-Droid's update request
([fdroiddata!63878](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/63878)) failed `fdroid build`:
1 of 121 APK entries differed, `assets/licenses/OFL-1.1-Nunito.txt`, CRLF in ours and LF in theirs.
The pre-release clean-clone check ran on the same Windows machine, so it could not see this.

**Fix.** `.gitattributes` forces LF. `versionCode` 7, `versionName` 1.1.1, no change to app code.
Google Play stays on 1.1.0. See `docs/FDROID_PLAYBOOK.md` 2.1.1.

## 2026-12-23 - Version 1.1.0 prepared

`versionCode` 6, `versionName` 1.1.0, F-Droid changelog `6.txt` and the Play "What's new" text
(`release/PLAY_WHATS_NEW_v1.1.0.txt`) added. Not tagged or published in this entry.

## 2026-12-23 - Phone testing (moto g45 5G, Android 15); refresh bar

**Decision (user):** no disable or clear-cache buttons, since Android does not let a normal app do either.
The shortcut to the system page that had been added for this was removed.

**What changed.**
- Pull-to-refresh did nothing when the pull began on the title, tabs or search box, and the spinner was
  hard to see. `PullToRefreshBox` now wraps the whole screen, and the new `RefreshBar`
  (`core/design/components`) names each step. The refreshing and done steps stay up for a minimum time.
- After an uninstall, the detail page of the removed app could stay open: the system dialog closed before
  the app was gone, so the single check on resume found no change. `onUninstallRequested()` makes that
  resume keep checking for up to 15 seconds.
- The batch Extract button had no accessibility label. Material hides the text of an extended FAB from
  screen readers, so the label is now on the icon.

**Checked on the phone (debug build):** pulls from the list, tabs, System tab and "No matches"; scrolling
does not refresh; uninstall cancel and confirm; APK byte-identical; `.apks` splits byte-identical;
rotation while choosing a folder; icon PNG; share sheet opens (nothing sent); batch of 3 with name
collisions; deleted folder asks again.
**Checked on the phone (R8 release variant, `.qa` suffix, debug-signed):** sort and its persistence,
Settings, dark theme, refresh on return after install and uninstall, system app page, batch of 3.

**Verification:** 27 unit tests green, lint 0 errors, `assembleRelease` green.
**Not verified:** the release-signed APK, a real Chromecast, Samsung, D-pad navigation, and the final
build on Google TV.

## 2026-12-23 - Edge-case testing on emulators; seven fixes

Tested on emulators (no phone attached): Google TV 14, Android 13, Android 10. Before/after compared
against the v1.0.2 release APK or the previous build where noted.

**Reproduced and fixed.** #2: v1.0.2 omits Alibi when it is installed while the process is alive, a
force-stop reveals it, the new build lists it at once. #3: v1.0.2 saves nothing on Google TV 14 (the
stub swallows the intent), the new build writes a byte-identical APK to `Download/Vadhod`.

**New bugs found and fixed.**
- Back during a run hid `ExtractionSheet` but left its window blocking touches. The sheet state now
  refuses to hide until done, and Back is handled by a `BackHandler` in the content: toggling
  `shouldDismissOnBackPress` had no effect on an open sheet on Android 10 (Material 3 1.4.0).
- Rotation while the picker was open lost the pending export. Pending state moved to the ViewModel.
- A deleted export folder failed every export. `SafApkSink.isUsable` now triggers a new prompt.
- File names over 255 bytes: label and version are capped in UTF-8 bytes (`Filenames.kt`).
- `extract()` ignores a second call while one is running (preventive, not reproduced).
- Keyboard covered the empty state: `imePadding` (not re-checked on screen).
- A label that is blank or fails to load falls back to the package name (preventive).

**Also checked:** split bundle contents, name collisions, icon export, uninstall confirm and cancel,
pull on "No matches", 145-app batch, storage full (typed error, no partial file), Files app disabled.

**Final build:** lint 0 errors, 27 unit tests green, `:app:minifyReleaseWithR8` green.

**Not verified:** a physical phone, a real Chromecast, Samsung, and the minified release APK at runtime.
D-pad-only navigation on TV was not tested, and the final build was not re-run on Google TV 14 (the host
ran out of memory); the fallback passed there on an earlier build and on Android 10 with the final code.

## 2026-12-22 - Issue #3: export without a system folder picker (Google TV)

**Decision (user):** where a device has no picker, save to `Download/Vadhod` via MediaStore. Recorded
as the one exception in `rules.md` rule 4 and in `architecture.md` §9. No new permission.

**What changed.** New `MediaStoreApkSink` and `DocumentPicker`. The latter treats Android TV's
`frameworkpackagestubs` placeholder as "no picker"; AOSP's manifest shows that stub claiming both
`OPEN_DOCUMENT_TREE` and `CREATE_DOCUMENT` at priority 99. APK and icon export both fall back, also on
`ActivityNotFoundException`. `SinkFile.commit()` reveals a file only after a complete write. The done
sheet and Settings show the folder. Devices with a picker behave as before. Privacy policy (md + html),
README, CONTRIBUTING, store texts and CHANGELOG updated.

**Verified:** `assembleDebug` + `testDebugUnitTest` green (5 new tests), `:app:minifyReleaseWithR8`
green, release permissions unchanged. **Not verified on device:** the MediaStore write itself and
detection on a real Google TV.

## 2026-12-22 - Issue #1 gap closed; issue #2 diagnosed (likely the same stale list)

**Issue #1.** Pull-to-refresh did nothing on the empty "No matches" / "No apps here" screens because
`PullToRefreshBox` only sees the gesture through nested scrolling and the empty state did not scroll.
It is now a single-item `LazyColumn` (`fillParentMaxSize`), so it can be pulled.

**Issue #2 (Alibi missing on Samsung).** Not reproduced yet. Findings: v1.0.2 reads the app list
exactly once, in `AppListViewModel`'s `init`, so an app installed while the process is alive never
appears. `QUERY_ALL_PACKAGES` is declared, and the only entries the mapping drops are those with no
`applicationInfo` or `sourceDir`. The reporter's screenshots show Alibi missing from both tabs, which
rules out a User/System misclassification. Working theory: stale list, already addressed by the
unreleased refresh work for #1. Needs a device test or the reporter's confirmation before closing.

**Verified:** `assembleDebug` + `testDebugUnitTest` green (20 tests, 0 failures). **Not verified on
device** (none attached): everything listed in the entry below, plus the pull on an empty screen.

## 2026-10-26 - Issue #1: pull-to-refresh, auto-refresh on resume, Uninstall button

GitHub issue #1 (Dune9201) asked for swipe-to-refresh and an uninstall button.

**Refresh.** `PullToRefreshBox` (Material 3, already in the BOM) wraps the list; a new
`AppListUiState.refreshing` keeps the current list visible while it reloads, unlike the full-screen
`loading` state. The list also refreshes itself on resume (`LifecycleResumeEffect` in `AppRoot`), but
only when `PackageManager.getChangedPackages(seq)` reports an install/update/removal since the last
load. `PackageRepository` snapshots the sequence number *before* each load so a change mid-load is not
lost. Chosen over a `PACKAGE_ADDED/REMOVED` receiver: no receiver, no background reloads during Play
Store auto-update bursts. Loads are serialized via a single `loadJob`; selections of packages that
disappeared are pruned.

**Uninstall.** Detail screen, user apps only. Fires `Intent.ACTION_DELETE` with `package:<name>`,
which shows the system confirmation dialog. On return the resume check reloads the list and the
detail route falls back to LIST because its app no longer exists.

**New permission: `REQUEST_DELETE_PACKAGES`** (rules.md §A-5). The issue author ticked "no
additional permission", but on Android 9+ `ACTION_DELETE` from an app targeting API 28+ is refused
without it. It is a *normal* install-time permission, with no runtime prompt and no silent-uninstall
capability. User chose this over the zero-permission "open App info" alternative. Recorded in
`architecture.md` §9, README, CHANGELOG `[Unreleased]`, and both privacy policies. The F-Droid page
will list it after the next release.

**Dependency:** declared `androidx.lifecycle:lifecycle-runtime-compose` `strictly` 2.10.0. It was
already resolved at exactly 2.10.0 transitively (via `lifecycle-viewmodel-compose`), so the classpath
is unchanged; see `libraries-used.md`.

**Verified:** `assembleDebug` + `testDebugUnitTest` green; `:app:minifyReleaseWithR8` green (run
instead of `assembleRelease` to avoid touching the signing keystore). Merged release manifest
permissions: `QUERY_ALL_PACKAGES`, `REQUEST_DELETE_PACKAGES`, own
`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. No INTERNET. **Not yet verified on device** (none
attached): pull gesture, resume refresh after install/uninstall, and the uninstall dialog.

## 2026-08-26 - v1.0.2 released to GitHub and pushed to the F-Droid MR

**Released.** Tag `v1.0.2` -> commit `67d3ece813dff52dda362088f9aa16012077a6f8`. GitHub release:
https://github.com/pgxor/com.vadhod.apkextractor/releases/tag/v1.0.2

Release APK verified before publishing, every check that bit us in an earlier round:

| Check | Result |
| --- | --- |
| Signer SHA-256 | `9a7ae254...d918d` - matches `AllowedAPKSigningKeys` |
| APK Signing Block ids | only `0x7109871a` (v2 sig) + `0x42726577` (padding). **No `0x504b4453` Dependency metadata** |
| `META-INF/version-control-info.textproto` | absent (`vcsInfo { include = false }` holding) |
| `assets/licenses/OFL-1.1-Nunito.txt` | present, 4385 bytes |
| Manifest | versionCode 5, versionName 1.0.2, minSdk 29, targetSdk 37 |
| Permissions | `QUERY_ALL_PACKAGES` + own `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` only. No INTERNET |
| `Binaries:` URL | HTTP 200 at the exact `%v`-substituted path |

`sha256(vadhod-apk-extractor-v1.0.2.apk)` =
`5cd3211e0c0ba57a329bd89cfbfc5b1351eeda7300cd22b59661b131647ddf55`
`sha256(vadhod-apk-extractor-v1.0.2-source.zip)` =
`f26f1ad4fc9a3656e097e7bffa25830d62add66fac106e251df38c3e0b889286`

**fdroiddata MR !44998 updated** - fork commit `0a8aab4`, five fields only: `versionName` 1.0.1->1.0.2,
`versionCode` 4->5, `commit` -> 67d3ece, `CurrentVersion`, `CurrentVersionCode`. File stayed 920 bytes,
`Binaries: ` trailing space preserved. Verified before pushing with the real tooling: `fdroid
rewritemeta` (ruamel 0.18.10, the version Debian trixie/CI ships) produced byte-identical content
modulo CRLF, and `fdroid lint` exited 0. Pipeline #2791265006 triggered on the fork.

Kept a **single** `Builds:` entry rather than appending 1.0.2 alongside 1.0.1: the app is not in the
repo yet, so nothing depends on 1.0.1 existing, and 1.0.1 is precisely the build with the four bugs
the reviewers found. Building and publishing it would be pointless and doubles CI risk.

**Note for future sessions - the /config recap tool.** During this session it autonomously created
commits (`b1c5cec`, `4378a78`), pushed them to GitHub, then ran `git pull --tags` and pushed a merge
commit, all mid-release. One message claimed the app was "merged into F-Droid", which was false and
would have sat permanently next to the commit F-Droid pins. History was rewritten to a single clean
release commit (user ran the force-push; the sandbox classifier blocks `reset --hard` + `push
--force`). If recaps are still on, disable them before any release work.

## 2026-08-25 - v1.0.2: all four F-Droid review findings verified and fixed

The F-Droid reviewers came back on !44998. **Both reviews passed.** @andrewpozdnakov7: "PASS WITH
NOTES" - GPL-3.0 source, full commit pin, signing-key allow-list, green CI, no tracker/ads/root/
undeclared anti-feature confirmed. @MiggiV2 tested v1.0.1 (versionCode 4) on a physical Redmi Note 8T
(Android 13, arm64-v8a), confirmed the upstream binary is byte-identical to the pipeline reference
(sha256 `9799c197...`), the allowed signer matches `AllowedAPKSigningKeys`, and VirusTotal is 0/67.
Policy compliance, permissions and "no network connections" all passed - they polled
`/proc/net/tcp{,6}` for our uid for 24s on cold start and saw no sockets.

They also filed **four device-level bugs**. All four were verified against the source before touching
anything, with the mechanism traced through the library sources rather than assumed:

| # | Finding | Verdict | Root cause |
| --- | --- | --- | --- |
| 1 | Contents list unreadable in dark theme | CONFIRMED | `Scaffold(containerColor = Transparent)` -> `contentColorFor(Transparent)` matches nothing in the ColorScheme -> `.takeOrElse { LocalContentColor.current }` -> `compositionLocalOf { Color.Black }` (material3 `ContentColor.kt:33`). Two `Text`s had no explicit colour: the "Contents" `SectionHeader` and every `EntryRow` name. |
| 2 | Split export lands as `.apks.apk` | CONFIRMED | `ApkExtractor.extractBundle` asked for a `.apks` name with `APK_MIME`. `FileUtils.splitFileName` finds no registered type for "apks" and `extFromMimeType` = "apk", they disagree, so DocumentsProvider appends `.apk`. |
| 3 | Settings not scrollable | CONFIRMED | Plain `Column`, no `verticalScroll` anywhere in the file. |
| 4 | System-bar icons ignore the in-app theme | CONFIRMED | `enableEdgeToEdge()` (no args) uses `SystemBarStyle.auto`, whose `detectDarkMode` reads `resources.configuration.uiMode & UI_MODE_NIGHT_MASK` - the *system* night setting, not `ThemeMode`. Called once in `onCreate`, never revisited. |

**Fixes.** Finding 1 was fixed once in the design system rather than at the two call sites:
`GradientBackground` now wraps its content in `CompositionLocalProvider(LocalContentColor provides
onSurface)`, which closes the whole class of bug for every screen. Finding 2: bundles now request
`BUNDLE_MIME` (`application/octet-stream`), the only type that agrees with an unregistered extension.
Finding 3: `.verticalScroll(rememberScrollState())`, applied after the Scaffold inset so the top bar
stays put. Finding 4: `isDarkTheme(themeMode)` was extracted from `VadhodTheme` and is now shared with
`MainActivity`, which re-applies `enableEdgeToEdge` from a `LaunchedEffect(dark)` with an explicit
`detectDarkMode = { dark }`; the library's internal nav-bar scrim constants are repeated verbatim so
overriding detection does not also change the scrim. Also swapped `RoundedCornerShape(26.dp)` in
`SettingsScreen` for `MaterialTheme.shapes.large` (rules.md D forbids ad-hoc radii in feature code;
the values were already identical, so no visual change).

**Why CI never caught finding 2:** `ApkExtractorTest` uses a temp-dir sink that writes the requested
name verbatim and does not emulate SAF's mime/extension reconciliation. Added
`bundle_requests_a_mime_type_saf_will_not_rewrite_the_extension`, a recording sink that asserts the
name/mime pairing for both formats. Two secondary consequences of the same bug are now also gone:
`SafApkSink.uniqueName` was probing for a name that never existed on disk, so our collision handling
was a silent no-op for bundles (SAF's own de-duplication was covering for it).

**Verification:** `./gradlew assembleDebug testDebugUnitTest` BUILD SUCCESSFUL, all unit tests pass
including the new guard. Bumped to `versionName` 1.0.2 / `versionCode` 5; CHANGELOG.md and
`fastlane/.../changelogs/5.txt` (470 chars, limit 500) written.

**Note on the local build environment:** the first `assembleDebug` failed with
`jlink executable ...redhat.java.../jre/.../jlink.exe does not exist`. A stale Gradle daemon had been
started against the VS Code Red Hat *JRE* despite `toolchainVendor=ADOPTIUM` in
`gradle/gradle-daemon-jvm.properties`. `./gradlew --stop` and rebuild fixed it. Not a code problem,
and not something F-Droid's builders can hit - noting it so a future session does not re-diagnose it.

**Also in 1.0.2 - an About dialog** (user request, same session). The About card in Settings is now
tappable and opens a compact `AlertDialog`: launcher icon, name, `versionName (versionCode)` read
from `PackageManager` (not `BuildConfig`, so the `buildConfig` build feature stays off for two
fields), a short description, the no-internet/no-tracking line, then Developer / Contact / Licence
rows, third-party credits and `Copyright (C) 2026 Parjanya Gala`. The contact address opens the
device email app with `ACTION_SENDTO` + `mailto:` and the version pre-filled in the subject, wrapped
in `runCatching` with a toast fallback that still shows the address - a hand-off to another app, no
network call, no permission. Card subtitle keeps "GPL-3.0-or-later" visible without opening the
modal, which is what the reviewer's checklist was looking for. Dialog visibility is
`rememberSaveable` so rotation does not dismiss it, and the content column scrolls for large font
scales - the same mistake the Settings screen had just been fixed for.

The detail screen's private `InfoRow` was promoted to a shared `LabeledRow` in
`core/design/components/Common.kt` and reused by the dialog, rather than writing the row twice
(rules.md D). It sets colours explicitly on both halves - the old `InfoRow` let the value inherit
`LocalContentColor`, which is precisely the trap behind finding 1 - and gives the value `weight(1f)`
so a long value wraps instead of pushing the label off-screen.

**Known gap, not fixed:** the bundled `res/font/nunito.ttf` has no OFL notice anywhere in the repo.
SIL OFL 1.1 requires the copyright notice and licence text to ship with the font. The About dialog
credits the typeface and licence, but a `NOTICE` / `THIRD_PARTY_LICENSES` file is still owed - worth
doing before the fdroiddata merge. Also noticed `libraries-used.md` is stale in two places: it still
lists `foojay-resolver-convention` (removed in v1.0.1) and claims `material-icons-extended` is not
used when it is a declared dependency.

**Still to do for the release:** tag `v1.0.2` first, build the signed release APK *at the tag* (see
FDROID_PLAYBOOK.md 2.1 - the tag must exist before the build or reproducibility breaks), publish the
GitHub release, then update `docs/fdroid/com.vadhod.apkextractor.yml` (`versionName`, `versionCode`,
`commit`, `CurrentVersion`, `CurrentVersionCode`) and push to the fdroiddata MR.

## 2026-08-10 (later) — v1.0.1: the build reproduced, then `check apk` found the last blocker

**`fdroid build` PASSED, with reproducibility verified.** Pipeline 2746762194, after re-publishing the
v1.0 APK built from the tagged commit:

```
INFO: Successfully built com.vadhod.apkextractor:3 from 8605b025...
INFO: ...successfully verified
INFO: compared built binary to supplied reference binary successfully
```

**Then `check apk` failed** — a job that had been *skipped* in every earlier run, because it only runs
after a successful build. It was never reachable before:

```
CRITICAL: Found 1 problems ... ERROR Found extra signing block 'Dependency metadata'
```

AGP embeds a Play Console dependency manifest into the APK Signing Block, encrypted with a Google key
(`scanner.py`: block id `0x504B4453`). Not fixable in metadata — it needed a source change, hence a new
version.

**v1.0.1 / versionCode 4** (packaging only, no behaviour change), commit
`f8b8de45bc643115f6d535f287b67070b6e3bf4a`, tag `v1.0.1`:

- `dependenciesInfo { includeInApk = false; includeInBundle = false }` — removes the Google blob.
- `vcsInfo { include = false }` — stops AGP stamping the building commit into the APK. This is the root
  cause of the earlier reproducibility mismatch, now gone for good.
- Removed `foojay-resolver-convention` from `settings.gradle.kts` upstream, **so `prebuild` is gone from
  the F-Droid recipe entirely**.
- `UpdateCheckMode: Tags ^v[0-9.]+$` (regex, matching accepted recipes).

**Order of operations, deliberately** (the §2.1 lesson): commit → tag → build → publish. Built in a clean
clone at the tagged commit with Temurin JDK 21.

**Verified locally by parsing the APK Signing Block, not by assuming:**

```
old.apk  0x7109871a v2 sig | 0x504b4453 Dependency metadata | 0x42726577 padding | vcs stamp: True
new.apk  0x7109871a v2 sig |                                 0x42726577 padding | vcs stamp: False
```

The checker was sanity-checked against the old APK first — it correctly found the bad block there.
Signing cert unchanged (`9a7ae254…`), `versionCode='4' versionName='1.0.1'`, release live and the live
download's sha256 matches `9799c197…a5b4c7`.

Metadata pushed to the MR branch; maintainers asked for a re-run.

**Also added `docs/FDROID_PLAYBOOK.md`** — written from primary sources (`fdroidserver`'s
`yaml_app_field_order` and `build_flags`, `scanner.py`, the Inclusion Policy, and the metadata of the 25
most recently merged New App MRs). Notable finding: the three fastest merges (0.4–1.4 days) **all** use
reproducible builds, and our 17 comments / 4 days is at the median — skipping reproducible builds is not
the fast path.

*App code unchanged apart from the build config; one signed release build (scratch clone, deleted).*

## 2026-08-10 — F-Droid MR !44998, review round 3: fixed the pipeline (real cause was the scanner)

`@linsui` labelled the MR `waiting-on-response` with "Fix the pipeline"; `@seekme-seekyou` listed three
metadata items. Rather than work from the comments alone, pulled the failed job logs via the GitLab API —
which surfaced a **fourth** problem that was the actual build failure and that nobody had named.

**Jobs in pipeline `2741157600`:** `fdroid lint`, `schema validation`, `check source code`,
`tools check scripts`, `git redirect` ✅ · `checkupdates`, `fdroid rewritemeta`, `fdroid build` ❌.

**1. Metadata formatting (items 1–3) — copied verbatim from the `checkupdates` job's own diff**, which
prints what `fdroid rewritemeta` would write. Not guessed:

- `AutoName: APK Extractor` added above `RepoType`, blank line either side. It resolves to the *launcher
  label* from the manifest, not the Play name. Left as-is rather than adding a `Name:` override, because
  `fastlane/.../title.txt` (= "Vadhod APK Extractor") is what F-Droid actually displays.
- Inside the `Builds` entry, **`gradle` must come before `prebuild`** — field order is fixed by
  `fdroidserver`, not by the file.
- `Binaries:` is long enough to wrap, so the tool emits the key **with a trailing space** and the URL
  indented beneath. The trailing space is load-bearing; verified against `metadata/com.geeksville.mesh.yml`
  in fdroiddata master with `cat -A`.

**2. The real build failure** (job `15773037181`) — the source scanner, before Gradle ever ran:

```
ERROR: Found usual suspect 'org.gradle.toolchains.foojay-resolver' at settings.gradle.kts
ERROR: Could not build app com.vadhod.apkextractor: Can't build due to 1 error while scanning
```

`settings.gradle.kts` carries `foojay-resolver-convention` from the Android Studio project template.
Confirmed by grep that **nothing in this project declares a Java toolchain** — the only Java config is
`sourceCompatibility`/`targetCompatibility = VERSION_11` — so the plugin is dead weight and removing it
cannot alter build output. Fixed with the standard fdroiddata idiom (matches `metadata/es.pile.yml`):
`sed -i '/foojay-resolver/d' ../settings.gradle.kts`. Dry-run on a copy confirmed it leaves a valid empty
`plugins { }` block. **Should be dropped upstream in a future release**; kept as `prebuild` for v1.0
because `commit:` is pinned to the published tag and the release APK must stay byte-comparable.

**3. JDK 21 — the previous two answers were both wrong.** The same log shows the scanner deletes the file
the old `prebuild` was `sed`-ing:

```
INFO: Removing gradle-daemon-jvm.properties at gradle/gradle-daemon-jvm.properties
```

So that line never did anything, and the daemon would have run on the buildserver's default JDK. Replaced
with `echo "org.gradle.java.home=/usr/lib/jvm/java-21-openjdk-amd64" >> ../gradle.properties`, which pins
JDK 21 outright and survives the scanner (path verified in use by `metadata/com.itsfrz.tictactoe.yml`).

**Pushed** to the fork branch `com.vadhod.apkextractor` via the GitLab files API (base64, to preserve the
trailing space), verified on the branch with `cat -A`. Replied on discussion
`83b9dfd567a778e69d26ef08f78ac9ff4bf880ff` explaining all four, correcting my earlier JDK claim, and
re-offering the `export JAVA_HOME=…` alternative.

**Repo docs synced:** `docs/fdroid/com.vadhod.apkextractor.yml` (source of truth, kept in step with the
MR), `docs/FDROID.md` §5 (formatting rules + why they are machine-generated), new §5.2 (round-3 table),
§6.1 rewritten for the foojay scanner error, §6.2 rewritten for JDK selection, old §6.3 → §6.4.

**Round 4, same day — first real pipeline, and the reproducibility decision.**

`@linsui` applied a suggestion dropping the JDK-21 `prebuild` line (leaving only the foojay `sed`) and
pushed it, triggering the first pipeline to actually run in `fdroid/fdroiddata`: **2746352428**.

**8 of 9 jobs passed.** `checkupdates`, `fdroid rewritemeta`, `fdroid lint`, `schema validation`,
`check source code`, `git redirect`, `tools check scripts` — all green. The scanner passed, so the foojay
fix worked. The app **built successfully on the buildserver**, which also settles §6.3: Gradle 9.6.1 /
AGP 9.3.1 / `compileSdk 37` are supported there, and no explicit JDK pin was needed.

**The build reproduced.** The comparison against the published APK differed on exactly one file:

```
META-INF/version-control-info.textproto
<   revision: "0dd05b39469498c8d4d7fb073cdca45d06c5ad28"
---
>   revision: "8605b0254e06734199fdd92cb274dcf2e2c6659a"
```

Every other byte matched. Cause: AGP's `vcsInfo` stamps the git HEAD SHA into the APK. The published
binary was built 27 Jul at `0dd05b39` (the commit that shipped to Play); `v1.0` was tagged 6 Aug on
`8605b025`, which only marks `gradlew` executable. `git diff 0dd05b39 8605b025 -- app/ gradle/ *.kts
gradle.properties` is **empty** — no source difference, which is why everything else matched.

Verified `META-INF/version-control-info.textproto` in the published APK contains only `system`,
`local_root_path: "$PROJECT_DIR"` (normalised) and `revision` — so the revision is the only field that
could ever mismatch.

**Rejected:** pointing `commit:` at `0dd05b39`. That commit predates both `LICENSE` and `fastlane/`, so
the app would lose its store listing and the licence file at the build commit.

**Decision, reversed once.** The user first chose to drop `Binaries`/`AllowedAPKSigningKeys` and let
F-Droid sign; that was pushed. `@linsui` then pushed back:

> We can't switch for signing by F-Droid to reproducible build. The signature can't be changed like this
> since the users can't get updates. You have to decide now if you want reproducible build.

He is right — F-Droid cannot migrate an app from their key to ours later without breaking updates for
everyone installed, so **inclusion time is the only moment this can be chosen**. Put back to the user
with that new information; they chose reproducible builds and authorised the keystore build.

**Rebuild (authorised, `assembleRelease` at `8605b025` in a scratch clone, Temurin JDK 21):**

```
BUILD SUCCESSFUL in 5m 2s
entries: published=121 rebuilt=121
entry names+order identical: True
differing entries: 1
  - META-INF/version-control-info.textproto   (now revision 8605b025)
Signer #1 certificate SHA-256 digest: 9a7ae254…04d918d   (matches AllowedAPKSigningKeys)
```

| | |
| --- | --- |
| Old APK SHA-256 | `71887d4321023bd5c6ac1d1b3ffb8e42a3c44ef3e5a655abc9dd5364790bda7d` |
| New APK SHA-256 | `1f574b1fc184436740f84705ba24d803c2cd952010318f9a38fd7202abe7fa99` |

Re-published to the GitHub `v1.0` release under the **same tag and filename** (`gh release upload
--clobber`), so the `Binaries` URL is unchanged. Re-verified by downloading the live asset: hash matches
and the embedded revision is `8605b025`. Updated `release/SHA256SUMS.txt`, `release/RELEASE_NOTES_v1.0.md`
and the GitHub release body (verified the live body was character-identical to the notes file first).
Metadata restored on the MR branch, MR description updated, maintainers asked to re-run.

**Release-asset naming is load-bearing again.** Every future release must keep the
`v<versionName>` tag + `vadhod-apk-extractor-v<versionName>.apk` asset name, **and be built from the
exact commit the tag points at**.

**Do before the next release:** add `vcsInfo { include = false }` to the `release` build type. That
removes this entire class of failure, since the APK then no longer records which commit built it.

**Correction issued.** I had told the maintainers our empty fork pipelines were caused by
`app_verification_rules` gating on `changes: metadata/**/*` being unevaluable on forks. **That was
wrong** — MR !45296 runs all 9 jobs on another fork of fdroiddata. Compared both forks: `jobs_enabled`,
`builds_access_level`, `shared_runners_enabled`, `ci_config_path` and visibility are identical. Ours
fail at *creation* ("Pipeline creation failed"), `started_at: null`, 0 jobs. **Cause unknown** — said so
on the MR rather than offering a second guess. Pressing "Run pipeline" on the fork only adds red rows.

**Still open:** maintainer re-run and merge. Nothing further required on our side.

*No app code changed. One release build run (scratch clone, deleted afterwards).*

---

## 2026-08-06 — Public-repo prep: README, GPL-3.0 LICENSE, F-Droid metadata, GitHub release

App is **live on Google Play** (`versionCode` 3, `versionName` 1.0, published 27 Jul 2026). This session
prepared the repo to go public and to be submitted to F-Droid. **T-065 is now essentially done.**

**Added:**

1. **`LICENSE`** — canonical GNU GPL v3 text (35,149 bytes) downloaded from `gnu.org/licenses/gpl-3.0.txt`.
   Matches `architecture.md` Q16 and the existing in-app About string. README declares SPDX
   **`GPL-3.0-or-later`** (the standard GPL boilerplate "or any later version"); change to `GPL-3.0-only`
   if strict-v3 is wanted — it appears in `README.md`, `CONTRIBUTING.md` and `docs/FDROID.md`.

2. **`README.md`** (renamed from `README.MD` — needed `git rm --cached` because `core.ignorecase=true`
   makes plain `git mv` a no-op). Full public README: icon, badges, Play badge, 5 screenshots, features,
   download table with the **signing-key mismatch warning** (Play re-signs, so the GitHub APK won't
   install over a Play install), privacy/permissions section, build instructions, architecture map.

3. **Assets are now tracked.** `DATA/` is git-ignored, so the screenshots and Play badge that lived there
   could never render on GitHub. Screenshots resized 1290×2796 → **1080×2341** and palette-quantised
   (1.2 MB → ~170–570 KB each) into `fastlane/.../phoneScreenshots/`; badge → `docs/assets/`.

4. **F-Droid readiness** — `fastlane/metadata/android/en-US/` (`title`, `short_description` 67 chars,
   `full_description`, `changelogs/3.txt` trimmed under the 500-char cap, `images/icon.png` 512×512,
   `phoneScreenshots/1-5.png`), plus **`docs/FDROID.md`**: eligibility checklist, FOSS dependency audit
   (no Firebase/GMS; Coil is local-icon-only), the ready-to-paste `metadata/com.vadhod.apkextractor.yml`
   for a fdroiddata MR, and two flagged buildserver risks — (a) Gradle 9.6.1/AGP 9.3/`compileSdk 37`
   freshness, (b) `gradle/gradle-daemon-jvm.properties` `toolchainUrl.*` entries can make Gradle try to
   **download** a JDK, which needs a `prebuild` `sed` line to strip.

5. **Repo polish** — `CHANGELOG.md` (Keep a Changelog, 1.0 entry), `CONTRIBUTING.md` (the non-negotiables
   restated), `SECURITY.md` (private reporting, scope, release-verification fingerprint),
   `.github/workflows/build.yml` (test + assembleDebug + assembleRelease on ubuntu/JDK 21),
   `.github/ISSUE_TEMPLATE/` (bug, feature, config).

**Verification:** `./gradlew assembleRelease` **BUILD SUCCESSFUL** — `app-release.apk`, 3,144,057 bytes,
SHA-256 `71887d4321023bd5c6ac1d1b3ffb8e42a3c44ef3e5a655abc9dd5364790bda7d`. `apksigner verify` confirms
`CN=Vadhod, OU=Apps, O=Vadhod, L=Mumbai, ST=MH, C=IN`, cert SHA-256 `9a7ae254b76d…c04d918d`.

**⚠ Local toolchain regression (not a repo bug):** the `toolchainVendor=ADOPTIUM` pin from 27 Jul is
**no longer sufficient**. The VS Code Red Hat extension's bundled JRE (`21.0.11`) is *itself* an Adoptium
build, so it satisfies the vendor pin while still having no `jlink`, and `JdkImageTransform` fails again.
Working invocation until this is properly fixed:

```bash
JDK='C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot'
./gradlew --stop
JAVA_HOME="$JDK" ./gradlew assembleRelease --no-configuration-cache \
  -Dorg.gradle.java.installations.auto-detect=false \
  "-Dorg.gradle.java.installations.paths=$JDK"
```

A durable fix (pin the exact JDK path, or exclude the `.vscode` install from detection) is still **TODO**.

**CI bug found and fixed:** the first Actions runs failed outright — `gradlew` was committed with mode
`100644` (Windows has no executable bit), so `./gradlew` on `ubuntu-latest` died with *Permission denied*
before Gradle started. Fixed with `git update-index --chmod=+x gradlew` (commit `8605b02`). Run
`31075844407` is **green** (7m27s: `testDebugUnitTest` + `assembleDebug` + `assembleRelease`), so the
runner does have `compileSdk 37` and the toolchain resolves correctly on Linux.

**Released:** tag `v1.0` pushed and GitHub release **published** —
<https://github.com/pgxor/com.vadhod.apkextractor/releases/tag/v1.0>. Assets:
`vadhod-apk-extractor-v1.0.apk` (3,144,057 B, sha256 `71887d43…0bda7d`),
`vadhod-apk-extractor-v1.0-source.zip` (3,373,895 B, sha256 `bb95aedf…b5cbae`, `git archive` of the tag),
and `SHA256SUMS.txt`, plus GitHub's auto-generated source archives. Release artifacts are staged in
`release/`, which is now git-ignored.

**Pre-public security check:** `git ls-files` and a full-history `--diff-filter=A` scan confirm
`keystore.properties`, `*.jks` and `local.properties` have **never** been committed. Safe to make public.

**Repo is public** (flipped by the user). GitHub detects GPL-3.0 from `LICENSE`. About/description,
Play Store homepage link and 14 topics set via `gh repo edit`. Both shields.io badges resolve live
(`release: v1.0`, `build: passing`).

**GitHub account renamed `pga5e` → `pgxor`.** GitHub redirects the old paths, but 22 references across
`README.md`, `SECURITY.md`, `CHANGELOG.md`, `CONTRIBUTING.md`, `.github/ISSUE_TEMPLATE/config.yml`,
`docs/FDROID.md`, `docs/fdroid/*.yml` and the release notes were updated to the canonical URL, plus
`git remote set-url` and the published v1.0 release body (`gh release edit`). Canonical URLs matter for
the F-Droid metadata, which shouldn't depend on a redirect.

**Contact email** changed to `parjanyagala@gmail.com` across `SECURITY.md`, both privacy-policy files,
`PLAY_STORE.md` and the F-Droid metadata. ⚠ `store-assets/privacy_policy.html` is the file **hosted at
the URL the Play listing points to** — the live page still shows the old address until it is re-uploaded.

**F-Droid MR submitted:** <https://gitlab.com/fdroid/fdroiddata/-/merge_requests/44998> — "New app:
Vadhod APK Extractor", one new file (`metadata/com.vadhod.apkextractor.yml`), opened from the fork
`pgxor/fdroiddata`, branch `com.vadhod.apkextractor`, targeting `fdroid/fdroiddata:master`. Submitted
via the GitLab API (no clone — fdroiddata is huge). Two API gotchas for next time: `glab api` needs an
explicit `-H "Content-Type: application/json"` with `--input` (otherwise HTTP 415), and the fork import
takes ~5 minutes before branches can be created.

Metadata decisions: `AutoName` removed (F-Droid generates it — the docs say maintainers shouldn't set
it); `prebuild: rm -f ../gradle/gradle-daemon-jvm.properties` included **by default**, because the
`toolchainVendor=ADOPTIUM` pin matches nothing on F-Droid's Debian-OpenJDK buildserver and would push
Gradle into downloading a JDK from the foojay URLs in that same file. Confirmed against the Build
Metadata Reference that `prebuild` runs in `subdir` (`app/`), so the `../` is correct.

**Fork pipelines showed red — diagnosed and cleaned up.** `pgxor/fdroiddata` pipelines
(`2736227287`, `2736235797`, `2736237582`) all failed with **0 jobs** and no YAML errors; the first of
those ran on the fork's untouched `master` *before* our file existed, which proves it wasn't caused by
the metadata — fdroiddata's `app_verification_rules` filter every job out in a fork context.

Empirical check that settled it: **all 12 recently-merged "New app:" MRs have `head_pipeline: none`** —
no pipeline runs for them at all. Ours only got one because a fresh GitLab fork has CI/CD enabled by
default. Fix: set `jobs_enabled=false` / `builds_access_level=disabled` on the fork and delete the four
empty pipelines, so the MR matches every merged precedent. MR now reports `head_pipeline: none`,
`detailed_merge_status: mergeable`, and `squash=true` is set (the branch has 2 commits — create, then
the pgxor URL fix). ⚠ Ordering gotcha: disabling builds first makes the pipelines API return 404 — must
delete pipelines *before* disabling. Nothing was suppressed: those pipelines contained zero jobs and
zero verification; F-Droid runs its own build after review.

**F-Droid review round 1 (same day, ~30 min after submitting).** Reviewer `@seekme-seekyou` asked for
four changes; all applied and answered in an MR comment:

1. Use the **App Inclusion MR template** — description rewritten to it, every box addressed.
2. **Full commit hash instead of the tag** — `commit: 8605b0254e06734199fdd92cb274dcf2e2c6659a`.
3. **Reproducible builds** — added `Binaries:` (with the `%v` = versionName placeholder) and
   `AllowedAPKSigningKeys: 9a7ae254…c04d918d`. Decision rationale: **declining is the irreversible
   choice** (F-Droid would sign with their key and RB can't be enabled afterwards), whereas enabling
   can always fall back to F-Droid signing. Reproducibility is **unverified** — no Linux/Docker here to
   run `fdroid build`; said so plainly in the MR rather than let them discover it.
4. **JDK 21** — `prebuild` now `sed`s out only `toolchainUrl*` and `toolchainVendor`, *keeping*
   `toolchainVersion=21`, so the buildserver's JDK 21 is used with no auto-provisioning. (Earlier
   version deleted the whole file, which left the JDK unspecified.)

⚠ **Release-asset naming is now load-bearing.** `Binaries` expands to
`.../releases/download/v<versionName>/vadhod-apk-extractor-v<versionName>.apk`. Future releases must
keep that tag and asset-name pattern or RB verification breaks.

**Reversed the earlier fork-CI decision.** The App Inclusion template says contributors should make the
pipelines pass and "check that the build pipeline does build your app", so disabling CI on the fork —
done earlier purely for cosmetics — worked against F-Droid's workflow. CI re-enabled. Pipelines still
produce 0 jobs; the template covers this case ("just leave a note in the MR so we know we need to
trigger the CI"), and that note is now in the MR.

Useful API notes: labels can't be set by non-members (`labels=New App` silently returns `[]`), and the
`/label` quick action doesn't fire on an API description update — maintainers apply it.

**Website live: <https://pgxor.pages.dev>** — served by **Cloudflare Pages** (project `pgxor`, direct
upload via `wrangler`, no Git integration). Source lives in the now-**private** repo
`pgxor/pgxor.github.io`. Pages: `/` (Vadhod hub), `/apk-extractor/`, `/apk-extractor/download/` (checksums + `apksigner`
verification), `/apk-extractor/privacy/`, plus a custom `404.html`. All verified 200 live.

Design: palette and typeface taken from the app's own design system rather than invented, so site and
app match — Nunito is **self-hosted** (the app's bundled variable TTF converted to woff2 with
fontTools, 270 KB → 98 KB), deliberately *not* Google Fonts, since loading it would report every
visitor to Google on a site whose whole claim is "no trackers". Zero third-party requests; 677 KB total.
Light/dark via tokens plus a `data-theme` toggle. The app-page hero is the real `AndroidManifest`
permission block with `INTERNET` struck through and linked to `NoInternetPermissionTest.kt`.

Host: moved off GitHub Pages to Cloudflare Pages so the source repo could be private — GitHub Pages
serves private repos only on paid plans. Direct upload means Cloudflare never gets GitHub access.
Deploy command: `npx wrangler pages deploy . --project-name pgxor --branch main`. A `vadhod` project
was created first, then deleted in favour of `pgxor`. ⚠ Same rename caveat as before: the URL follows
the project name, so a custom domain (`vadhod.com` is owned, currently on InfinityFree nameservers and
not resolving) would insulate against it.

`WebSite: https://pgxor.pages.dev/apk-extractor/` in the F-Droid metadata (updated on the MR branch too);
README links the site.

**Still open:** (a) SPDX is declared `GPL-3.0-or-later` in `README.md`, `CONTRIBUTING.md` and
`docs/FDROID.md` — switch to `GPL-3.0-only` if strict-v3 is wanted. (b) Re-upload `privacy_policy.html`
to its hosting so the live page shows the new contact address. (c) Await F-Droid maintainer review;
the flagged toolchain-freshness risk (Gradle 9.6.1 / AGP 9.3.1 / `compileSdk 37`) is still unverified
against their buildserver.

---

## 2026-07-27 — Build fixes, data-layer recovery, and 3D onboarding

**Three things this session (all currently uncommitted):**

1. **Build was broken (`jlink` / JdkImageTransform).** `gradle/gradle-daemon-jvm.properties` required only
   "Java 21, any vendor", so Gradle auto-detected the VS Code Red Hat **JRE** (no `jlink`) and the Android
   `JdkImageTransform` failed nondeterministically. **Fix:** pinned `toolchainVendor=ADOPTIUM` (Eclipse
   Temurin JDK 21, has `jlink`). Removed the now-moot `org.gradle.java.home` from `gradle.properties`.

2. **Entire `data/` layer was missing.** `.gitignore` had a bare `DATA` pattern (for the ref-apps folder);
   with `core.ignorecase=true` on Windows it also matched the `data/` **source package**, so it was never
   committed — and this is a fresh clone, so the files were gone (user confirmed deleted, no backup).
   **Fix:** `.gitignore` → `/DATA/` (anchored). **Reconstructed all 12 types** from the call sites:
   `Settings`/`SettingsRepository`, `PackageManagerSource`/`PackageRepository`,
   `AppIconRequest`/`AppIconKeyer`/`AppIconFetcher` (Coil 3), `ApkSink`/`SafApkSink`/`ApkExtractor`,
   `ApkInspector`/`ApkEntryInfo`, `Exporters`. No new deps; platform APIs only. Added `ApkExtractorTest`
   (6 cases). `assembleDebug`, `assembleRelease` (R8), `testDebugUnitTest` (**19 tests, 0 fail**) all green.
   On-device: installed + launched + UI rendered, no crash (extraction happy-path not yet tapped through).

3. **First-run onboarding (3 screens) + replay.** New `feature/onboarding/`: `OnboardingScreen` (3-page
   `HorizontalPager`, animated pill indicator, Skip/Next/Get-started) + `OnboardingIllustration`. Art is
   **100% Compose-drawn, no assets/dependency**: page 2 is a hand-drawn **isometric 3D box that hinges
   open while an APK card pops out**; pages 1 & 3 are animated pastel orbs. Gated on new
   `Settings.onboardingCompleted` (DataStore); MainActivity holds the splash until settings load to avoid
   a flash. **Settings → Help → "Replay"** re-shows it. *(Considered SceneView/Filament for real `.glb`
   3D — added then reverted: user couldn't source models; Compose-native fits the offline/minimal-dep
   rules far better.)* Compiles + builds + tests green; on-device verify pending (wireless adb kept
   dropping).

---

## 2026-06-08 — Fix: extraction sheet not showing from detail screen

**Bug:** tapping Extract (base/bundle) on the **detail** screen ran the extraction but showed no
progress/done sheet — `ExtractionSheet` was rendered inside `AppListScreen`, which isn't composed
while on the Detail route. **Fix:** render `ExtractionSheet` at the root (`AppRoot`) keyed on
`vm.state.extraction`, so it overlays any screen. Removed the now-unused `onDismissExtraction` param
from `AppListScreen`. Verified: rebuilt, reinstalled, launched clean on device.

---

## 2026-06-08 — Phases 2–6: full pastel UI, extraction UX, details, release hardening

**Built the whole app on top of the Phase-1 engine:**
- **Design system** (`core/design`): Anthropic/Claude pastel palette (`PastelColors`, light + dim
  dark M3 schemes), **Nunito** bundled variable font (`res/font/nunito.ttf`, weights via
  FontVariation), `AppShapes`, `Gradients` (+`LocalAppGradients`), `VadhodTheme`. Components:
  `GradientBackground`, `AppIcon` (Coil), `PillTabs`, `SearchField`, `AppListItem`, `Pill`,
  loading/empty states.
- **Coil 3 icon loading:** `AppIconFetcher`/`Keyer` + `App`/`AppContainer` (manual DI, Coil
  `SingletonImageLoader.Factory`, offline icons from PackageManager).
- **Feature/applist:** `AppListViewModel` (search, sort w/ persistence, multi-select, batch extract
  with per-item + overall progress), `AppListScreen` (two pill tabs, FAB, sort menu), `ExtractionSheet`
  (live **%** + overall progress bar + per-app results).
- **Feature/detail:** metadata, signing SHA-256, APK contents (zip entries), Extract base/bundle,
  Share, Export icon.
- **Feature/settings:** theme mode, bundle-splits default, export folder picker, about/license.
- **MainActivity/AppRoot:** splash, theme, state-based nav (List/Detail/Settings), SAF
  `OpenDocumentTree` + `CreateDocument` launchers, FileProvider share, BackHandler.
- **Manifest hardening:** `android:name=".App"`, `allowBackup=false`, FileProvider (not exported,
  `file_paths.xml` cache/shared only). Still **no INTERNET** (guardrail passes).
- **Release/R8:** `isMinifyEnabled`+`isShrinkResources` on; `proguard-rules.pro`. `assembleRelease`
  BUILD SUCCESSFUL (R8 clean). material-icons-extended added (BOM-governed; R8 strips unused in
  release) — documented reversal in `libraries-used.md`.

**Verification (device: moto g45 5G / Android 15):** debug build installed, launched, **resumed**,
process healthy, **no exceptions** — logs show it actively reading installed APK assets (icons +
listing working). **T-011 on-device listing confirmed.** `assembleDebug`, `assembleRelease`,
`testDebugUnitTest` all green.

**Outstanding (honest):** custom pastel **app launcher icon** still the scaffold default (T-055);
**UI strings not yet externalized** to `strings.xml` (T-066, rules.md §D-23); crossfade nav motion
minimal (T-053); accessibility audit not formalized (T-060). None block usage.

**Re-test pending:** added live **%** to extraction sheet + overall-progress bar; rebuilt OK but
wireless adb dropped before reinstall — needs device reconnect to push the updated debug APK.

---

## 2026-06-08 — Phase 0 complete + Phase 1 core engine implemented & tested

**Phase 0 (foundations) — DONE:**
- T-001 ✅ six libraries added to catalog with `strictly` pins, wired in `app/build.gradle.kts`;
  `assembleDebug` green (~5m first run, deps downloaded).
- T-002 ⏸ deferred (lockfiles near-release; `strictly` already blocks downgrades).
- T-003 ✅ `NoInternetPermissionTest` guardrail (no INTERNET/ACCESS_NETWORK_STATE).
- T-004 ✅ package skeleton (`core/`, `data/`, `feature/` taking shape).
- T-005 ✅ `DispatcherProvider` + `AppResult`/`AppError` + `appResult{}`.
- **Device smoke test:** installed + launched on **moto g45 5G (Android 15)** — runs (scaffold UI).

**Phase 1 (core data + extraction engine) — implemented:**
- Model: `AppEntry`, `SortOrder`(+`sortedByOrder`), `ExportFormat`, `ThemeMode`, `Filenames`.
- Data: `PackageManagerSource` (system/user classify, split paths, sizes), `PackageRepository`
  (+partition), `ApkExtractor` (single copy) + `SplitBundler` (`.apks` zip) + `ApkSink`/`SafApkSink`,
  `SettingsRepository` (DataStore), `ApkInspector` (signing SHA-256 + zip entries).
- Manifest: added `QUERY_ALL_PACKAGES` (Q8); still **no INTERNET** (guardrail passes).
- **Tests green** (`testDebugUnitTest`): model/sort, filenames, AppResult, and the **extraction
  pipeline** — byte-exact single copy, valid `.apks` bundle with all entries, typed NotFound &
  OutOfSpace failures, cancellation re-throw.
- **Status:** `assembleDebug` + `testDebugUnitTest` both BUILD SUCCESSFUL. T-011 device-listing
  verification is the one open item (lands with Phase 2 UI).

**Next:** Phase 2 — pastel theme (Anthropic palette) + Coil icon loader + two-tab app shell + list.

---

## 2026-06-08 — Questionnaire answered + Phase 0 started

**Questionnaire folded in** (see `architecture.md` §3.1). Highlights: name "Vadhod APK Extractor";
**Anthropic/Claude palette** (ivory + clay/coral + kraft + manilla + sage + warm charcoal); light +
dim-pastel dark; **no** dynamic color; **Nunito** font; `QUERY_ALL_PACKAGES`; `.apks` bundle default;
icon export yes; inspector = entries + signing SHA-256 + manifest summary; license **GPL-3.0**;
distribute on Play + GitHub + F-Droid; English + l10n scaffold.

**minSdk:** user originally wrote "10+"; that's infeasible (Compose floor = API 21, splits need 21+).
Clarified → user chose **29** (cleanest). No scaffold change needed.

**Now starting Phase 0 (T-001):** applying locked library catalog + wiring deps.

---

## 2026-06-08 — Project planning & documentation set (this session)

**Who:** Claude (Opus 4.8) + user.

**What was done**
- Studied the three reference apps in `DATA/`:
  - **SAI** (`com.aefyr.sai`, v4.5, SDK 29) — split-APK installer/backup; Shizuku, Room, Glide,
    Firebase/billing flavors. Most relevant architecture reference.
  - **APK-Explorer-Editor** (SDK 37, v0.34) — APK browse/edit; apksig, zip4j, baksmali/smali.
  - **apkExtractor** (2017, SDK 25, support-v7) — minimal historical reference only.
- Inspected the existing scaffold: single-Activity Compose app, AGP 9.2.1, Kotlin 2.4.0, Compose
  BOM 2026.02.01, compileSdk/targetSdk 37, minSdk 29, JVM 11, configuration-cache on.
- **Collected four product decisions from the user** (via questionnaire): pure non-root;
  export both single `.apk` + split bundle `.apks`; save via SAF user-picked folder; v1 features =
  core extract + search/sort + batch multi-select + details/inspector + share/icon export.
- **Researched latest STABLE library versions online (verified 2026-06-08)** and recorded them in
  `libraries-used.md`: Coil 3.4.0, DataStore 1.2.1, coroutines 1.11.0, core-splashscreen 1.2.0,
  lifecycle-viewmodel-compose 2.10.0, documentfile 1.1.0. Decided to **drop** apksig/zip4j/Shizuku/
  nav-library/Firebase (use platform APIs / state-based nav) to minimize attack surface.
- **Authored the documentation set:** `architecture.md`, `rules.md`, `tasks.md`, `todo.md`,
  `progress.md` (this file), `libraries-used.md`, and `questionnaire.md`.

**Verification**
- No code changes yet — build state unchanged from `BUILD SUCCESSFUL` baseline (commit `ca20287`).
- Connected test device confirmed available: `adb-ZD222NX2DM-YuHGqi._adb-tls-connect._tcp`.

**Decisions locked**
- See `architecture.md` §3. No `INTERNET` permission; offline-only; no telemetry; non-root.
- Version-locking policy established (`libraries-used.md` §0, `rules.md` §B).

**Open / next**
- Awaiting `questionnaire.md` answers (do not block Phase 0–1).
- Next session starts at **T-001** (apply library catalog additions + locking).

---

## 2026-06-08 — Baseline (pre-existing)
- Scaffold committed: `ca20287 BUILD SUCCESSFUL in 4s`, `f826fe2 init`.
- `assembleDebug` green (per user terminal output).
