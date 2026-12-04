// Android owner-app API. All predicates are allowlisted here so the APK never
// contains database-specific SQL or credentials. The existing web endpoints
// remain the canonical write path.
export const MOBILE_TABLES=['customers','services','orders','order_items','payments','status_history','shop_settings'];
const ALLOWED=new Set(MOBILE_TABLES);
const HEADERS={'Content-Type':'application/json; charset=utf-8','Cache-Control':'no-store','X-Content-Type-Options':'nosniff','Referrer-Policy':'no-referrer','X-Frame-Options':'DENY'};
const json=(data,status=200)=>new Response(JSON.stringify(data),{status,headers:HEADERS});
const rows=r=>r?.results??[];
const stmt=(db,sql,...args)=>db.prepare(sql).bind(...args);
const first=(db,sql,...args)=>stmt(db,sql,...args).first();

function istContext(date=new Date()){
  const shifted=new Date(date.getTime()+330*60000);
  const y=shifted.getUTCFullYear(),m=String(shifted.getUTCMonth()+1).padStart(2,'0'),d=String(shifted.getUTCDate()).padStart(2,'0');
  const start=new Date(Date.UTC(y,shifted.getUTCMonth(),shifted.getUTCDate())-330*60000).toISOString();
  const end=new Date(Date.UTC(y,shifted.getUTCMonth(),shifted.getUTCDate()+1)-330*60000).toISOString();
  return {business_date:`${y}-${m}-${d}`,today_start:start,today_end:end,server_time:date.toISOString()};
}
function cleanLimit(v,fallback=200,max=500){const n=Number(v);return Number.isInteger(n)&&n>0?Math.min(n,max):fallback;}
function chunk(list,n=80){const out=[];for(let i=0;i<list.length;i+=n)out.push(list.slice(i,i+n));return out;}
async function byIds(db,table,ids){if(!ALLOWED.has(table)||!ids.length)return [];const unique=[...new Set(ids.filter(Boolean))];const out=[];for(const part of chunk(unique)){const q=part.map(()=>'?').join(',');out.push(...rows(await db.prepare(`SELECT * FROM ${table} WHERE id IN (${q})`).bind(...part).all()));}return out;}
async function byOrderIds(db,table,ids){if(!ALLOWED.has(table)||!ids.length)return [];const unique=[...new Set(ids.filter(Boolean))];const out=[];for(const part of chunk(unique)){const q=part.map(()=>'?').join(',');out.push(...rows(await db.prepare(`SELECT * FROM ${table} WHERE order_id IN (${q})`).bind(...part).all()));}return out;}
async function related(db,orders){
  const ids=orders.map(o=>o.id);
  const [items,payments,history]=await Promise.all([
    byOrderIds(db,'order_items',ids),
    byOrderIds(db,'payments',ids),
    byOrderIds(db,'status_history',ids)
  ]);
  return {items,payments,history};
}
function dedupe(rows,key='id'){const map=new Map();for(const r of rows)map.set(r[key],r);return [...map.values()];}

async function aggregates(db,ist){
  const [booked,received,outstanding]=await db.batch([
    stmt(db,"SELECT COALESCE(SUM(total_paise),0) AS paise FROM orders WHERE status<>'cancelled' AND created_at>=? AND created_at<?",ist.today_start,ist.today_end),
    stmt(db,'SELECT COALESCE(SUM(amount_paise),0) AS paise FROM payments WHERE paid_at>=? AND paid_at<?',ist.today_start,ist.today_end),
    stmt(db,`SELECT COALESCE(SUM(o.total_paise-COALESCE((SELECT SUM(p.amount_paise) FROM payments p WHERE p.order_id=o.id),0)),0) AS paise
      FROM orders o WHERE o.status<>'cancelled' AND o.total_paise>COALESCE((SELECT SUM(p.amount_paise) FROM payments p WHERE p.order_id=o.id),0)`)
  ]);
  return {
    today_booked_paise:rows(booked)[0]?.paise??0,
    today_received_paise:rows(received)[0]?.paise??0,
    outstanding_paise:rows(outstanding)[0]?.paise??0
  };
}

