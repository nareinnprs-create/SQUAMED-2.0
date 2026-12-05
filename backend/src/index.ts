import { DurableObject } from 'cloudflare:workers';

const WARM_TIMEOUT_MS = 180_000;
const IDLE_KEEPALIVE_MS = 3 * 60 * 60 * 1000;

interface Env {
  SQUAMED_API: DurableObjectNamespace;
}

// One always-on API instance behind a Durable Object; every request is forwarded to the Spring app.
export class SquamedApi extends DurableObject<Env> {
  async fetch(request: Request): Promise<Response> {
    const container = this.ctx.container;
    if (!container) return new Response('No container is configured', { status: 500 });

    if (!container.running) {
      container.start();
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
      { status: 503, headers: { 'Retry-After': '30' } },
    );
  }
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    return env.SQUAMED_API.get(env.SQUAMED_API.idFromName('api')).fetch(request);
  },
};
