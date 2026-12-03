import {mkdir,readFile,writeFile,cp,rm} from 'node:fs/promises';
const out='dist/embedded'; await rm(out,{recursive:true,force:true}); await mkdir(out+'/public',{recursive:true}); await cp('src',out+'/src',{recursive:true});
const names=['index.html','style.css','app.js','domain.js','store.js','sw.js','manifest.webmanifest','icon.svg'];
const mime={html:'text/html; charset=utf-8',js:'text/javascript; charset=utf-8',css:'text/css; charset=utf-8',webmanifest:'application/manifest+json',svg:'image/svg+xml'};
const assets={};for(const name of names)assets['/'+name]={body:await readFile('public/'+name,'utf8'),type:mime[name.split('.').pop()]};
await cp('public/domain.js',out+'/public/domain.js');
await writeFile(out+'/embedded-assets.js','export const assets = '+JSON.stringify(assets)+';\n');
await cp('scripts/deploy-entry.js',out+'/deploy-entry.js');
console.log('Embedded Worker modules generated at '+out);
