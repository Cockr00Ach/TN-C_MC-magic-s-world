// 普通战士装备的早期成长奖励。高阶衣甲仍需锻造，宝箱只给入门件和少量中阶件。
var tncRaimentChestTables = [
  'minecraft:chests/simple_dungeon','minecraft:chests/abandoned_mineshaft',
  'minecraft:chests/igloo_chest','minecraft:chests/village/village_armorer',
  'minecraft:chests/village/village_weaponsmith','minecraft:chests/pillager_outpost',
  'minecraft:chests/desert_pyramid','minecraft:chests/jungle_temple'
]
var tncRaimentChestSchools = ['jade','ember','goose','tide','sun','ironheart','ranger','duelist']
LootJS.modifiers(function(event) {
  if (!Item.exists('tnc:warrior_jade_hat_1')) return
  var t1 = []
  tncRaimentChestSchools.forEach(function(school) {
    t1.push(LootEntry.of('tnc:warrior_'+school+'_coat_1'))
    t1.push(LootEntry.of('tnc:warrior_'+school+'_hat_1'))
  })
  event.addLootTableModifier(tncRaimentChestTables)
    .randomChance(0.13)
    .addWeightedLoot(t1)
  var t2 = []
  tncRaimentChestSchools.forEach(function(school) {
    t2.push(LootEntry.of('tnc:warrior_'+school+'_coat_2'))
    t2.push(LootEntry.of('tnc:warrior_'+school+'_hat_2'))
  })
  event.addLootTableModifier([
    'minecraft:chests/nether_bridge','minecraft:chests/bastion_treasure',
    'minecraft:chests/end_city_treasure','minecraft:chests/woodland_mansion'
  ]).randomChance(0.08).addWeightedLoot(t2)
})
