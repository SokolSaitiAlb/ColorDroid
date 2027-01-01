# Pixel 8a Android 17 Device Validation Report

**Project:** ColorDroid · **Program:** Master Stabilization & RC · **Phase:** 0.6 (physical device validation)
**Report date:** 2027-01-01
**Verdict: EXECUTED — Tests 01–11 completed on device; 7 tests PASS, 2 PASS with FAIL sub-items, 1 NOT APPLICABLE, 1 partial. 6 product FAILs filed for a fix wave. Device state fully restored.**

---

## 0. Device under test

| Fact | Value (source: `getprop`, `dumpsys`) |
|---|---|
| Model / device | Pixel 8a (akita), serial **48031JEKB09019** (kept full in-repo; REDACT as 48031JEKB09019→`[REDACTED-SERIAL]` in shared exports) |
| Android / API | 17 / 37, build `CP4A.261205.008.B2` release-keys, security patch 2026-12-05 |
| Kernel | 6.1.172-android14-11-g685790ab5382-ab16614533, arm64-v8a |
| GPU | Mali, Vulkan 1 (Graphite backend in SurfaceFlinger dump), Game Driver unsupported |
| RAM/storage | ~7.75 GB RAM; /data 117.7 GB (96.1 used / 21.6 free at test time) |
| Baseline state | battery 80 % (USB powered), temp 29.8 °C, thermal status 0; night mode ON; font scale 1.0; density 420; **all system animation scales 0.0 (owner-set)**; default home = `com.google.android.apps.nexuslauncher`; accessibility = KDE Connect service only; locale en-US |
| APK under test | `app/build/outputs/apk/debug/app-debug.apk`, SHA-256 `B1C06704BE348BD1925BD651BD7BFC73BB1CDA846D72726F21952A3C880E9567` — hash verified before install. Package `com.albkestrel.Coloros`, launcher activity `com.colordroid.app.MainActivity`, versionName 1.0.0, **fresh install** (no prior install on device). |

All evidence under `docs/validation/evidence/` with per-test subfolders (screenshots, UI dumps, logcat excerpts, measurement files).

---

## 1. Test matrix

| # | Test | Status | Evidence |
|---|---|---|---|
| 01 | Install & launch | **PASS** | `evidence/t01_install/` |
| 02 | Default launcher (role request, home, reboot persistence) | **PASS** | `evidence/t02_launcher/` |
| 03 | Theme persistence (light/dark/dynamic, force-stop, reboot) | **PASS** | `evidence/t03_theme/` |
| 04 | Gallery | **PASS with FAIL** — media discovery/grant/handoff PASS; **thumbnail rendering FAIL** | `evidence/t04_gallery/` |
| 05 | Files (SAF picker, navigation, handoff) | **PASS** | `evidence/t05_files/` |
| 06 | Notes (create/edit/pin/archive/persistence/delete) | **PASS with FAILs** — search FAIL; save-failure toast bug; sticky error snackbar | `evidence/t06_notes/` |
| 07 | Clock (display, timezone, stopwatch, timer, survival) | **PASS** | `evidence/t07_clock/` |
| 08 | Music (discovery, grant, handoff) | **PASS** | `evidence/t08_music/` |
| 09 | AquaCapsule | **NOT APPLICABLE** for interaction (honest: not embedded) | `evidence/t09_aquacapsule/` |
| 10 | Accessibility (TalkBack, targets, font scale, RTL, contrast, reduced motion) | **PASS with findings** (drawer gesture unreachable under TalkBack; 200 % dock-label wrap bug; TalkBack activation unconfirmed via adb) | `evidence/t10_accessibility/` |
| 11 | Battery & performance | **PASS** — measured numbers only, no thresholds claimed | `evidence/t11_perf/` |

### T01 — Install & launch (PASS)
- `adb install -r` → `Success` (`install_log.txt`); hash verified beforehand.
- Cold launch `am start -W`: **TotalTime 519 ms**, LaunchState COLD (`am_start_cold.txt`).
- No crash/ANR in launch logcat (`logcat_launch_raw.txt`, error-level scan empty).
- First launch shows **no permission prompts**; app opens directly to home UI (empty workspace page + Search/Settings pills + dock) (`initial_state.png`, `initial_ui.xml`).

