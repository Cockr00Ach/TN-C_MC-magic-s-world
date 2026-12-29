// 战士元素衣甲的早期成长奖励。高阶衣甲仍需锻造，宝箱只给入门件和少量中阶件。
var tncRaimentChestTables = [
  'minecraft:chests/simple_dungeon','minecraft:chests/abandoned_mineshaft',
  'minecraft:chests/igloo_chest','minecraft:chests/village/village_armorer',
  'minecraft:chests/village/village_weaponsmith','minecraft:chests/pillager_outpost',
  'minecraft:chests/desert_pyramid','minecraft:chests/jungle_temple'
]
var tncRaimentElementNames = ['fire','water','lightning','wind','earth','light','dark']
LootJS.modifiers(function(event) {
  var t1 = []
  tncRaimentElementNames.forEach(function(element) {
    t1.push(LootEntry.of('tnc:warrior_'+element+'_coat_1'))
    t1.push(LootEntry.of('tnc:warrior_'+element+'_boots_1'))
  })
  event.addLootTableModifier(tncRaimentChestTables)
    .randomChance(0.13)
    .addWeightedLoot(t1)
  var t2 = []
  tncRaimentElementNames.forEach(function(element) {
    t2.push(LootEntry.of('tnc:warrior_'+element+'_coat_2'))
    t2.push(LootEntry.of('tnc:warrior_'+element+'_boots_2'))
  })
  event.addLootTableModifier([
    'minecraft:chests/nether_bridge','minecraft:chests/bastion_treasure',
    'minecraft:chests/end_city_treasure','minecraft:chests/woodland_mansion'
  ]).randomChance(0.08).addWeightedLoot(t2)
})
