import { DurableObject } from 'cloudflare:workers';

const WARM_TIMEOUT_MS = 300_000;
const IDLE_KEEPALIVE_MS = 3 * 60 * 60 * 1000;
const ALLOWED_ORIGINS = [
  'https://squamed-2.opraiz.com',
  'https://www.squamed-2.opraiz.com',
  'http://localhost:3000',
];

interface Env {
  SQUAMED_API: DurableObjectNamespace;
  // Cloudflare-native durability: the container's Postgres is snapshotted here and restored on boot.
  DB_SNAPSHOTS: R2Bucket;
  // The audit archive: append-only JSONL, one object per day, hash recorded in metadata.
  AUDIT_WORM: R2Bucket;
  // Shared secret between the container and this Worker; the container sends it on every internal call.
  INTERNAL_TOKEN: string;
  // Optional runtime secrets passed into the container at start; never baked into the image.
  CLOUDFLARE_AI_TOKEN?: string;
  CLOUDFLARE_ACCOUNT_ID?: string;
  SQUAMED_INTERNAL_URL?: string;
  // Optional webhook for cron health alerts (Slack/Teams/generic JSON POST).
  ALERT_WEBHOOK_URL?: string;
}

const SNAPSHOT_KEY = 'db/latest.dump';
const PREVIOUS_SNAPSHOT_KEY = 'db/previous.dump';
const AUDIT_PREFIX = 'audit/';
const SNAPSHOT_STALE_MINUTES = 30;

interface SnapshotInfo {
  key: string;
  bytes: number;
  uploaded: string;
  sha256: string | null;
}

async function snapshotInfo(bucket: R2Bucket, key: string): Promise<SnapshotInfo | null> {
  const head = await bucket.head(key);
  if (!head) return null;
  return {
    key,
    bytes: head.size,
    uploaded: head.uploaded.toISOString(),
    sha256: head.customMetadata?.sha256 ?? null,
  };
}

async function deleteAllObjects(bucket: R2Bucket): Promise<string[]> {
  const deleted: string[] = [];
  let cursor: string | undefined;
  do {
    const listing = await bucket.list({ cursor, limit: 1000 });
    const keys = listing.objects.map((object) => object.key);
    if (keys.length > 0) await bucket.delete(keys);
    deleted.push(...keys);
    cursor = listing.truncated ? listing.cursor : undefined;
  } while (cursor);
  return deleted;
}

// Actuator stays private behind the Worker: only health probes are public. Metrics, loggers and
// env endpoints expose internals and must never be reachable on the public API hostname.
function isPublicActuatorPath(pathname: string): boolean {
  return pathname === '/actuator/health' || pathname.startsWith('/actuator/health/');
}

// Preflight must not wait for a cold container: a browser gives up long before the API is up, and
// its error ("no Access-Control-Allow-Origin") hides the real cause.
function corsHeaders(request: Request): Record<string, string> {
  const origin = request.headers.get('Origin') ?? '';
  if (!ALLOWED_ORIGINS.includes(origin)) return {};
  return {
    'Access-Control-Allow-Origin': origin,
    'Access-Control-Allow-Methods': 'GET,POST,PUT,PATCH,DELETE,OPTIONS',
    'Access-Control-Allow-Headers': request.headers.get('Access-Control-Request-Headers') ?? 'authorization,content-type',
    'Access-Control-Allow-Credentials': 'true',
    'Access-Control-Max-Age': '3600',
    Vary: 'Origin',
  };
}

async function sha256Hex(bytes: ArrayBuffer): Promise<string> {
  const digest = await crypto.subtle.digest('SHA-256', bytes);
  return [...new Uint8Array(digest)].map((b) => b.toString(16).padStart(2, '0')).join('');
}

/**
 * Internal storage routes. They never touch the container: the container calls them at boot (restore)
 * and on a timer (snapshot, audit archive), so a cold start can recover before the app exists.
 * Every call carries the shared token; anything else is answered 404 so the surface stays invisible.
 */
