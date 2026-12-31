# JARVIS — Source development report
**31 December 2026 | Prepared for Shashank Mishra | Integration source release 0.5**

## Delivery status

The original six-file ZIP was recovered and expanded into a multi-module Android project, an authenticated cloud gateway, a Supabase SQL migration, a fully coded browser companion and test/setup files. This is source implementation with a deployed cloud schema and Edge Function, not a certified end-to-end running installation. APK compilation was explicitly deferred by Shashank. The owner, NVIDIA secret, live Auth, memory CRUD and one real AI text response have been verified. Android UI and handset acceptance remain pending.

## Architecture

Wake microphone (Vosk locally) or Speak button → permission-aware short Android speech recognition → local command router → known action or authenticated Nemotron gateway → validated plan → explicit confirmation when required → native action handler → status and TTS response.

Explicit memories and approved workflows → account-scoped SQLite offline cache with queued mutations → Supabase Auth-protected PostgreSQL → optional pgvector retrieval. The NVIDIA key exists only in Edge Function secrets. The client uses a public Supabase key and an authenticated user access token (device session encrypted through Android Keystore).

## Feature implementation status

| Feature | Delivered source behavior | Remaining validation or limitation |
|---|---|---|
| Native app and primary assistant | Native login and dashboard screens; Android assist intent and role request; typed and voice commands | Native build, UI layout and assistant role availability unverified |
| Wake word and glowing screen rim | Microphone foreground service, Vosk wake grammar, non-interactive overlay, notification stop, three bounded follow-up turns | Official wake model must be prepared at build time; background/lock-screen/OEM behavior untested |
| Voice and multilingual | Warm phrase-queued TTS, installed UK voice selector, voice preview, Android STT locale, optional Android 14 language switching, AEC-aware English barge-in and keyword fallback | Exact movie voice, universal language support and human-level latency are not delivered or guaranteed; native streaming speech and interruption are implemented but not handset-tested |
| App/browser control | Installed-app resolution, search, settings navigation | Phone package visibility and background launches vary; notification fallback; private mode prefers supported installed private browser |
| Camera | CameraX preview and explicit capture to MediaStore | Real camera, permission and lifecycle test required |
| Gallery | Select exact photo, Android trash, separately confirmed permanent delete, private vault copy/restore | Android user confirmation required; vault is local app-private storage, original in trash remains recoverable when hiding |
| Calls and speaker | Contact lookup, dial/direct call path with confirmation, speaker control on exposed dialer UI | OEM call screen and route control variable; no custom default dialer or privileged telephony implementation |
| Uninstall | Android uninstall confirmation intent after user approval | System may reject protected apps |
| System controls | Settings, home/back, accessible screen read, exact-label tap, notification-title reader | No unrestricted privilege; no OCR or protected-screen bypass; actions depend on visible controls |
| Spoken alarms | Exact-alarm scheduler, TTS voice message, timer, dismiss, daily spoken briefing, restoration of future alarms | Android alarm permission, TTS engine, volume and OEM test needed; no guaranteed audio under all device conditions |
| Long-term memory | Explicit save/recall/update/forget, account-isolated SQLite, cloud CRUD/sync, offline queue, sign-in and guest copy | Supabase schema/RLS verified; actual HTTP memory create/read/update/delete passed. Android offline sync and restore still require device testing. Local cached content is app-private SQLite, not separately encrypted |
| First-run login | Dedicated native account-only sign-in, prefilled public config, owner check before session persistence, encrypted session restore, explicit local-scope server logout | Added in source; not compiled or tested on a handset. Browser companion session is ephemeral |
| Semantic memory | pgvector(1024), vector matching RPC, optional NVIDIA embedding gateway | Compatible model access/config not yet supplied; text recall works without embedding |
| Nemotron | Authenticated HTTPS backend; server key only; model config; per-user quota; model plan validator, conversation context, error handling | Gateway ACTIVE; authenticated real Nemotron text response succeeded in 5.2 seconds (one observation, not voice latency). Multilingual, action plans and sustained latency remain untested live |
| Skill learning | Explicit user-defined and AI-proposed workflows, closed safe action registry, review before save, step-by-step run; optional suggestion to save a plan after owner confirmation | It learns reusable workflows over existing tools, not new executable code, permissions or model weights; full automated success verification not implemented |
| Proactive/emotional support | Scheduled daily briefing, on-demand local/AI recommendations, prompt instructing tentative tone-aware responses, screen-error explanation when requested | Not passive emotion sensing, camera observation, physiological inference, automatic habit profiling or guaranteed predictive intelligence |
| Browser console | Responsive standalone HTML with actual browser text workflow, local memory, editing, timer/skills, voice preview and optional cloud requests | Cannot operate Android or keep reliable background alarms; visual rendering and live browser E2E unavailable here |

## Testing actually performed

