import {readFileSync,writeFileSync,readdirSync} from 'node:fs';
const list=readdirSync('dist/assets'),js=list.filter(f=>f.endsWith('.js')),css=list.filter(f=>f.endsWith('.css'));
if(js.length!==1||css.length!==1)throw Error('Expected one JS and one CSS bundle, rebuild first.');
const script=readFileSync('dist/assets/'+js[0],'utf8').replace(/<\/script/gi,'<\\/script');
const style=readFileSync('dist/assets/'+css[0],'utf8').replace(/<\/style/gi,'<\\/style');
writeFileSync('ZeroPay-Dashboard.html','<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>ZeroPay — Pay offline. Track smart.</title><style>'+style+'</style></head><body><div id="root"></div><script type="module">'+script+'</script></body></html>');
console.log('Created ZeroPay-Dashboard.html');
