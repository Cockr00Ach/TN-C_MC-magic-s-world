var TncLegendSlots = Java.loadClass('io.wispforest.accessories.api.AccessoriesCapability')
var TncLegendData = Java.loadClass('com.tnc.tnc.warrior.TemperingData')
var TncLegendWeapons = Java.loadClass('com.tnc.tnc.warrior.WarriorWeapons')
var TncLegendEnemy = Java.loadClass('net.minecraft.world.entity.monster.Enemy')
var TncLegendBox = Java.loadClass('net.minecraft.world.phys.AABB')
var TncLegendFx = Java.loadClass('net.minecraft.core.particles.ParticleTypes')
var tncLegendBoss = {}, tncLegendItem = {}
global.tncLegendary.forEach(function(r) {
  tncLegendBoss[r.boss] = r
  tncLegendItem[r.id] = r
})
ServerEvents.tags('item',function(e) {
  global.tncLegendary.forEach(function(r){ e.add('accessories:charm',r.id) })
})
EntityEvents.death(function(e) {
  var mob=e.entity, r=tncLegendBoss[String(mob.type)]
  if (!r || mob.persistentData.getBoolean('tncLegendRolled')) return
  var p=e.source.getEntity()
  if (!p || !p.isPlayer() || p.isSpectator() || p.isCreative()) return
  mob.persistentData.putBoolean('tncLegendRolled',true)
  if (Math.random() >= 0.05) return
  p.give(Item.of(r.id))
  p.tell('§6传说遗物 · '+r.source+'掉落了'+r.name)
})

