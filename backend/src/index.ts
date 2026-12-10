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
      // Outbound internet is off by default; the AI provider lives at api.cloudflare.com.
      container.start({ enableInternet: true });
      await container.setInactivityTimeout(IDLE_KEEPALIVE_MS);
    }

    // The container port speaks HTTP only; the incoming URL is https on the public hostname.
    const url = new URL(request.url);
    url.protocol = 'http:';
    url.host = 'container';

    // The disk is ephemeral: a cold start initialises PostgreSQL, runs Flyway and seeds the demo,
    // so the first request waits for the app instead of failing on a closed port.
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
    return env.SQUAMED_API.get(env.SQUAMED_API.idFromName('api')).fetch(request);
  },

  // A cold container takes about two minutes (PostgreSQL init + Flyway + seeds). A ten-minute
  // heartbeat keeps the demo warm so a click never lands on that window.
  async scheduled(_event: ScheduledController, env: Env): Promise<void> {
    const instance = env.SQUAMED_API.get(env.SQUAMED_API.idFromName('api'));
    await instance.fetch('https://warm.internal/api-docs').catch(() => undefined);
  },
};
