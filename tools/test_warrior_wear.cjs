const fs=require('fs'),vm=require('vm'),assert=require('assert'),k=process.argv[2]
let points=0,enrolled=true,check
class Player {getUUID(){return 1}}
class Gate {constructor(v){return v}}
Gate.EVENT={register:v=>check=v.canEquip}
const player=new Player(),ref={entity:()=>player},labels={},recipes=[],tags=[]
const ctx={Java:{loadClass:n=>n.endsWith('CanEquipCallback')?Gate:n.endsWith('ServerPlayer')?Player:n.endsWith('TriState')?{DEFAULT:1,FALSE:0}:{get:()=>({points:()=>points,enrolled:()=>enrolled})}},
StartupEvents:{registry:(_,f)=>f({create:id=>{
 assert(!labels[id]);labels[id]=[]
 const chain=new Proxy({},{get:(_,key)=>v=>{if(key==='tooltip')labels[id].push(v);if(key==='texture')assert(fs.existsSync(k+'/assets/kubejs/textures/item/'+v.split('/')[1]+'.png'));return chain}})
 return chain
}})},ServerEvents:{tags:(_,f)=>f({add:(s,id)=>tags.push(id)}),recipes:f=>f({shaped:(id,shape,mat)=>({id:x=>recipes.push(JSON.stringify(mat))})})},EntityEvents:{hurt(){},death(){}}}
ctx.global=ctx
for(const type of ['startup','server'])for(const file of ['wear','trophies','legends'])vm.runInNewContext(fs.readFileSync(k+'/'+type+'_scripts/warrior_'+file+'.js','utf8'),ctx)
assert.equal(Object.keys(labels).length,46)
assert.equal(new Set(recipes).size,16)
assert.equal(new Set(tags).size,28)
let counts={}
for(const id in labels){
 let line=labels[id].find(x=>x.includes('★')),n=line.match(/★/g).length
 let min=[0,200,1000,3000,10000][n]
 assert(line.endsWith('≥ '+min))
 counts[min]=(counts[min]||0)+1
 for(const [p,w,ok] of [[min-1,true,false],[min,true,true],[10000,false,false],[10000,true,true]]){
 points=p;enrolled=w;assert.equal(check({id},ref),Number(ok));assert.equal(ctx.tncWearOk(player,id),ok)
 }
}
assert.equal(check({id:'minecraft:stick'},ref),1)
console.log('46 pass',counts)
