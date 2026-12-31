# JARVIS v0.5 — realtime voice architecture and validation
31 December 2026

## Scope
Native Android source, not a web assistant. A dedicated owner login, Android assistant-role request (ACTION_ASSIST), user-started microphone foreground service, local Vosk wake word, screen rim and Android phone controls form the existing app. Android 14 background-start restrictions and OEM power management apply; this cannot have all system-app privileges.

## Implemented changes
- Local intent router and actual local greetings, simple acknowledgments, device time and date: no provider round trip for these utterances. A 1-second end-of-speech-to-first-audio target must be measured on the user's phone; no fake acknowledgement used to claim answer completion.
- On-device speech recognition preferred when available, with a one-time default-recognizer fallback for missing language support; short endpoint hints (450/250 ms) are requests to the recognition engine, not guarantees. No action is executed from partial recognition.
- Authenticated Nemotron chat_stream endpoint, provider SSE to text-only NDJSON relay, reasoning content excluded, existing owner gate and quota preserved. Plain conversation gets streaming; ambiguous action requests still receive a complete validated plan and confirmation. Optional NVIDIA_FAST_MODEL is disabled by default (primary Ultra remains selected).
- Native cancelable HTTP stream, first natural phrase boundary (start after punctuation or a bounded word boundary), prewarmed TTS engine and queued speech phrases. Interrupt cancels the stream and TTS queue; generation/epoch guards prevent stale speech and action execution.
- Vosk + VOICE_COMMUNICATION capture during active speech, hardware AcousticEchoCanceler and NoiseSuppressor where available, text echo guard, and end-of-utterance dispatch. Open-vocabulary capture is limited to English with AEC enabled; explicit interruption phrases (e.g. Hey Jarvis, wait) switch to normal recognition on other languages/devices. Tap Speak is a reliable intentional fallback. Device calls, lock screen and microphone/foreground-service limits apply. Echo rejection, first-word retention and actual audio cancellation timing need handset validation.
- Select installed high-quality local TTS voice; default locale is en-GB, pitch 0.95 and rate 1.03. Online installed voice is optional, can add latency. Android TTS gender/quality differs by engine; an original British-style male voice needs user preview/selection. No exact film-character or ChatGPT voice clone, neural voice quality or all-language guarantee.
- In-app last voice onset metric measures Android end-of-speech callback to first TTS onStart callback (not physical first speaker sound, and not always available).

## Real live gateway benchmarks
An identical benign prompt (two sentences explaining why the sky looks blue), no memory context, authenticated owner; time from HTTP call to first nonempty text, first estimated speakable phrase, and final done. No Android microphone or TTS involved. Samples are a small noncontrolled cloud benchmark, not a production SLA.

| Route | First text | First phrase | Full response |
|---|---:|---:|---:|
| Ultra stream sample 1 | 3.427 s | 3.468 s | 3.728 s |
| Ultra stream sample 2 | 4.026 s | 4.204 s | 4.360 s |
| Final default stream (gateway version 4) | 4.309 s | 4.347 s | 4.478 s |

Earlier nonstreaming, different prompt: 5.2 s complete text (not a controlled comparison). Smaller Nemotron Nano 30B route produced HTTP 502 twice and was removed from default routing; no claim of faster-model availability. Final gateway ACTIVE v4 returned HTTP 200 with done=true and confirmed Ultra route. Unauthorized request HTTP 401; temporary test sessions signed out HTTP 204. No secret key or test password included in source.

The current cloud provider/route did not achieve 1-second first text, so ChatGPT-like 1-second general voice performance is not verified. A true speech-native full-duplex realtime endpoint or lower-latency verified inference service would be the next performance experiment; do not replace the working provider or add paid APIs without owner approval.

## Device acceptance targets (not measured)
- Local commands: end of utterance to first audible response target <=1 second when the model/engine are warm. Measure 20+ trials over Wi-Fi, cellular and offline: median/p95, cold/warm, accuracy. 
- Freeform chat: first-token and first-audio timing separately; record median/p95 with cloud streaming, test bilingual Hindi/English. Confirm no fake filler.
- Interruption: stop playback within 250 ms from reliable user speech detection target, then preserve full new utterance; test quiet room, speaker volume, TV/noise, headphones, repeated interruption, confirmation cancellation, no echo/self-trigger. Compare keyword fallback on devices without AEC and other languages.
- Wake: test role selection, assistant gesture, persistent notification, screen off, OEM battery rules, lock state and calls. No unattended microphone restart after OS termination guaranteed.
- Voice: compare installed UK English male voices for clarity, naturalness, Hindi/Hinglish pronunciation and latency; verify preview, voice settings, alarms and speech queue drain.
- APK build/toolchain and handset testing pending. Available workspace has no javac, Android SDK, adb or Gradle. CI workflow included but not run.

## Source QA
36 Node gateway/policy tests, 19 mocked web logic checks, and 122 static source checks passed (177 checks). Java helper tests supplied, not executed because javac is unavailable. No native compilation or real audio tests performed.

## Official documentation
- NVIDIA streaming: https://docs.api.nvidia.com/nim/reference/nvidia-nemotron-3-ultra-550b-a55b-infer
- Android SpeechRecognizer: https://developer.android.com/reference/android/speech/SpeechRecognizer
- Android AcousticEchoCanceler: https://developer.android.com/reference/android/media/audiofx/AcousticEchoCanceler
- Android foreground microphone constraints: https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start
- Assistant role eligibility: https://developer.android.com/reference/androidx/core/role/RoleManagerCompat
