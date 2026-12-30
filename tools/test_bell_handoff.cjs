const assert=require('node:assert/strict'),vm=require('node:vm'),fs=require('node:fs'),path=require('node:path')
const k=process.argv[2]||path.join(__dirname,'..','modpack',fs.readdirSync(path.join(__dirname,'..','modpack')).find(x=>x.endsWith('20260915')),'kubejs')
const script=fs.readFileSync(path.join(k,'server_scripts/world/tnc_bell_handoff.js'),'utf8')
const bell='tnc:main/s2_bell',wall='tnc:main/s2_wall'
function run(progress,{retired=false,started=true,finished=false,side=false,decline=false,auto=false}={}){
  const active=new Set(started?[bell]:[]),done=new Set()
  if(finished){done.add(bell);active.delete(bell)}
  const state={activeQuests:()=>({contains:x=>active.has(x.id)}),completedQuests:()=>({contains:x=>done.has(x.id)}),
    getProgress:(q,o)=>{assert.equal(q.id,bell);assert.equal(o,'thin_the_tide');return progress}}
  let reward=0,tracked=side?'side':bell,startedWall=0,tick,direction
  const player={getUUID:()=>1,serverLevel:()=>1,persistentData:{putString:(key,value)=>{direction=value}}}
  const classes={QuestDataManager:{INSTANCE:{getQuest:()=>({isPresent:()=>!retired})}},
    ResourceLocation:{parse:id=>({id,equals:value=>value===id})},
    QuestSavedData:{get:()=>({getPlayerTracked:()=>tracked})},
    QuestManager:{getPlayerState:()=>({isPresent:()=>true,get:()=>({questState:()=>state})}),
      claimReward:(p,id)=>{assert.equal(id.id,bell);if(!decline){reward++;done.add(bell);active.delete(bell);if(auto)active.add(wall)}},
      startQuest:(p,id)=>{assert.equal(id.id,wall);startedWall++;active.add(wall);return true},
      setTracked:(p,id)=>{tracked=id.id}}}
  vm.runInNewContext(script,{Java:{loadClass:id=>classes[id.split('.').pop()]},ServerEvents:{tick:fn=>{tick=fn}},console:{warn:msg=>assert.fail(msg)}})
  for(let i=0;i<120;i++)tick({server:{players:[player]}})
  return {reward,startedWall,tracked,direction}
}
for (const test of [[11,{}],[12,{started:false}],[12,{retired:true}],[12,{decline:true}]])
  assert.deepEqual(run(...test),{reward:0,tracked:bell,startedWall:0,direction:undefined})
assert.deepEqual(run(12),{reward:1,tracked:wall,startedWall:1,direction:'zhuangquerang'})
assert.equal(run(12,{auto:true}).startedWall,0)
assert.equal(run(12,{finished:true}).reward,0)
assert.equal(run(12,{side:true}).tracked,'side')
console.log('8 bell handoff scenarios passed')
