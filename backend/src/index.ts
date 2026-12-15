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
}

const SNAPSHOT_KEY = 'db/latest.dump';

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

  if (url.pathname === '/internal/db/snapshot' && request.method === 'GET') {
    const object = await env.DB_SNAPSHOTS.get(SNAPSHOT_KEY);
    if (!object) return new Response('no snapshot', { status: 404 });
    return new Response(object.body, {
      status: 200,
      headers: {
        'Content-Type': 'application/octet-stream',
        'x-squamed-snapshot-uploaded': object.uploaded.toISOString(),
      },
    });
  }

  if (url.pathname === '/internal/db/snapshot' && request.method === 'PUT') {
    const bytes = await request.arrayBuffer();
    if (bytes.byteLength < 1024) return new Response('snapshot too small', { status: 400 });
    const sha = await sha256Hex(bytes);
    await env.DB_SNAPSHOTS.put(SNAPSHOT_KEY, bytes, {
      httpMetadata: { contentType: 'application/octet-stream' },
      customMetadata: { sha256: sha, uploadedAt: new Date().toISOString() },
    });
    return Response.json({ stored: true, bytes: bytes.byteLength, sha256: sha });
  }

  if (url.pathname === '/internal/db/snapshot/meta' && request.method === 'GET') {
    const head = await env.DB_SNAPSHOTS.head(SNAPSHOT_KEY);
    if (!head) return new Response('no snapshot', { status: 404 });
    return Response.json({
      bytes: head.size,
      uploaded: head.uploaded.toISOString(),
      sha256: head.customMetadata?.sha256 ?? null,
    });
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

    const container = this.ctx.container;
    if (!container) return new Response('No container is configured', { status: 500 });

    if (!container.running) {
      // Outbound internet is off by default; the AI provider lives at api.cloudflare.com and the
      // container calls this Worker back for its snapshots.
      container.start({ enableInternet: true });
      await container.setInactivityTimeout(IDLE_KEEPALIVE_MS);
    }

    // The container port speaks HTTP only; the incoming URL is https on the public hostname.
    const url = new URL(request.url);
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
    const handled = await internal(request, env, new URL(request.url));
    if (handled) return handled;
    return env.SQUAMED_API.get(env.SQUAMED_API.idFromName('api')).fetch(request);
  },

  // A cold container takes about two minutes (PostgreSQL init + Flyway + seeds). A ten-minute
  // heartbeat keeps the demo warm so a click never lands on that window.
  async scheduled(_event: ScheduledController, env: Env): Promise<void> {
    const instance = env.SQUAMED_API.get(env.SQUAMED_API.idFromName('api'));
    await instance.fetch('https://warm.internal/api-docs').catch(() => undefined);
  },
};
