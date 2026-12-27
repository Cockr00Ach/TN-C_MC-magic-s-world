// Keep the original recipe IDs and the previous piece in the center, as in the
// elemental jewelry advancements. Only T5 jewelry overlaps with boss salvage.
var tncJewelElements = {
  // setting, heart focus, two equivalent trophies for the final upgrade
  fire:      ['blaze_rod',          'magma_cream',       'cataclysm:ignis',              'cataclysm:netherite_monstrosity'],
  water:     ['prismarine_crystals','heart_of_the_sea',  'cataclysm:the_leviathan',      'block_factorys_bosses:kraken'],
  lightning: ['lightning_rod',      'redstone_block',    'iceandfire:lightning_dragon',  'cataclysm:the_harbinger'],
  wind:      ['phantom_membrane',   'ghast_tear',        'cataclysm:scylla',             'tnc:wind_warden'],
  earth:     ['obsidian',           'echo_shard',        'cataclysm:ancient_remnant',    'mowziesmobs:ferrous_wroughtnaut'],
  light:     ['glowstone',          'sea_lantern',       'soulsweapons:day_stalker',     'mowziesmobs:umvuthi'],
  dark:      ['crying_obsidian',    'ender_eye',         'soulsweapons:night_prowler',   'cataclysm:maledictus']
}
var tncJewelSettings = {
  head:'gold_ingot', necklace:'chain', ring:'quartz',
  wrist:'leather', belt:'iron_ingot', charm:'lapis_lazuli'
}
ServerEvents.tags('item',function(e) {
  if (!Item.exists('tnc:elemental_fire_head_t5')) return
  Object.keys(tncJewelElements).forEach(function(element) {
    var sources = tncJewelElements[element].slice(2)
    global.tncBossSalvage.forEach(function(drop) {
      if (sources.indexOf(drop.boss) !== -1) e.add('kubejs:relic_salvage/'+element,drop.id)
    })
  })
})
ServerEvents.recipes(function(e) {
  if (!Item.exists('tnc:elemental_fire_head_t5')) return
  function replace(id,pattern,key) {
    e.remove({id:id})
    e.shaped(id,pattern,key).id(id)
  }
  Object.keys(tncJewelElements).forEach(function(element) {
    var parts = tncJewelElements[element]
    var grain = 'tnc:relic_'+element+'_grain'
    var heart = 'tnc:relic_'+element+'_heart'
    var setting = 'minecraft:'+parts[0]
    replace(heart,['AGA','GBG','AGA'],{A:setting,G:grain,B:'minecraft:'+parts[1]})
    Object.keys(tncJewelSettings).forEach(function(slot) {
      var base = 'tnc:elemental_'+element+'_'+slot+'_t'
      var mount = 'minecraft:'+tncJewelSettings[slot]
      replace(base+3,[' G ','MBA',' G '],{G:grain,M:mount,B:base+2,A:setting})
      replace(base+4,[' G ','DBM',' H '],{G:grain,D:'minecraft:diamond',B:base+3,M:mount,H:heart})
      replace(base+5,[' H ','SBN',' H '],{H:heart,S:'#kubejs:relic_salvage/'+element,B:base+4,N:'minecraft:netherite_scrap'})
    })
  })
})
