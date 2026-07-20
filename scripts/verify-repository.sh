#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

forbidden=$(find . -type f \
  \( -name '.env' -o -name '.env.local' -o -name '*.jks' -o -name '*.keystore' -o -name '*.p12' -o -name '*.pem' -o -name '*.apk' -o -name '*.aab' \) \
  -not -path './.git/*' -print)
if [[ -n "$forbidden" ]]; then
  echo "Forbidden files found:" >&2
  echo "$forbidden" >&2
  exit 1
fi

if grep -RInE --exclude-dir=.git --exclude='*.example' --exclude='README.md' \
  '(sk_live_[A-Za-z0-9]+|service_role[^A-Za-z0-9]+eyJ|BEGIN (RSA|EC|OPENSSH) PRIVATE KEY)' .; then
  echo "Possible production secret detected." >&2
  exit 1
fi

python - <<'PY'
from pathlib import Path
import json
for path in Path('.').rglob('*.json'):
    if any(part in {'.git', 'node_modules', '.next', 'build'} for part in path.parts):
        continue
    json.loads(path.read_text(encoding='utf-8'))
print('JSON validation passed.')
PY

find scripts -type f \( -name '*.sh' -o -name '*.py' -o -name '*.mjs' \) -maxdepth 2 -print >/dev/null
echo "Repository verification passed."
