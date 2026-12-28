// Network-first Service Worker: enables native Android WebAPK landscape fullscreen
// while guaranteeing fresh updates (never traps users on stale cached HTML/JS).
const CACHE_NAME = 'shield-path-v234';

self.addEventListener('install', (event) => {
    self.skipWaiting();
});

self.addEventListener('activate', (event) => {
    event.waitUntil(
        caches.keys().then((keys) =>
            Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
        ).then(() => self.clients.claim())
    );
});

self.addEventListener('fetch', (event) => {
    if (event.request.method !== 'GET') return;
    const url = new URL(event.request.url);
    if (url.origin !== self.location.origin) return;

    // Always bypass HTTP cache for HTML & manifest so updates arrive immediately
    const isDocument = event.request.mode === 'navigate'
        || url.pathname.endsWith('/')
        || url.pathname.endsWith('.html')
        || url.pathname.endsWith('manifest.json');

    event.respondWith(
        fetch(isDocument ? new Request(event.request, { cache: 'no-store' }) : event.request)
            .then((response) => {
                if (response && response.ok) {
                    const clone = response.clone();
                    caches.open(CACHE_NAME).then((cache) => cache.put(event.request, clone)).catch(() => {});
                }
                return response;
            })
            .catch(() => caches.match(event.request))
    );
});
