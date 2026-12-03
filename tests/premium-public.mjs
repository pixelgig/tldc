import {chromium} from 'playwright';
import {createServer} from 'node:http';
import {readFile} from 'node:fs/promises';
import assert from 'node:assert/strict';
import {pagesFetch} from '../src/pages-entry.js';
const mime={html:'text/html; charset=utf-8',js:'text/javascript; charset=utf-8',css:'text/css; charset=utf-8',svg:'image/svg+xml',webmanifest:'application/manifest+json'};
const assets={fetch:async req=>{const p=new URL(req.url).pathname;if(!/^\/[a-zA-Z0-9_.-]+$/.test(p))return new Response('Not found',{status:404});try{return new Response(await readFile(new URL('../public'+p,import.meta.url)),{headers:{'Content-Type':mime[p.split('.').pop()]||'application/octet-stream'}});}catch{return new Response('Not found',{status:404});}}};
const server=createServer(async(req,res)=>{try{const r=await pagesFetch(new Request('http://127.0.0.1:'+server.address().port+req.url,{method:req.method,headers:req.headers}),{ASSETS:assets});res.writeHead(r.status,Object.fromEntries(r.headers));res.end(Buffer.from(await r.arrayBuffer()));}catch(e){res.writeHead(500);res.end(String(e));}});
await new Promise(r=>server.listen(0,'127.0.0.1',r));const base='http://127.0.0.1:'+server.address().port;
const browser=await chromium.launch({headless:true});const page=await browser.newPage({viewport:{width:360,height:800}});const errors=[];page.on('pageerror',e=>errors.push(e.message));
async function fit(label){assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),true,label+' overflow');console.log(label+': no horizontal overflow');}
async function count(n){assert.match(await page.locator('#results-count').innerText(),new RegExp('^'+n+' '));}
try{
await page.goto(base+'/');await page.locator('#rate-tools').waitFor();assert.equal(await page.locator('[data-rate-row]').count(),26);
await page.keyboard.press('Tab');assert.equal(await page.locator(':focus').getAttribute('class'),'skip');await page.keyboard.press('Enter');assert.equal(new URL(page.url()).hash,'#main');console.log('Keyboard skip link works');
for(const lang of ['en','hi']){if(lang==='hi')await page.locator('#language').click();assert.equal(await page.locator('html').getAttribute('lang'),lang);for(const width of [320,360,390,768,1280]){await page.setViewportSize({width,height:820});await fit(lang+' '+width);}}
await page.locator('#language').click();await page.setViewportSize({width:390,height:844});
for(const id of ['rates','request','visit']){await page.locator('nav a[href="#'+id+'"]').click();assert.equal(new URL(page.url()).hash,'#'+id);console.log('Nav '+id+' works');}
for(const [cat,n] of [['laundry',5],['men',6],['women',9],['home',6]]){await page.locator('[data-quick-category="'+cat+'"]').click();assert.equal(await page.locator('#rate-category').inputValue(),cat);await count(n);console.log('Hero service '+cat+' filters to '+n);}
await page.locator('#reset-filters').click();await count(26);assert.equal(await page.locator('#rate-search').evaluate(e=>e===document.activeElement),true);
await page.locator('#rate-search').fill('saree');await count(2);await page.locator('#rate-search').fill('xxxx');await count(0);assert.equal(await page.locator('#no-results').isVisible(),true);await page.locator('#reset-filters').click();
await page.locator('#rate-category').selectOption('laundry');await count(5);await page.locator('#reset-filters').click();
await page.locator('#language').click();await page.locator('#rate-search').fill('साड़ी');await count(2);await page.reload();assert.equal(await page.locator('html').getAttribute('lang'),'hi');await page.locator('#language').click();
for(const type of ['callback','pickup','quote']){await page.locator('#request-type').selectOption(type);await page.locator('#request-detail').fill('Saree & stain?');await page.locator('#request-form button[type=submit]').click();assert.match(await page.locator('#draft-status').innerText(),/Nothing has been sent/);const url=new URL(await page.locator('#draft-link').getAttribute('href'));assert.equal(url.hostname,'wa.me');assert.ok(url.searchParams.get('text').includes('Saree & stain?'));console.log('WhatsApp '+type+' draft OK');}
await page.locator('#request-detail').fill('changed');assert.equal(await page.locator('#draft-link').isVisible(),false);
const links=await page.locator('a[href]').evaluateAll(as=>as.map(a=>a.getAttribute('href')));assert.ok(links.includes('tel:+919266835243'));assert.ok(links.includes('https://wa.me/919266835243'));assert.ok(links.includes('https://share.google/Z65hyylmcKFkrdwoN'));assert.ok(links.some(x=>x.includes('query_place_id=ChIJaT68S_flDDkReuiwk6S-hiQ')));console.log('Call, WhatsApp, review and map destination URLs verified; no external messages sent');
await page.locator('footer a[href="/admin"]').click();await page.locator('form[data-form=login]').waitFor();assert.equal((await page.request.get(base+'/api/snapshot')).status(),401);console.log('Admin route preserved; unauthenticated API denied');
assert.deepEqual(errors,[]);console.log('Public browser verification passed; no uncaught JS errors');
}finally{await browser.close();server.close();}
