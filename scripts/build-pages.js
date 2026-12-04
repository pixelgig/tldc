import {cp,mkdir,rm,writeFile,readFile} from 'node:fs/promises';
await rm('dist',{recursive:true,force:true});await cp('public','dist',{recursive:true});await mkdir('dist/_worker.js',{recursive:true});
for(const p of ['worker.js','mobile.js','auth.js','account.js','pages-entry.js'])await cp('src/'+p,'dist/_worker.js/'+p);
await cp('public/domain.js','dist/_worker.js/domain.js');
const w='dist/_worker.js/worker.js';await writeFile(w,(await readFile(w,'utf8')).replace("../public/domain.js","./domain.js"));
await writeFile('dist/_worker.js/index.js',"export {default} from './pages-entry.js';\n");
await writeFile('dist/_routes.json',JSON.stringify({version:1,include:['/*'],exclude:[]}));
