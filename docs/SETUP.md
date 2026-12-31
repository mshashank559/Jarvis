# JARVIS — activation and testing guide
31 December 2026 | Cloud and login source release 0.5

## Already completed
- Mobile Jarvis Supabase project verified; URL and publishable key prefilled.
- Database migration and RLS deployed. Owner account verified and enrolled.
- NVIDIA_API_KEY secret set directly by the owner; gateway ACTIVE (version 4).
- Live tests: Auth and owner access, gateway configuration, memory create/read/update/delete, real Nemotron text response (HTTP 200; 5.2 seconds in one text request), temporary session logout. Test data removed.
- Authenticated live text streaming is now working; see VOICE_PERFORMANCE.md. No additional mandatory API key is required for the present text reasoning/memory system. Android uses available on-device speech services. Optional embeddings need a compatible model configuration if enabled.

## Sign in
After building/installing the native app, first launch displays the dedicated JARVIS login screen. Enter your account email and password. The owner is validated before storing an encrypted local session. On relaunch, a valid saved session opens the assistant directly. Revoked refresh sessions require login again. Logout clears local session and attempts to revoke that server session. These native flows are implemented in source but not handset-tested.
 
For a browser test, open JARVIS_Command_Console.html in a compatible browser, choose Settings and enter the account email/password. Press Test AI. The console session is temporary; browser audio and native phone actions are limited.

## Security
Rotate the password, NVIDIA key and elevated Supabase key if previously exposed in chat. Do not paste replacement secret keys or passwords into chat or source. If the exposed JWT value is a signing secret, follow the appropriate Supabase signing key rotation/migration, accounting for session impact. The application only needs the public Supabase key; the private NVIDIA key remains on the Edge Function.
 
## Developer references
- Project endpoint: https://dxoriiiyohtdloqsxkfe.supabase.co
- Live gateway: https://dxoriiiyohtdloqsxkfe.supabase.co/functions/v1/jarvis
- Do not reapply the existing migration 20261231075801_jarvis_personal_cloud.
- Auth users: https://supabase.com/dashboard/project/dxoriiiyohtdloqsxkfe/auth/users
- Edge secrets: https://supabase.com/dashboard/project/dxoriiiyohtdloqsxkfe/functions/secrets
- Selected model: nvidia/nemotron-3-ultra-550b-a55b.
- Optional NVIDIA_EMBED_MODEL must support 1024-dimensional vectors; text memory works without it.
- Android build remains deferred: JDK 17, Gradle 8.9 and SDK 35 required; prepare official Vosk asset with scripts/prepare_wake_model.py and execute DEVICE_ACCEPTANCE.md.
 
Official references: https://supabase.com/docs/guides/functions/secrets and https://supabase.com/docs/guides/security/rotate-leaked-api-keys
