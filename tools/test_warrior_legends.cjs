const vm=require('vm'),fs=require('fs'),assert=require('assert')
let hurt,death,r,war=true,sneak=true,now=100,drops=[],fx=[],moves=[],buff=[],heal=0,fire=0
class Enemy {isPlayer(){return false} equals(t){return t===this} isAlive(){return true} hasLineOfSight(){return true} push(x){moves.push(x)} setSecondsOnFire(n){fire=n}}
const list=a=>({size:()=>a.length,get:i=>a[i]})
const effects={remove:id=>buff.push("-"+id),add:id=>buff.push(id)}
const mobs=Array.from({length:8},(_,i)=>Object.assign(new Enemy(),{x:i?2:1,y:0,z:0,potionEffects:effects}))
const p={removeEffect:effects.remove,x:0,y:0,z:0,level:{getGameTime:()=>now,getEntitiesWithin:()=>list(mobs),spawnParticles:id=>fx.push(id)},getLookAngle:()=>({x:1,z:0}),heal:n=>heal=n,potionEffects:effects,isPlayer:()=>true,isShiftKeyDown:()=>sneak,isAlliedTo:()=>false,isCreative:()=>false,isSpectator:()=>false,equals:q=>q===p,getMainHandItem(){},getUUID(){},give:id=>drops.push(id),tell(){},hasLineOfSight:()=>true}
const ctx={Math:Object.create(Math),Java:{loadClass:n=>n.endsWith('Enemy')?Enemy:n.endsWith('AABB')?class {}:{family:()=>({name:()=>'HAMMER'}),get:()=>({enrolled:()=>war,getAllEquipped:()=>list([{stack:()=>r}])})}},StartupEvents:{registry(){}},ServerEvents:{tags(){}},EntityEvents:{death:f=>death=f,hurt:f=>hurt=f},Item:{of:id=>id}}
ctx.global=ctx
ctx.tncWearOk=()=>war
ctx.tncWearLabel=()=>"test"
for(const folder of ['startup','server'])vm.runInNewContext(fs.readFileSync(process.argv[2]+'/'+folder+'_scripts/warrior_legends.js','utf8'),ctx)
const e={source:{getEntity:()=>p,getDirectEntity:()=>p},entity:mobs[0],damage:1}
for(r of ctx.tncLegendary){
 let ready=0,rolled=false;fx=[];moves=[];buff=[];drops=[]
 p.persistentData={getLong:()=>ready,putLong:(k,v)=>ready=v}
 e.entity.type=r.boss;e.entity.persistentData={getBoolean:()=>rolled,putBoolean:()=>rolled=true}
 ctx.Math.random=()=>.05;death(e);assert(!drops.length);rolled=false;ctx.Math.random=()=>.049;death(e);death(e);assert.deepEqual(drops,[r.id])
 war=false;hurt(e);war=true;sneak=false;hurt(e);assert(!ready);sneak=true;hurt(e);assert.equal(ready,now+r.cd*20);let n=fx.length;assert(n>0)
 const old=r;r=ctx.tncLegendary.find(x=>x!==old);hurt(e);assert.equal(fx.length,n);r=old
 if(r.skill==='展翼')assert.equal(buff.length,3)
 if(r.skill==='火柱')assert.equal(fire,6)
 if(r.skill==='收魂')assert.equal(heal,6)
 if(r.skill==='霜牢')assert.equal(buff.length,8)
 if(r.skill==='深渊冲击')assert(moves[0]>0)
 if(r.skill==='风暴牵引')assert(moves[0]<0)
 if(r.skill==='熔铸')assert.deepEqual(buff,['minecraft:absorption','minecraft:fire_resistance'])
 if(r.skill==='失重')assert.equal(buff.length,16)
 if(r.skill==='踏阵')assert(moves.length===8 && buff.includes('minecraft:strength'))
 if(r.skill==='淬毒')assert(buff.includes('-minecraft:poison') && buff.length===10)
 if(r.skill==='列阵')assert.deepEqual(buff,['minecraft:resistance','minecraft:speed'])
 if(r.skill==='孤猎'){
   assert.deepEqual(buff,['minecraft:wither'])
   p.level.getEntitiesWithin=()=>list([mobs[0]])
   ctx.tncLegendCast(p,mobs[0],r)
   assert(buff.includes('minecraft:strength'))
   p.level.getEntitiesWithin=()=>list(mobs)
 }
}
assert.equal(ctx.tncLegendary.length,12)
console.log('12 legends passed')
