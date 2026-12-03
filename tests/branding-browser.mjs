import {chromium} from 'playwright';
import {createServer} from 'node:http';
import {readFile} from 'node:fs/promises';
import assert from 'node:assert/strict';
import {createHash} from 'node:crypto';
import {pagesFetch} from '../src/pages-entry.js';
import {handle} from '../src/worker.js';
import {adapter} from './sqlite-adapter.js';
const mime={html:'text/html; charset=utf-8',js:'text/javascript; charset=utf-8',css:'text/css; charset=utf-8',svg:'image/svg+xml',png:'image/png',ico:'image/x-icon',webmanifest:'application/manifest+json'};
const assets={fetch:async req=>{const p=new URL(req.url).pathname;if(!/^\/[a-zA-Z0-9_./-]+$/.test(p)||p.includes('..'))return new Response('Not found',{status:404});try{return new Response(await readFile(new URL('../public'+p,import.meta.url)),{headers:{'Content-Type':mime[p.split('.').pop()]||'application/octet-stream'}});}catch{return new Response('Not found',{status:404});}}};
const DB=adapter();
for (const file of ['0003_owner_auth.sql','0005_order_tracking.sql']) {
  DB.raw.exec(await readFile(new URL('../migrations/'+file,import.meta.url),'utf8'));
}
const ownerToken='f'.repeat(64);
DB.raw.prepare('INSERT INTO owner_accounts (username,salt,password_hash,updated_at) VALUES (?,?,?,?)')
  .run('local-browser-test','a'.repeat(48),'b'.repeat(64),0);
DB.raw.prepare('INSERT INTO owner_sessions VALUES (?,?,?)')
  .run(createHash('sha256').update(ownerToken).digest('hex'),'local-browser-test',Math.floor(Date.now()/1000)+3600);
