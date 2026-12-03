// Run only from a trusted computer with Wrangler authenticated to the correct account.
import {randomBytes,createHash,pbkdf2Sync} from 'node:crypto';
import {mkdtempSync,writeFileSync,rmSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {spawnSync} from 'node:child_process';
import {createInterface} from 'node:readline/promises';
import {Writable} from 'node:stream';
if(!process.stdin.isTTY)throw Error('Use an interactive terminal.');
let muted=false;const output=new Writable({write(chunk,_,cb){if(!muted)process.stdout.write(chunk);cb();}});
const rl=createInterface({input:process.stdin,output,terminal:true});
async function secret(prompt){process.stdout.write(prompt);muted=true;try{return await rl.question('');}finally{muted=false;process.stdout.write('\n');}}
let dir;
try {
 const username=(await rl.question('Owner username: ')).trim().toLowerCase();
 if(!/^[a-z0-9_][a-z0-9_.-]{2,63}$/.test(username))throw Error('Invalid username');
 const useLink=process.argv.includes('--setup-link');let sql,link;
 if(useLink){const token=randomBytes(32).toString('hex'),hash=createHash('sha256').update(token).digest('hex'),exp=Math.floor(Date.now()/1000)+3600;sql="INSERT INTO owner_bootstrap(id,username,token_hash,expires_at) SELECT 1,'"+username+"','"+hash+"',"+exp+" WHERE NOT EXISTS(SELECT 1 FROM owner_accounts) ON CONFLICT(id) DO UPDATE SET username=excluded.username,token_hash=excluded.token_hash,expires_at=excluded.expires_at;";link='https://tldc.pages.dev/admin/#setup='+token;}
 else {const password=await secret('Password (hidden): '),confirm=await secret('Confirm password (hidden): ');if(password!==confirm||password.length<12||password.length>128)throw Error('Passwords must match and contain 12–128 characters');const salt=randomBytes(24),hash=pbkdf2Sync(password,salt,100000,32,'sha256').toString('hex');sql="INSERT INTO owner_accounts(username,salt,password_hash,updated_at) SELECT '"+username+"','"+salt.toString('hex')+"','"+hash+"',"+Math.floor(Date.now()/1000)+" WHERE NOT EXISTS(SELECT 1 FROM owner_accounts);";}
 rl.close();dir=mkdtempSync(join(tmpdir(),'tldc-owner-'));const file=join(dir,'provision.sql');writeFileSync(file,sql,{mode:0o600});
 const wrangler=join(process.cwd(),'node_modules','wrangler','bin','wrangler.js');const r=spawnSync(process.execPath,[wrangler,'d1','execute','tldc-db','--remote','--file',file,'--json'],{encoding:'utf8'});if(r.status!==0)throw Error('Wrangler provisioning failed. Confirm the connected account, D1 binding and npm install.');
 const parsed=JSON.parse(r.stdout);const results=Array.isArray(parsed)?parsed:[parsed];if(!results.some(x=>x.success===true&&x.meta?.changes===1))throw Error('No owner was created: an account may already exist.');
 console.log(link?'Private one-time setup link (expires in 1 hour; do not share): '+link:'Owner created. Sign in at https://tldc.pages.dev/admin/');
} finally {rl.close();if(dir)rmSync(dir,{recursive:true,force:true});}
