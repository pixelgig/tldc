// Fail closed. Only signed Cloudflare Access JWTs for this application and owner are accepted.
const cache=new Map();
function decode(s){return Uint8Array.from(atob(s.replaceAll('-','+').replaceAll('_','/').padEnd(Math.ceil(s.length/4)*4,'=')),x=>x.charCodeAt(0));}
function json(s){return JSON.parse(new TextDecoder().decode(decode(s)));}
export async function authorize(request,env,fetcher=fetch){
 try{
  const issuer=String(env.ACCESS_TEAM_DOMAIN??'').replace(/\/$/,'');
  if(!/^https:\/\/[a-z0-9-]+\.cloudflareaccess\.com$/.test(issuer)||!env.ACCESS_AUD||!env.OWNER_EMAIL)return null;
  const token=request.headers.get('Cf-Access-Jwt-Assertion');if(!token||token.length>16000)return null;
  const parts=token.split('.');if(parts.length!==3)return null;
  const [h,p,s]=parts;const header=json(h),claims=json(p),now=Math.floor(Date.now()/1000);
  if(header.alg!=='RS256'||typeof header.kid!=='string'||claims.iss!==issuer||!(Array.isArray(claims.aud)?claims.aud:[claims.aud]).includes(env.ACCESS_AUD)||!Number.isFinite(claims.exp)||claims.exp<=now||!Number.isFinite(claims.iat)||claims.iat>now+60||(claims.nbf!=null&&(!Number.isFinite(claims.nbf)||claims.nbf>now+60))||typeof claims.email!=='string'||claims.email.toLowerCase()!==env.OWNER_EMAIL.trim().toLowerCase())return null;
  let entry=cache.get(issuer);if(!entry||entry.expires<Date.now()||!entry.keys.some(k=>k.kid===header.kid)){
   const res=await fetcher(issuer+'/cdn-cgi/access/certs',{redirect:'error',signal:AbortSignal.timeout(5000)});if(!res.ok)return null;
   const {keys}=await res.json();if(!Array.isArray(keys))return null;entry={keys,expires:Date.now()+300000};cache.set(issuer,entry);
  }
  const jwk=entry.keys.find(k=>k.kid===header.kid&&k.kty==='RSA');if(!jwk)return null;
  const key=await crypto.subtle.importKey('jwk',jwk,{name:'RSASSA-PKCS1-v1_5',hash:'SHA-256'},false,['verify']);
  return await crypto.subtle.verify('RSASSA-PKCS1-v1_5',key,decode(s),new TextEncoder().encode(h+'.'+p))?claims.email.toLowerCase():null;
 }catch{return null;}
}