const server=createServer(async(req,res)=>{try{const chunks=[];for await(const chunk of req)chunks.push(chunk);const r=await pagesFetch(new Request('http://127.0.0.1:'+server.address().port+req.url,{method:req.method,headers:req.headers,body:chunks.length?Buffer.concat(chunks):undefined}),{ASSETS:assets,DB});res.writeHead(r.status,Object.fromEntries(r.headers));res.end(Buffer.from(await r.arrayBuffer()));}catch(e){res.writeHead(500);res.end(String(e));}});
await new Promise(r=>server.listen(0,'127.0.0.1',r));const base='http://127.0.0.1:'+server.address().port;
const browser=await chromium.launch({headless:true});const page=await browser.newPage({viewport:{width:390,height:844}});const errors=[];page.on('pageerror',e=>errors.push(e.message));await page.route('https://images.pexels.com/**',r=>r.abort());
try{
await page.goto(base+'/');await page.locator('#tools').waitFor();await page.locator('#estimate-link').waitFor();assert.equal(await page.locator('.rate-row').count(),26);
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
  await page.locator('[data-name="Blanket S/D"] .rate-choice').click();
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
  await page.locator('[data-name="Shoes spa"] .rate-choice').click();
  assert.equal(await page.locator('#request-type').inputValue(),'quote');
  assert.equal(await page.locator('#area-field').isHidden(),true);
  await page.locator('#pickup-shortcut').click();
  assert.equal(await page.locator('#request-type').inputValue(),'pickup');
  assert.equal(await page.locator('#detail').inputValue(),'');
  assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),true);
}
console.log('English/Hindi garment filters, pickup locality, editable WhatsApp draft and shoe quote PASS');
await page.locator('#language').click();
await page.locator('[data-garment="saree"]').click();
assert.equal(await page.locator('.rate-row:visible').count(),2);
await page.locator('#reset').click();
await page.locator('[data-name="Shirt"] .basket-add').click();
await page.locator('[data-name="Wash & fold"] .basket-add').click();
await page.locator('#basket-lines input').nth(0).fill('2');
await page.locator('#basket-lines input').nth(1).fill('3');
await page.locator('#basket-lines input').nth(1).press('Tab');
assert.equal(await page.locator('#basket-subtotal').textContent(),'₹408');
await page.locator('#basket-save').click();
await page.reload();
await page.locator('#basket-restore').click();
assert.equal(await page.locator('#basket-subtotal').textContent(),'₹408');
await page.locator('[data-name="Shoes spa"] .basket-add').click();
await page.locator('#basket-pickup').click();
await page.locator('#area').fill('New Ashok Nagar');
await page.locator('#request-form button[type=submit]').click();
const basketDraft = await page.locator('#draft-text').inputValue();
assert.match(basketDraft,/Shirt × 2 item · ₹198/);
assert.match(basketDraft,/Wash & fold × 3 kg · ₹210/);
assert.match(basketDraft,/Shoes spa · please quote/);
assert.match(basketDraft,/Estimated subtotal: ₹408/);
assert.match(basketDraft,/Locality: New Ashok Nagar/);
await page.setViewportSize({width:320,height:844});
await page.locator('#language').click();
assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),true);
assert.equal(await page.locator('#basket-subtotal').textContent(),'₹408');
await page.goto(base+'/track');
assert.equal(await page.locator('meta[name=robots]').getAttribute('content'),'noindex, nofollow');
console.log('Garment shortcuts, saved estimates, pickup basket and customer tracking UI PASS');
await page.goto(base+'/admin/');await page.locator('form[data-form=login]').waitFor();await page.locator('header .brand img').evaluate(e=>e.decode());const m=await (await page.request.get(base+'/admin/manifest.webmanifest')).json();assert.equal(m.scope,'./');for(const i of m.icons){const r=await page.request.get(base+'/admin/'+i.src);assert.equal(r.status(),200);assert.ok(r.headers()['content-type'].startsWith(i.type));}
for(const p of ['/favicon.svg','/favicon.ico','/apple-touch-icon.png','/admin/assets/brand/logo-thermal.svg'])assert.equal((await page.request.get(base+p)).status(),200);
assert.equal((await page.request.get(base+'/api/snapshot')).status(),401);
assert.equal((await page.request.get(base+'/docs/branding/asset-map.json')).status(),404);
const mutation = await handle(new Request(base+'/api/mutations',{
  method:'POST',headers:{Origin:base,'Content-Type':'application/json'},body:JSON.stringify({
    id:'browser-order-operation',type:'order.create',base_revision:0,at:new Date().toISOString(),
    payload:{
      id:'browser-order',source:'walk_in',status:'booked',priority:'normal',garment_count:1,
      discount_paise:0,delivery_fee_paise:0,initial_payment_paise:0,
      customer:{id:'browser-customer',name:'Synthetic Browser Customer',phone:'9876543210'},
      items:[{id:'browser-item',service_id:'sample-shirt',service_version:1,quantity_milli:1000,rate_paise:9900}]
    }
  })
}),{DB},{authenticate:async()=> 'local-browser-test'});
assert.equal(mutation.status,200,await mutation.clone().text());
await page.context().addCookies([{name:'__Host-tldc_session',value:ownerToken,url:base.replace('http:','https:')+'/',secure:true,httpOnly:true,sameSite:'Strict'}]);
await page.goto(base+'/admin/');
await page.locator('#nav [data-id="orders"]').click();
await page.locator('[data-action="order-detail"][data-id="browser-order"]').first().click();
await page.locator('[data-action="tracking-create"]').waitFor();
page.on('dialog', dialog=>dialog.accept());
await page.locator('[data-action="tracking-create"]').click();
const linkField=page.locator('#order-tracking-url');
await linkField.waitFor();
const trackingLink=await linkField.inputValue();
assert.match(trackingLink,/\/track#[a-f0-9]{64}$/);
const customerPage=await browser.newPage();
await customerPage.goto(trackingLink);
await customerPage.getByText('Booked',{exact:true}).waitFor();
await customerPage.locator('#tracking-language').click();
assert.equal(await customerPage.locator('#tracking-status').textContent(),'बुक किया');
await page.locator('[data-action="tracking-revoke"]').click();
await linkField.waitFor({state:'hidden'});
await customerPage.locator('#tracking-refresh').click();
await customerPage.getByText('यह लिंक अब काम नहीं करता। नया लिंक दुकान से माँगें।',{exact:true}).waitFor();
await customerPage.close();
console.log('Owner issued and revoked a tracking link for a synthetic order in Chromium PASS');
assert.deepEqual(errors,[]);console.log('Admin icon, manifest icons, print asset, access isolation and JS PASS');
}finally{await browser.close();server.close();DB.raw.close();}
