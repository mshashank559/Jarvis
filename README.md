# JARVIS — Personal Android AI assistant
**Source integration release 0.5 | 31 December 2026 | Prepared for Shashank Mishra**

This is a native Android source project, authenticated AI gateway, Supabase migration, offline data layer, and standalone browser companion. It replaces the six-file initial version with a substantially expanded implementation. Cloud schema and the JARVIS Edge Function have now been deployed to the verified personal Mobile Jarvis Supabase project. It is **not** an APK or fully verified Android installation. Owner account, server secret, live Auth/owner RPC, real memory CRUD, and NVIDIA text response have been verified. The native first-launch login screen and encrypted session restoration are implemented; Android installation and device tests remain outstanding.

## Realtime voice upgrade (0.5)

- Simple conversation streams text from the live, authenticated Nemotron gateway. Phone responses start on buffered phrases rather than waiting for the complete answer. Known commands and short greetings/time replies run locally.
- The app can request Android’s assistant role. Wake standby is a visible microphone foreground service, not privileged system hotword access. Echo-aware English barge-in uses the offline Vosk model and device AEC where available; explicit interruption keywords are the fallback. Tap Speak also cancels a prior response.
- TTS engine stays warm; higher quality installed local voices are preferred, with user voice selection and an opt-in network voice setting. Exact voice quality, wake, barge-in and latency require handset testing.
- Live gateway first text: 3.427, 4.026 and 4.309 seconds in three short Ultra requests. No 1-second end-to-end claim. See docs/VOICE_PERFORMANCE.md.

## Project components

- Android 13+: native voice-command interface, microphone foreground service, offline Vosk wake-word engine, screen-rim overlay, phone-action engine, protected gallery/vault, real CameraX capture, local spoken alarms and daily briefings, explicitly saved memory, cloud sync, and validated workflow execution.
- Supabase: owner-scoped PostgreSQL tables, pgvector retrieval, per-user rate limits, and an authenticated NVIDIA/Nemotron gateway with a closed action registry.
- Browser companion (web/index.html): standalone responsive interface, browser speech where supported, local memory and timers, editable approved skills, and optional authenticated cloud integration. Native device actions are plans only here.
- Setup scripts, manual Android build workflow, source tests, and device acceptance checklist.

## Start without an APK
Open web/index.html in a compatible browser. Try:
- Remember my meeting is on Friday
- Recall meeting
- Set timer for 10 seconds (keep page open)
- Learn skill Focus: recall; timer 5 minutes
- Cancel timer

Browser access to microphone/TTS varies by browser and context. No background phone control, lock-screen alarm, or native photo/call automation occurs in the web page. Cloud AI gateway is deployed and public client settings are prefilled; the verified owner account and NVIDIA secret are active. Browser sign-in still needs to be tested on the user’s browser.

## Native commands (after build and permissions)

| Example | Intended native behavior |
|---|---|
| Hey Jarvis | Offline wake detection and glowing rim; short conversation session |
| Open WhatsApp / search weather | Launch matching app or browser |
| Open camera / take photo | Preview / automatic foreground CameraX capture |
| Delete photo IMG_123 | Review target and use Android trash |
| Permanently delete photo IMG_123 | Explicit user + Android confirmation |
| Hide photo latest / open vault | Private copy followed by approved trash action; restore available |
| Call Saqib | Resolve exact contact or number, ask confirmation, call/dial |
| Speaker on / speaker toggle | Control only a visible supported call-screen element; verify route |
| Open private browser | Prefer installed Firefox Focus/Klar; otherwise ask to open browser manually |
| Uninstall app_name | Confirm and invoke Android system screen |
| Alarm 10 am / timer 2 minutes | Schedule spoken alarm or timer |
| Set daily briefing at 10:00 | Recurring spoken local briefing |
| List alarms / cancel alarm ID | Show or cancel scheduled alarms |
| Remember this… / recall … / forget … | Explicit account-scoped memory CRUD |
| Update memory old text => new text | Confirm change |
| Read screen / explain this error | Read accessible text on demand; confirm sharing with AI for explanation |
| Read notifications | Read active notification titles from enabled Android listener |
| Learn skill Morning: open Calendar; search weather | Validate and approve a reusable workflow |
| Run skill Morning | Confirm and execute steps in order |
| Stop | Cancel pending conversational action; continuous wake mode remains armed if enabled |

## Implementation decisions
Native Java 17 + Android Activity UI and SQLiteOpenHelper were selected instead of the earlier proposed Kotlin/Compose + Room. This avoids reliance on generated database code. It still uses the Android system, CameraX, Vosk and Supabase, not a web-only substitute. Android 13 (API 33) minimum, compile SDK 35, target SDK 34. The native build has not run in this environment.

The selected model is nvidia/nemotron-3-ultra-550b-a55b; constrained plans disable thinking for lower latency and are validated. NVIDIA is not accessed directly from the client. The Supabase Edge Function holds the key and active model ID. An optional 1024-dimensional embedding model is configurable; the database uses explicit memory only. Local guest memory is separate from cloud accounts, with an explicit copy option. Android alarms and vault files are device-local; cloud memory/skills are synced. No third-party paid TTS API has been introduced.

## Files
- docs/DEVELOPMENT_REPORT.md: delivered functionality, limitations and test results.
- docs/SETUP.md: simple credential checklist plus authorized deployment procedure.
- docs/DEVICE_ACCEPTANCE.md: real phone and cloud verification checklist.
- scripts/test_source.sh: source checks; Java and real-browser tests run when tooling exists.
- scripts/prepare_wake_model.py: official Vosk model asset preparation (not bundled).
- scripts/deploy_supabase.sh: authorized cloud deployment.
- .github/workflows/android-build.yml: manual CI build option; not run.

## No secrets
No private credentials, account passwords, model downloads, APKs or private voice recordings are included. The public project URL and publishable key are preconfigured and protected by owner-scoped RLS. Configure private keys in server secrets. Do not put an NVIDIA secret or Supabase elevated key in the APK or web console.
