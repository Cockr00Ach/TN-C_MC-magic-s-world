const assert = require('node:assert/strict')
const fs = require('node:fs')
const vm = require('node:vm')
const path = require('node:path')
const root = path.join(__dirname, '..')
const k = process.argv[2] || path.join(root,'modpack',fs.readdirSync(path.join(root,'modpack')).find(p=>p.endsWith('20260915')),'kubejs')
const assets = path.join(root,'src/main/resources/assets/tnc')
const tags = new Map(), recipes = new Map(), globalData = {}
const ctx = vm.createContext({
  global:globalData, StartupEvents:{registry(){}},Item:{exists:()=>true},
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
assert.equal(recipes.size,150)
assert.equal(tags.size,26)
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
    assert.ok(t>=1&&t<=5)
    assert.ok(['coat','boots'].includes(piece))
    const root='tnc:warrior_'+school+'_'+piece+'_'
    const expected=t===1
      ? {template:'tnc:relic_'+school+'_grain',base:'#kubejs:raiment/base_'+(piece==='coat'?'chestplate':'boots'),addition:'minecraft:leather'}
      : t===2
      ? {template:'kubejs:war_stock_elite',base:root+'1',addition:'minecraft:iron_ingot'}
      : t===3
      ? {template:'kubejs:war_stock_epic',base:root+'2',addition:'tnc:relic_'+school+'_grain'}
      : t===4
      ? {template:'kubejs:war_stock_epic',base:root+'3',addition:'tnc:relic_'+school+'_heart'}
      : {template:'kubejs:war_magic_prism',base:root+'4',addition:'tnc:relic_'+school+'_heart'}
    assert.deepEqual(r,expected)
    if(t===1)assert.ok(tags.has(r.base))
    assert.ok(!seen.has(JSON.stringify(r)))
    seen.add(JSON.stringify(r))
    continue
  }
  assert.ok(ordinary.includes(school))
  assert.ok(!JSON.stringify(r).includes('prism'))
  if(t===1) assert.match(r.base,/#kubejs:raiment\/base_/)
  else {
    assert.equal(r.base,id.slice(0,-1)+(t-1))
    assert.equal(r.template,globalData.tncWarStocks[Math.max(1,t-2)])
  }
  if(t>=3)assert.equal(r.addition,'#kubejs:raiment/'+school+'/'+(t-2))
  for (const name of Object.values(r))if(name.startsWith('#'))assert.ok(tags.has(name))
  assert.ok(!seen.has(JSON.stringify(r)))
  seen.add(JSON.stringify(r))
}
for (const element of elements) for (const piece of ['coat','boots']) {
  assert.ok(recipes.has('tnc:warrior_'+element+'_'+piece+'_5'))
}
const models=fs.readdirSync(path.join(assets,'models/item')).filter(x=>/^warrior_(\w+)_(coat|boots)_[1-5]\.json$/.test(x))
assert.equal(models.length,102)
for(const name of models) {
  const model=JSON.parse(fs.readFileSync(path.join(assets,'models/item',name),'utf8'))
  const boss=!recipes.has('tnc:'+name.slice(0,-5))
  assert.equal(boss,/^warrior_(frost|abyss|forge|eclipse)_/.test(name))
  assert.equal(model.textures.layer1,'tnc:item/gear/raiment_frame_'+(boss?6:name.at(-6)))
  for(const layer of Object.values(model.textures))
    assert.ok(fs.existsSync(path.join(assets,'textures',layer.slice(4)+'.png')))
}
console.log('Validated 150 smithing recipes, 30 salvage choices, 3 forging stocks, 8 uncraftable boss pieces, 102 item models, and seven T5 elemental pairs.')
