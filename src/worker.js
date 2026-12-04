import {TABLES,emptyState,changes,validateEnvelope,DomainError,phone} from '../public/domain.js';
import {mobileRoute,changeStatements} from './mobile.js';
import {authorize} from './auth.js';
import {ownerTracking} from './tracking.js';
const HEADERS={'Content-Type':'application/json; charset=utf-8','Cache-Control':'no-store','X-Content-Type-Options':'nosniff','Referrer-Policy':'no-referrer','X-Frame-Options':'DENY'};
const json=(data,status=200)=>new Response(JSON.stringify(data),{status,headers:HEADERS});
const error=(code,message,status)=>json({error:code,message},status);
const stmt=(db,sql,...args)=>{if(args.some(v=>v!==null&&typeof v!=='string'&&typeof v!=='number'))throw new DomainError('Invalid database parameter');return db.prepare(sql).bind(...args);};
const first=(db,sql,...args)=>stmt(db,sql,...args).first();
const rows=r=>r.results??[];
const enc=new TextEncoder();
const canonical=v=>v===null||typeof v!=='object'?JSON.stringify(v):Array.isArray(v)?'['+v.map(canonical).join(',')+']':'{'+Object.keys(v).sort().map(k=>JSON.stringify(k)+':'+canonical(v[k])).join(',')+'}';
const digest=async v=>Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256',enc.encode(canonical(v)))),x=>x.toString(16).padStart(2,'0')).join('');
async function snapshot(db){const result=await db.batch([stmt(db,'SELECT revision FROM meta WHERE id=1'),...TABLES.map(t=>stmt(db,`SELECT * FROM ${t} ORDER BY id LIMIT 50001`))]);const state={revision:rows(result[0])[0].revision};TABLES.forEach((t,i)=>{state[t]=rows(result[i+1]);if(state[t].length>50000)throw new DomainError('Register exceeds snapshot capacity; export and upgrade before continuing','capacity');});return state;}
async function relevant(db,op){const s=emptyState(),p=op.payload,queries=[];const q=(t,where,...args)=>queries.push([t,stmt(db,`SELECT * FROM ${t} WHERE ${where}`,...args)]);
 switch(op.type){
 case 'customer.save':q('customers','id=? OR phone=?',p.id,phone(p.phone));break;
 case 'service.save':q('services','id=?',p.id);break;
 case 'settings.save':q('shop_settings','id=?','shop');break;
 case 'order.create':q('orders','id=?',p.id);if(p.customer)q('customers','id=? OR phone=?',p.customer.id,phone(p.customer.phone));else q('customers','id=?',p.customer_id);if(!Array.isArray(p.items)||!p.items.length||p.items.length>40||p.items.some(i=>!i||typeof i!=='object'||Array.isArray(i)))throw new DomainError('Add 1–40 valid service lines');q('services',`id IN (${p.items.map(()=>'?').join(',')})`,...p.items.map(x=>x.service_id));break;
 case 'order.update':case 'order.stage':q('orders','id=?',p.id);q('payments','order_id=?',p.id);break;
 case 'payment.add':case 'payment.reverse':q('orders','id=?',p.order_id);q('payments','order_id=?',p.order_id);break;
 }
 const r=await db.batch(queries.map(x=>x[1]));queries.forEach(([t],i)=>s[t].push(...rows(r[i])));return s;
}
function write(db,{table,row,insert}){if(!TABLES.includes(table))throw Error('Invalid internal table');const keys=Object.keys(row);if(insert)return stmt(db,`INSERT INTO ${table} (${keys.join(',')}) VALUES (${keys.map(()=>'?').join(',')})`,...keys.map(k=>row[k]));const fields=keys.filter(k=>k!=='id');return stmt(db,`UPDATE ${table} SET ${fields.map(k=>k+'=?').join(',')} WHERE id=?`,...fields.map(k=>row[k]),row.id);}
async function mutate(db,op){validateEnvelope(op);const hash=await digest(op);const existing=await first(db,'SELECT hash,revision FROM mutation_log WHERE id=?',op.id);if(existing){if(existing.hash!==hash)return error('id_reused','Operation ID reused with different data',409);return json({revision:existing.revision,replayed:true});}
 const current=await first(db,'SELECT revision FROM meta WHERE id=1');if(current.revision!==op.base_revision)return error('conflict','Server changed; resolve pending work before retrying',409);
 const state=await relevant(db,op),updates=changes(state,op),rev=op.base_revision+1;
 try{await db.batch([
  stmt(db,'INSERT INTO mutation_guard(id,ok) VALUES (?, (SELECT CASE WHEN revision=? THEN 1 ELSE 0 END FROM meta WHERE id=1))',op.id,op.base_revision),
  ...updates.map(x=>write(db,x)),...changeStatements(db,rev,updates),stmt(db,'UPDATE meta SET revision=? WHERE id=1',rev),stmt(db,'INSERT INTO mutation_log VALUES (?,?,?,?)',op.id,hash,rev,new Date().toISOString()),stmt(db,'DELETE FROM mutation_guard WHERE id=?',op.id)
 ]);return json({revision:rev,replayed:false});}
 catch(e){const prev=await first(db,'SELECT hash,revision FROM mutation_log WHERE id=?',op.id);if(prev)return prev.hash===hash?json({revision:prev.revision,replayed:true}):error('id_reused','Operation ID reused',409);const latest=await first(db,'SELECT revision FROM meta WHERE id=1');if(latest.revision!==op.base_revision)return error('conflict','Server changed; resolve pending work',409);if(/constraint/i.test(String(e)))return error('conflict','Record constraint failed; review pending work',409);throw e;}
}
export async function handle(request,env,{authenticate=authorize}={}){const url=new URL(request.url);if(!url.pathname.startsWith('/api/')){
 if(!env.ASSETS)return new Response('Not found',{status:404});const asset=await env.ASSETS.fetch(request);const headers=new Headers(asset.headers);headers.set('Content-Security-Policy',"default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; connect-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'self'");headers.set('X-Content-Type-Options','nosniff');headers.set('Referrer-Policy','no-referrer');headers.set('X-Frame-Options','DENY');headers.set('Permissions-Policy','camera=(), microphone=(), geolocation=()');return new Response(asset.body,{status:asset.status,headers});}
 if(!await authenticate(request,env))return error('unauthorized','Sign in to the owner register',401);
 if(!env.DB)return error('configuration','Database not configured',503);
 try{
  if(request.method==='POST'&&url.pathname==='/api/order-tracking')return await ownerTracking(request,env.DB);
  if(request.method==='GET'&&url.pathname==='/api/session'){const m=await first(env.DB,'SELECT revision FROM meta WHERE id=1');return json({authenticated:true,schema_version:1,revision:m.revision});}
  if(request.method==='GET'&&url.pathname==='/api/snapshot')return json(await snapshot(env.DB));
  if(url.pathname.startsWith('/api/mobile/'))return mobileRoute(request,env);
  if(request.method==='POST'&&url.pathname==='/api/mutations'){
   if(request.headers.get('Origin')!==url.origin||!request.headers.get('Content-Type')?.toLowerCase().startsWith('application/json'))return error('forbidden','Same-origin JSON requests only',403);
   if(Number(request.headers.get('Content-Length'))>65536)return error('too_large','Request too large',413);
   // Read with a hard cap even when Content-Length is absent.
   const reader=request.body?.getReader();if(!reader)return error('invalid','Missing body',400);let size=0,parts=[];while(true){const {done,value}=await reader.read();if(done)break;size+=value.byteLength;if(size>65536){await reader.cancel();return error('too_large','Request too large',413);}parts.push(value);}const body=new Uint8Array(size);let offset=0;for(const p of parts){body.set(p,offset);offset+=p.length;}let op;try{op=JSON.parse(new TextDecoder().decode(body));}catch{return error('invalid','Invalid JSON',400);}return await mutate(env.DB,op);
  }
  return error('not_found','Endpoint not found',404);
 }catch(e){if(e instanceof DomainError)return error(e.code,e.message,e.code==='conflict'?409:e.code==='capacity'?507:400);return error('unavailable','Database temporarily unavailable; keep local queue and retry',503);}
}
export default {fetch(request,env){return handle(request,env);}};
