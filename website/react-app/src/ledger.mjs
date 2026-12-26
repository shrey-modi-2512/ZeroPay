export const statuses = ['PENDING','CONFIRMED','FAILED','UNKNOWN','LEGACY','RECORDED'];
export const money = paise => new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR'}).format(paise / 100);
export const labelStatus = s => ({PENDING:'Awaiting review',CONFIRMED:'User confirmed',FAILED:'Bank failure reported',UNKNOWN:'Uncertain',LEGACY:'Legacy · review',RECORDED:'Manual record'}[s] || s);
export function parseSnapshot(input) {
  if (!input || input.schemaVersion !== 1 || input.currency !== 'INR' || !Array.isArray(input.records)) throw Error('This is not a ZeroPay activity JSON export.');
  if (input.records.length > 50000) throw Error('Export exceeds 50,000 records.');
  const ids = new Set();
  const records = input.records.map((r,i) => {
    if (!r || typeof r.id !== 'string' || !r.id || ids.has(r.id) || typeof r.amount !== 'string' || !/^\d{1,8}(\.\d{1,2})?$/.test(r.amount) || Number(r.amount)<=0 || !Number.isSafeInteger(r.timestamp) || r.timestamp<0 || r.timestamp>8640000000000000 || !statuses.includes(r.status) || !['PAYMENT','EXPENSE','INCOME'].includes(r.kind) || !['GUIDED','AUTO','MANUAL','LEDGER','ADVANCED'].includes(r.method) || typeof r.category!=='string' || r.category.length>100 || !r.category.trim()) throw Error('Invalid activity record at row '+(i+1));
    if ((r.kind==='PAYMENT' && (r.status==='RECORDED' || r.method==='LEDGER')) || (r.kind!=='PAYMENT' && (r.status!=='RECORDED' || r.method!=='LEDGER'))) throw Error('Inconsistent activity at row '+(i+1));
    ids.add(r.id);
    const [whole,fraction=''] = r.amount.split('.');
    return {id:r.id, amount:r.amount, paise:Number(whole)*100+Number(fraction.padEnd(2,'0')),timestamp:r.timestamp,status:r.status,kind:r.kind,method:r.method,category:r.category};
  });
  return {records:records.sort((a,b)=>b.timestamp-a.timestamp),exportedAt:Number.isSafeInteger(input.exportedAt)?input.exportedAt:null,timeZone:typeof input.timeZone==='string'?input.timeZone:null};
}
export const counted = r => r.kind==='PAYMENT'?r.status==='CONFIRMED':r.status==='RECORDED';
export function windows(period,now=new Date()) {
  const today=new Date(now.getFullYear(),now.getMonth(),now.getDate());
  const day=(offset,h=0)=>new Date(today.getFullYear(),today.getMonth(),today.getDate()+offset,h).getTime();
  const dayLabel=(offset,format)=>new Intl.DateTimeFormat('en-IN',format).format(new Date(day(offset)));
  if(period==='Daily') return Array.from({length:6},(_,i)=>({label:i*4+'h',start:day(0,i*4),end:day(0,(i+1)*4)}));
  if(period==='Monthly') return Array.from({length:6},(_,i)=>({label:dayLabel(-29+i*5,{day:'numeric',month:'short'}),start:day(-29+i*5),end:day(-24+i*5)}));
  return Array.from({length:7},(_,i)=>({label:dayLabel(i-6,{weekday:'short'}),start:day(i-6),end:day(i-5)}));
}
export function summarize(records,period,now=new Date()) {
  const buckets=windows(period,now);
  const inRange=records.filter(r=>counted(r)&&r.timestamp>=buckets[0].start&&r.timestamp<buckets.at(-1).end);
  const outgoing=inRange.filter(r=>r.kind!=='INCOME'), incoming=inRange.filter(r=>r.kind==='INCOME');
  const sum=items=>items.reduce((n,r)=>n+r.paise,0);
  const bars=buckets.map(b=>({...b,paise:sum(outgoing.filter(r=>r.timestamp>=b.start && r.timestamp<b.end))}));
  const groups=new Map();
  outgoing.forEach(r=>groups.set(r.category,(groups.get(r.category)||0)+r.paise));
  return {bars,spent:sum(outgoing),income:sum(incoming),count:outgoing.length,categories:[...groups].sort((a,b)=>b[1]-a[1])};
}
export function demoSnapshot(now=Date.now()) {
  const d=new Date(now);
  const row=(id,offset,amount,category,kind='PAYMENT',status='CONFIRMED',method='MANUAL')=>({id:String(id),amount,category,kind,status,method,timestamp:new Date(d.getFullYear(),d.getMonth(),d.getDate()-offset,Math.min(d.getHours(),10),0).getTime()});
  return parseSnapshot({schemaVersion:1,currency:'INR',exportedAt:now,records:[
    row(1,0,'125.00','Food'),row(2,0,'75.00','Travel','PAYMENT','CONFIRMED','MANUAL'),
    row(3,1,'499.00','Shopping'),row(4,2,'299.00','Bills'),row(5,3,'600.00','Other','EXPENSE','RECORDED','LEDGER'),
    row(6,4,'2500.00','Income','INCOME','RECORDED','LEDGER'),row(7,6,'150.00','Food'),
    row(8,10,'850.00','Shopping'),row(9,17,'1500.00','Bills'),row(10,0,'40.00','Food','PAYMENT','PENDING'),row(11,4,'100.00','Other','PAYMENT','FAILED')
  ]});
}

export const labelMethod = m => ({GUIDED:'Guided',MANUAL:'Manual',AUTO:'Earlier version',ADVANCED:'Earlier version',LEDGER:'Local ledger'}[m] || m);
