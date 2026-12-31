#!/usr/bin/env bash
# Intended for a developer/authorized build environment, not a user who wants to code.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${SUPABASE_PROJECT_REF:?Set the project reference in the secure environment}"
: "${NVIDIA_API_KEY:?Set the existing NVIDIA key in a secure secret environment}"
: "${NVIDIA_MODEL:?Choose an active model available to the key}"
command -v supabase >/dev/null || { echo "Supabase CLI is required."; exit 1; }
# CLI must already be authenticated, or SUPABASE_ACCESS_TOKEN supplied securely.
supabase link --project-ref "$SUPABASE_PROJECT_REF"
supabase db push
umask 077
secret_file="$(mktemp)"
trap 'rm -f "$secret_file"' EXIT
printf 'NVIDIA_API_KEY=%s\nNVIDIA_MODEL=%s\n' "$NVIDIA_API_KEY" "$NVIDIA_MODEL" > "$secret_file"
if [[ -n "${NVIDIA_EMBED_MODEL:-}" ]]; then printf 'NVIDIA_EMBED_MODEL=%s\n' "$NVIDIA_EMBED_MODEL" >> "$secret_file"; fi
if [[ -n "${JARVIS_ALLOWED_USER_IDS:-}" ]]; then printf 'JARVIS_ALLOWED_USER_IDS=%s\n' "$JARVIS_ALLOWED_USER_IDS" >> "$secret_file"; fi
supabase secrets set --env-file "$secret_file"
supabase functions deploy jarvis --no-verify-jwt
echo "Deployment submitted. Verify authentication, RLS, quota, NVIDIA access and memory CRUD before use."
