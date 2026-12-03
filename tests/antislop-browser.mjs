import {chromium} from 'playwright';
import {createServer} from 'node:http';
import {readFile} from 'node:fs/promises';
import assert from 'node:assert/strict';
import {pagesFetch} from '../src/pages-entry.js';
const mime={html:'text/html; charset=utf-8',js:'text/javascript; charset=utf-8',css:'text/css; charset=utf-8',svg:'image/svg+xml',webmanifest:'application/manifest+json'};
const assets={fetch:async req=>{const p=new URL(req.url).pathname;if(!/^\/[a-zA-Z0-9_.-]+$/.test(p))return new Response('Not found',{status:404});try{return new Response(await readFile(new URL('../public'+p,import.meta.url)),{headers:{'Content-Type':mime[p.split('.').pop()]||'application/octet-stream'}});}catch{return new Response('Not found',{status:404});}}};
const server=createServer(async(req,res)=>{try{const r=await pagesFetch(new Request('http://127.0.0.1:'+server.address().port+req.url,{method:req.method,headers:req.headers}),{ASSETS:assets});res.writeHead(r.status,Object.fromEntries(r.headers));res.end(Buffer.from(await r.arrayBuffer()));}catch(e){res.writeHead(500);res.end(String(e));}});
await new Promise(r=>server.listen(0,'127.0.0.1',r));const base='http://127.0.0.1:'+server.address().port;
const browser=await chromium.launch({headless:true});
const page=await browser.newPage({viewport:{width:360,height:800}});
const errors=[];page.on('pageerror',e=>errors.push(e.message));
async function fit(label){assert.equal(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),true,label+' overflow');console.log(label+': no document overflow');}
async function checkText(sel,rx){await page.locator(sel).waitFor();assert.match(await page.locator(sel).innerText(),rx);}
try{
 await page.goto(base+'/');await page.locator('#rate-tools').waitFor();
 assert.equal(await page.locator('[data-rate-row]').count(),26);
 for(const width of [320,360,390,768,1280]){await page.setViewportSize({width,height:800});await fit('Public EN '+width);}
 await page.setViewportSize({width:360,height:800});
 assert.equal(await page.locator('a[href="tel:+919266835243"]').count()>0,true);
 assert.equal(await page.locator('a[href="https://wa.me/919266835243"]').count()>0,true);
 for(const id of ['rates','request','visit']){await page.locator('nav a[href="#'+id+'"]').click();assert.equal(new URL(page.url()).hash,'#'+id);console.log('Navigation '+id+' works');}
 await page.locator('#rate-search').fill('saree');await checkText('#results-count',/2 services/);
 await page.locator('#rate-search').fill('zz-no-such-item');await page.locator('#no-results').waitFor();
 await page.locator('#reset-filters').click();await checkText('#results-count',/26 services/);
 await page.locator('#rate-category').selectOption('laundry');await checkText('#results-count',/5 services/);
 await page.locator('#reset-filters').click();
 await page.locator('#language').click();assert.equal(await page.locator('html').getAttribute('lang'),'hi');await page.locator('#rate-search').fill('साड़ी');await checkText('#results-count',/2/);
 for(const width of [320,360,390,768,1280]){await page.setViewportSize({width,height:800});await fit('Public HI '+width);}
 await page.setViewportSize({width:360,height:800});await page.locator('#reset-filters').click();await page.locator('#language').click();
 for(const type of ['callback','pickup','quote']){await page.locator('#request-type').selectOption(type);await page.locator('#request-detail').fill('Saree & stain?');await page.locator('#request-form button[type=submit]').click();await checkText('#draft-status',/Nothing has been sent/);const href=await page.locator('#draft-link').getAttribute('href');assert.match(href,/https:\/\/wa\.me\/919266835243\?text=/);assert.ok(new URL(href).searchParams.get('text').includes('Saree & stain?'));console.log('WhatsApp '+type+' draft prepares correct URL without sending');}
 await page.locator('#request-detail').fill('changed');assert.equal(await page.locator('#draft-link').isVisible(),false);
 await page.locator('footer a[href="/admin"]').click();await page.locator('form[data-form=login]').waitFor();await fit('Admin login');
 assert.equal((await page.request.get(base+'/api/snapshot')).status(),401);
 await page.locator('a[href="?demo=1"]').click();await page.locator('#home-search').waitFor();
 await page.locator('[data-action=new-order]').first().click();const form=page.locator('form[data-form=order-create]');await form.waitFor();
 await form.locator('[name=phone]').fill('9999999999');await form.locator('[name=customer_name]').fill('Demo test customer');await form.locator('[name=service]').selectOption('sample-shirt');await form.locator('[name=rate]').fill('99');await form.locator('[name=quantity]').fill('2');await checkText('#order-summary',/198/);await form.locator('button[type=submit]').click();await page.locator('article.card').first().waitFor();
 await page.locator('#home-search').fill('Demo test customer');await page.locator('#home-results article').waitFor();await page.locator('#home-search').fill('');
 for(const id of ['orders','customers','khata','settings','home']){await page.locator('#nav button[data-id="'+id+'"]').click();assert.equal(await page.locator('#nav button[data-id="'+id+'"]').getAttribute('aria-current'),'page');await fit('Admin '+id);console.log('Admin navigation '+id+' works');}
 await page.locator('[data-action=order-detail]').first().click();await page.locator('dialog[open]').waitFor();await page.keyboard.press('Escape');assert.equal(await page.locator('dialog').getAttribute('open'),null);
 await page.locator('#lang').click();assert.equal(await page.locator('html').getAttribute('lang'),'hi');await fit('Admin Hindi');await page.locator('#lang').click();
 assert.deepEqual(errors,[]);console.log('Browser smoke tests passed; no uncaught page errors. External calls/messages were not sent.');
}finally{await browser.close();server.close();}
