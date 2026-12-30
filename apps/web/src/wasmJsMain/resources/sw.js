// Service worker of the Grocy web app. One worker per deployment ("sw.js?build=<id>", registered
// by ServiceWorkerAppUpdater in core:data) caches that complete version, so the app starts
// offline and never mixes files of two versions. Requests to Grocy servers are never touched.

const build = new URL(self.location.href).searchParams.get('build');
const cacheName = `grocy-${build}`;

self.addEventListener('install', (event) => {
    event.waitUntil((async () => {
        const response = await fetch('precache.json', { cache: 'no-store' });
        const manifest = await response.json();
        // The server has another version by now, the worker of that one caches it
        if (manifest.buildId !== build) {
            throw new Error(`Server has build ${manifest.buildId}, not ${build}`);
        }
        const cache = await caches.open(cacheName);
        await Promise.all(manifest.files.map(async (file) => {
            // no-cache revalidates, so files the browser already has are not downloaded again
            const response = await fetch(new Request(file, { cache: 'no-cache' }));
            if (!response.ok) throw new Error(`${file}: ${response.status}`);
            await cache.put(file, unredirected(response));
        }));
    })());
});

// Cloudflare Pages redirects index.html to the directory, and browsers refuse a redirected
// response as answer to a navigation, which would break offline starts
function unredirected(response) {
    if (!response.redirected) return response;
    return new Response(response.body, {
        status: response.status,
        statusText: response.statusText,
        headers: response.headers,
    });
}

self.addEventListener('activate', (event) => {
    event.waitUntil((async () => {
        const names = await caches.keys();
        await Promise.all(
            names
                .filter((name) => name.startsWith('grocy-') && name !== cacheName)
                .map((name) => caches.delete(name)),
        );
        await self.clients.claim();
    })());
});

// The app sends this when the user chose to update now
self.addEventListener('message', (event) => {
    if (event.data === 'skipWaiting') self.skipWaiting();
});

// A tap on a notification (BrowserNotifier in apps:shared) shows its feature, in the open app if
// there is one
self.addEventListener('notificationclick', (event) => {
    event.notification.close();
    const kind = event.notification.data?.kind;
    event.waitUntil((async () => {
        const windows = await self.clients.matchAll({ type: 'window', includeUncontrolled: true });
        if (windows.length === 0) {
            await self.clients.openWindow(`./?notification=${kind}`);
            return;
        }
        windows[0].postMessage({ notificationKind: kind });
        await windows[0].focus();
    })());
});

self.addEventListener('fetch', (event) => {
    const request = event.request;
    if (request.method !== 'GET') return;
    const url = new URL(request.url);
    if (url.origin !== self.location.origin) return;
    // The update check must always reach the server
    if (url.pathname.endsWith('/precache.json') || url.pathname.endsWith('/sw.js')) return;
    // The former address of the privacy policy is a redirect (privacy/worker), not a page of the app
    if (url.pathname.startsWith(new URL('privacy', self.registration.scope).pathname)) return;

    event.respondWith((async () => {
        const cache = await caches.open(cacheName);
        const cached = request.mode === 'navigate'
            ? await cache.match('index.html')
            : await cache.match(request, { ignoreSearch: true });
        return cached ?? fetch(request);
    })());
});