### T02 — Default launcher (PASS)
- **Role request (ARCH-12):** on first composition the app launched the system role chooser — logcat: `START u0 {act=android.app.role.action.REQUEST_ROLE ... cmp=com.google.android.permissioncontroller/...RequestRoleActivity}` (`role_request_logcat_excerpt.txt`). The chooser was accepted (role holder became `com.albkestrel.Coloros`, `role_holders.txt`); a screenshot of the chooser itself was not captured (dialog resolved before capture) — the chooser **display** is evidenced by the ActivityTaskManager START + topActivity in the transition dump; the **grant** is evidenced by the role holder state.
- Home press returns to ColorDroid home (`after_home_press.png`, home task in dumpsys = ColorDroid `home_task_dumpsys.txt`).
- Swipe-up from home opens the app drawer with search + category tabs (`after_swipe_up.png`) — **ARCH-02 closed**.
- Tapping an owner app from the drawer launches it (Chrome Beta launched, `calculator_launched2.png` + topResumedActivity evidence) — **APP-01 closed** for the drawer path.
- **Reboot persistence:** after `adb reboot`, role holder is still ColorDroid and the home task is ColorDroid's (`role_holders_after_reboot.txt`, `home_task_after_reboot.txt`, `after_reboot_home.png`). The Pixel Launcher was restored as default home at test end (see §4).
- Minor quirk (observation, twice — after the T02 and T03 reboots): a dock item's long-press popup is already open on first draw after boot without any long-press input (`after_reboot_home.png`, `t03_theme/after_reboot_home.png`).

### T03 — Theme persistence (PASS — DS-07, ARCH-11 closed)
- Settings → Light: **immediate re-theme** of the settings sheet and app UI while the system remains in night mode (`light_selected.png`) — DS-07 device evidence.
- Dark re-selected; `am force-stop` + relaunch → dark persisted (`dark_selected.png`, `after_forcestop_relaunch.png`).
- Reboot → dark persisted (`after_reboot_home.png`).
- **Wallpaper-aware colors (ARCH-11):** toggling on switches the accent from the azure token scheme to a wallpaper-derived dynamic scheme live (`wallpaper_aware_on_settings.png` vs `wallpaper_aware_toggled.png`); dynamic scheme persisted across reboot (`t03_theme/after_reboot_home.png`).

### T04 — Gallery (PASS with FAIL)
- Honest pre-grant state: "Nothing is displayed until you grant it" + contextual **Grant access** button (`gallery_open.png`) — **ARCH-13 / APP-04 closed**: tap → system dialog "Allow ColorDroid to access photos and videos on this device?" (`system_perm_dialog.png`) → Allow all → grant logged by permissioncontroller (`gallery_after_grant_ui.xml` + logcat excerpt in `logcat_full.txt` under t06 notes folder; also `mu2.xml` flow for audio).
- Discovery: real photos listed with names; Videos tab lists real videos; Albums tab groups real albums with counts (Camera 464, Download 95, …) (`gallery_after_grant.png`, `videos_tab.png`, `albums_tab.png`, `gallery_after_grant_ui.xml`, `albums_ui.xml`).
- Tap → ACTION_VIEW handoff opens the photo in a real external viewer (Fossify Gallery ViewPagerActivity per logcat, `external_viewer.png`, `gallery_detail.png`).
- **FAIL (product):** the grid renders **no thumbnails** — every tile is a filename text placeholder on a flat surface (`gallery_after_grant.png`, `gallery_thumbs_recheck.png` after idle). Root cause verified in code (read-only): `GalleryScreen.kt` `MediaTile` renders `ColorDroidText` only; no image loading (Coil/AsyncImage/BitmapFactory) exists anywhere in the app. Fix wave item.
- Revoked-state UI check: **NOT TESTED** — the device was taken into active owner use mid-session (see §4); permission was revoked and app data cleared via shell instead (`pm revoke …` + `pm clear`, §4).