function tncLegendCast(p, target, r) {
  var id=r.boss.split(':')[1], level=p.level
  function fx(type,x,y,z,n) {
    level.spawnParticles(type,false,x,y,z,0.12,0.12,0.12,n,0.035)
  }
  if (id==='ender_dragon') {
    p.potionEffects.add('minecraft:levitation',20,4)
    p.potionEffects.add('minecraft:slow_falling',120,0)
    p.potionEffects.add('minecraft:speed',80,1)
    var look=p.getLookAngle(), len=Math.sqrt(look.x*look.x+look.z*look.z)||1
    for (var i=-9;i<=9;i++) {
      var span=i*0.24
      fx(TncLegendFx.DRAGON_BREATH,p.x+span*look.z/len,p.y+1+Math.abs(span)*0.7,p.z-span*look.x/len,4)
    }
    return
  }
  var selfCast=id==='the_leviathan'||id==='ancient_remnant'||id==='ferrous_wroughtnaut'||id==='netherite_monstrosity'
  var center=selfCast?p:target
  function rally(w) {
    w.potionEffects.add('minecraft:resistance',120,1)
    w.potionEffects.add('minecraft:speed',120,1)
    fx(TncLegendFx.CRIT,w.x,w.y+1,w.z,12)
  }
  if (id==='ferrous_wroughtnaut') rally(p)
  if (id==='netherite_monstrosity') {
    p.potionEffects.add('minecraft:absorption',200,1)
    p.potionEffects.add('minecraft:fire_resistance',240,0)
  }
  if (id==='hydra') {
    p.removeEffect('minecraft:poison')
    p.potionEffects.add('minecraft:regeneration',80,0)
  }
  if (id==='maledictus') target.potionEffects.add('minecraft:wither',100,1)
  var radius=id==='ignis'||id==='wither'?3:id==='frostmaw'?4:5
  var x=center.x,y=center.y,z=center.z
  var list=level.getEntitiesWithin(new TncLegendBox(x-radius,y-radius,z-radius,x+radius,y+radius,z+radius))
  var count=0, isolated=true
  for (var j=0;j<list.size();j++) {
    var m=list.get(j)
    if (id==='ferrous_wroughtnaut') {
      if (m.isPlayer() && !p.equals(m) && m.isAlive() && !m.isSpectator() && p.isAlliedTo(m) && p.distanceToSqr(m)<=25 && p.hasLineOfSight(m)) rally(m)
      continue
    }
    if (!(m instanceof TncLegendEnemy) || !m.isAlive() || p.isAlliedTo(m)) continue
    var dx=m.x-x,dz=m.z-z,dy=m.y-y,dist=Math.sqrt(dx*dx+dz*dz)
    if (dist*dist+dy*dy>radius*radius || !center.hasLineOfSight(m) && !center.equals(m)) continue
    count++
    if (id==='maledictus' && !target.equals(m)) isolated=false
    if (id==='ancient_remnant') m.push(0,0.65,0)
    if (id==='hydra') m.potionEffects.add('minecraft:poison',120,1)
    if (id==='ender_guardian') {
      m.potionEffects.add('minecraft:levitation',40,1)
      m.potionEffects.add('minecraft:glowing',160,0)
    }
    if (id==='ignis') m.setSecondsOnFire(6)
    if (id==='frostmaw') m.potionEffects.add('minecraft:slowness',60,4)
    if (id==='the_leviathan') m.potionEffects.add('minecraft:slowness',60,1)
    if (dist>0.1 && (id==='the_leviathan'||id==='scylla')) {
      var speed=id==='scylla'?-Math.min(1.1,dist*0.35):1.3
      m.push(dx/dist*speed,0.25,dz/dist*speed)
    }
  }
  if (id==='wither' && count>0) p.heal(Math.min(6,count))
  if (id==='maledictus' && isolated) p.potionEffects.add('minecraft:strength',100,2)
  if (id==='ancient_remnant' && count) p.potionEffects.add('minecraft:strength',Math.min(4,count)*40,1)
  var particle=id==='ignis'?TncLegendFx.FLAME:id==='wither'?TncLegendFx.SOUL:id==='frostmaw'?TncLegendFx.SNOWFLAKE:id==='scylla'?TncLegendFx.CLOUD:TncLegendFx.SPLASH
  if (id==='maledictus') particle=TncLegendFx.SOUL_FIRE_FLAME
  if (id==='ancient_remnant') particle=TncLegendFx.POOF
  if (id==='hydra') particle=TncLegendFx.HAPPY_VILLAGER
  if (id==='ender_guardian') particle=TncLegendFx.PORTAL
  if (id==='ferrous_wroughtnaut') particle=TncLegendFx.CRIT
  if (id==='netherite_monstrosity') particle=TncLegendFx.SMALL_FLAME
  for (var n=0;n<20;n++) {
    var angle=n*Math.PI/(id==='ignis'||id==='scylla'?5:10), rad=id==='netherite_monstrosity'?1:id==='ignis'?0.5:id==='scylla'?radius*(1-n/20):radius
    fx(particle,x+Math.cos(angle)*rad,y+0.3+(id==='ignis'?n*0.18:id==='scylla'?n*0.08:0),z+Math.sin(angle)*rad,4)
  }
}
EntityEvents.hurt(function(e) {
  var p=e.source.getEntity(), t=e.entity
  if (e.damage<=0 || !p || !p.isPlayer() || !p.equals(e.source.getDirectEntity()) ||
      !p.isShiftKeyDown() || p.isCreative() || p.isSpectator() || !(t instanceof TncLegendEnemy) || p.isAlliedTo(t)) return
  var family=TncLegendWeapons.family(p.getMainHandItem())
  if (!family || String(family.name())==='BOW' || !TncLegendData.get(p.server).enrolled(p.getUUID())) return
  var now=p.level.getGameTime()
  if (p.persistentData.getLong('tncLegendReady')>now) return
  var cap=TncLegendSlots.get(p)
  if (!cap) return
  var items=cap.getAllEquipped(false)
  for (var i=0;i<items.size();i++) {
    var r=tncLegendItem[String(items.get(i).stack().id)]
    if (!r || !global.tncWearOk(p,r.id)) continue
    p.persistentData.putLong('tncLegendReady',now+r.cd*20)
    tncLegendCast(p,t,r)
    return
  }
})
