const fs=require('fs'),vm=require('vm'),assert=require('assert')
const k=process.argv[2], ctx={Math:Object.create(Math),Java:{loadClass:()=>({get:()=>({enrolled:()=>war,getAllEquipped:()=>({size:()=>2,get:()=>({stack:()=>r})})})})},StartupEvents:{registry:(_,f)=>f({create:id=>{ids.push(id);return chain}})},EntityEvents:{death:f=>death=f,hurt:f=>hurt=f},Item:{of:id=>id}}
let war=false,death,hurt,r,ids=[],drops=[],effects=[],now=100
const chain=new Proxy({},{get:()=>()=>chain})
ctx.global=ctx
ctx.tncWearOk=()=>war
ctx.tncWearLabel=()=>"test"
for(const dir of ['startup','server'])vm.runInNewContext(fs.readFileSync(k+'/'+dir+'_scripts/warrior_trophies.js','utf8'),ctx)
assert.equal(new Set(ids).size,18)
function actor(player){let data={};return {persistentData:{getLong:k=>data[k]||0,putLong:(k,v)=>data[k]=v,getBoolean:k=>data[k],putBoolean:(k,v)=>data[k]=v},isPlayer:()=>player,isLiving:()=>true,isAlliedTo:()=>false,equals:x=>false,isCreative:()=>false,isSpectator:()=>false,give:id=>drops.push(id),tell:()=>{},level:{getGameTime:()=>now},getUUID:()=>1,potionEffects:{add:(...args)=>effects.push([player,...args])}}}
for(r of ctx.tncTrophies){
 const p=actor(true),m=actor(false);m.type=r.boss;drops=[];effects=[]
 let e={source:{getEntity:()=>p},entity:m,damage:1}
 ctx.Math.random=()=>r.chance/100+.001;death(e);assert.equal(drops.length,0)
 ctx.Math.random=()=>r.chance/100-.001;e.entity=Object.assign(actor(false),{type:r.boss});death(e);death(e);assert.deepEqual(drops,[r.id])
 if(r.trigger==='hurt')e={source:{getEntity:()=>m},entity:p,damage:1}
 war=false;hurt(e);assert.equal(effects.length,0);war=true;hurt(e);hurt(e);assert.deepEqual(effects,[[!r.target,r.effect,r.ticks,r.amp]])
 now+=r.cooldown;hurt(e);assert.equal(effects.length,2)
 assert(JSON.parse(fs.readFileSync(k+'/data/accessories/tags/items/'+r.slot+'.json')).values.includes(r.id))
}
console.log('18 mock event cases passed')