### T05 — Files (PASS)
- Files screen shows real storage facts (96.1/117.7 GB) and scoped-storage consent copy (`files_screen.png`).
- SAF `ACTION_OPEN_DOCUMENT_TREE`: the platform blocks picking the primary `Download` folder ("Can't use this folder — to protect your privacy"; `saf_confirm_dialog.png`) — **platform restriction, not a ColorDroid bug**; proceeded into `Download/Librera`.
- Folder consent dialog granted (`saf_grant_dialog.png` → `Allow`); the granted tree lists real files (`raport_apple_watch_albanian.pdf`, 1.8 MB) (`files_browse_after_grant.png`, `files_browse_ui2.xml`) — confirms the tree-URI fix from suite 8 works on device.
- Opening the real PDF hands off through the system resolver into Librera FD, which renders the real document (page 4/4 visible) (`resolver.png`, `after_librera_pick.png`).

### T06 — Notes (PASS with FAILs)
- Create: New note → editor; typing works (adb IME; spaces need shell escaping — tooling, not app) (`note_typed_full.png`).
- **FAIL (product, bug 1):** first Save attempts raise the app's own error toast **"Couldn't save note: The coroutine scope left the composition"** (`note_save3.png`, `note_archived.png`). The note was saved on a later Save press. Repro: open editor, type, tap Save (top-left row partially under the status-bar inset — first presses were also hard to land; the toast appeared while the editor stayed open). The DB (pulled via `run-as`, `notes_wal.bin`) contains the row; the failure is in the save coroutine's lifecycle, not storage.
- **FAIL (product, bug 2):** the red error snackbar **never dismisses** — visible continuously from 10:18 through 10:21 across tab switches, searches and unarchive (`note_archived.png`, `search_match.png`, `search_after_enter.png`); it clears only when the Notes overlay is recreated.
- Pin toggle persists (re-launch shows Pin ON) (`note_pinned.png`, `notes_after_relaunch.png`).
- Archive → moves to Archived (1) with honest "No notes yet" empty state in the active tab; Archived tab shows the note with Pin+Archive states; unarchive returns it to Notes (0→1) (`note_archived.png`, `archived_tab.png`, `note_unarchived.png`).
- **FAIL (product, bug 3):** search returns **no results even for an exact title match** — query "Phase" with the note present (Notes (1)) shows an empty list, before and after IME action (`search_phase_match.png`, `search_after_enter.png`); "T06" (body substring) also empty. The filter code reads correct (`notes.filter { title.contains(query) || body.contains(query) }`), so the failure is in how the query reaches the list state on device — needs a fix-wave investigation.
- Persistence: `am force-stop` + relaunch → note + pin/unarchived state intact (`notes_after_relaunch.png`) — restore-after-relaunch verified.
- Delete: explicit confirmation dialog "'Phase' will be removed permanently. This cannot be undone." (`delete_confirm_dialog.png`) → deleted, counts to 0, honest empty state (`note_deleted.png`) — **APP-05 closed**.

### T07 — Clock (PASS — APP-10 closed)
- Live time matches system (`date` shell vs display within 1 s); date "Friday, 1 January 2027"; **Time zone: Europe/Skopje** matches the device zone (CET) (`clock_open.png`).
- Stopwatch: Start → counts (0 m 5 s after 5 s), Start becomes Stop; **overlay close for 10 s → reopened, elapsed continued (36 s)** (`stopwatch_running_5s.png`, `stopwatch_after_reopen.png`); Stop/Reset works (0 m 0 s).
- Timer: 1 minute → "Remaining: 0 m 55 s"; **overlay closed 12 s → reopened, remaining 29 s (continuous through closure)** (`timer_started.png`, `timer_after_reopen.png`); finished state "Remaining: 0 m 0 s — done" (`timer_finished.png`). Completion is silent in-app (no notification observed) — consistent with the honest deferral notice ("Alarms are deferred: … SCHEDULE_EXACT_ALARM …").
- 48 dp targets: primary buttons measured ≥ 126 px (= 48 dp at 420 dpi) from UI dumps (`clock_ui.xml`).

