# Acceptance checklist — required before declaring JARVIS ready
No checks in this file are represented as already passed unless explicitly marked in DEVELOPMENT_REPORT.md.

## Android installation and UI
- [ ] Build using Gradle; check source/API compatibility, actual resource resolution, dependency resolution and lint.
- [ ] Install on Shashank's Android 14 phone and verify first-run permissions, network state and default assistant selection.
- [ ] Check portrait/landscape, dark interface, font sizing, memory and skill tabs, typing and voice interaction.
- [ ] Use a UK English male TTS voice installed on device; hear preview. Compare naturalness and latency subjectively. Test available Hindi/Hinglish and additional language models, including opt-in Android language switching.
- [ ] Measure end-of-user-speech to first audio, median and 95th percentile, locally routed vs NVIDIA routes. No latency target has been verified.
- [ ] Test three follow-up conversation turns, stop, tap-to-interrupt, no stale cloud response, and microphone/audio playback arbitration.

## Wake and device control
- [ ] Package and verify official Vosk small English model. Check Hey Jarvis recognition, false positives, normal app use, screen off, battery optimization, lock screen, phone/radio calls, noisy room and service stop.
- [ ] Enable overlay and test rim without blocking touches. Ensure microphone notification stays visible.
- [ ] Try wake while locked: sensitive data and operations must not execute until unlock.
- [ ] Open actual installed apps using exact and ambiguous labels; check browser search and private browser behavior with/without supported private browser.
- [ ] Open camera preview without capturing, then take a real photo; check file in Pictures/JARVIS, permission denial, camera-in-use and rotation.
- [ ] Use a disposable test photo only: gallery selection, trash, cancel, permanent delete, hide/restore, copied-file failure recovery. Never test destructive operations on real important files.
- [ ] Use a disposable installed app: request uninstall, cancel at both confirmations, then system confirmation if intended.
- [ ] Call a consenting test contact: number resolution, duplicate names, confirm/cancel, direct call denial fallback. Test on/off/toggle speaker in the device's actual dialer and verify hardware route; some dialers do not expose a unique actionable control.
- [ ] Enable Accessibility service: read screen text only on request, trigger exact labeled button only after confirmation, validate system screen refusal, verify home/back. Test the error explanation flow with a harmless screen and confirm before AI sharing.
- [ ] Enable notification listener and read titles on request. Verify no background persistence; check refusal on lock screen.

## Spoken alarms
- [ ] Grant precise alarm permission. Schedule a one-minute alarm/timer, lock screen, verify spoken English message instead of normal ringtone, alarm volume, TTS failure notification, dismiss and repeated playback.
- [ ] Test exact-alarm denial, cancellation, reboot before scheduled time, time change, Do Not Disturb and OEM battery optimization.
- [ ] Schedule daily briefing and check reschedule, cancel by ID. Confirm no duplicate reminders across devices (alarms are intentionally local).

## Real Supabase + NVIDIA
- [x] Deploy the migration and function in the verified, initially empty Mobile Jarvis project; confirm RLS and active deployment. (See DEVELOPMENT_REPORT.md.)
- [x] Create the private Auth account, verify its UUID and enroll it in the private allowlist; set the NVIDIA secret.
- [x] Live authenticated memory CRUD and one real reply passed through HTTPS; test data/session removed.
- [ ] Sign in as owner on Android and verify first-launch login gate, encrypted session restore, app restart, logout, invalid or revoked session recovery and offline startup after prior login. Explicit save, recall, update, forget, approved skills, sign-out, restart, offline queue, reconnect and reinstall synchronization.
- [ ] Create a second disposable account; test RLS: no access to another user's rows by select, insert, update, delete or matching vector RPC.
- [ ] Copy guest data manually after sign-in; verify no implicit upload.
- [ ] Test revoked/expired sign-in, quota 12/minute, provider rate limits, invalid provider key, unsupported model, malformed model output, long request, timeouts and cancellation.
- [ ] Connect active Nemotron model; test multilingual chat, safe plan proposal, reference memory opt-in, skill definition and repeated use. Verify no model-generated persistent memory without explicit instruction.
- [ ] Optional embedding model: verify 1024 dimensions, new/update indexing and semantic retrieval. Verify behavior with embedding endpoint absent.
- [ ] Confirm logs and UI do not leak access token, NVIDIA key or Supabase elevated key.

## Browser companion
- [ ] Open in an actual desktop/mobile browser, test layout, TTS, microphone permissions, local guest memory persistence and delete, timer, approved web skills, account sign-in and API integration.
- [ ] Verify native plans are not presented as executed by the browser.

## Realtime v0.5 acceptance
- [ ] Validate user-selected default assistant role and system invocation gesture.
- [ ] Log end-of-speech callback to first TTS callback, plus actual acoustic latency separately for 20+ local and cloud turns (median, p95). Target warm local onset <=1 second; cloud benchmark is text-only.
- [ ] Interrupt during streaming/speech; verify old audio and network request stop, no late replies/actions, and new complete utterance is recognized. Test echo at different volume, near-echo rejection, explicit keyword fallback and multiple turns.
- [ ] Verify selected original British male-style voice and language switching using device-installed TTS voices.
