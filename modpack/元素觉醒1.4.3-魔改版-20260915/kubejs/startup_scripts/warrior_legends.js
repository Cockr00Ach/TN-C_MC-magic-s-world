global.tncLegendary = [
  ['cataclysm:ignis','焰魔','焚城王印','火柱','点燃目标周围 3 格内的敌人 6 秒',18],
  ['cataclysm:the_leviathan','利维坦','深潮海螺','深渊冲击','击退自身周围 5 格内的敌人，附加缓慢 II 3 秒',16],
  ['minecraft:ender_dragon','末影龙','折界龙翼','展翼','升空 1 秒，获得缓降 6 秒和速度 II 4 秒',20],
  ['mowziesmobs:frostmaw','霜冻巨兽','凛冬獠牙','霜牢','目标周围 4 格内的敌人获得缓慢 V 3 秒',22],
  ['minecraft:wither','凋灵','噬魂提灯','收魂','目标周围 3 格内每名敌人回复你 1 点生命，最多 6 点',25],
  ['cataclysm:scylla','斯库拉','风眼宝珠','风暴牵引','将目标周围 5 格内的敌人拉向目标',15],
  ['cataclysm:netherite_monstrosity','下界合金巨兽','熔心壁垒','熔铸','获得 4 颗吸收心 10 秒和抗火 12 秒',28],
  ['cataclysm:ender_guardian','末影守卫','虚空棱镜','失重','目标周围 5 格敌怪漂浮 2 秒并发光 8 秒',20],
  ['cataclysm:ancient_remnant','远古遗魂','沙皇战鼓','踏阵','震起周围 5 格敌怪，每名敌怪提供 2 秒力量 II，最多 8 秒',24],
  ['cataclysm:maledictus','咒翼灵骸','断誓魂镰','孤猎','目标凋零 II 5 秒，若 5 格内无其他敌怪则获得力量 III 5 秒',22],
  ['iceandfire:hydra','九头蛇','九首毒盏','淬毒','目标周围 5 格敌怪中毒 II 6 秒，自身解除中毒并再生 4 秒',23],
  ['mowziesmobs:ferrous_wroughtnaut','钢铁守护者','铁卫号角','列阵','自己与 5 格内同队玩家获得抗性提升 II 和速度 II 6 秒',26]
].map(function(v) {
  return {boss:v[0],source:v[1],name:v[2],skill:v[3],desc:v[4],cd:v[5],id:'kubejs:war_legend_'+v[0].split(':')[1]}
})
StartupEvents.registry('item', function(e) {
  global.tncLegendary.forEach(function(r) {
    e.create(r.id).displayName('§6'+r.name).maxStackSize(1).fireResistant().rarity('epic')
      .texture(r.id.replace(':',':item/'))
      .tooltip(global.tncWearLabel(r.id,4)).tooltip('§d传说护符 · '+r.source+' 独立掉落 5%')
      .tooltip('§e战士潜行近战命中敌怪 · '+r.skill+' · '+r.cd+' 秒')
      .tooltip('§b'+r.desc).tooltip('§7所有传说护符共用冷却')
  })
})
