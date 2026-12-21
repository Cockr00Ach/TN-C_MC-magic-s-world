// Separate from normal loot and spirit shards. Credit the player behind a projectile.
var TncWarSlots = Java.loadClass('io.wispforest.accessories.api.AccessoriesCapability')
var TncWarLedger = Java.loadClass('com.tnc.tnc.warrior.TemperingData')
var tncTrophyByBoss = {}
var tncTrophyByItem = {}
global.tncTrophies.forEach(function(r) {
  tncTrophyByBoss[r.boss] = r
  tncTrophyByItem[r.id] = r
})

EntityEvents.death(function(event) {
  var mob = event.entity
  var r = tncTrophyByBoss[String(mob.type)]
  if (!r || mob.persistentData.getBoolean('tncTrophyRolled')) return
  var killer = event.source.getEntity()
  if (!killer || !killer.isPlayer() || killer.isCreative() || killer.isSpectator()) return
  mob.persistentData.putBoolean('tncTrophyRolled', true)
  if (Math.random() * 100 >= r.chance) return
  killer.give(Item.of(r.id))
  killer.tell('§6首领遗珍 · ' + r.source + ' §f掉落了 §e' + r.name)
})

function tncTriggerTrophies(player, other, trigger) {
  if (!player.isPlayer() || player.isSpectator() || player.isCreative()) return
  if (!TncWarLedger.get(player.server).enrolled(player.getUUID())) return
  var cap = TncWarSlots.get(player)
  if (!cap) return
  var equipped = cap.getAllEquipped(false)
  var now = player.level.getGameTime()
  var data = player.persistentData
  for (var i = 0; i < equipped.size(); ++i) {
    var r = tncTrophyByItem[String(equipped.get(i).stack().id)]
    if (!r || r.trigger !== trigger || !global.tncWearOk(player,r.id)) continue
    var key = 'tncReady_' + r.id
    if (data.getLong(key) > now) continue
    data.putLong(key, now + r.cooldown)
    var recipient = r.target ? other : player
    recipient.potionEffects.add(r.effect, r.ticks, r.amp)
  }
}

EntityEvents.hurt(function(event) {
  if (event.damage <= 0) return
  var attacker = event.source.getEntity()
  var victim = event.entity
  if (!attacker || !attacker.isLiving() || attacker.equals(victim)) return
  if (!attacker.isPlayer() && !victim.isPlayer()) return
  if (attacker.isAlliedTo(victim)) return
  tncTriggerTrophies(attacker, victim, 'hit')
  tncTriggerTrophies(victim, attacker, 'hurt')
})
