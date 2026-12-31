// requires: ronova
StartupEvents.registry('item', event => {
  event.create('om_death_mandate').displayName('终焉权印').maxStackSize(1)
    .texture('minecraft:item/echo_shard').glow(true)
    .tooltip('§5潜行右键 · 执掌死亡五分钟')
    .tooltip('§d变身后按 1–7 施法，按住 1、3、4、6 可持续施放或蓄力。')
    .tooltip('§7潜行 + 6 选中死灭后右键打开替身，潜行 + 7 直接施放死灭。')
    .tooltip('§7一次性造物，离线即解除。已有执政时不会消耗。')
})
