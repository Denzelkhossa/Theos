#!/usr/bin/env bash
set -euo pipefail
CONFIG="${1:?Usage: scripts/build-white-label.sh path/to/school.json [Debug|Release]}"
BUILD_TYPE="${2:-Debug}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

read_json() {
  python - "$CONFIG" "$1" <<'PY'
import json,sys
with open(sys.argv[1], encoding='utf-8') as f: data=json.load(f)
value=data
for key in sys.argv[2].split('.'):
    value=value[key]
print(value)
PY
}

APP_NAME=$(read_json appName)
APP_ID=$(read_json applicationId)
TENANT=$(read_json tenantSlug)
PRIMARY=$(read_json primaryColor)
SECONDARY=$(read_json secondaryColor)
API=$(read_json apiBaseUrl)
SUPABASE_URL=$(read_json supabaseUrl)
SUPABASE_ANON=$(read_json supabaseAnonKey)

cd "$ROOT/android"
./gradlew "assembleCloud${BUILD_TYPE}" \
  -PTHEOS_APPLICATION_ID="$APP_ID" \
  -PTHEOS_APP_NAME="$APP_NAME" \
  -PTHEOS_TENANT_SLUG="$TENANT" \
  -PTHEOS_PRIMARY_COLOR="$PRIMARY" \
  -PTHEOS_SECONDARY_COLOR="$SECONDARY" \
  -PTHEOS_API_BASE_URL="$API" \
  -PTHEOS_SUPABASE_URL="$SUPABASE_URL" \
  -PTHEOS_SUPABASE_ANON_KEY="$SUPABASE_ANON"
