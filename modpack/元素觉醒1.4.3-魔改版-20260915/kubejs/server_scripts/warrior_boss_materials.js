// Count player kills once, independently of the existing trophy and blueprint rolls.
var TncSalvageRules = Java.loadClass('net.minecraft.world.level.GameRules')
var tncSalvageByBoss = {}
global.tncBossSalvage.forEach(function(r) { tncSalvageByBoss[r.boss] = r })
EntityEvents.death(function(e) {
  var mob = e.entity
  var key = String(mob.type)
  var mat = tncSalvageByBoss[key]
  var prism = global.tncPrismBosses[key]
  if ((!mat && !prism) || mob.level.isClientSide() || mob.persistentData.getBoolean('tncWarSalvaged')) return
  if (!mob.level.getGameRules().getBoolean(TncSalvageRules.RULE_DOMOBLOOT)) return
  if (key === 'tnc:dark_mage' && mob.isClone()) return
  // The prologue actor shares the real boss's entity type.
  if (key === 'tnc:yan_dark' && (mob.persistentData.hasUUID('TncYanPrologueActor') || String(mob.level.dimension) === 'tnc:yan_prologue')) return
  var p = e.source.getEntity()
  if (!p) p = mob.getKillCredit()
  if (!p || !p.isPlayer() || p.isSpectator() || p.isCreative()) return
  mob.persistentData.putBoolean('tncWarSalvaged',true)
  var seal = {"mowziesmobs:ferrous_wroughtnaut": "ferrous_wroughtnaut", "mowziesmobs:frostmaw": "frostmaw", "twilightforest:naga": "naga", "twilightforest:lich": "lich", "cataclysm:amethyst_crab": "amethyst_crab", "cataclysm:netherite_monstrosity": "netherite_monstrosity", "block_factorys_bosses:kraken": "kraken", "cataclysm:ignis": "ignis", "torchesbecomesunlight:frost_nova": "frost_nova", "tnc:void_devourer": "void_devourer", "tnc:flame_titan": "flame_titan", "tnc:water_leviathan": "water_leviathan", "tnc:dark_mage": "dark_mage", "tnc:apollo": "apollo", "tnc:yan_dark": "yan_dark", "tnc:stone_lancer": "stone_lancer", "tnc:canglan_warlord": "canglan_warlord", "bossesunleashed:celestial_jellyfish": "celestial_jellyfish"}[key]
  if (seal) p.server.runCommandSilent("advancement grant "+p.username+" only tnc:mage_path/"+seal)
  var count = prism ? global.tncPrismCount : 1
  p.give(Item.of(prism ? 'kubejs:war_magic_prism' : mat.id, count))
  p.tell('§6首领战利品 · '+(prism || mat.source)+' §f掉落 §b'+(prism ? '魔·棱晶' : mat.name)+' ×'+count)
})

// Stronger trophies can substitute downward. Refined stock is never itself salvage.
ServerEvents.tags('item',function(e) {
  global.tncBossSalvage.forEach(function(r) {
    for (var grade=1; grade<=r.grade; grade++) e.add('kubejs:war_salvage/'+grade,r.id)
  })
})
ServerEvents.recipes(function(e) {
  var stocks = global.tncWarStocks
  var metal = ['','minecraft:iron_ingot','minecraft:gold_ingot','minecraft:diamond']
  for (var i=1;i<=3;i++) {
    e.shapeless(stocks[i],['#kubejs:war_salvage/'+i,metal[i]]).id(stocks[i])
  }
  // A deterministic alternative to lucky direct drops. Exact provenance matters here.
  var baseByBoss = {}
  global.tncTrophies.forEach(function(r) {
    var mat = tncSalvageByBoss[r.boss]
    baseByBoss[r.boss] = r.id
    var frame = ['','minecraft:iron_ingot','minecraft:gold_ingot','minecraft:diamond'][mat.grade]
    e.shaped(r.id,[' M ','MFM',' S '],{M:mat.id,F:frame,S:stocks[mat.grade]}).id('kubejs:smith/'+r.id.split(':')[1])
  })
  global.tncLegendary.forEach(function(r) {
    var mat = tncSalvageByBoss[r.boss]
    e.shaped(r.id,['MPM','STS','M M'],{M:mat.id,P:stocks[2],S:stocks[3],T:baseByBoss[r.boss]})
      .id('kubejs:smith/'+r.id.split(':')[1])
  })
})
