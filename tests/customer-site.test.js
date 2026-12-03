import test from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {pagesFetch} from '../src/pages-entry.js';
const html=await readFile(new URL('../public/customer.html',import.meta.url),'utf8');
const js=await readFile(new URL('../public/customer.js',import.meta.url),'utf8');
test('all 26 service rows and direct contact links are present',()=>{assert.equal((html.match(/data-rate-row /g)||[]).length,26);assert.match(html,/tel:\+919266835243/);assert.match(html,/https:\/\/wa\.me\/919266835243/);assert.match(html,/₹1,549/);assert.match(html,/₹70/);assert.match(html,/Ask for quote/);assert.match(html,/C-368, New Ashok Nagar/);});
test('public interactions do not call the private API or store customer details',()=>{assert.doesNotMatch(js,/fetch\s*\(|\/api\//);assert.match(js,/encodeURIComponent\(text\)/);assert.match(js,/tldc-public-lang/);assert.match(html,/id="request-form"/);});
test('public route, asset allowlist, admin redirect and unauthenticated data protection',async()=>{const assets={fetch:async r=>new Response(new URL(r.url).pathname,{headers:{'Content-Type':'text/plain'}})};const env={ASSETS:assets};const get=p=>pagesFetch(new Request('https://tldc.pages.dev'+p),env,assets);assert.equal(await (await get('/')).text(),'/customer.html');for(const p of ['/customer.css','/customer.js','/customer-icon.svg'])assert.equal(await (await get(p)).text(),p);assert.equal((await get('/admin')).status,308);assert.equal((await get('/api/snapshot')).status,401);assert.equal((await get('/private.sql')).status,404);assert.equal((await pagesFetch(new Request('https://tldc.pages.dev/',{method:'POST'}),env,assets)).status,405);});