### T08 — Music (PASS)
- Honest pre-grant state + contextual Grant access (`music_open.png`); system dialog "…access music and audio…" (`music_perm_dialog.png`) → Allow → grant logged.
- Library discovery: 2 real audio files with metadata (title/album/duration) (`music_after_grant.png`, `music_after_grant_ui` in `mu3.xml`).
- Tap → resolver → VLC; **real audio playback confirmed** — VLC VideoPlayerActivity foreground and `dumpsys audio` shows an AudioTrack `state:started`, USAGE_MEDIA, 48 kHz (`vlc_opened.png` shows the player mid-track 0:05/1:35). Playback stopped on exit.

### T09 — AquaCapsule (NOT APPLICABLE for interaction)
- Honest verification: **AquaCapsule is not embedded in the launcher.** No Aqua/capsule element in any home page dump (pages 1–4), the drawer, or any overlay on device (`page_dump.xml`, `drawer_ui.xml`); code check (read-only): the component exists in `aqua/AquaCapsule.kt` but is never composed anywhere in the app. ARCH-20 embed gap **remains open**; there was no interaction to test.

### T10 — Accessibility (PASS with findings)
- **TalkBack** (installed; enabled via `settings put secure enabled_accessibility_services` appended to the owner's existing service, restored after): bound with `FEEDBACK_SPOKEN/HAPTIC`, `touchExplorationEnabled=true` (`dumpsys accessibility` excerpt in shell transcript; baseline captured in `baseline_accessibility_services.txt`).
- Linear navigation: TalkBack draws the green focus rectangle and moves it across elements (`talkback_focus_home.png`); rich content descriptions throughout the app ("Open <app>", "Close notes", "Start stopwatch", "Wallpaper-aware colors…" etc. — see the per-screen `*_ui.xml` dumps).
- **Finding (a11y):** the swipe-up **drawer gesture does not open under TalkBack** touch exploration — the single-finger swipe is consumed by TalkBack and the drawer has no alternative activation affordance observed (page indicator dots are not actionable buttons) (`talkback_drawer_gesture.png` after gesture vs `talkback_focus_home.png` before).
- TalkBack element activation (double-tap-to-activate) could not be confirmed through adb input timing — **NOT TESTED** (tooling limitation, not a product verdict).
- **48 dp targets:** Search/Settings pills 196×126 px and 217×126 px (126 px = 48 dp at 420 dpi); grid cells ~227×188 px+; list rows ≥ 126 px — measured from UI dumps (e.g. `initial_ui.xml`, `clock_ui.xml`, `tb_ui.xml`).
- **Font scale 100/130/150/200 %:** grid labels wrap and remain legible at 130/150 % (`font_scale_130.png`, `font_scale_150.png`); at **200 %** the dock labels degrade into vertical one-character-per-line wrapping (e.g. "Albkestrel OS Automation" → one letter per line in the dock) (`font_scale_200.png`) — **finding**. Restored to 1.0 (verified).
- **RTL (Arabic, per-app locale via `cmd locale set-app-locales`, restored):** full mirror — pills to the top-left, grid and dock order reversed, page indicator mirrored, Arabic labels localized (`rtl_arabic_home.png`). No clipped text observed.
- **Contrast (qualitative):** light-on-dark surfaces (surface ≈ #14100E-range vs onSurface near-white) and accent-on-container pairs read clearly in all captures; the wallpaper-aware pink accent on dark surfaces remained readable (`theme_settings_page.png`, `wallpaper_aware_toggled.png`). No measured contrast tool was run (no WCAG ratio claimed).
- **Reduced motion:** the owner's device already has all animation scales at 0.0 (captured at baseline, **left untouched**); every test above ran in this reduced-motion configuration without visual breakage — de-facto reduced-motion compatibility. No separate in-app reduced-motion toggle exists in the theme settings (`theme_settings_ui.xml`).

### T11 — Battery & performance (PASS — measured numbers, no thresholds)
- **Cold start:** 519 ms (`am start -W` TotalTime, `t01_install/am_start_cold.txt`); independent cold restart (force-stop; the system immediately relaunches the default home with a fresh process) → **Displayed +690 ms** (`cold_restart_displayed.txt`). Warm start: intent delivered to running instance, **WaitTime 13 ms** (`warm_start.txt`).
- **Memory (`dumpsys meminfo`):** at rest on home shortly after cold start: TOTAL PSS 315.6 MB, Native 142.0 MB, Java 18.0 MB, Graphics 62.0 MB (`meminfo_before.txt`); after a Settings→Gallery→back navigation round: TOTAL PSS 208.1 MB, Native 35.9 MB, Java 22.0 MB, Graphics 64.2 MB (`meminfo_after.txt`). No leak signature; both recorded as-is.
- **Frame stats during drawer scroll (`dumpsys gfxinfo`):** first scroll after drawer open (cold composition): 34 frames, 88 % janky, p50 73 ms / p90 150 ms (`gfxinfo_scroll.txt`); warm continuous scrolling: 63 frames, **43 % janky, p50 32 ms, p90 65 ms, p95 69 ms, p99 81 ms, GPU p50 4 ms** (`gfxinfo_scroll_warm.txt`). Context recorded in-repo: the owner's device runs with **all animation scales 0.0**, which removes interpolated frames and inflates janky-frame percentages; numbers are reported as measured.
- **Battery (5-min screen-on idle):** device on USB (charging) — charge counter +60 mAh (3466→3526 mAh), level 91→93 %, temp 31.1→30.6 °C (`battery_start.txt`, `battery_end.txt`); ColorDroid screen-on discharge logged earlier: **18 mAh over 4 m 14 s** (≈ 4.3 mAh/min screen-on) (`batterystats_start.txt`). Battery drain on USB cannot be measured; noted honestly.

---

## 2. Runtime-verification register — closures on device evidence

| Register item | Verdict | Evidence |
|---|---|---|
| ARCH-02 gesture drawer open | **CLOSED — PASS** | `t02_launcher/after_swipe_up.png` |
| ARCH-06 install/uninstall another app while launcher open | **CLOSED — PASS** | Purpose-built signed probe APK (`com.colordroid.arch06probe`, built+signed locally in a scratch dir, not the repo): install while launcher open → no crash; uninstall while drawer open (same process pid, no restart) → item removed from the drawer list; reinstall → item re-appears live; launcher pid constant across both transitions (`t02_launcher/arch06_*.png`, `arch06_install.txt`, `arch06_uninstall.txt`, pid transcript in session log). Probe uninstalled afterwards. |
| ARCH-12 role chooser + fallback | **CLOSED — PASS on the role path** (chooser displayed per ActivityTaskManager START + topActivity; grant + reboot persistence verified). The non-RoleManager fallback path (`ACTION_HOME_SETTINGS`) was not exercised on device (role was available). | `t02_launcher/role_request_logcat_excerpt.txt`, `role_holders.txt`, `role_holders_after_reboot.txt`, `home_task_after_reboot.txt` |
| ARCH-13 / APP-04 grant flows | **CLOSED — PASS** | `t04_gallery/gallery_open.png`, `system_perm_dialog.png`, `gallery_after_grant.png`; `t08_music/music_open.png`, `music_perm_dialog.png`, `music_after_grant.png` |
| DS-07 re-theme without restart | **CLOSED — PASS** | `t03_theme/light_selected.png`, `dark_selected.png` |
| ARCH-11 wallpaper-aware dynamic vs token scheme | **CLOSED — PASS** (live switch + reboot persistence) | `t03_theme/wallpaper_aware_toggled.png`, `t03_theme/after_reboot_home.png` |
| APP-05 delete confirmation | **CLOSED — PASS** | `t06_notes/delete_confirm_dialog.png`, `note_deleted.png` |
| APP-10 timer survival across overlay close | **CLOSED — PASS** (stopwatch 36 s and timer 29 s counting through closed overlay) | `t07_clock/stopwatch_after_reopen.png`, `timer_after_reopen.png` |
| APP-12 ControlCenter capability labels vs reality | **CLOSED — PASS** (Brightness/Wi-Fi/Bluetooth/Auto-rotate honestly labeled "Opens Android Settings"; Flashlight real: `dumpsys media.camera` "Torch for camera id 0 turned on/off for client PID <launcher pid>") | `t02_launcher/controlcenter_open.png`, `flashlight_on.png`, torch log lines in session transcript |
| APP-01 icons launch | **CLOSED — PASS** (drawer tap → Chrome Beta launched; grid taps verified) | `t02_launcher/calculator_launched2.png`, topResumedActivity transcript |
| ARCH-20 AquaCapsule embedded | **STILL OPEN** — honestly not embedded; no interaction possible | `t09_aquacapsule/` |

---

## 3. FAILs for a fix wave (with repro)

1. **Gallery thumbnails never render** — grid tiles are filename placeholders; no image loading implemented (`GalleryScreen.kt#MediaTile`). Repro: grant media access → Gallery → Photos. Evidence: `t04_gallery/gallery_after_grant.png`, `gallery_thumbs_recheck.png`.
2. **Notes save failure toast "Couldn't save note: The coroutine scope left the composition"** — first Save attempts fail with this error; the note saves on a later attempt. Repro: Notes → New note → type → Save. Evidence: `t06_notes/note_save3.png`, `note_archived.png`.
3. **Notes error snackbar never dismisses** — the failure banner persists across tabs/queries/unarchive until the overlay is recreated. Evidence: `t06_notes/note_archived.png` → `search_after_enter.png` (10:18→10:21).
4. **Notes search returns nothing** even for exact title match ("Phase") with the note present; body substrings too. Filter code looks correct; query-to-list state path fails on device. Evidence: `t06_notes/search_phase_match.png`, `search_after_enter.png`.
5. **Drawer gesture unreachable under TalkBack** touch exploration (single-finger swipe consumed; no alternate affordance). Evidence: `t10_accessibility/talkback_drawer_gesture.png`.
6. **Dock label wrapping at font scale 200 %** — dock labels render one character per line vertically. Evidence: `t10_accessibility/font_scale_200.png`.

Minor observations (non-blocking): dock long-press popup already open on first draw after reboot (seen twice); timer completion is silent in-app (no notification) — consistent with the honest exact-alarm deferral notice.

---

## 4. Device state restoration (verified)

Changed-and-restored (before → after, all verified via shell):

| Setting | Baseline | End state |
|---|---|---|
| Default home role | `com.google.android.apps.nexuslauncher` | **restored to nexuslauncher** via `cmd role add-role-holder` (verified) |
| Accessibility services | `org.kde.kdeconnect_tp/…` only | **restored** (TalkBack removed; dumpsys shows TalkBack unbound) |
| Font scale | 1.0 | **1.0** |
| Per-app locale (ColorDroid) | none | **cleared** (`get-app-locales` → `[]`) |
| Media permissions (granted for test) | not granted | **revoked** (`pm revoke` ×3; dumpsys shows granted=false) |
| App-internal test artifacts (theme mode, wallpaper-aware toggle, SAF folder grant, notes DB rows) | fresh install, none | **removed via `pm clear com.albkestrel.Coloros`** (app was a fresh install at test start; nothing pre-existing was destroyed) |
| Test probe APK | absent | **uninstalled** (`pm list` clean) |

Untouched (verified equal to baseline): night mode (yes), density 420 / 1080×2400, notification listener list, all animation scales (0.0), no root/bootloader changes, no other app installed/uninstalled, no system settings writes beyond the listed test steps. The ColorDroid test install itself remains on the device (fresh-install state) — flag to the owner if it should be removed.

**Session note:** partway through T04's revoked-state UI check the owner began actively using the device; a screenshot that captured a personal photo was taken by mistake and was **deleted immediately** (`gallery_revoked_state.png` removed from evidence). All remaining evidence is app-UI only. From that point no further UI input was sent; restoration was completed via shell commands only. T04's revoked-state UI verification is therefore NOT TESTED, and TalkBack double-tap activation is NOT TESTED (adb input timing limitation).

---

*Report generated from on-device evidence captured 2027-01-01, session serial 48031JEKB09019. No thresholds were asserted without measurement; every closure above cites device evidence.*

---

# Fix-wave re-verification (Phase 0.6-R) — 2027-01-01

**Build under test:** HEAD `b4c66e6` ("fix: DEV-01..06 — six Pixel 8a device-found defects"), rebuilt locally via `:app:assembleDebug` (JAVA_HOME = Android Studio JBR).
**APK SHA-256:** `7218F8728A12AF152884A44B3E4642C5AC041FDDE3710A6987D8EE69CCB5E9E8` (built 13:22, versionName 1.0.0, compileSdk 37).
**Install:** old install uninstalled, fresh `adb install` → `Success` (`evidence/fixwave/install_log.txt`). Cold launch 548 ms, no crash/ANR (`evidence/fixwave/cold_start.txt`).
**Evidence tree:** `docs/validation/evidence/fixwave/` (new; the original Phase 0.6 evidence is untouched).

| R-item | Status | Evidence |
|---|---|---|
| **R-DEV-01** Notes save survives editor close | **PASS** (3×) | `evidence/fixwave/r_dev01/` |
| **R-DEV-02** Notes search matches | **PASS** | `evidence/fixwave/r_dev02/` |
| **R-DEV-03** Gallery thumbnails render | **PASS** | `evidence/fixwave/r_dev03/` |
| **R-DEV-04** Error banner dismisses | **NOT TESTED** (failure trigger) — auto-dismiss verified by code citation; success-clears-error path exercised | `evidence/fixwave/r_dev04/` (code citations) |
| **R-DEV-05** TalkBack drawer action | **PARTIAL PASS** — action registered (code); TalkBack binding + focus nav verified; adb activation NOT TESTED (safety); gesture intact after disable | `evidence/fixwave/r_dev05/` |
| **R-DEV-06** Dock labels at 200 % font scale | **PASS** | `evidence/fixwave/r_dev06/` |

**R-DEV-01 (P1) — PASS.** Three repetitions of create → type → Save with an immediate back-press (including one Save+back 0.1 s apart): every note persisted with the typed title+body ("RDEV01 one/two/three" visible in the list after each rep: `rep1_verify.png`, `rep2_verify.png`, `rep3_final.png`; UI dumps `rep1_verify_ui.xml`, `rep2_verify_ui.xml`, `rep3_final_ui.xml`). The old "coroutine scope left the composition" toast never appeared; a full-session logcat sweep found no occurrence (`logcat_session_full.txt`). New behavior observed: Save now persists and closes the editor, so Save+back lands on the Notes list (or home when the back also closes the overlay) — no data loss in any sequence.

**R-DEV-02 (P1) — PASS.** With 3 notes present: exact-title query "RDEV01 two" → exactly that note (`search_exact_title.png`); body-substring query "rep one" → "RDEV01 one" (body "Quick save rep one body."); garbage query "zzz no such" → honest "No matches" (`search_garbage.png`). Archive → Archived (1) → unarchive from the Archived view (`archived_view.png`, Archive switch ON → counts Notes (3)/Archived (0) in `a6.xml`) → search after roundtrip finds the note (`search_after_roundtrip.png`). The Archived-tab state bug is gone.

**R-DEV-03 (P2) — PASS.** After granting media access through the contextual flow, the Photos grid renders **real thumbnails** (`gallery_after_grant.png` — personal-identifiable tile redacted with a black box for privacy). Fast fling scrolling: 220 frames, **0.91 % janky, p50 12 ms, p90 17 ms, p99 30 ms, GPU p50 5 ms** (`gfxinfo_fastscroll.txt`); no blank cells, no filename-fallback tiles observed during scroll, no crash (`after_fast_scroll.png` — IMEI/serial-bearing tiles and a personal tile redacted). Fallback path: no media without an embeddable thumbnail was encountered, so the fallback was not exercised on device; the code path exists (`gallery/Thumbnails.kt` owns cache + fallback; `GalleryScreen.kt:228` `loadThumbnail`, null → filename-text tile — code citation only).

**R-DEV-04 (P2) — NOT TESTED (failure trigger), logic verified.** The honest failure path (local Room write failure) could not be triggered on device without breaking the no-fabrication/no-data-destruction rules; airplane-mode is irrelevant to a local DB, as the task notes. Device-pass evidence available: the success-clears-error path was exercised implicitly — dozens of successful saves/pins/archives in R-DEV-01/02 produced **no error banner at all** (see r_dev01/r_dev02 screenshots). Auto-dismiss verified by code citation: `NotesScreen.kt:72` `ERROR_BANNER_TIMEOUT_MS = 5_000L`, `NotesScreen.kt:114-118` `LaunchedEffect(errorMessage) { delay(...); errorMessage = null }`, and `NotesScreen.kt:284` repository `onSaved` clears the message. A banner can therefore never persist beyond ~5 s or across successes by construction.

**R-DEV-05 (P2) — PARTIAL PASS.** TalkBack enabled (appended to the owner's service list, restored after): bound with spoken feedback + touch exploration (`tb_focus1.png` focus rectangle; navigation across elements works). The custom action **"Open app drawer" is registered on the home-screen root node** — code citation `HomeScreen.kt:120-133` (`CustomAccessibilityAction(label = "Open app drawer") { onOpenDrawer(); true }` on the root Box). Activating it through TalkBack from adb was **NOT TESTED**: adb cannot reliably perform TalkBack's double-tap-and-hold local-context-menu gesture, and the one attempt instead activated a stale-focused owner app (capture containing personal data deleted immediately; no device state changed) — continuing was judged unsafe for the owner's device. After disabling TalkBack, the **swipe-up gesture still opens the drawer** (`swipe_drawer_after_tb_off.png`, "Search apps" present in `swipe_ui.xml`).

**R-DEV-06 (P2) — PASS.** `settings put system font_scale 2.0` → dock labels render **single-line ellipsized** ("ADB…", "Albk…", …) — no one-character-per-line wrap (`font200_colordroid_home.png`; grid labels ellipsize too). Font scale restored to 1.0 (verified). Note: a first capture of this step accidentally framed the Pixel Launcher (home role is currently Pixel Launcher after the Phase 0.6 restoration) whose wallpaper is the owner's personal photo — that capture was deleted, and ColorDroid was relaunched via `am start` instead.

**Regression spot-checks:**
- **Home icons launch** — PASS: drawer tap on Clock opened `com.google.android.deskclock` (topResumedActivity evidence, `clock_launched.png`, `regression/drawer_ui.xml`).
- **Theme Light/Dark re-theme** — PASS: Light re-themes the UI instantly (`theme_light.png`, "Selected" + light surfaces), Dark likewise (`theme_dark.png`).
- **Default-home role still offered if not held** — PASS: role request fired on fresh install (logcat `REQUEST_ROLE` at 13:30:49) and the on-screen chooser was captured under TalkBack (`role_chooser_offered.png`, `role_chooser_offered_talkback.png`; "Pixel Launcher — Current default" pre-selected). Role never taken; declined via back each time.
- **Pin/archive after the async refactor** — PARTIAL: archive/unarchive roundtrip worked (R-DEV-02). The dedicated "pin a note → pinned ordering persists" check was interrupted mid-step: **the owner began actively using the device** (typing in Brave), so all UI input was stopped immediately; pin-ordering remains unverified on device for this build (all earlier UI interactions had already completed). This session's taps/backs may have briefly interfered with the owner's browser navigation at that moment — flagged to the coordinator.

**Restoration (all shell-only, verified):** font scale 1.0; accessibility services back to the owner's baseline (KDE Connect only, TalkBack unbound); per-app locale cleared; media permissions revoked (`dumpsys` shows only the app-internal DYNAMIC_RECEIVER permission granted); `pm clear com.albkestrel.Coloros` removed all session test artifacts (3 test notes, theme override, gallery grant); home role remained Pixel Launcher throughout (never changed this session); no other app installed/uninstalled; no system settings writes beyond font-scale sweep + TalkBack toggle, both restored. Session UI input was halted the moment owner activity was detected (top activity `com.brave.browser`).

**Session privacy notes:** three captures contained owner-personal content (a gallery tile, a fast-scroll frame with IMEI/selfie tiles, a Pixel-Launcher wallpaper frame); two were redacted with black boxes and kept as evidence (gallery grid, fast-scroll frame), one (Pixel Launcher wallpaper frame) was deleted. One TalkBack experiment capture that exposed an owner app's personal account data was deleted immediately. All remaining evidence shows app UI only.
