// 幻兽首领分级掉落。此脚本只处理 S/A 级，B 级保留给后续残片系统。
const tiers = {
  s: new Set([
    'minecraft:ender_dragon','minecraft:wither','cataclysm:ignis','cataclysm:netherite_monstrosity','cataclysm:ender_guardian','cataclysm:the_leviathan','cataclysm:ancient_remnant','cataclysm:maledictus','cataclysm:scylla','mowziesmobs:frostmaw','mowziesmobs:ferrous_wroughtnaut','mowziesmobs:umvuthi','mowziesmobs:sculptor','iceandfire:fire_dragon','iceandfire:ice_dragon','iceandfire:lightning_dragon','iceandfire:hydra','block_factorys_bosses:sandworm','block_factorys_bosses:yeti','block_factorys_bosses:infernal_dragon','aquamirae:captain_cornelia','alexscaves:luxtructosaurus','bosses_of_mass_destruction:lich','bosses_of_mass_destruction:void_blossom','torchesbecomesunlight:frost_nova','torchesbecomesunlight:patriot','torchesbecomesunlight:red'
  ]),
  a: new Set([
    'cataclysm:the_harbinger','cataclysm:the_watcher','cataclysm:the_prowler','cataclysm:aptrgangr','iceandfire:gorgon','eeeabsmobs:relic_annihilator','illageandspillage:magispeller','illageandspillage:spiritcaller','illageandspillage:freakager','illageandspillage:ragno','dungeonnowloading:chaos_spawner','dungeonnowloading:fairkeeper_boros','dungeonnowloading:fairkeeper_ouros','dodosmobs:bone_chimera','soulsweapons:returning_knight','abyssal_corrupter:abyssal_corrupter'
  ])
}
const shard = ['dragon','crane','tortoise','falcon','mantis','tiger','fox','stag','phoenix','luna']
const map = {
  'cataclysm:ignis':'phoenix','cataclysm:netherite_monstrosity':'tiger','cataclysm:ender_guardian':'luna','cataclysm:the_leviathan':'dragon',
  'mowziesmobs:frostmaw':'tortoise','mowziesmobs:ferrous_wroughtnaut':'tortoise','mowziesmobs:umvuthi':'phoenix','iceandfire:fire_dragon':'phoenix','iceandfire:ice_dragon':'tortoise','iceandfire:lightning_dragon':'dragon','iceandfire:hydra':'mantis','block_factorys_bosses:infernal_dragon':'dragon','aquamirae:captain_cornelia':'luna','alexscaves:luxtructosaurus':'tiger','bosses_of_mass_destruction:lich':'luna','bosses_of_mass_destruction:void_blossom':'stag','torchesbecomesunlight:frost_nova':'tortoise','torchesbecomesunlight:patriot':'tiger','torchesbecomesunlight:red':'falcon'
}
EntityEvents.death(event => {
  const id = String(event.entity.type)
  const tier = tiers.s.has(id) ? 's' : tiers.a.has(id) ? 'a' : null
  if (!tier || event.entity.persistentData.getBoolean('tncSpiritTierDrop')) return
  const kind = map[id] || (tier === 's' ? 'dragon' : 'crane')
  const count = tier === 's' ? 2 : 1
  event.entity.persistentData.putBoolean('tncSpiritTierDrop', true)
  event.entity.level.server.runCommandSilent(`summon item ${event.entity.x} ${event.entity.y} ${event.entity.z} {Item:{id:"tnc:spirit_shard_${kind}",Count:${count}b}}`)
})
