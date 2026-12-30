const assert = require('node:assert/strict')
const fs = require('node:fs')
const vm = require('node:vm')
const path = require('node:path')
const root = path.join(__dirname, '..')
const k = process.argv[2] || path.join(root,'modpack',fs.readdirSync(path.join(root,'modpack')).find(p=>p.endsWith('20260915')),'kubejs')
const assets = path.join(root,'src/main/resources/assets/tnc')
const tags = new Map(), recipes = new Map(), globalData = {}
const ctx = vm.createContext({
  global:globalData, StartupEvents:{registry(){}},Item:{exists:id=>fs.existsSync(path.join(assets,'models/item',id.slice(4)+'.json'))},
  ServerEvents:{
    tags(kind,cb) {
      assert.equal(kind,'item')
      cb({add(tag,id) {
        const key='#'+tag
        if(!tags.has(key)) tags.set(key,[])
        assert.ok(!tags.get(key).includes(id))
        tags.get(key).push(id)
      }})
    },
    recipes(cb) {
      cb({smithing(output,template,base,addition) {
        assert.ok(!recipes.has(output))
        recipes.set(output,{template,base,addition})
        return {id(id){assert.equal(id,output)}}
      }})
    }
  }
})
for (let file of ['startup_scripts/warrior_boss_materials.js','server_scripts/warrior_raiment.js'])
  vm.runInContext(fs.readFileSync(path.join(k,file),'utf8'),ctx)
assert.equal(recipes.size,94)
assert.equal(tags.size,28)
assert.equal(Object.keys(globalData.tncPrismBosses).length,7)
assert.equal(globalData.tncPrismCount,2)
const ordinary=['jade','ember','goose','tide','sun','ironheart','ranger','duelist']
const elements=['fire','water','lightning','wind','earth','light','dark']
const choices=new Set()
for(const [name,options] of tags) {
  if(name.includes('forged_')) {
    const piece=name.split('_').at(-1)
    assert.deepEqual(options,ordinary.map(s=>'tnc:warrior_'+s+'_'+piece+'_5'))
    continue
  }
  if(name.includes('base_')) {assert.equal(options.length,4);continue}
  assert.equal(options.length,2)
  for (const id of options) {
    const mat=globalData.tncBossSalvage.find(m=>m.id===id)
    assert.ok(mat,id)
    assert.equal(mat.grade,Number(name.slice(-1)),id)
    assert.ok(!globalData.tncPrismBosses[mat.boss])
    choices.add(id)
  }
}
assert.equal(choices.size,30)
const seen=new Set()
for(const [id,r] of recipes) {
  const [_,school,piece,rank]=id.split('_'),t=Number(rank)
  if (elements.includes(school)) {
    assert.equal(t,5)
    assert.ok(['coat','hat'].includes(piece))
    assert.deepEqual(r,{template:'kubejs:war_magic_prism',base:'#kubejs:raiment/forged_'+piece,addition:'tnc:relic_'+school+'_heart'})
    assert.ok(tags.has(r.base))
    assert.ok(!seen.has(JSON.stringify(r)))
    seen.add(JSON.stringify(r))
    continue
  }
  assert.ok(['coat','hat'].includes(piece))
  assert.ok(ordinary.includes(school))
  assert.ok(!JSON.stringify(r).includes('prism'))
  if(t===1) assert.equal(r.base,'#kubejs:raiment/base_'+(piece==='coat'?'chestplate':'helmet'))
  else {
    assert.equal(r.base,id.slice(0,-1)+(t-1))
    assert.equal(r.template,globalData.tncWarStocks[Math.max(1,t-2)])
  }
  if(t>=3)assert.equal(r.addition,'#kubejs:raiment/'+school+'/'+(t-2))
  for (const name of Object.values(r))if(name.startsWith('#'))assert.ok(tags.has(name))
  assert.ok(!seen.has(JSON.stringify(r)))
  seen.add(JSON.stringify(r))
}
for (const element of elements) for (const piece of ['coat','hat']) {
  assert.ok(recipes.has('tnc:warrior_'+element+'_'+piece+'_5'))
}
const models=fs.readdirSync(path.join(assets,'models/item')).filter(x=>/^warrior_(\w+)_(coat|hat)_[1-5]\.json$/.test(x))
assert.equal(models.length,102)
for(const name of models) {
  const model=JSON.parse(fs.readFileSync(path.join(assets,'models/item',name),'utf8'))
  const boss=!recipes.has('tnc:'+name.slice(0,-5))
  assert.equal(boss,/^warrior_(frost|abyss|forge|eclipse)_/.test(name))
  assert.equal(model.textures.layer1,'tnc:item/gear/raiment_frame_'+(boss?6:name.at(-6)))
  for(const layer of Object.values(model.textures))
    assert.ok(fs.existsSync(path.join(assets,'textures',layer.slice(4)+'.png')))
}
const pools=[]
ctx.LootEntry={of:id=>id}
ctx.LootJS={modifiers(cb){cb({addLootTableModifier(tables){return {
  randomChance(chance){assert.ok(chance>0 && chance<1);return this},
  addWeightedLoot(entries){pools.push(entries)}
}}})}}
vm.runInContext(fs.readFileSync(path.join(k,'server_scripts/warrior_raiment_chests.js'),'utf8'),ctx)
assert.equal(pools.length,2)
pools.forEach((pool,i)=>{
  assert.equal(new Set(pool).size,16)
  for(const item of pool)assert.ok(recipes.has(item)&&item.endsWith('_'+(i+1)))
})
for (const name of [...ordinary,...elements,'frost','abyss','forge','eclipse']){
  const model=JSON.parse(fs.readFileSync(path.join(assets,'models/armor/warrior_'+name+'.json'),'utf8'))
  assert.ok(model.parts.find(p=>p.name==='head').boxes.length>=3)
  assert.ok(fs.existsSync(path.join(assets,'textures/models/armor/warrior_'+name+'_glow.png')))
}
console.log('Validated 94 smithing recipes, 30 salvage choices, 3 forging stocks, 8 uncraftable boss pieces, 102 item models, and seven T5 elemental pairs.')
