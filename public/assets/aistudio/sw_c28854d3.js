/* PiFlix service worker.
   - Keeps the app installable (PWA).
   - When the server is unreachable (network error, timeout, or a 5xx such as the Cloudflare tunnel's 502/530 page)
     a page navigation shows the OFFLINE page (static/offline.html), which lists and plays the songs saved on this device.
   - The offline page and its font are stored in the cache when the worker installs, so they are there when the server is not.
   Everything else (API calls, streams, images) goes straight to the network. */
const VERSION = 'piflix-sw-6';
const CACHE = 'piflix-offline-' + VERSION;
const OFFLINE_URL = '/static/offline.html';
const LOGO_URL = '/static/brand/logo.png';      // the offline page draws the wordmark from this
const PRECACHE = [OFFLINE_URL, LOGO_URL, '/static/icons/icon-192.png'];
const FONT_CSS = 'https://fonts.googleapis.com/css2?family=JetBrains+Mono:wght@400;700;800&display=swap';
const FONT_HOSTS = ['fonts.googleapis.com', 'fonts.gstatic.com'];

/* Last-resort page, only used if the cached offline page is missing for some reason. */
const FALLBACK_HTML = '<!doctype html><html lang="en"><head><meta charset="utf-8">' +
  '<meta name="viewport" content="width=device-width, initial-scale=1"><title>PiFlix - Offline</title>' +
  '<style>body{margin:0;min-height:100vh;display:grid;place-items:center;background:#1b1b1d;color:#efeae4;font-family:ui-monospace,Menlo,Consolas,monospace;text-align:center;padding:24px}' +
  'h1{margin:0 0 10px;font-size:24px}p{color:#a3a0a0;margin:0 0 20px}button{font:inherit;font-weight:700;letter-spacing:.1em;text-transform:uppercase;padding:12px 20px;border:0;border-radius:14px;background:#b87333;color:#1b0f05;cursor:pointer}</style>' +
  '</head><body><div><h1>You are offline</h1><p>PiFlix cannot reach the server right now.</p><button onclick="location.reload()">Retry</button></div></body></html>';

self.addEventListener('install', function (event) {
  event.waitUntil((async function () {
    const cache = await caches.open(CACHE);
    // Each item is best-effort: one failure must not stop the worker from installing.
    await Promise.all(PRECACHE.map(async function (url) {
      try { await cache.add(new Request(url, {cache: 'reload'})); } catch (e) {}
    }));
    try {                                   // the page's font (the page also works without it, in a system monospace font)
      const css = await fetch(FONT_CSS);
      if (css.ok) {
        await cache.put(FONT_CSS, css.clone());
        const urls = (await css.text()).match(/https:[^)'" ]+/g) || [];
        await Promise.all(urls.map(async function (u) {
          try { const r = await fetch(u); if (r.ok) await cache.put(u, r); } catch (e) {}
        }));
      }
    } catch (e) {}
    await self.skipWaiting();
  })());
});

self.addEventListener('activate', function (event) {
  event.waitUntil((async function () {
    const keys = await caches.keys();
    await Promise.all(keys.filter(function (k) { return k !== CACHE; }).map(function (k) { return caches.delete(k); }));   // drop caches of old workers
    await self.clients.claim();
  })());
});

async function offlineResponse() {
  const cached = await caches.match(OFFLINE_URL);
  if (cached) return cached;
  return new Response(FALLBACK_HTML, {status: 200, headers: {'Content-Type': 'text/html; charset=utf-8', 'Cache-Control': 'no-store'}});
}

self.addEventListener('fetch', function (event) {
  const req = event.request;
  if (req.method !== 'GET') return;

  // Font files for the offline page: from the cache first (so they work with no network), else the network.
  let host = '';
  try { host = new URL(req.url).hostname; } catch (e) {}
  if (FONT_HOSTS.indexOf(host) !== -1) {
    event.respondWith((async function () {
      const hit = await caches.match(req.url);
      if (hit) return hit;
      return fetch(req);
    })());
    return;
  }

  // The wordmark: network first (so a new logo shows up at once), the stored copy when the server is unreachable.
  if (new URL(req.url).pathname === LOGO_URL) {
    event.respondWith((async function () {
      try { return await fetch(req); } catch (e) {
        const hit = await caches.match(LOGO_URL, {ignoreSearch: true});
        if (hit) return hit;
        throw e;
      }
    })());
    return;
  }

  if (req.mode !== 'navigate') return;      // only page loads are handled below
  event.respondWith((async function () {
    try {
      const ctl = new AbortController();
      const timer = setTimeout(function () { ctl.abort(); }, 8000);
      const res = await fetch(req, {signal: ctl.signal});
      clearTimeout(timer);
      if (res.status >= 500) return offlineResponse();             // tunnel 502/530, crashed app, ...
      return res;
    } catch (err) {
      return offlineResponse();                                    // no network / server stopped / timeout
    }
  })());
});
