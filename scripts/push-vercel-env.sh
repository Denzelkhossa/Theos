#!/usr/bin/env bash
set -euo pipefail
FILE="${1:-.env.production.local}"
TARGET="${2:-production}"
[[ -f "$FILE" ]] || { echo "Missing $FILE" >&2; exit 1; }
command -v vercel >/dev/null || { echo "Vercel CLI is required." >&2; exit 1; }

while IFS='=' read -r key value; do
  [[ -z "$key" || "$key" =~ ^[[:space:]]*# ]] && continue
  value="${value%$'\r'}"
  printf '%s' "$value" | vercel env add "$key" "$TARGET" --force
  echo "Uploaded $key to $TARGET"
done < "$FILE"