async function internal(
  request: Request,
  env: Env,
  url: URL,
): Promise<Response | null> {
  if (!url.pathname.startsWith('/internal/')) return null;
  if (!env.INTERNAL_TOKEN || request.headers.get('x-squamed-internal') !== env.INTERNAL_TOKEN) {
    return new Response('Not found', { status: 404 });
  }

  if (url.pathname === '/internal/db/reset' && request.method === 'POST') {
    let stopped = false;
    try {
      const stub = env.SQUAMED_API.get(env.SQUAMED_API.idFromName('api'));
      const response = await stub.fetch('https://container.internal/__container/restart', {
        method: 'POST',
        headers: { 'x-squamed-internal': env.INTERNAL_TOKEN ?? '' },
      });
      stopped = response.ok;
    } catch (error) {
      console.log(JSON.stringify({ event: 'internal.db.reset.stop_failed', error: String(error) }));
    }
    // Stop before deleting so the snapshot loop cannot recreate the dump after the wipe.
    const deleted = await deleteAllObjects(env.DB_SNAPSHOTS);
    const at = new Date().toISOString();
    console.log(JSON.stringify({ event: 'internal.db.reset', deleted: deleted.length, at, stopped }));
    return Response.json({ ok: true, deleted, count: deleted.length, at, stopped });
  }

  if (url.pathname === '/internal/health' && request.method === 'GET') {
    const [latest, previous] = await Promise.all([
      snapshotInfo(env.DB_SNAPSHOTS, SNAPSHOT_KEY),
      snapshotInfo(env.DB_SNAPSHOTS, PREVIOUS_SNAPSHOT_KEY),
    ]);
    const auditList = await env.AUDIT_WORM.list({ prefix: AUDIT_PREFIX, limit: 1000 });
    let auditBytes = 0;
    let latestAudit: { key: string; uploaded: string; bytes: number } | null = null;
    for (const object of auditList.objects) {
      auditBytes += object.size;
      const uploaded = object.uploaded.toISOString();
      if (!latestAudit || object.uploaded.getTime() > Date.parse(latestAudit.uploaded)) {
        latestAudit = { key: object.key, uploaded, bytes: object.size };
      }
    }
    return Response.json({
      ok: true,
      timestamp: new Date().toISOString(),
      snapshot: {
        present: Boolean(latest),
        bytes: latest?.bytes ?? 0,
        uploaded: latest?.uploaded ?? null,
        sha256: latest?.sha256 ?? null,
        previous,
      },
      audit: {
        objects: auditList.objects.length,
        bytes: auditBytes,
        latest: latestAudit,
        truncated: auditList.truncated,
      },
    });
  }

  if (url.pathname === '/internal/db/snapshot' && request.method === 'GET') {
    const key = url.searchParams.get('which') === 'previous' ? PREVIOUS_SNAPSHOT_KEY : SNAPSHOT_KEY;
    const object = await env.DB_SNAPSHOTS.get(key);
    if (!object) return new Response('no snapshot', { status: 404 });
    return new Response(object.body, {
      status: 200,
      headers: {
        'Content-Type': 'application/octet-stream',
        'x-squamed-snapshot-uploaded': object.uploaded.toISOString(),
        'x-squamed-snapshot-key': key,
      },
    });
  }

  if (url.pathname === '/internal/db/snapshot' && request.method === 'PUT') {
    const bytes = await request.arrayBuffer();
    if (bytes.byteLength < 1024) return new Response('snapshot too small', { status: 400 });
    const sha = await sha256Hex(bytes);
    // Keep current + previous: the old latest is copied aside before the overwrite, so a bad
    // snapshot never leaves the bucket without a known-good restore point.
    const existing = await env.DB_SNAPSHOTS.get(SNAPSHOT_KEY);
    if (existing) {
      await env.DB_SNAPSHOTS.put(PREVIOUS_SNAPSHOT_KEY, existing.body, {
        httpMetadata: existing.httpMetadata,
        customMetadata: existing.customMetadata,
      });
    }
    const uploadedAt = new Date().toISOString();
    await env.DB_SNAPSHOTS.put(SNAPSHOT_KEY, bytes, {
      httpMetadata: { contentType: 'application/octet-stream' },
      customMetadata: { sha256: sha, uploadedAt },
    });
    console.log(JSON.stringify({
      event: 'internal.db.snapshot',
      bytes: bytes.byteLength,
      sha256: sha,
      retainedPrevious: Boolean(existing),
      at: uploadedAt,
    }));
    return Response.json({
      stored: true,
      bytes: bytes.byteLength,
      sha256: sha,
      retainedPrevious: Boolean(existing),
    });
  }

  if (url.pathname === '/internal/db/snapshot/meta' && request.method === 'GET') {
    const [latest, previous] = await Promise.all([
      snapshotInfo(env.DB_SNAPSHOTS, SNAPSHOT_KEY),
      snapshotInfo(env.DB_SNAPSHOTS, PREVIOUS_SNAPSHOT_KEY),
    ]);
    if (!latest) return new Response('no snapshot', { status: 404 });
    return Response.json({ ...latest, previous });
  }

  if (url.pathname === '/internal/audit/archive' && request.method === 'PUT') {
    const day = url.searchParams.get('day') ?? new Date().toISOString().slice(0, 10);
    const bytes = await request.arrayBuffer();
    if (bytes.byteLength === 0) return new Response('empty archive', { status: 400 });
    const sha = await sha256Hex(bytes);
    // Each export is an incremental slice, so the object is keyed by the export's own name: a later
    // slice must never overwrite an earlier one in the same day.
    const requested = url.searchParams.get('key');
    // The app already names the object (audit/<chain>/<day>/seq-...jsonl); prefix only when absent.
    const key = requested
      ? requested.startsWith('audit/')
        ? requested
        : `audit/${requested}`
      : `audit/${day}/${Date.now()}.jsonl`;
    await env.AUDIT_WORM.put(key, bytes, {
      httpMetadata: { contentType: 'application/x-ndjson' },
      customMetadata: {
        sha256: sha,
        day,
        retentionUntil: new Date(Date.now() + 10 * 365 * 86400_000).toISOString(),
        archivedAt: new Date().toISOString(),
      },
    });
    return Response.json({ key, bytes: bytes.byteLength, sha256: sha });
  }

  if (url.pathname.startsWith('/internal/audit/verify/') && request.method === 'GET') {
    const key = url.pathname.replace('/internal/audit/verify/', '');
    const object = await env.AUDIT_WORM.get(key);
    if (!object) return new Response('no archive', { status: 404 });
    const bytes = await object.arrayBuffer();
    const sha = await sha256Hex(bytes);
    const recorded = object.customMetadata?.sha256 ?? null;
    return Response.json({ key, bytes: bytes.byteLength, sha256: sha, recorded, intact: recorded === sha });
  }

  return new Response('Not found', { status: 404 });
}

