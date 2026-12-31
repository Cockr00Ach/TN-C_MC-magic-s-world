// Run with node tools/test_warrior_boss_materials.js. Emulates registration and player kills.
const fs = require('fs'), vm = require('vm'), assert = require('assert'), path = require('path')
const pack = path.join(__dirname,'../modpack')
const root = path.join(pack,fs.readdirSync(pack).find(n => n.endsWith('20260915')),'kubejs')
const read = file => fs.readFileSync(path.join(root,file),'utf8').replace(/^\uFEFF/,'')
const data = {}, items = new Map(), tags = {}, recipes = new Map(), deaths = [], callbacks = []
function stub() {}
stub.EVENT = {register(){}}
const ctx = vm.createContext({
  global:data, Java:{loadClass:()=>stub}, Item:{of:(id,count=1,...nbt)=>({id,count,nbt}), exists:()=>true},
  StartupEvents:{registry(type,f){f({create(id) {
    assert(!items.has(id),id)
    const entry = {displayName(){return this},maxStackSize(){return this},rarity(){return this},
      fireResistant(){return this},texture(ref){this.ref=ref;return this},tooltip(){return this}}
    items.set(id,entry)
    return entry
  }})}},
  EntityEvents:{death:f=>deaths.push(f),hurt(){}},
  ServerEvents:{tags(type,f){f({add(tag,id){(tags[tag] ||= new Set()).add(id)}})},recipes:f=>callbacks.push(f)}
})
function run(file){vm.runInContext(read(file+'.js'),ctx,{filename:file})}
for(const id of ['warrior_wear','warrior_legends','warrior_trophies','warrior_boss_materials']) run('startup_scripts/'+id)
run('server_scripts/warrior_boss_materials')
run('server_scripts/warrior_wear')
run('server_scripts/warrior_elemental_materials')
const recipe=(out,grid,key)=>({id(id){
  assert(!recipes.has(id),id)
  assert(!out.startsWith('kubejs:') || items.has(out),out)
  if(grid)assert.deepStrictEqual([...new Set(grid.join('').replace(/ /g,''))].sort(),Object.keys(key).sort())
  for(const input of Object.values(key)){
    assert(typeof input==='string',id)
    if(input.startsWith('#'))assert(tags[input.slice(1)]?.size,input)
    if(input.startsWith('kubejs:'))assert(items.has(input),input)
  }
  recipes.set(id,{out,grid,key})
}})
const removed = new Set()
const event={shaped:recipe,shapeless:(out,args)=>recipe(out,null,args),remove({id}) {
  assert(id && !removed.has(id),id)
  removed.add(id)
}}
for(const f of callbacks)f(event)
const tiers=JSON.parse(read('data/tnc/boss_tiers.json'))
const all=new Map(data.tncBossSalvage.map(r=>[r.boss,r.id]))
const prism='kubejs:war_magic_prism'
const seven=['flame_titan','water_leviathan','dark_mage','apollo','yan_dark','stone_lancer','canglan_warlord'].map(n=>'tnc:'+n)
assert.deepStrictEqual(Object.keys(data.tncPrismBosses).sort(),seven.sort())
assert.deepStrictEqual([...items.keys()].filter(id=>id.includes('prism')),[prism])
assert.strictEqual(all.size,77)
assert.strictEqual(all.get('tnc:volcanic_tortoise'),'kubejs:war_drop_tnc_volcanic_tortoise')
for(const key of Object.keys(data.tncPrismBosses)) {
  assert(!all.has(key))
  all.set(key,'kubejs:war_magic_prism')
}
for(const key of [...tiers.s,...tiers.a])assert(all.has(key),key)
function kill(type,options={}) {
  const result=[]
  const player={username:'TestPlayer',server:{runCommandSilent(cmd){assert(cmd.startsWith('advancement grant TestPlayer only tnc:mage_path/'))}},isPlayer:()=>true,isCreative:()=>options.creative,isSpectator:()=>options.spectator,give:i=>result.push(i),tell(){}}
  const evt={entity:{type,isClone:()=>options.clone,getKillCredit:()=>options.assisted?player:null,
    level:{dimension:options.dimension,isClientSide:()=>options.client,getGameRules:()=>({getBoolean:()=>!options.noLoot})},
    persistentData:{hasUUID:k=>k==='TncYanPrologueActor' && options.actor,getBoolean(k){return !!this[k]},putBoolean(k,v){this[k]=v}}},
    source:{getEntity:()=>options.noPlayer?null:player}}
  deaths[0](evt)
  deaths[0](evt)
  return result
}
for(const [type,id] of all) {
  assert.deepStrictEqual(kill(type),[{id,count:seven.includes(type)?2:1,nbt:[]}],type)
  for(const deny of ['creative','spectator','noPlayer','noLoot','client'])assert.deepStrictEqual(kill(type,{[deny]:true}),[])
}
assert.deepStrictEqual(kill('tnc:dark_mage',{clone:true}),[])
assert.deepStrictEqual(kill('tnc:yan_dark',{dimension:'tnc:yan_prologue'}),[])
assert.deepStrictEqual(kill('tnc:yan_dark',{actor:true}),[])
assert.deepStrictEqual(kill('minecraft:zombie'),[])
assert.deepStrictEqual(kill('tnc:apollo',{assisted:true,noPlayer:true}),[{id:prism,count:2,nbt:[]}])
for(const r of data.tncBossSalvage) {
  const texture=items.get(r.id).ref.split(':')[1]
  assert(fs.existsSync(path.join(root,'assets/kubejs/textures',texture+'.png')),texture)
  for(let grade=1;grade<=3;grade++)assert.strictEqual(tags['kubejs:war_salvage/'+grade].has(r.id),grade<=r.grade)
}
for(const r of data.tncSpecials) {
  const {key}=recipes.get(r.id)
  assert.strictEqual(key.B,r.stars===1?undefined:data.tncWarStocks[r.stars-1])
  assert.strictEqual(!!key.P,r.stars===4)
}
for(const r of [...data.tncTrophies,...data.tncLegendary]) {
  const craft=recipes.get('kubejs:smith/'+r.id.split(':')[1])
  assert.strictEqual(craft.key.M,all.get(r.boss))
}
for(const group of Object.values(tags))assert(!group.has(prism))
for(const {out,key} of recipes.values()){
  assert(!Object.values(key).includes(prism))
  assert.notStrictEqual(out,prism)
}
const elements=['fire','water','lightning','wind','earth','light','dark']
const jewelrySalvage=new Set()
for(const element of elements) {
  const tag='kubejs:relic_salvage/'+element
  assert.strictEqual(tags[tag].size,2)
  for(const drop of tags[tag]) {
    assert(tags['kubejs:war_salvage/2'].has(drop))
    jewelrySalvage.add(drop)
  }
  const heart='tnc:relic_'+element+'_heart'
  assert(removed.has(heart) && recipes.get(heart).out===heart)
  assert(!Object.values(recipes.get(heart).key).includes('minecraft:nether_star'))
  for(const slot of ['head','necklace','ring','wrist','belt','charm']) {
    const prefix='tnc:elemental_'+element+'_'+slot+'_t'
    for(let tier=1;tier<=5;tier++) {
      const id=prefix+tier
      assert.strictEqual(removed.has(id),tier>=3)
      if(tier<3){assert(!recipes.has(id)); continue}
      const {out,key}=recipes.get(id)
      assert.strictEqual(out,id)
      assert.strictEqual(key.B,prefix+(tier-1))
      assert.strictEqual(key.S,tier===5?'#'+tag:undefined)
    }
  }
}
assert.strictEqual(jewelrySalvage.size,14)
assert.strictEqual(removed.size,133)
assert.strictEqual(recipes.size,49+133)
const java=file=>fs.readFileSync(path.join(__dirname,'../src/main/java/com/tnc/tnc',file+'.java'),'utf8')
const wands=java('adventure/ElementWands')
const core=JSON.parse(read('data/tnc/recipes/mage_path/crystal_7_core.json'))
assert.strictEqual(core.ingredients.filter(i=>i.item===prism).length,1)
assert.strictEqual(core.result.item,'tnc:mana_crystal_7')
assert(wands.includes('case 5->6') && wands.includes('"tnc:mana_crystal_"+(rankFor(tier)+1)'))
assert(!wands.includes(prism),'Do not double-charge the prism at the wand bench')
const blanks=java('warrior/forge/BlankBenchBlock')
assert(!blanks.includes(prism))
const costs=[...blanks.matchAll(/new Trophy\("kubejs:war_stock_(\w+)",[^)]+,(\d+)\)/g)].map(m=>[m[1],Number(m[2])])
assert.deepStrictEqual(costs,[['elite',1],['elite',2],['epic',2],['sovereign',3],['epic',2]])
console.log(all.size,'bosses, 7 identical two-prism drops, 77 individual trophies,', recipes.size,'recipes, tier gates and exclusions passed')
