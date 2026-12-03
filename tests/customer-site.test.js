import test from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {createHash} from 'node:crypto';
import {pagesFetch} from '../src/pages-entry.js';
const html=await readFile(new URL('../public/customer.html',import.meta.url),'utf8');
const js=html.match(/<script>([\s\S]*?)<\/script>/)[1];
const css=html.match(/<style>([\s\S]*?)<\/style>/)[1];
const assets={fetch:async r=>new Response(new URL(r.url).pathname,{headers:{'Content-Type':'text/plain'}})};
const env={ASSETS:assets};
const get=p=>pagesFetch(new Request('https://tldc.pages.dev'+p),env,assets);
test('all 26 actual service rows and contact links are present',()=>{assert.equal((html.match(/class="rate-row"/g)||[]).length,26);assert.match(html,/tel:\+919266835243/);assert.match(html,/https:\/\/wa\.me\/919266835243/);assert.match(html,/₹1,549/);assert.match(html,/₹70/);assert.match(html,/₹259 · confirm unit/);assert.match(html,/C-368, New Ashok Nagar/);assert.match(html,/Confirm the exact location by phone/);});
test('public interactions never call private API or submit customer records',()=>{assert.doesNotMatch(js,/fetch\s*\(|\/api\//);assert.match(js,/encodeURIComponent\(text\)/);assert.match(js,/tldc-storefront-lang/);assert.match(html,/id="request-form"/);});
test('only the public route allows the exact approved inline CSS and JS hashes and photo CDN',async()=>{const r=await get('/');assert.equal(await r.text(),'/customer.html');const policy=r.headers.get('Content-Security-Policy');for(const content of [js,css])assert.ok(policy.includes("'sha256-"+createHash('sha256').update(content).digest('base64')+"'"));assert.ok(policy.includes('https://images.pexels.com'));assert.doesNotMatch(policy,/unsafe-inline|unsafe-eval/);assert.doesNotMatch((await get('/customer.css')).headers.get('Content-Security-Policy'),/sha256-|images\.pexels/);});
test('admin redirect, private API and public asset allowlist remain protected',async()=>{for(const p of ['/customer.css','/customer.js','/customer-icon.svg'])assert.equal(await (await get(p)).text(),p);assert.equal((await get('/admin')).status,308);assert.equal((await get('/api/snapshot')).status,401);assert.equal((await get('/private.sql')).status,404);assert.equal((await pagesFetch(new Request('https://tldc.pages.dev/',{method:'POST'}),env,assets)).status,405);});

test('hero and footer avoid duplicate phone text; footer links preserved',()=>{const hero=html.match(/<section class="shell hero">[\s\S]*?<\/section>/)[0];const footer=html.match(/<footer>[\s\S]*?<\/footer>/)[0];assert.doesNotMatch(hero,/\+91 92668 35243/);assert.doesNotMatch(footer,/tel:|\+91 92668 35243/);assert.match(hero,/tel:\+919266835243/);assert.match(footer,/href="#rates"/);assert.match(footer,/href="#visit"/);assert.match(footer,/href="\/admin"/);assert.match(footer,/pexels\.com\/license/);});
