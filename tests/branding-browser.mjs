import {chromium} from 'playwright';
import {createServer} from 'node:http';
import {readFile} from 'node:fs/promises';
import assert from 'node:assert/strict';
import {pagesFetch} from '../src/pages-entry.js';
const mime={html:'text/html; charset=utf-8',js:'text/javascript; charset=utf-8',css:'text/css; charset=utf-8',svg:'image/svg+xml',png:'image/png',ico:'image/x-icon',webmanifest:'application/manifest+json'};
const assets={fetch:async req=>{const p=new URL(req.url).pathname;if(!/^\/[a-zA-Z0-9_./-]+$/.test(p)||p.includes('..'))return new Response('Not found',{status:404});try{return new Response(await readFile(new URL('../public'+p,import.meta.url)),{headers:{'Content-Type':mime[p.split('.').pop()]||'application/octet-stream'}});}catch{return new Response('Not found',{status:404});}}};
const server=createServer(async(req,res)=>{try{const r=await pagesFetch(new Request('http://127.0.0.1:'+server.address().port+req.url,{method:req.method,headers:req.headers}),{ASSETS:assets});res.writeHead(r.status,Object.fromEntries(r.headers));res.end(Buffer.from(await r.arrayBuffer()));}catch(e){res.writeHead(500);res.end(String(e));}});
await new Promise(r=>server.listen(0,'127.0.0.1',r));const base='http://127.0.0.1:'+server.address().port;
const browser=await chromium.launch({headless:true});const page=await browser.newPage({viewport:{width:390,height:844}});const errors=[];page.on('pageerror',e=>errors.push(e.message));await page.route('https://images.pexels.com/**',r=>r.abort());
try{
await page.goto(base+'/');await page.locator('#tools').waitFor();assert.equal(await page.locator('.rate-row').count(),26);
for(const width of [320,390,600,768,900,1440]){await page.setViewportSize({width,height:844});await page.locator('header .brand-logo').evaluate(e=>e.decode());await page.locator('footer .brand-logo').evaluate(e=>e.decode());assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),true,'Public overflow at '+width);assert.ok((await page.locator('header .brand-logo').evaluate(e=>e.currentSrc)).includes(width<=600?'logo-header-compact.svg':'logo-header.svg'));console.log('Public brand and layout '+width+'px PASS');}
assert.equal(await page.locator('a[href="tel:+919266835243"]').count()>0,true);
assert.equal(await page.locator('footer a[href="/admin"]').count(),1);
await page.setViewportSize({width:390,height:844});
for (const language of ['en','hi']) {
  if (language === 'hi') await page.locator('#language').click();
  await page.locator('.quick-links [data-filter="all"]').click();
  await page.locator('#search').fill('sari');
  assert.equal(await page.locator('.rate-row:visible').count(),2);
  await page.locator('[data-filter="occasion"]').click();
  assert.equal(await page.locator('.rate-row:visible').count(),5);
  await page.locator('[data-filter="blankets"]').click();
  assert.equal(await page.locator('.rate-row:visible').count(),4);
  await page.locator('[data-name="Blanket S/D"] button').click();
  assert.match(await page.locator('#detail').inputValue(),/349/);
  await page.locator('#area').fill('New Ashok Nagar');
  await page.locator('#request-form button[type=submit]').click();
  const message = await page.locator('#draft-text').inputValue();
  assert.match(message,/349/);
  assert.match(message,/New Ashok Nagar/);
  await page.locator('#draft-text').fill(message + ' 2');
  const url = new URL(await page.locator('#draft-link').getAttribute('href'));
  assert.equal(url.searchParams.get('text'),message + ' 2');
  await page.locator('#area').fill('Other locality');
  assert.equal(await page.locator('#draft').isHidden(),true);
  await page.locator('.quick-links [data-filter="all"]').click();
  await page.locator('[data-name="Shoes spa"] button').click();
  assert.equal(await page.locator('#request-type').inputValue(),'quote');
  assert.equal(await page.locator('#area-field').isHidden(),true);
  await page.locator('#pickup-shortcut').click();
  assert.equal(await page.locator('#request-type').inputValue(),'pickup');
  assert.equal(await page.locator('#detail').inputValue(),'');
  assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),true);
}
console.log('English/Hindi garment filters, pickup locality, editable WhatsApp draft and shoe quote PASS');
await page.goto(base+'/admin/');await page.locator('form[data-form=login]').waitFor();await page.locator('header .brand img').evaluate(e=>e.decode());const m=await (await page.request.get(base+'/admin/manifest.webmanifest')).json();assert.equal(m.scope,'./');for(const i of m.icons){const r=await page.request.get(base+'/admin/'+i.src);assert.equal(r.status(),200);assert.ok(r.headers()['content-type'].startsWith(i.type));}
for(const p of ['/favicon.svg','/favicon.ico','/apple-touch-icon.png','/admin/assets/brand/logo-thermal.svg'])assert.equal((await page.request.get(base+p)).status(),200);
assert.equal((await page.request.get(base+'/api/snapshot')).status(),401);
assert.equal((await page.request.get(base+'/docs/branding/asset-map.json')).status(),404);
assert.deepEqual(errors,[]);console.log('Admin icon, manifest icons, print asset, access isolation and JS PASS');
}finally{await browser.close();server.close();}
