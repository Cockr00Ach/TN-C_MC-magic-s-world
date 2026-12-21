// priority: 500
var TncWearEvent = Java.loadClass('io.wispforest.accessories.api.events.CanEquipCallback')
var TncWearState = Java.loadClass('net.fabricmc.fabric.api.util.TriState')
var TncWearLedger = Java.loadClass('com.tnc.tnc.warrior.TemperingData')
var TncWearServerPlayer = Java.loadClass('net.minecraft.server.level.ServerPlayer')
global.tncWear = {}
global.tncWearLabel = function(id,stars) {
  var points = [0,200,1000,3000,10000][stars]
  global.tncWear[id] = points
  return '§6' + '★★★★'.slice(0,stars) + ' §7· §f战士穿戴需磨砺 ≥ ' + points
}
global.tncWearOk = function(p,id) {
  var d=TncWearLedger.get(p.server), uuid=p.getUUID()
  return d.enrolled(uuid) && d.points(uuid)>=global.tncWear[id]
}
// Defer client previews and unrelated slots to Accessories. Never return TRUE:
// that would bypass other mods' restrictions.
TncWearEvent.EVENT.register(new TncWearEvent({
  canEquip:function(stack,ref) {
    var id=String(stack.id)
    if (!global.tncWear[id]) return TncWearState.DEFAULT
    var p=ref.entity()
    if (p instanceof TncWearServerPlayer && !global.tncWearOk(p,id)) return TncWearState.FALSE
    return TncWearState.DEFAULT
  }
}))
global.tncSpecials = [
  ['swallow','双燕剑穗',1,'charm','minecraft:phantom_membrane','长剑命中获得速度 II 3 秒',8],
  ['peak','断岳肩扣',2,'charm','minecraft:obsidian','重剑命中获得抗性提升 II 3 秒',12],
  ['forge','震炉腕甲',3,'wrist','minecraft:anvil','战锤 3 秒内连击同一敌怪两次，震退周围敌怪',10],
  ['cloud','穿云枪缨',2,'charm','minecraft:red_wool','长枪命中 3 格外敌怪，获得速度 II 4 秒',9],
  ['falcon','隼眼扳指',1,'ring','minecraft:feather','箭矢命中 12 格外敌怪，标记 8 秒',6],
  ['crescent','偃月龙佩',3,'necklace','minecraft:emerald','偃月刀命中敌群时，周围至少三敌则群体虚弱 II 5 秒',12],
  ['bastion','玄垒胸针',1,'charm','minecraft:shield','副手持盾受击，攻击者虚弱 II 4 秒',12],
  ['snow','踏雪踝铃',2,'anklet','minecraft:snow_block','疾跑中受击，周围敌怪缓慢 III 4 秒',14],
  ['ember','余烬心匣',4,'necklace','minecraft:totem_of_undying','遭敌怪致命一击时保留 1 颗心并抗火 5 秒',180],
  ['wolf','狼牙战链',1,'necklace','minecraft:bone','击杀敌怪获得速度 II 5 秒',8],
  ['banner','同袍战旗',2,'charm','minecraft:blue_wool','副手持盾受击，自己与 5 格内同队玩家获得伤害吸收 8 秒',24],
  ['owl','夜枭面饰',3,'face','minecraft:echo_shard','从背后近战命中敌怪，致盲 4 秒',12],
  ['dragon','青龙逆鳞',3,'charm','minecraft:heart_of_the_sea','长枪命中释放水浪，震退目标附近敌怪',12],
  ['phoenix','朱雀尾翎',3,'charm','minecraft:blaze_rod','命中燃烧的敌怪，将火焰扩散至周围敌怪 4 秒',12],
  ['tiger','白虎兵符',4,'charm','minecraft:netherite_ingot','重剑或战锤命中，使敌怪虚弱 III、缓慢 II 6 秒',12],
  ['tortoise','玄武龟印',4,'charm','minecraft:scute','副手持盾受击，自己与 5 格内同队玩家获得抗性提升 II 5 秒',20]
].map(function(v) {
  return {id:'kubejs:war_special_'+v[0],key:v[0],name:v[1],stars:v[2],slot:v[3],material:v[4],effect:v[5],cd:v[6]}
})
StartupEvents.registry('item',function(e) {
  global.tncSpecials.forEach(function(r) {
    e.create(r.id).displayName(r.name).maxStackSize(1).rarity(r.stars>=3?'epic':'rare')
      .texture(r.id.replace(':',':item/')).tooltip(global.tncWearLabel(r.id,r.stars))
      .tooltip('§b'+r.effect).tooltip('§7冷却 '+r.cd+' 秒 · 同款不叠加')
  })
})
