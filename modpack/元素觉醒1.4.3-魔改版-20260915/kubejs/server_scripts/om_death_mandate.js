// requires: ronova
// The status API writes its holder list immediately. Avoid delayed command phases.
const OmAuthority = Java.loadClass('dev.mian.ronova.RonovaStatus')
const omLeaseKey = 'originMiracleDeathLease'
function omRelease(server, leaving) {
  const data = server.persistentData
  if (!data.hasUUID(omLeaseKey)) return
  const owner = data.getUUID(omLeaseKey)
  if (leaving && !owner.equals(leaving.uuid)) return
  if (OmAuthority.is(owner)) {
    if (!leaving && Date.now() < data.getLong(omLeaseKey + 'Until')) return
    OmAuthority.revoke(owner)
  }
  data.remove(omLeaseKey)
  data.remove(omLeaseKey + 'Until')
}
ServerEvents.tick(e => omRelease(e.server, null))
PlayerEvents.loggedOut(e => omRelease(e.server, e.player))
PlayerEvents.loggedIn(e => omRelease(e.server, null))
ItemEvents.rightClicked('kubejs:om_death_mandate', e => {
  const p = e.player
  if (e.level.isClientSide() || !p.isShiftKeyDown()) return
  const data = e.server.persistentData
  omRelease(e.server, null)
  if (data.hasUUID(omLeaseKey) || !OmAuthority.all().isEmpty() || String(OmAuthority.phase().name()) !== 'NONE') {
    p.tell('§7执政之位尚未空出，权印仍在你手中。')
    return
  }
  data.putUUID(omLeaseKey, p.uuid)
  data.putLong(omLeaseKey + 'Until', Date.now() + 300000)
  OmAuthority.grant(p)
  if (OmAuthority.is(p.uuid)) {
    e.item.shrink(1)
    p.tell('§d权印已碎。五分钟后权柄消散。1 光束 · 2 光球 · 3 盾 · 4 鸦步 · 5 不眠之眼 · 6 羽雨 · 7 权能')
  } else omRelease(e.server, p)
})
