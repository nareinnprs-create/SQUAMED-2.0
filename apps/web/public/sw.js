/* global caches, clients, fetch, self, URL */
/*
 * Mobile PWA shell service worker.
 * Precaches the /mobile-app shell + offline fallback; cache-first for static assets,
 * network-first for navigations (falling back to the cached shell or /offline).
 * Never caches /api/ responses or navigations (no PHI in CacheStorage).
 * Bump VERSION to invalidate old caches on activate.
 */
const VERSION = 'squamed-mobile-v3';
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
            .filter((key) => key !== VERSION)
            .map((key) => caches.delete(key)),
        ),
      )
      .then(() => self.clients.claim()),
  );
});

// Logout / shared-device privacy: wipe every cache and acknowledge the sender.
self.addEventListener('message', (event) => {
  const data = event.data;
  if (!data || data.type !== 'CLEAR_USER_CACHES') return;
  event.waitUntil(
    caches
      .keys()
      .then((keys) => Promise.all(keys.map((key) => caches.delete(key))))
      .then(() => {
        const reply = { type: 'USER_CACHES_CLEARED' };
        if (event.source && typeof event.source.postMessage === 'function') {
          event.source.postMessage(reply);
        }
        if (event.ports && event.ports[0]) {
          event.ports[0].postMessage(reply);
        }
      }),
  );
});

self.addEventListener('fetch', (event) => {
  const request = event.request;
  if (request.method !== 'GET') return;

  const url = new URL(request.url);
  // PHI boundary: API traffic is never read from or written to CacheStorage.
  if (url.pathname.startsWith('/api')) return;

  if (request.mode === 'navigate') {
    event.respondWith(
      fetch(request)
        .then((response) => response)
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
