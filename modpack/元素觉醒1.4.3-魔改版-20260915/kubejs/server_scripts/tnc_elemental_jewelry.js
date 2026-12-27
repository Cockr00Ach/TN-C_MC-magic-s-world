// Only element-bearing jewelry. Iron, gold, physical jewelry and quest rewards remain usable.
const tncRetiredElementJewelry = []
function tncRetireStones(namespace, names) {
  names.forEach(function (name) {
    ['ring', 'necklace'].forEach(function (slot) {
      const item = namespace + ':' + name + '_' + slot
      tncRetiredElementJewelry.push(item)
      if (name.indexOf('unique_') !== 0) tncRetiredElementJewelry.push(namespace + ':netherite_' + name + '_' + slot)
    })
  })
}
tncRetireStones('jewelry', ['topaz','tanzanite','citrine','unique_fire','unique_frost','unique_arcane','unique_healing'])
tncRetireStones('additional_rpg_jewelry', ['earth','sky','ocean','unique_earth','unique_sky','unique_ocean'])
ServerEvents.recipes(function (event) {
  tncRetiredElementJewelry.forEach(function (item) { event.remove({ output: item }) })
})
ServerEvents.tags('item', function (event) {
  tncRetiredElementJewelry.forEach(function (item) {
    if (!Item.exists(item)) return
    event.add('c:hidden_from_recipe_viewers', item)
    event.remove(item.endsWith('_ring') ? 'jewelry:rings' : 'jewelry:necklaces', item)
    for (let i = 0; i <= 4; i++) event.remove('rpg_series:tier_' + i + '_accessories', item)
  })
})
