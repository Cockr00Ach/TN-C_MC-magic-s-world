// Keep the source stack's NBT (including fitted boots and custom names) using vanilla smithing.
// One shared recipe graph for the two pieces. The four boss sets have no crafting output.
var tncRaimentSchools = [
  ['jade','lime_dye', ['tnc_wind_general','twilightforest_naga'], ['iceandfire_lightning_dragon','twilightforest_ur_ghast'], ['cataclysm_scylla','cataclysm_maledictus']],
  ['ember','red_dye', ['tnc_volcanic_tortoise','cataclysm_aptrgangr'], ['mowziesmobs_ferrous_wroughtnaut','iceandfire_fire_dragon'], ['cataclysm_netherite_monstrosity','cataclysm_ignis']],
  ['goose','yellow_dye', ['cataclysm_the_watcher','cataclysm_the_prowler'], ['cataclysm_the_harbinger','mowziesmobs_umvuthi'], ['minecraft_ender_dragon','cataclysm_ender_guardian']],
  ['tide','cyan_dye', ['cataclysm_amethyst_crab','iceandfire_gorgon'], ['iceandfire_ice_dragon','block_factorys_bosses_kraken'], ['cataclysm_the_leviathan','minecraft_warden']],
  ['sun','white_dye', ['soulsweapons_returning_knight','twilightforest_lich'], ['mowziesmobs_sculptor','twilightforest_hydra'], ['cataclysm_ancient_remnant','minecraft_wither']]
  ,['ironheart','gray_dye', ['tnc_wind_general','cataclysm_amethyst_crab'], ['mowziesmobs_ferrous_wroughtnaut','iceandfire_lightning_dragon'], ['cataclysm_ancient_remnant','cataclysm_maledictus']]
  ,['ranger','orange_dye', ['cataclysm_the_watcher','cataclysm_the_prowler'], ['mowziesmobs_ferrous_wroughtnaut','iceandfire_lightning_dragon'], ['cataclysm_ender_guardian','cataclysm_the_leviathan']]
  ,['duelist','purple_dye', ['twilightforest_naga','soulsweapons_returning_knight'], ['twilightforest_hydra','mowziesmobs_sculptor'], ['cataclysm_maledictus','cataclysm_ender_guardian']]
]
var tncRaimentElements = ['fire','water','lightning','wind','earth','light','dark']
ServerEvents.tags('item',function(e) {
  tncRaimentSchools.forEach(function(row) {
    for (var grade=1;grade<=3;grade++) {
      row[grade+1].forEach(function(part) {
        e.add('kubejs:raiment/'+row[0]+'/'+grade,'kubejs:war_drop_'+part)
      })
    }
  })
  ;['chestplate','boots'].forEach(function(slot) {
    ;['leather','chainmail','golden','iron'].forEach(function(m) {
      e.add('kubejs:raiment/base_'+slot,'minecraft:'+m+'_'+slot)
    })
  })
})
ServerEvents.recipes(function(e) {
  if (!Item.exists('tnc:warrior_fire_coat_1')) return
  var stocks=global.tncWarStocks
  tncRaimentSchools.forEach(function(row) {
    ;['coat','boots'].forEach(function(piece) {
      var root='tnc:warrior_'+row[0]+'_'+piece+'_'
      var base='#kubejs:raiment/base_'+(piece==='coat'?'chestplate':'boots')
      e.smithing(root+1, 'minecraft:'+row[1], base, 'minecraft:leather').id(root+1)
      e.smithing(root+2, stocks[1], root+1, 'minecraft:iron_ingot').id(root+2)
      for (var tier=3;tier<=5;tier++)
        e.smithing(root+tier,stocks[tier-2],root+(tier-1),'#kubejs:raiment/'+row[0]+'/'+(tier-2)).id(root+tier)
    })
  })
  tncRaimentElements.forEach(function(element) {
    ;['coat','boots'].forEach(function(piece) {
      var root='tnc:warrior_'+element+'_'+piece+'_'
      var base='#kubejs:raiment/base_'+(piece==='coat'?'chestplate':'boots')
      e.smithing(root+1,'tnc:relic_'+element+'_grain',base,'minecraft:leather').id(root+1)
      e.smithing(root+2,stocks[1],root+1,'minecraft:iron_ingot').id(root+2)
      e.smithing(root+3,stocks[2],root+2,'tnc:relic_'+element+'_grain').id(root+3)
      e.smithing(root+4,stocks[2],root+3,'tnc:relic_'+element+'_heart').id(root+4)
      e.smithing(root+5,'kubejs:war_magic_prism',root+4,'tnc:relic_'+element+'_heart').id(root+5)
    })
  })
})
