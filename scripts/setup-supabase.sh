#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

: "${SUPABASE_PROJECT_REF:?Set SUPABASE_PROJECT_REF}"
: "${SUPABASE_ACCESS_TOKEN:?Set SUPABASE_ACCESS_TOKEN}"

command -v supabase >/dev/null || { echo "Supabase CLI is required." >&2; exit 1; }

supabase link --project-ref "$SUPABASE_PROJECT_REF"
supabase db push
supabase functions deploy create-school --no-verify-jwt=false
supabase functions deploy payment-webhook --no-verify-jwt

echo "Supabase schema and Edge Functions deployed. Configure function secrets separately."
