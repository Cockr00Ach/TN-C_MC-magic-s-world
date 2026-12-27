// Exercise the installed JS against the actual generated quest and dialogue graph.
const fs = require('node:fs'), path = require('node:path'), vm = require('node:vm')
const assert = require('node:assert/strict')
const root = path.resolve(__dirname, '../..')
const pack = path.join(root, 'modpack', fs.readdirSync(path.join(root,'modpack')).find(n=>n.startsWith('元素觉醒')), 'kubejs')
const read = p=>fs.readFileSync(p,'utf8')
const folder = path.join(root,'src/main/resources/data/tnc/dialogues')
const scenes = fs.readdirSync(folder).filter(f=>/^(self|zhuangquerang|cava|huai|zuowang)(_\d+)?\.txt$/.test(f)).map(f=>{
    const src=read(path.join(folder,f))
    const tags=key=>Array.from(src.matchAll(new RegExp('^@'+key+' (.+)$','gm')),m=>m[1].trim())
    const [npc,seq]=f.slice(0,-4).split('_')
    assert.deepEqual(tags('id'),['tnc:'+f.slice(0,-4)])
    assert(tags('quest').length<=1 && !tags('activate').length)
    if(f==='self.txt'){
        const ticks=src.split(/\r?\n/).filter(s=>!s.startsWith('#')&&s.includes('|'))
            .reduce((sum,s)=>sum+Math.min(120,Math.max(48,26+2*Array.from(s.split('|')[1]).length)),0)
        assert(ticks<=550)
    }
    return {npc,seq:Number(seq||0),needs:tags('requires'),blocks:tags('excludes'),tasks:tags('quest')}
}).sort((a,b)=>b.seq-a.seq)
let handler,tracked,kills=0,claims=0
const ids=new Map(), parse=s=>{
    if(!ids.has(s))ids.set(s,{toString:()=>s,equals:o=>String(o)===s})
    return ids.get(s)
}
const done=new Set(),active=new Set(['tnc:main/s1_self']),data=new Map()
const contains=set=>({contains:id=>set.has(String(id))})
const state={completedQuests:()=>contains(done),activeQuests:()=>contains(active),getProgress:()=>kills}
const player={tickCount:20,level:{dimension:"tnc:skyhaven"},serverLevel:()=>1,getUUID:()=>1,persistentData:{contains:k=>data.has(k),remove:k=>data.delete(k),getString:k=>data.get(k)||'',putString:(k,v)=>data.set(k,v)}}
const manager={
    getPlayerState:()=>({isPresent:()=>true,get:()=>({questState:()=>state})}),
    setTracked:(p,id)=>tracked=id,startQuest:(p,id)=>!!active.add(String(id)),
    claimReward:(p,id)=>{assert.equal(kills,12);claims++;done.add(String(id));return active.delete(String(id))}
}
const classes={QuestManager:manager,QuestSavedData:{get:()=>({getPlayerTracked:()=>tracked})},ResourceLocation:{parse}}
vm.runInNewContext(read(path.join(pack,'server_scripts/world/tnc_story_guide.js')),
    {Java:{loadClass:s=>classes[s.split('.').pop()]},PlayerEvents:{tick:f=>handler=f}})
const tick=()=>handler({player})
let current='tnc:main/s1_self'
const records=[]
while(current){
    assert(!done.has(current))
    const q=JSON.parse(read(path.join(pack,'data/tnc/whisperingquests/tasks/main',current.split('/')[1]+'.json')))
    assert.equal(q.id,current)
    assert(q.enabled&&!q.sync_with_team&&!q.repeatable)
    records.push(...q.rewards.filter(r=>r.item).map(r=>r.item))
    tick()
    assert.equal(String(tracked),current)
    assert(active.has(current))
    const selected=[...new Set(scenes.map(s=>s.npc))].map(n=>scenes.find(s=>s.npc===n&&s.needs.every(k=>done.has(k))&&!s.blocks.some(k=>done.has(k))))
    assert(selected.every(Boolean))
    const tasks=selected.flatMap(s=>s.tasks)
    if(q.objectives[0].type==='kill'){
        assert.deepEqual(tasks,[])
        kills=11;tick();assert(!done.has(current));kills=12;tick()
    }else{
        assert.deepEqual(tasks,[current])
        if(current!=='tnc:main/s1_self')assert.equal('tnc:'+data.get('TncStoryDirectionPending'),q.npc.entity_type)
        assert.equal('tnc:'+selected.find(s=>s.tasks.includes(current)).npc,q.npc.entity_type)
        active.delete(current);done.add(current)
    }
    assert(q.next.length<=1)
    current=q.next[0]
    // Every other step simulates a dropped handoff or relog.
    if(current && done.size%2===0)active.add(current)
}
tick()
assert.equal(done.size,18);assert.equal(claims,1);assert.equal(active.size,0)
assert.deepEqual(records,['qianqing','1','2','3','4'].map(n=>'tnc:zhengshi_'+n))
done.delete('tnc:main/s4_stones');data.clear();tracked=parse('other:side');tick()
assert.equal(String(tracked),'other:side')
console.log('18 steps, all NPC gates, automatic resume, side tracking, 12 kills, opening timing and 5 records passed')

