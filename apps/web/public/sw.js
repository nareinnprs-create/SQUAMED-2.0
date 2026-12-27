/* global caches, clients, fetch, self, URL */
/*
 * Mobile PWA shell service worker.
 * Precaches the /mobile-app shell + offline fallback; cache-first for static assets,
 * network-first for navigations (falling back to the cached shell or /offline), and
 * never caches non-GET API traffic. Bump VERSION to invalidate old caches on activate.
 */
const VERSION = 'squamed-mobile-v2';
const SHELL_URL = '/mobile-app';
const OFFLINE_URL = '/offline';
const SHELL_ASSETS = [
  SHELL_URL,
  OFFLINE_URL,
  '/manifest.webmanifest',
  '/icons/icon-192.png',
  '/icons/icon-512.png',
  '/icons/icon-maskable-512.png',
];

// H3.2: the read surfaces a ward keeps needing when the link drops. Everything else stays online-only.
// PWA portal read surfaces are also cached so patients keep their appointments, bills and documents offline.
const OFFLINE_READ = [
  /\/api\/v1\/queue\/board$/,
  /\/api\/v1\/nursing\/mar(\?.*)?$/,
  /\/api\/v1\/encounters\/[^/]+\/notes$/,
  /\/api\/v1\/patients(\?.*)?$/,
  /\/api\/v1\/portal\/me$/,
  /\/api\/v1\/portal\/appointments$/,
  /\/api\/v1\/portal\/reports$/,
  /\/api\/v1\/portal\/prescriptions$/,
  /\/api\/v1\/portal\/bills$/,
  /\/api\/v1\/portal\/notifications$/,
  /\/api\/v1\/portal\/discharge$/,
  /\/api\/v1\/portal\/careplans$/,
  /\/api\/v1\/portal\/visitor-passes$/,
  /\/api\/v1\/portal\/documents\/.*$/,
  /\/api\/v1\/portal\/rights-charter(\?.*)?$/,
];
const API_CACHE = `${VERSION}-api`;

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches
      .open(VERSION)
      .then((cache) =>
        Promise.allSettled(SHELL_ASSETS.map((asset) => cache.add(asset))),
      )
      .then(() => self.skipWaiting()),
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) =>
        Promise.all(
          keys
            .filter((key) => key !== VERSION && key !== API_CACHE)
            .map((key) => caches.delete(key)),
        ),
      )
      .then(() => self.clients.claim()),
  );
});

self.addEventListener('fetch', (event) => {
  const request = event.request;
  if (request.method !== 'GET') return;

  const url = new URL(request.url);
  if (url.pathname.startsWith('/api')) {
    // H3.2: a few read surfaces are cached so the ward can see the board and the MAR offline.
    if (OFFLINE_READ.some((pattern) => pattern.test(url.pathname + url.search))) {
      event.respondWith(
        fetch(request)
          .then((response) => {
            if (response.ok) {
              const copy = response.clone();
              caches.open(API_CACHE).then((cache) => cache.put(request, copy));
            }
            return response;
          })
          .catch(async () => {
            const cached = await caches.match(request);
            if (!cached) return new Response(JSON.stringify({ error: { code: 'OFFLINE', message: 'No cached copy of this screen.' } }), {
              status: 503,
              headers: { 'Content-Type': 'application/json', 'x-squamed-cache': 'miss' },
            });
            const headers = new Headers(cached.headers);
            headers.set('x-squamed-cache', 'offline');
            return new Response(cached.body, { status: 200, headers });
          }),
      );
    }
    return; // other API traffic is never cached
  }

  if (request.mode === 'navigate') {
    event.respondWith(
      fetch(request)
        .then((response) => {
          if (response.ok) {
            const copy = response.clone();
            caches.open(VERSION).then((cache) => cache.put(request, copy));
          }
          return response;
        })
        .catch(async () => {
          const cached = await caches.match(request);
          if (cached) return cached;
          const shell = await caches.match(SHELL_URL);
          if (shell) return shell;
          return caches.match(OFFLINE_URL);
        }),
    );
    return;
  }

  const cacheable =
    url.origin === self.location.origin &&
    (url.pathname.startsWith('/_next/static') ||
      url.pathname.startsWith('/icons') ||
      url.pathname.startsWith('/images'));
  if (!cacheable) return;

  // Cache-first static assets with a background refresh so deploys still pick up new files.
  event.respondWith(
    caches.match(request).then((cached) => {
      const network = fetch(request)
        .then((response) => {
          if (response.ok) {
            const copy = response.clone();
            caches.open(VERSION).then((cache) => cache.put(request, copy));
          }
          return response;
        })
        .catch(() => cached);
      return cached || network;
    }),
  );
});

// Real Web Push delivery: the backend/VAPID sender posts a payload; the service worker shows it
// even when the PWA is closed, and clicking focuses/opens the mobile shell.
self.addEventListener('push', (event) => {
  let payload = {};
  try {
    payload = event.data ? event.data.json() : {};
  } catch {
    payload = { body: event.data ? event.data.text() : '' };
  }
  const title = payload.title || 'Squamed Hospital';
  const options = {
    body: payload.body || 'You have a new update from your hospital.',
    icon: '/icons/icon-192.png',
    badge: '/icons/icon-192.png',
    tag: payload.tag || payload.type || 'squamed-mobile',
    renotify: false,
    data: {
      url: payload.url || SHELL_URL,
      type: payload.type || null,
    },
  };
  event.waitUntil(self.registration.showNotification(title, options));
});

self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const targetUrl = (event.notification.data && event.notification.data.url) || SHELL_URL;
  event.waitUntil(
    clients.matchAll({ type: 'window', includeUncontrolled: true }).then((windowClients) => {
      const existing =
        windowClients.find((client) => client.url && new URL(client.url).pathname === SHELL_URL) ||
        windowClients.find((client) => client.url && new URL(client.url).pathname === new URL(targetUrl, self.location.origin).pathname) ||
        windowClients[0];
      if (existing) {
        if (existing.url && new URL(existing.url).pathname !== new URL(targetUrl, self.location.origin).pathname) {
          existing.navigate(targetUrl).catch(() => undefined);
        }
        return existing.focus();
      }
      if (clients.openWindow) return clients.openWindow(targetUrl);
      return undefined;
    }),
  );
});
