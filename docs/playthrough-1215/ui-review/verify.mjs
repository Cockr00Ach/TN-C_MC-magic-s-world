import { spawn } from 'node:child_process';
import { mkdtemp, readFile } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import assert from 'node:assert/strict';
import { setTimeout } from 'node:timers/promises';

const profile = await mkdtemp(join(tmpdir(), 'miracle-review-'));
const browser = spawn(process.argv[2], [
  '--headless', '--disable-gpu', '--remote-debugging-port=0',
  '--user-data-dir='+profile, '--no-first-run', '--window-size=1440,795',
  new URL('./样式对照.html', import.meta.url).href
], { stdio:'ignore', windowsHide:true });
try {
  let port;
  for (let i=0;i<80 && !port;i++) {
    try { port=(await readFile(join(profile,'DevToolsActivePort'),'utf8')).split(/\r?\n/)[0]; }
    catch { await setTimeout(125); }
  }
  assert(port,'Chromium did not start');
  const tabs=await (await fetch('http://127.0.0.1:'+port+'/json')).json();
  const sock=new WebSocket(tabs.find(t=>t.type==='page').webSocketDebuggerUrl);
  await new Promise(res=>sock.addEventListener('open',res,{once:true}));
  let seq=0;
  const failure=[];
  sock.addEventListener('message',e=>{
    const m=JSON.parse(e.data);
    if(m.method==='Runtime.exceptionThrown')failure.push(m.params.exceptionDetails);
  });
  function command(method,params={}) {
    const id=++seq;
    return new Promise((resolve,reject)=>{
      const handler=e=>{
        const m=JSON.parse(e.data);
        if(m.id!==id)return;
        sock.removeEventListener('message',handler);
        if(m.error)reject(m.error);
        else resolve(m.result);
      };
      sock.addEventListener('message',handler);
      sock.send(JSON.stringify({id,method,params}));
    });
  }
  async function check(expression){
    const out=await command('Runtime.evaluate',{expression,returnByValue:true});
    assert(!out.exceptionDetails,expression+' '+JSON.stringify(out.exceptionDetails));
    assert.equal(out.result.value,true,expression);
  }
  await command('Runtime.enable');
  let ready=false;
  for(let i=0;i<50 && !ready;i++){
    const out=await command('Runtime.evaluate',{expression:"document.documentElement?.dataset.ready === 'true'",returnByValue:true});
    ready=out.result.value;
    if(!ready) await setTimeout(100);
  }
  assert(ready,JSON.stringify(failure));
  await check("document.querySelector('[data-kit]').click(), document.querySelector('[data-kit]').disabled");
  await check("document.querySelector('[data-go=atlas]').click(), document.querySelectorAll('[data-node]').length === 6");
  await check("document.querySelector('[data-node=\"5\"]').click(), document.querySelector('.item-parchment').textContent.includes('0 / 3')");
  for(let i=1;i<=3;i++){
    await check("document.querySelectorAll('[data-node]')["+i+"].click(), document.querySelector('[data-obtain]').click(), document.querySelectorAll('.path-node.ticked').length === "+i);
  }
  await check("document.querySelector('[data-node=\"5\"]').click(), document.querySelector('.item-parchment').textContent.includes('3 / 3')");
  await check("document.querySelector('[data-node=\"2\"]').click(), document.querySelector('[data-obtain]').click(), document.querySelector('[data-node=\"5\"]').click(), document.querySelector('.item-parchment').textContent.includes('2 / 3')");
  await check("document.querySelector('[data-path=\"5\"]').click(), document.querySelector('[data-stage=\"2\"]').click(), document.querySelector('[data-node=\"0\"]').click(), document.querySelector('.mapdetail h2').textContent === '星髓晶'");
  await check("document.querySelectorAll('[data-path]').length === 6");
  let totalStages = 0;
  for (let pathIndex=0;pathIndex<6;pathIndex++){
    await check("document.querySelectorAll('[data-path]')["+pathIndex+"].click(), document.querySelectorAll('[data-stage]').length >= 3");
    const {result}=await command('Runtime.evaluate',{expression:"document.querySelectorAll('[data-stage]').length",returnByValue:true});
    for(let stageIndex=0;stageIndex<result.value;stageIndex++){
      await check("document.querySelectorAll('[data-stage]')["+stageIndex+"].click(), document.querySelector('.path-node.end').click(), document.querySelector('.mapdetail h2').textContent===document.querySelector('.path-node.end b').textContent");
      totalStages++;
    }
  }
  assert.equal(totalStages,23);
  await check("document.querySelector('[data-path=\"0\"]').click(), document.querySelector('[data-stage=\"4\"]').click(), document.querySelector('.path-node.end b').textContent === '元素留名'");
  await check("document.querySelector('[data-path=\"1\"]').click(), document.querySelector('[data-stage=\"2\"]').click(), document.querySelector('.path-node.end b').textContent === '王座试锋'");
  await check("document.querySelector('[data-path=\"3\"]').click(), document.querySelector('[data-stage=\"2\"]').click(), document.querySelector('[data-kind=\"gap\"]') !== null");
  await check("document.querySelector('[data-page=book]').click(), document.querySelector('.scroll-pane') !== null && (document.querySelector('[data-track]').click(), true) && document.querySelector('.detail-footer .note').textContent.includes('已选中')");
  await check("document.querySelector('[data-tab=rank]').click(), document.querySelector('[data-line=\"1\"]').click(), document.querySelector('.task-meta').textContent.includes('100')");
  await check("document.querySelector('[data-tab=jobs]').click(), document.querySelector('[data-line=\"1\"]').click(), document.querySelector('.active-step strong').textContent.includes('回酒馆交付')");
  await check("document.querySelector('[data-page=ref]').click(), document.querySelector('[data-ref=\"4\"]').click(), document.querySelectorAll('[data-q]').length === 61");
  await check("document.querySelector('[data-q=\"1\"]').click(), document.querySelector('.ref-label').innerText.includes('自然深渊')");
  await check("Array.from(document.images).every(i=>i.complete && i.naturalWidth>0)");
  await check("document.querySelector('[data-page=contracts]').click(), document.querySelectorAll('.order-row').length === 33");
  await check("document.querySelector('[data-contract-tier=中级]').click(), document.querySelectorAll('.order-row').length === 8");
  await check("document.querySelector('[data-contract-tier=高级]').click(), document.querySelectorAll('.order-row').length === 7");
  await check("document.querySelector('[data-contract-tier=特级]').click(), document.querySelectorAll('.order-row').length === 7");
  await check("document.querySelector('[data-contract-id=leviathan]').click(), document.querySelector('.order-objective').textContent.includes('入水')");
  await check("document.querySelector('[data-go=bosses]').click(), document.querySelectorAll('.boss-table tbody tr').length === 107");
  await check("document.querySelector('[data-boss-tier=初级]').click(), document.querySelectorAll('.boss-table tbody tr').length === 5");
  await check("document.querySelector('[data-boss-tier=中级]').click(), document.querySelectorAll('.boss-table tbody tr').length === 25");
  await check("document.querySelector('[data-boss-tier=高级]').click(), document.querySelectorAll('.boss-table tbody tr').length === 47");
  await check("document.querySelector('[data-boss-tier=特级]').click(), document.querySelectorAll('.boss-table tbody tr').length === 28");
  await check("document.querySelector('[data-boss-tier=剧情与场景]').click(), document.querySelectorAll('.boss-table tbody tr').length === 2");
  await check("document.querySelector('[data-page=book]').click(), document.querySelector('[data-tab=jobs]').click(), document.querySelector('[data-track]').click(), document.querySelector('.detail-footer .note').textContent.includes('已选中')");
  assert.deepEqual(failure,[]);
  sock.close();
  console.log('Homepage, collection, roadmap, handbook and reference interactions passed.');
} finally {
  browser.kill();
}


