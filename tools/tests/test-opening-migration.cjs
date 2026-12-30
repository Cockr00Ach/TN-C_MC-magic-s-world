// Run the shipped KubeJS login and guide callbacks against representative save states.
const assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path'),vm=require('node:vm')
const dir=process.argv[2]||path.resolve(__dirname,'../../modpack/元素觉醒1.4.3-魔改版-20260915/kubejs/server_scripts/world')
const ids=new Map(),id=n=>{if(!ids.has(n))ids.set(n,{equals:x=>x===ids.get(n),toString:()=>n});return ids.get(n)}
const key=n=>id('tnc:main/'+n)
for(const mode of ['new','old','mixed','done','tracked','casino']){
    let active=new Set(),done=new Set(),props=new Map(),tracked=null,dirty=false,login,tick
    if(mode!=='new'){active.add(key('s2_bell'));active.add(key('self_talk'));done.add(key('s1_self'));tracked=key('s2_bell')}
    if(mode==='mixed'||mode==='tracked'){done.add(key('s2_gate_magic'));active.add(key('s2_02'))}
    if(mode==='tracked')tracked=key('casino_first')
    if(mode==='casino')done.add(key('casino_first'))
    if(mode==='done')done.add(key('s2_15'))
    const before=[...done]
    active.contains=active.has;done.contains=done.has;active.remove=active.delete
    const state={completedQuests:()=>done,activeQuests:()=>active}
    const manager={getTeamState(){},getPlayerState:()=>({isPresent:()=>true,get:()=>({questState:()=>state})}),
        startQuest:(p,q)=>{assert.equal(q,key('casino_first'));active.add(q)},requestFullSync(){},setTracked:(p,q)=>tracked=q}
    const saved={getPlayerTracked:()=>tracked,setPlayerTracked:(u,q)=>tracked=q,setDirty:()=>dirty=true}
    const context={PlayerEvents:{loggedIn:f=>login=f,tick:f=>tick=f},Java:{loadClass:n=>n.endsWith('QuestManager')?manager:n.endsWith('QuestSavedData')?{get:()=>saved}:{parse:id}}}
    const player={serverLevel(){},getUUID(){},level:{dimension:'island'},tickCount:20,
        persistentData:{remove:k=>props.delete(k),putString:(k,v)=>props.set(k,v),getString:k=>props.get(k)}}
    for(const name of ['tnc_quest_start','tnc_story_guide'])vm.runInNewContext(fs.readFileSync(path.join(dir,name+'.js'),'utf8'),context)
    for(let i=0;i<2;i++){login({player});tick({player})}
    assert.deepEqual([...done],before)
    assert.equal(active.has(key('casino_first')),mode!=='casino')
    assert(!active.has(key('s2_bell'))&&!active.has(key('self_talk'))&&!active.has(key('s1_self')))
    assert.equal(tracked,mode==='tracked'?key('casino_first'):mode==='mixed'?key('s2_02'):null)
    assert.equal(dirty,mode!=='new')
    assert.equal(active.has(key('s2_02')),mode==='mixed'||mode==='tracked')
}
console.log('6 login/track scenarios passed, including repeat migration and side quest tracking')
