// 토리의 마을: 인터넷이 잠깐 끊겨도 마지막으로 받은 게임을 열 수 있게 저장해 둬요.
// 늘 새 버전을 먼저 받아 오고, 안 될 때만 저장한 것을 써요.
const CACHE = 'tori-v1';
self.addEventListener('install', e => { self.skipWaiting(); e.waitUntil(caches.open(CACHE).then(c => c.addAll(['./', 'index.html', 'platform.js', 'firebase-config.js', 'icons/icon-192.png']).catch(() => {}))); });
self.addEventListener('activate', e => { e.waitUntil(self.clients.claim()); });
self.addEventListener('fetch', e => {
  const r = e.request, u = new URL(r.url);
  if (r.method !== 'GET' || u.origin !== location.origin) return;
  e.respondWith(fetch(r).then(res => { if (res.ok) { const cp = res.clone(); caches.open(CACHE).then(c => c.put(r, cp)); } return res; })
    .catch(() => caches.match(r).then(m => m || caches.match('./'))));
});
