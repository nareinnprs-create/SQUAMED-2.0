#!/usr/bin/env bash
# Starts PostgreSQL, starts the API, then seeds the demo hospital through the API exactly as a
# developer would. The container disk is ephemeral: every start rebuilds a clean, seeded demo.
set -euo pipefail

PGBIN="$(ls -d /usr/lib/postgresql/*/bin | head -1)"
PGDATA=/var/lib/postgresql/data
mkdir -p "$PGDATA" /var/run/postgresql
chown -R postgres:postgres "$PGDATA" /var/run/postgresql

if [ ! -s "$PGDATA/PG_VERSION" ]; then
  su postgres -c "$PGBIN/initdb -D $PGDATA --auth-local=trust --auth-host=scram-sha-256" >/dev/null
fi

su postgres -c "$PGBIN/pg_ctl -D $PGDATA -o '-p 5432 -c listen_addresses=127.0.0.1' -w start" >/dev/null

if ! su postgres -c "$PGBIN/psql -tAc \"SELECT 1 FROM pg_roles WHERE rolname='squamed'\"" | grep -q 1; then
  su postgres -c "$PGBIN/psql -c \"CREATE ROLE squamed LOGIN SUPERUSER PASSWORD 'squamed'\""
fi
if ! su postgres -c "$PGBIN/psql -tAc \"SELECT 1 FROM pg_database WHERE datname='squamed'\"" | grep -q 1; then
  su postgres -c "$PGBIN/createdb -O squamed squamed"
fi

export DB_URL='jdbc:postgresql://127.0.0.1:5432/squamed'
export DB_USERNAME=squamed
export DB_PASSWORD=squamed
export SPRING_PROFILES_ACTIVE=dev
export SQUAMED_CORS_ALLOWED_ORIGINS='https://squamed-2.opraiz.com,https://www.squamed-2.opraiz.com,http://localhost:3000'

java -jar /app/app.jar &
APP_PID=$!

# Wait for the API before seeding; the port is open before Flyway finishes, so probe a read.
for _ in $(seq 1 300); do
  if curl -sf http://127.0.0.1:8080/api-docs >/dev/null 2>&1; then
    break
  fi
  sleep 2
done

pwsh -NoProfile -File /app/scripts/seed-demo-users.ps1 -Base http://127.0.0.1:8080 || true
pwsh -NoProfile -File /app/scripts/seed-demo-data.ps1 -Base http://127.0.0.1:8080 || true

wait "$APP_PID"
