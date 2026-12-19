/* global caches, clients, fetch, self, URL */
/*
 * Chunk-00 item 13: offline client cache groundwork.
 * Precaches the /offline fallback shell; cache-first for build assets,
 * network-first for navigations (falling back to /offline), and never touches
 * API traffic. Bump VERSION to invalidate every old cache on activate.
 */
// Bump on every deploy: a cached chunk from an older build hides new shell behaviour.
const VERSION = 'squamed-offline-v5';
const OFFLINE_URL = '/offline';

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
      .then((cache) => cache.add(OFFLINE_URL))
      .then(() => self.skipWaiting()),
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) => Promise.all(keys.filter((key) => key !== VERSION).map((key) => caches.delete(key))))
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
      fetch(request).catch(() =>
        caches.match(request).then((cached) => cached || caches.match(OFFLINE_URL)),
      ),
    );
    return;
  }

  const cacheable =
    url.origin === self.location.origin &&
    (url.pathname.startsWith('/_next/static') ||
      url.pathname.startsWith('/icons') ||
      url.pathname.startsWith('/images'));
  if (!cacheable) return;

  // Build assets are network-first: after a deploy the old chunks are gone from the server, and a
  // cache-first answer leaves the page with JS that no longer matches its HTML, so nothing hydrates
  // (the login button stops working). Offline still falls back to the cached copy.
  if (url.pathname.startsWith('/_next/static')) {
    event.respondWith(
      fetch(request)
        .then((response) => {
          const copy = response.clone();
          caches.open(VERSION).then((cache) => cache.put(request, copy));
          return response;
        })
        .catch(() => caches.match(request)),
    );
    return;
  }

  event.respondWith(
    caches.match(request).then(
      (cached) =>
        cached ||
        fetch(request).then((response) => {
          const copy = response.clone();
          caches.open(VERSION).then((cache) => cache.put(request, copy));
          return response;
        }),
    ),
  );
});

// Real Web Push delivery: the backend/VAPID sender posts a payload; the service worker shows it
// even when the PWA is closed, and clicking opens the relevant portal page.
self.addEventListener('push', (event) => {
  let payload = {};
  try {
    payload = event.data ? event.data.json() : {};
  } catch {
    payload = { body: event.data ? event.data.text() : '' };
  }
  const title = payload.title || 'SQUAMED';
  const options = {
    body: payload.body || 'You have a new update from your hospital.',
    icon: '/icons/icon-192.png',
    badge: '/icons/icon-192.png',
    tag: payload.tag || payload.type || 'squamed-portal',
    renotify: false,
    data: {
      url: payload.url || '/portal/notifications',
      type: payload.type || null,
    },
  };
  event.waitUntil(self.registration.showNotification(title, options));
});

self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const targetUrl = (event.notification.data && event.notification.data.url) || '/portal/notifications';
  event.waitUntil(
    clients.matchAll({ type: 'window', includeUncontrolled: true }).then((windowClients) => {
      for (const client of windowClients) {
        if ('focus' in client) {
          client.navigate(targetUrl).catch(() => undefined);
          return client.focus();
        }
      }
      if (clients.openWindow) return clients.openWindow(targetUrl);
      return undefined;
    }),
  );
});
