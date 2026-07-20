#!/usr/bin/env python3
"""Create a local .env.development.local with random development-only secrets."""
from pathlib import Path
import secrets

root = Path(__file__).resolve().parents[1]
out = root / ".env.development.local"
if out.exists():
    raise SystemExit(f"Refusing to overwrite {out}")

random = lambda n=48: secrets.token_urlsafe(n)
content = f"""# Generated locally. This file is ignored by Git.
THEOS_ENV=development
JWT_SECRET={random(64)}
POSTGRES_PASSWORD={random()}
APP_DATABASE_PASSWORD={random()}
MINIO_ROOT_PASSWORD={random()}
STRIPE_WEBHOOK_SECRET={random()}
BANK_TRANSFER_WEBHOOK_SECRET={random()}
"""
out.write_text(content, encoding="utf-8")
print(f"Created {out}")
