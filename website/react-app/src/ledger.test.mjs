import test from 'node:test';
import assert from 'node:assert/strict';
import {parseSnapshot,summarize,demoSnapshot,windows} from './ledger.mjs';
const now=new Date(2026,11,24,15,0);
const mk=(id,amount,status,kind='PAYMENT',timestamp=now.getTime())=>({id,amount,status,kind,timestamp,method:kind==='PAYMENT'?'MANUAL':'LEDGER',category:'Food'});
const snap=(records)=>parseSnapshot({schemaVersion:1,currency:'INR',records});
test('Only reviewed outgoing payments and manual expenses count; income separate',()=>{
 const {records}=snap([mk('1','1.10','CONFIRMED'),mk('2','500','PENDING'),mk('3','9','FAILED'),mk('4','5.99','RECORDED','EXPENSE'),mk('5','20','RECORDED','INCOME'),mk('6','100','UNKNOWN'),mk('7','7','LEGACY')]);
 for(const p of ['Daily','Weekly','Monthly']){const s=summarize(records,p,now);assert.equal(s.spent,709);assert.equal(s.income,2000);assert.equal(s.bars.reduce((a,b)=>a+b.paise,0),709);}
});
test('Monthly window is exactly trailing 30 calendar dates and excludes tomorrow',()=>{const b=windows('Monthly',now);assert.equal(new Date(b[0].start).getDate(),25);const s=summarize(snap([mk('1','1','CONFIRMED','PAYMENT',b[0].start-1),mk('2','2','CONFIRMED','PAYMENT',b[0].start),mk('3','3','CONFIRMED','PAYMENT',b.at(-1).end)]).records,'Monthly',now);assert.equal(s.spent,200);});
test('Reject duplicate id, invalid status, nonnumeric amount, malformed schema',()=>{for(const rows of [[mk('1','1','CONFIRMED'),mk('1','1','CONFIRMED')],[mk('2','NaN','CONFIRMED')],[mk('3','1','SUCCESS')],[mk('4','1','RECORDED')]])assert.throws(()=>snap(rows));assert.throws(()=>parseSnapshot({records:[]}));});
test('Demonstration has review and completed items',()=>{const d=demoSnapshot(now.getTime());assert.ok(d.records.some(r=>r.status==='PENDING'));assert.ok(summarize(d.records,'Weekly',now).spent>0)});

test('Guided and legacy modes can import without changing totals',()=>{
 const records=snap([{...mk('1','2','CONFIRMED'),method:'GUIDED'},{...mk('2','3','CONFIRMED'),method:'AUTO'}]).records;
 assert.equal(summarize(records,'Daily',now).spent,500);
});