export function changeStatements(db,revision,updates){
  return updates.map(({table,row})=>stmt(db,'INSERT INTO change_log(revision,table_name,row_id,action) VALUES(?,?,?,?)',revision,table,row.id,'upsert'));
}

async function bootstrap(db){
  const ist=istContext();
  const head=await db.batch([stmt(db,'SELECT revision FROM meta WHERE id=1'),stmt(db,'SELECT COALESCE(MAX(seq),0) AS seq FROM change_log')]);
  const revision=rows(head[0])[0]?.revision??0;
  const changeSeq=rows(head[1])[0]?.seq??0;
  const [services,shop,recentCustomers,recentOrders,openOrders,outstanding,todayPayments,todayCreated,totals]=await Promise.all([
    stmt(db,'SELECT * FROM services ORDER BY sort_order,id').all(),
    stmt(db,"SELECT * FROM shop_settings WHERE id='shop'").all(),
    stmt(db,'SELECT * FROM customers ORDER BY created_at DESC LIMIT 200').all(),
    stmt(db,'SELECT * FROM orders ORDER BY created_at DESC LIMIT 120').all(),
    stmt(db,"SELECT * FROM orders WHERE status NOT IN ('delivered','cancelled') ORDER BY created_at DESC LIMIT 500").all(),
    stmt(db,`SELECT o.* FROM orders o
      WHERE o.status<>'cancelled' AND o.total_paise-COALESCE((SELECT SUM(p.amount_paise) FROM payments p WHERE p.order_id=o.id),0)>0
      ORDER BY o.created_at DESC LIMIT 1000`).all(),
    stmt(db,'SELECT * FROM payments WHERE paid_at>=? AND paid_at<? ORDER BY paid_at DESC LIMIT 1000',ist.today_start,ist.today_end).all(),
    stmt(db,'SELECT * FROM orders WHERE created_at>=? AND created_at<? ORDER BY created_at DESC',ist.today_start,ist.today_end).all(),
    aggregates(db,ist)
  ]);
  let orders=dedupe([...rows(recentOrders),...rows(openOrders),...rows(outstanding),...rows(todayCreated)]);
  const todayRows=rows(todayPayments);
  const todayOrderIds=todayRows.map(p=>p.order_id);
  const todayOrders=await byIds(db,'orders',todayOrderIds);
  orders=dedupe([...orders,...todayOrders]);
  const customers=dedupe([...rows(recentCustomers),...await byIds(db,'customers',orders.map(o=>o.customer_id))]);
  const rel=await related(db,orders);
  return {
    revision,
    change_seq:changeSeq,
    schema_version:2,
    ...ist,
    ...totals,
    services:rows(services),
    shop_settings:rows(shop),
    customers,
    orders,
    order_items:rel.items,
    payments:dedupe([...rel.payments,...todayRows]),
    status_history:rel.history
  };
}

async function changes(db,url){
  const since=Number(url.searchParams.get('since')??0);
  const after=Number(url.searchParams.get('after')??0);
  const limit=cleanLimit(url.searchParams.get('limit'),200,500);
  if(!Number.isInteger(since)||since<0||!Number.isInteger(after)||after<0)return json({error:'invalid','message':'Invalid change cursor'},400);
  const current=(await first(db,'SELECT revision FROM meta WHERE id=1'))?.revision??0;
  if(current<since)return json({revision:current,reset_required:true,changes:[],has_more:false,change_seq:after});
  const logs=rows(await stmt(db,'SELECT seq,revision,table_name,row_id,action FROM change_log WHERE seq>? AND revision>? ORDER BY seq LIMIT ?',after,since,limit).all());
  const grouped={};
  for(const l of logs){if(ALLOWED.has(l.table_name))(grouped[l.table_name]??=[]).push(l.row_id);}
  const tables={};
  await Promise.all(MOBILE_TABLES.map(async t=>{tables[t]=grouped[t]?.length?await byIds(db,t,grouped[t]):[];}));
  const lookup={};for(const t of MOBILE_TABLES)for(const r of tables[t])lookup[t+':'+r.id]=r;
  const changes=[];for(const l of logs){const row=lookup[l.table_name+':'+l.row_id];if(row)changes.push({seq:l.seq,revision:l.revision,table:l.table_name,action:l.action,row});}
  const seq=logs.length?logs[logs.length-1].seq:after;
  return json({revision:current,change_seq:seq,changes,has_more:logs.length===limit});
}

