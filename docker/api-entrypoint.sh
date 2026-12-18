#!/usr/bin/env bash
# Starts PostgreSQL, starts the API, then seeds the demo hospital through the API exactly as a
# developer would. The container disk is ephemeral: every start rebuilds a clean, seeded demo.
set -euo pipefail
# Durability: boot restores the last R2 snapshot; the seed only runs when there is nothing to restore.

# Secrets arrive as runtime environment variables (Worker container.start({ env }) on Cloudflare,
# or `docker run --env-file` locally). No .env files are baked into the image.
# Durability: the container restores the last snapshot from R2 (through the Worker) and pushes a new
# one on a timer, so a restart no longer throws the hospital away. No token = ephemeral demo.
INTERNAL_URL=${SQUAMED_INTERNAL_URL:-https://api.squamed-2.opraiz.com}
INTERNAL_TOKEN=${SQUAMED_INTERNAL_TOKEN:-}
SNAPSHOT=/tmp/squamed-snapshot.dump
RESTORED=0
if [ -n "$INTERNAL_TOKEN" ]; then
  if curl -fsS --max-time 180 -H "x-squamed-internal: $INTERNAL_TOKEN" \
      "$INTERNAL_URL/internal/db/snapshot" -o "$SNAPSHOT" 2>/dev/null; then
    if [ "$(stat -c%s "$SNAPSHOT")" -gt 1024 ]; then RESTORED=1; fi
  fi
  echo "snapshot restore: $RESTORED"
fi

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

# A restored snapshot already holds the schema, the audit history and the demo hospital: Flyway then
# finds its history table and does nothing, and the seed is skipped.
if [ "$RESTORED" = 1 ]; then
  if su postgres -c "$PGBIN/pg_restore -d squamed --no-owner --no-privileges --clean --if-exists '$SNAPSHOT'"; then
    echo "restored the last snapshot"
  else
    echo "restore failed; falling back to a fresh demo" >&2
    RESTORED=0
  fi
fi

export DB_URL='jdbc:postgresql://127.0.0.1:5432/squamed'
export DB_USERNAME=squamed
export DB_PASSWORD=squamed
export SPRING_PROFILES_ACTIVE=dev
export CORS_ALLOWED_ORIGINS='https://squamed-2.opraiz.com,https://www.squamed-2.opraiz.com,http://localhost:3000'
export MANAGEMENT_OTLP_TRACING_EXPORT_ENABLED=false
# Only the health probe is exposed on the demo appliance; metrics/loggers/env stay off the public host.
export MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE=${MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE:-health}
# The demo image has no Kafka broker. The realtime leg is Redis, and the dispatcher now publishes
# there first; without this flag every event would also wait on a broker that is not there.
export EVENTS_KAFKA_ENABLED=false

# Realtime events ride Redis pub/sub; the listener refuses to start without it.
redis-server --port 6380 --bind 127.0.0.1 --save '' --appendonly no --daemonize yes
for _ in $(seq 1 30); do
  redis-cli -p 6380 ping >/dev/null 2>&1 && break
  sleep 1
done

# The app fails fast at startup when its object store is missing: photos, documents, lab reports
# and the audit store all talk S3. rclone serves that API from local disk.
rclone serve s3 /data/s3 --addr 127.0.0.1:9000 --auth-key squamed,squamed_dev_password >/var/log/s3.log 2>&1 &
for _ in $(seq 1 60); do
  # Any HTTP answer means the server is listening; unauthenticated S3 requests get 403.
  curl -s -o /dev/null http://127.0.0.1:9000/ && break
  sleep 1
done

# Audit WORM: the archive is posted to the Worker, which writes it into the object-lock R2 bucket.
# Without an internal token the export stays off (the local S3 server has no object lock).
if [ -n "$INTERNAL_TOKEN" ]; then
  java \
    -Duser.timezone=Asia/Kolkata \
    -Dsquamed.audit-worm.enabled=true \
    -Dsquamed.audit-worm.http-url="$INTERNAL_URL/internal/audit/archive" \
    -Dsquamed.audit-worm.http-token="$INTERNAL_TOKEN" \
    -jar /app/app.jar &
else
  java -Duser.timezone=Asia/Kolkata -Dsquamed.audit-worm.enabled=false -jar /app/app.jar &
fi
APP_PID=$!

# Wait for the API before seeding; the port is open before Flyway finishes, so probe a read.
ready=0
for _ in $(seq 1 300); do
  if curl -sf http://127.0.0.1:8080/api-docs >/dev/null 2>&1; then
    ready=1
    break
  fi
  # Fail fast on a startup crash instead of waiting the full ten minutes.
  if ! kill -0 "$APP_PID" 2>/dev/null; then
    echo "The API exited before it became ready" >&2
    exit 1
  fi
  sleep 2
done

if [ "$ready" = 1 ]; then
  # Generative assistant: the seeded model row is the one every persona points at. When a Workers AI
  # token is supplied at runtime, that row becomes a real model instead of the offline rules engine.
  # Runs on every boot (including restored snapshots) so a rotated token replaces the stored one.
  if [ -n "${CLOUDFLARE_AI_TOKEN:-}" ] && [ -n "${CLOUDFLARE_ACCOUNT_ID:-}" ]; then
    su postgres -c "$PGBIN/psql -d squamed -c \"UPDATE ai.model_config SET provider='OPENAI', name='Cloudflare Llama 3.3 70B', model_name='@cf/meta/llama-3.3-70b-instruct-fp8-fast', base_url='https://api.cloudflare.com/client/v4/accounts/$CLOUDFLARE_ACCOUNT_ID/ai/v1', api_key='$CLOUDFLARE_AI_TOKEN', temperature=0.3, max_tokens=700, updated_at=now() WHERE id='00000000-0000-0000-0000-00000000d001'\" >/dev/null" \
      && echo "AI model switched to Cloudflare Workers AI"
  fi

  # A restored snapshot is already seeded; re-running the seeds would duplicate nothing but waste
  # minutes on a cold start.
  if [ "$RESTORED" = 0 ]; then
  pwsh -NoProfile -File /app/scripts/seed-demo-users.ps1 -Base http://127.0.0.1:8080 || true
  pwsh -NoProfile -File /app/scripts/seed-demo-data.ps1 -Base http://127.0.0.1:8080 || true

  # Schedule H: a prescription carries the prescriber's council registration and qualification.
  cat > /tmp/schedule-h.sql <<'SQL'
UPDATE identity.user_profile p
SET registration_number = 'MH-12345', qualification = 'MBBS, MD (Internal Medicine)'
FROM identity."user" u
WHERE p.user_id = u.id AND u.email = 'doctor@demo.squamed.local' AND p.registration_number IS NULL;
SQL
  su postgres -c "$PGBIN/psql -d squamed -f /tmp/schedule-h.sql" >/dev/null || true
  fi

  # Durability: push a snapshot every five minutes and archive the audit trail on the same beat.
  if [ -n "$INTERNAL_TOKEN" ]; then
    (
      while sleep 300; do
        pg_dump_out=/tmp/squamed-pg.dump
        su postgres -c "$PGBIN/pg_dump -Fc squamed" >"$pg_dump_out" 2>/dev/null || continue
        curl -fsS --max-time 300 -X PUT -H "x-squamed-internal: $INTERNAL_TOKEN" \
          -H 'Content-Type: application/octet-stream' --data-binary "@$pg_dump_out" \
          "$INTERNAL_URL/internal/db/snapshot" >/dev/null 2>&1 || true
      done
    ) &
    (
      while sleep 600; do
        token=$(curl -fsS --max-time 60 -H 'Content-Type: application/json' \
          -d '{"username":"admin@squamed.local","password":"Admin@12345"}' \
          http://127.0.0.1:8080/api/v1/auth/login 2>/dev/null \
          | sed -n 's/.*"accessToken":"\([^"]*\)".*/\1/p')
        if [ -n "$token" ]; then
          curl -fsS --max-time 120 -X POST -H "Authorization: Bearer $token" \
            http://127.0.0.1:8080/api/v1/audit/export >/dev/null 2>&1 || true
        fi
      done
    ) &
  fi
fi

wait "$APP_PID"
