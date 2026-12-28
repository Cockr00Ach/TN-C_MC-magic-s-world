ServerEvents.recipes(event => {
  event.shapeless('tnc:mana_crystal_1',['minecraft:amethyst_shard','minecraft:amethyst_shard','minecraft:amethyst_shard','minecraft:amethyst_shard','tnc:loom_filament','tnc:loom_filament','tnc:sealed_tile']).id('tnc:hearth_recrystallize')
  if (!Platform.isLoaded('dummmmmmy')) return
  event.remove({output:'dummmmmmy:target_dummy'})
  event.shapeless('dummmmmmy:target_dummy',['tnc:arcwood_blank','minecraft:copper_ingot','#minecraft:wool','#minecraft:wool']).id('tnc:hearth_dummy')
})
