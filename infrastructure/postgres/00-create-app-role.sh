#!/usr/bin/env sh
set -eu

APP_USER="${APP_DATABASE_USER:-theos_app}"
APP_PASSWORD="${APP_DATABASE_PASSWORD:-theos_app_dev_password}"

psql --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
  --set=app_user="$APP_USER" --set=app_password="$APP_PASSWORD" <<'SQL'
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L', :'app_user', :'app_password')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'app_user') \gexec
SELECT format('ALTER ROLE %I NOBYPASSRLS', :'app_user') \gexec
SQL