async function page(db,url){
  const table=url.searchParams.get('table')??'';
  if(!ALLOWED.has(table))return json({error:'invalid','message':'Unknown table'},400);
  const after=url.searchParams.get('after')??'';
  const limit=cleanLimit(url.searchParams.get('limit'),200,500);
  const result=await stmt(db,`SELECT * FROM ${table} WHERE id>? ORDER BY id LIMIT ?`,after,limit).all();
  const data=rows(result);
  return json({table,rows:data,next_after:data.length?data[data.length-1].id:null,has_more:data.length===limit});
}

async function customer(db,url){
  const id=url.searchParams.get('id')??'';
  if(!id)return json({error:'invalid','message':'Customer id required'},400);
  const row=(await stmt(db,'SELECT * FROM customers WHERE id=?',id).all()).results?.[0];
  if(!row)return json({error:'not_found','message':'Customer not found'},404);
  const orders=rows(await stmt(db,'SELECT * FROM orders WHERE customer_id=? ORDER BY created_at DESC LIMIT 200',id).all());
  const rel=await related(db,orders);
  return json({customer:row,orders,order_items:rel.items,payments:rel.payments,status_history:rel.history});
}

async function searchCustomers(db,url){
  const q=(url.searchParams.get('q')??'').trim();
  if(q.length<2)return json({customers:[]});
  const limit=cleanLimit(url.searchParams.get('limit'),20,50);
  const like='%'+q.replace(/[\\%_]/g,'\\$&')+'%';
  const digits=q.replace(/\D/g,'');
  const out=await stmt(db,`SELECT * FROM customers
    WHERE name LIKE ? ESCAPE '\\' OR address LIKE ? ESCAPE '\\' OR (length(?)>0 AND phone LIKE ? ESCAPE '\\')
    ORDER BY updated_at DESC LIMIT ?`,like,like,digits,'%'+digits+'%',limit).all();
  return json({customers:rows(out)});
}

async function order(db,url){
  const id=url.searchParams.get('id')??'';
  if(!id)return json({error:'invalid','message':'Order id required'},400);
  const row=(await stmt(db,'SELECT * FROM orders WHERE id=?',id).all()).results?.[0];
  if(!row)return json({error:'not_found','message':'Order not found'},404);
  const customer=(await stmt(db,'SELECT * FROM customers WHERE id=?',row.customer_id).all()).results?.[0]??null;
  const rel=await related(db,[row]);
  return json({order:row,customer,order_items:rel.items,payments:rel.payments,status_history:rel.history});
}

export async function mobileRoute(request,env){
  const url=new URL(request.url);
  const db=env.DB;
  if(!db)return json({error:'configuration','message':'Database not configured'},503);
  try{
    if(request.method==='GET'&&url.pathname==='/api/mobile/session'){
      const head=await db.batch([stmt(db,'SELECT revision FROM meta WHERE id=1'),stmt(db,'SELECT COALESCE(MAX(seq),0) AS seq FROM change_log')]);
      const revision=rows(head[0])[0]?.revision??0;
      const changeSeq=rows(head[1])[0]?.seq??0;
      const ist=istContext();
      return json({authenticated:true,schema_version:2,revision,change_seq:changeSeq,...ist,...await aggregates(db,ist)});
    }
    if(request.method==='GET'&&url.pathname==='/api/mobile/bootstrap')return json(await bootstrap(db));
    if(request.method==='GET'&&url.pathname==='/api/mobile/changes')return await changes(db,url);
    if(request.method==='GET'&&url.pathname==='/api/mobile/page')return await page(db,url);
    if(request.method==='GET'&&url.pathname==='/api/mobile/customer')return await customer(db,url);
    if(request.method==='GET'&&url.pathname==='/api/mobile/customers')return await searchCustomers(db,url);
    if(request.method==='GET'&&url.pathname==='/api/mobile/order')return await order(db,url);
    return json({error:'not_found','message':'Endpoint not found'},404);
  }catch(e){
    return json({error:'unavailable','message':'Register temporarily unavailable'},503);
  }
}