// One always-on API instance behind a Durable Object; every request is forwarded to the Spring app.
export class SquamedApi extends DurableObject<Env> {
  constructor(ctx: DurableObjectState, env: Env) {
    super(ctx, env);
    // The inactivity timeout belongs to the Durable Object instance: after a restart (a deploy, an
    // eviction) it is gone, and the container would stop minutes into a quiet demo.
    if (ctx.container?.running) {
      void ctx.blockConcurrencyWhile(() => ctx.container!.setInactivityTimeout(IDLE_KEEPALIVE_MS));
    }
  }

  async fetch(request: Request): Promise<Response> {
    if (request.method === 'OPTIONS') {
      return new Response(null, { status: 204, headers: corsHeaders(request) });
    }

    const url = new URL(request.url);
    if (url.pathname === '/__container/restart') {
      if (!this.env.INTERNAL_TOKEN || request.headers.get('x-squamed-internal') !== this.env.INTERNAL_TOKEN) {
        return new Response('Not found', { status: 404 });
      }
      try {
        await this.ctx.container?.destroy('operator reset');
      } catch {
        // A stopped container is already in the state we want.
      }
      return Response.json({ ok: true, destroyed: true });
    }

    const container = this.ctx.container;
    if (!container) return new Response('No container is configured', { status: 500 });

    if (!container.running) {
      // Outbound internet is off by default; the AI provider lives at api.cloudflare.com and the
      // container calls this Worker back for its snapshots. Secrets come from Worker bindings at
      // start time and never live in the image.
      container.start({
        enableInternet: true,
        env: {
          SQUAMED_INTERNAL_TOKEN: this.env.INTERNAL_TOKEN ?? '',
          SQUAMED_INTERNAL_URL:
            this.env.SQUAMED_INTERNAL_URL ?? 'https://api.squamed-2.opraiz.com',
          ...(this.env.CLOUDFLARE_AI_TOKEN
            ? { CLOUDFLARE_AI_TOKEN: this.env.CLOUDFLARE_AI_TOKEN }
            : {}),
          ...(this.env.CLOUDFLARE_ACCOUNT_ID
            ? { CLOUDFLARE_ACCOUNT_ID: this.env.CLOUDFLARE_ACCOUNT_ID }
            : {}),
        },
      });
      await container.setInactivityTimeout(IDLE_KEEPALIVE_MS);
    }

    // The container port speaks HTTP only; the incoming URL is https on the public hostname.
    url.protocol = 'http:';
    url.host = 'container';

    // The disk is ephemeral: a cold start restores the last snapshot (or seeds a fresh demo), so the
    // first request waits for the app instead of failing on a closed port.
    const port = container.getTcpPort(8080);
    const deadline = Date.now() + WARM_TIMEOUT_MS;
    let lastError = 'container is starting';
    while (Date.now() < deadline) {
      try {
        const probe = await port.fetch('http://container/api-docs', { method: 'GET' });
        if (probe.ok) return port.fetch(new Request(url, request));
        lastError = `app answered ${probe.status}`;
      } catch (error) {
        lastError = String(error);
      }
      await new Promise((resolve) => setTimeout(resolve, 2000));
    }
    return Response.json(
      { warming: true, detail: lastError },
      {
        status: 503,
        headers: { ...corsHeaders(request), 'Retry-After': '30' },
      },
    );
  }
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    const handled = await internal(request, env, url);
    if (handled) return handled;
    if (url.pathname.startsWith('/actuator') && !isPublicActuatorPath(url.pathname)) {
      return new Response('Not found', { status: 404 });
    }
    return env.SQUAMED_API.get(env.SQUAMED_API.idFromName('api')).fetch(request);
  },

  // A cold container takes about two minutes (PostgreSQL init + Flyway + seeds). A ten-minute
  // heartbeat keeps the demo warm so a click never lands on that window. The same beat checks
  // snapshot freshness and optionally posts a JSON alert to ALERT_WEBHOOK_URL.
  async scheduled(_event: ScheduledController, env: Env): Promise<void> {
    const instance = env.SQUAMED_API.get(env.SQUAMED_API.idFromName('api'));
    let warmOk = false;
    try {
      const response = await instance.fetch('https://warm.internal/api-docs');
      warmOk = response.ok;
      await response.body?.cancel().catch(() => undefined);
    } catch (error) {
      console.log(JSON.stringify({ event: 'cron.warm_failed', error: String(error) }));
    }
    let snapshotPresent = false;
    let snapshotAgeMinutes: number | null = null;
    try {
      const head = await env.DB_SNAPSHOTS.head(SNAPSHOT_KEY);
      if (head) {
        snapshotPresent = true;
        snapshotAgeMinutes = Math.round((Date.now() - head.uploaded.getTime()) / 60000);
      }
    } catch (error) {
      console.log(JSON.stringify({ event: 'cron.snapshot_check_failed', error: String(error) }));
    }
    const report = {
      event: 'cron.health',
      at: new Date().toISOString(),
      warmOk,
      snapshotPresent,
      snapshotAgeMinutes,
    };
    console.log(JSON.stringify(report));
    const stale =
      !snapshotPresent || snapshotAgeMinutes === null || snapshotAgeMinutes > SNAPSHOT_STALE_MINUTES;
    if (env.ALERT_WEBHOOK_URL && (!warmOk || stale)) {
      try {
        await fetch(env.ALERT_WEBHOOK_URL, {
          method: 'POST',
          headers: { 'content-type': 'application/json' },
          body: JSON.stringify({ ...report, alert: 'squamed-api-health' }),
        });
      } catch (error) {
        console.log(JSON.stringify({ event: 'cron.alert_failed', error: String(error) }));
      }
    }
  },
};
