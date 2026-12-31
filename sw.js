'use strict';
const CACHE='shakibul-ai-shell-v1';
const SHELL=['/','/manifest.json','/icon.svg'];
self.addEventListener('install',event=>event.waitUntil((async()=>{const c=await caches.open(CACHE);await c.addAll(SHELL);await self.skipWaiting()})()));
self.addEventListener('activate',event=>event.waitUntil((async()=>{const keys=await caches.keys();await Promise.all(keys.filter(k=>k.startsWith('shakibul-ai-shell-')&&k!==CACHE).map(k=>caches.delete(k)));await self.clients.claim()})()));
self.addEventListener('fetch',event=>{
 const req=event.request,url=new URL(req.url);
 if(req.method!=='GET'||url.origin!==self.location.origin||url.pathname.startsWith('/api/'))return;
 if(req.mode==='navigate'){event.respondWith((async()=>{try{const res=await fetch(req);if(res.ok){const c=await caches.open(CACHE);c.put('/',res.clone())}return res}catch{return (await caches.match(req))||(await caches.match('/'))}})());return}
 event.respondWith((async()=>{const cached=await caches.match(req);if(cached)return cached;try{const res=await fetch(req);if(res.ok&&url.pathname!=='/'){const c=await caches.open(CACHE);c.put(req,res.clone())}return res}catch{return cached||Response.error()}})());
});