| Check | Result |
|---|---|
| AI gateway and workflow validation, Node test suite | **36 passed**. Auth gate, unauthorized owner, malformed plan, destructive skill denial, provider error, rate limit, memory opt-in, embedding dimension and active model config. Mocked HTTP; no real credentials or API calls. |
| Browser console logic | **19 passed** using actual page JS in a mocked DOM/network. Memory save/recall, skill creation, plan denial, timer, login response and cloud read logic. No real browser or microphone. |
| Source structural QA | **122 passed**: source delimiters, manifest targets, XML parse, Java/server action registry matching, sensitive guards, RLS statement presence, browser element IDs, private-key pattern scan. These are not Java compilation or database tests. |
| Vosk preparation helper | Synthetic archive extraction passed. Real acoustic model has not been downloaded or verified. |
| JS syntax and script checks | Node JS syntax check, Python script compilation and deployment shell syntax check passed. |
| Native Java parser test | Test supplied, not run: the available Java runtime lacks javac. |
| Full browser E2E | Test supplied and launch attempted. Chromium wrapper exists but actual browser binary is absent. Screenshots/visual verification were not possible. |
| Android build / APK / phone tests | Not performed, per requested APK deferral and unavailable Android SDK/build toolchain. |
| Live Supabase SQL, RLS and NVIDIA | Schema/RLS verified. Live owner auth and RPC HTTP 200; gateway status configured; real memory CRUD passed and test row removed; real NVIDIA reply HTTP 200 in 5.2 seconds; logout HTTP 204; follow-up SQL confirmed 0 sessions and 0 memory rows. |

## Deliberate technical choices

- Java native Android UI and direct SQLiteOpenHelper rather than the previously discussed Kotlin/Jetpack Compose and Room. This source was designed for the owner's Android 14 device (API 33 minimum).
- Vosk is used for local wake detection, device recognition/TTS for active speech, and a configurable NVIDIA NIM endpoint for reasoning. There is no paid voice API dependency or actor voice clone.
- Exact/irreversible operations visibly require confirmation, and Android can require an additional system prompt. The assistant does not bypass system authentication or change permissions autonomously.
- Cloud memories are limited to explicit saves. Guest data remains separate until deliberately copied. Notifications and screen data are read on request, not continuously collected.
- Schema and Edge Function were deployed in the confirmed existing Mobile Jarvis project; no additional project, subscription or paid service was created. The owner set the NVIDIA secret directly in Supabase; no private API key was stored in source code.

## Completion criteria still outstanding
Include and validate the wake audio model, compile the native source, and run DEVICE_ACCEPTANCE.md on Shashank's phone. Additional end-to-end app, RLS isolation, action-plan, multilingual speech, and performance testing remain. These are required before calling the entire system ready for daily use.

## Credentials
See SETUP.md for exact checklist and safe locations. Public project configuration and the selected model are already filled. Owner login creation, owner enrollment and NVIDIA_API_KEY setup have been completed. Rotate any credentials previously shared in chat before storing private data. No separate paid speech API key is required by the provided design.

## Live Supabase deployment record — 31 December 2026

| Item | Verified result |
|---|---|
| Project | Mobile Jarvis (project ref dxoriiiyohtdloqsxkfe), ACTIVE_HEALTHY |
| Preflight | No public tables, Edge Functions or Auth users before deployment; publishable key matched owner-provided key |
| Migration | 20261231075801 / jarvis_personal_cloud applied successfully |
| Data model | public.memories, public.skills, jarvis_private.allowed_users, jarvis_private.ai_usage |
| Vector extension | pgvector 0.8.2 |
| Database security | RLS enabled on all four tables; anon memory reads, skill writes and access/quota RPC execution denied; signed-in clients cannot read private allowlist or update quota; owner access and quota return false without an enrolled owner |
| Supabase checks | Security, performance and health coverage complete; zero warning-or-critical issues reported at check time |
| Edge Function | jarvis, ACTIVE, version 4 after stream upgrade; authenticated streaming endpoint confirmed owner and tested Ultra model |
| Public client settings | Project URL and publishable key prefilled in Android and browser console |
| NVIDIA model | nvidia/nemotron-3-ultra-550b-a55b; constrained planning uses non-thinking mode and validated output |
| Credentials | No NVIDIA secret stored in source, migration or client; verified owner and configured NVIDIA secret; test password used once for transient HTTPS sign-in, not saved in source |
| Native build | Not compiled or device-tested |

## Live activation validation (31 December 2026)

- Auth password login: HTTP 200; intended owner ID verified. Owner RPC: true. Gateway status: HTTP 200, configured=true and owner_enrolled=true.
- Memory API: create HTTP 201; read and update checked; delete completed. Test record was synthetic and removed. SQL rollback test also covered skill insert/read/delete.
- NVIDIA chat: HTTP 200, reply “Message received.”, 5.2 seconds elapsed from API call to response (single text-only sample). No saved memory or sensitive content sent.
- Sign-out: HTTP 204. Subsequent read-only database query: zero auth sessions, zero memories, zero skills, one enrolled owner, one recorded provider call.
- First-run Android login and explicit logout added after the live API test. Source checks only; no APK build, device rendering, wake/voice latency, or in-app session restore verification.

## v0.5 realtime voice upgrades — 31 December 2026

The live gateway is ACTIVE version 4; authenticated Ultra streaming succeeded in three real trials, first text 3.427–4.309 seconds, first speakable phrase 3.468–4.347 seconds, full response 3.728–4.478 seconds. The tested smaller-model route failed twice, so the primary Ultra model remains the default. 1-second voice latency is a target, not an achieved result. Android now contains a local fast reply path, warm phrase-queued TTS, streaming cancellation, echo-aware English barge-in with keyword fallback, assistant role request and voice onset instrumentation. Exact voice naturalness, multilingual interruption, APK build, and Android handset testing remain pending. See VOICE_PERFORMANCE.md for measured results, limitations and acceptance targets.
