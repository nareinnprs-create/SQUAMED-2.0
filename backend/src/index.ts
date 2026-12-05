import { Container } from '@cloudflare/containers';

// One always-on API instance behind a Durable Object; requests are forwarded to the Spring Boot app.
export class SquamedApi extends Container {
  defaultPort = 8080;
  sleepAfter = '3h';
}

interface Env {
  SQUAMED_API: DurableObjectNamespace;
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const instance = env.SQUAMED_API.get(env.SQUAMED_API.idFromName('api'));
    return instance.fetch(request);
  },
};
