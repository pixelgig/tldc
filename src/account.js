// Private application login: PBKDF2-SHA256, opaque hashed sessions, same-origin mutations.
const enc=new TextEncoder(), hex=b=>Array.from(b,x=>x.toString(16).padStart(2,'0')).join('');
const unhex=s=>Uint8Array.from(s.match(/.{2}/g),x=>parseInt(x,16));
const random=n=>hex(crypto.getRandomValues(new Uint8Array(n)));
const hash=async s=>hex(new Uint8Array(await crypto.subtle.digest('SHA-256',enc.encode(s))));
async function derive(password,salt){const k=await crypto.subtle.importKey('raw',enc.encode(password),'PBKDF2',false,['deriveBits']);return hex(new Uint8Array(await crypto.subtle.deriveBits({name:'PBKDF2',hash:'SHA-256',salt:unhex(salt),iterations:100000},k,256)));}
function equal(a,b){if(typeof a!=='string'||typeof b!=='string'||a.length!==b.length)return false;let d=0;for(let i=0;i<a.length;i++)d|=a.charCodeAt(i)^b.charCodeAt(i);return d===0;}
const stmt=(db,s,...a)=>db.prepare(s).bind(...a);
const now=()=>Math.floor(Date.now()/1000);
const json=(v,status=200,cookie)=>{const h=new Headers({'Content-Type':'application/json; charset=utf-8','Cache-Control':'no-store','X-Content-Type-Options':'nosniff'});if(cookie)h.set('Set-Cookie',cookie);return new Response(JSON.stringify(v),{status,headers:h});};
const fail=(message,status=400)=>json({message},status);
const cookie=(v,age)=>'__Host-tldc_session='+v+'; Path=/; Secure; HttpOnly; SameSite=Strict; Max-Age='+age;
function token(req){const c=req.headers.get('Cookie')?.match(/(?:^|;\s*)__Host-tldc_session=([a-f0-9]{64})(?:;|$)/)?.[1];const a=req.headers.get('Authorization')?.match(/^Bearer ([a-f0-9]{64})$/)?.[1];return c??a;}
export async function ownerSession(req,env){if(!env.DB)return null;const t=token(req);if(!t)return null;const r=await stmt(env.DB,'SELECT a.username,a.email,a.salt,a.password_hash FROM owner_sessions s JOIN owner_accounts a ON a.username=s.username WHERE s.token_hash=? AND s.expires_at>?',await hash(t),now()).first();return r??null;}
export async function ownerAuthorize(req,env){try{return (await ownerSession(req,env))?.username??null;}catch{return null;}}
async function body(req,allowOpaqueOrigin=false){if((!allowOpaqueOrigin&&req.headers.get('Origin')!==new URL(req.url).origin)||!req.headers.get('Content-Type')?.toLowerCase().startsWith('application/json'))throw Error('Same-origin JSON required');const reader=req.body?.getReader();if(!reader)throw Error('Missing body');let size=0,parts=[];for(;;){const {done,value}=await reader.read();if(done)break;size+=value.length;if(size>4096){await reader.cancel();throw Error('Request too large');}parts.push(value);}const b=new Uint8Array(size);let i=0;for(const p of parts){b.set(p,i);i+=p.length;}return JSON.parse(new TextDecoder().decode(b));}
async function limit(db,key){const t=now();const r=await stmt(db,'INSERT INTO owner_login_limits(key,window_start,attempts) VALUES(?,?,1) ON CONFLICT(key) DO UPDATE SET attempts=CASE WHEN window_start<=? THEN 1 ELSE attempts+1 END, window_start=CASE WHEN window_start<=? THEN excluded.window_start ELSE window_start END WHERE window_start<=? OR attempts<8 RETURNING attempts',key,t,t-900,t-900,t-900).first();return !!r;}
export async function accountRoute(req,env){const p=new URL(req.url).pathname;if(!env.DB)return fail('Register unavailable',503);const db=env.DB;
 try{
 if(p==='/api/account'&&req.method==='GET'){const a=await ownerSession(req,env);return a?json({username:a.username,email:a.email}):fail('Sign in required',401);}
 if(req.method!=='POST')return fail('Not found',404);
 let b;try{b=await body(req,p==='/api/mobile/login');}catch{return fail('Invalid request',400);}
 if(p==='/api/mobile/login'){
  if(typeof b.username!=='string'||typeof b.password!=='string'||b.username.length>64||b.password.length>128)return fail('Invalid login',400);
  const username=b.username.trim().toLowerCase();const a=await stmt(db,'SELECT * FROM owner_accounts WHERE username=?',username).first();
  if(!a)return fail('Invalid username or password',401);
  if(!await limit(db,'login:'+a.username))return fail('Too many attempts. Try again in 15 minutes.',429);
  if(!equal(await derive(b.password,a.salt),a.password_hash))return fail('Invalid username or password',401);
  const t=random(32),h=await hash(t),exp=now()+86400;
  await db.batch([stmt(db,'DELETE FROM owner_sessions WHERE expires_at<=?',now()),stmt(db,'INSERT INTO owner_sessions VALUES(?,?,?)',h,a.username,exp),stmt(db,'DELETE FROM owner_login_limits WHERE key=?','login:'+a.username)]);
  const m=await stmt(db,'SELECT revision FROM meta WHERE id=1').first();
  return json({token:t,expires_at:exp,username:a.username,revision:m?.revision??0,authenticated:true},200);
 }
 if(p==='/api/setup'){
  if(typeof b.setup_code!=='string'||!/^[a-f0-9]{64}$/.test(b.setup_code)||typeof b.password!=='string'||b.password.length<12||b.password.length>128)return fail('Invalid setup details');
  const h=await hash(b.setup_code),t=now();
  const setup=await stmt(db,'SELECT username FROM owner_bootstrap WHERE id=1 AND token_hash=? AND expires_at>? AND NOT EXISTS(SELECT 1 FROM owner_accounts)',h,t).first();
  if(!setup)return fail('Setup code invalid, expired or already used',403);
  const salt=random(24),ph=await derive(b.password,salt);
  const result=await db.batch([stmt(db,'INSERT INTO owner_accounts(username,salt,password_hash,updated_at) SELECT username,?,?,? FROM owner_bootstrap WHERE id=1 AND token_hash=? AND expires_at>? AND NOT EXISTS(SELECT 1 FROM owner_accounts)',salt,ph,t,h,t),stmt(db,'DELETE FROM owner_bootstrap WHERE id=1 AND token_hash=? AND EXISTS(SELECT 1 FROM owner_accounts)',h)]);
  return result[0].meta?.changes===1?json({ok:true}):fail('Setup already completed',409);
 }
 if(p==='/api/login'){
  if(typeof b.username!=='string'||typeof b.password!=='string'||b.username.length>64||b.password.length>128)return fail('Invalid login',400);
  const username=b.username.trim().toLowerCase();const a=await stmt(db,'SELECT * FROM owner_accounts WHERE username=?',username).first();
  // Unknown usernames are not permitted to create throttle rows.
  if(!a)return fail('Invalid username or password',401);
  if(!await limit(db,'login:'+a.username))return fail('Too many attempts. Try again in 15 minutes.',429);
  if(!equal(await derive(b.password,a.salt),a.password_hash))return fail('Invalid username or password',401);
  const t=random(32),h=await hash(t),exp=now()+86400;
  await db.batch([stmt(db,'DELETE FROM owner_sessions WHERE expires_at<=?',now()),stmt(db,'INSERT INTO owner_sessions VALUES(?,?,?)',h,a.username,exp),stmt(db,'DELETE FROM owner_login_limits WHERE key=?','login:'+a.username)]);
  return json({authenticated:true},200,cookie(t,86400));
 }
 if(p==='/api/logout'){const t=token(req);if(t)await stmt(db,'DELETE FROM owner_sessions WHERE token_hash=?',await hash(t)).run();return json({ok:true},200,cookie('',0));}
 if(p==='/api/account'){const a=await ownerSession(req,env);if(!a)return fail('Sign in required',401);
  if(typeof b.current_password!=='string'||b.current_password.length>128||typeof b.email!=='string'||b.email.length>254|| (b.email&&!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(b.email)))return fail('Invalid account details');
  if(!await limit(db,'account:'+a.username))return fail('Too many attempts. Try again in 15 minutes.',429);
  if(!equal(await derive(b.current_password,a.salt),a.password_hash))return fail('Current password is incorrect',400);
  if(b.new_password!=null&&typeof b.new_password!=='string')return fail('Invalid new password');
  const pass=b.new_password||'';if(pass&&(pass.length<12||pass.length>128))return fail('New password must be 12–128 characters');
  const salt=pass?random(24):a.salt, ph=pass?await derive(pass,salt):a.password_hash;
  const result=await db.batch([stmt(db,'UPDATE owner_accounts SET email=?,salt=?,password_hash=?,updated_at=? WHERE username=? AND password_hash=?',b.email.trim(),salt,ph,now(),a.username,a.password_hash),...(pass?[stmt(db,'DELETE FROM owner_sessions WHERE username=?',a.username)]:[]),stmt(db,'DELETE FROM owner_login_limits WHERE key=?','account:'+a.username)]);
  if(result[0].meta?.changes!==1)return fail('Account changed; sign in again',409);
  return json({ok:true,reauthenticate:!!pass},200,pass?cookie('',0):undefined);
 }
 return fail('Not found',404);
 }catch{return fail('Account service temporarily unavailable',503);}
}
