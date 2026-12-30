// Compatibility for packs still shipping the personal bell chapter. Never import lifetime kills.
var TncBellManager = Java.loadClass('com.lirxowo.whisperingquests.quest.QuestManager')
var TncBellDefinitions = Java.loadClass('com.lirxowo.whisperingquests.data.QuestDataManager')
var TncBellSaved = Java.loadClass('com.lirxowo.whisperingquests.quest.QuestSavedData')
var TncBellKey = Java.loadClass('net.minecraft.resources.ResourceLocation')
var tncBellQuest = TncBellKey.parse('tnc:main/s2_bell')
var tncBellNext = TncBellKey.parse('tnc:main/s2_wall')
var tncBellTicks = 0
var tncBellWarned = false

function tncCheckBellHandoff(player) {
  var owner = TncBellManager.getPlayerState(player)
  if (!owner.isPresent()) return
  var state = owner.get().questState()
  var active = state.activeQuests()
  var done = state.completedQuests()
  if (done.contains(tncBellNext)) return
  if (!done.contains(tncBellQuest)) {
    if (!active.contains(tncBellQuest) || state.getProgress(tncBellQuest, 'thin_the_tide') < 12) return
    TncBellManager.claimReward(player, tncBellQuest)
    // Re-read after the engine reconciles personal and team states.
    owner = TncBellManager.getPlayerState(player)
    if (!owner.isPresent()) return
    state = owner.get().questState()
    done = state.completedQuests()
    active = state.activeQuests()
    if (!done.contains(tncBellQuest) || done.contains(tncBellNext)) return
  }
  // Preserve deliberate side-quest tracking. Only repair this particular transition.
  if (!active.contains(tncBellNext) && !TncBellManager.startQuest(player, tncBellNext)) return
  var tracked = TncBellSaved.get(player.serverLevel()).getPlayerTracked(player.getUUID())
  if (tracked != null && !tncBellQuest.equals(tracked)) return
  TncBellManager.setTracked(player, tncBellNext)
  player.persistentData.putString('TncStoryDirectionPending','zhuangquerang')
}

// Do not depend on the mapped name of the player tickCount field or where the player logged out.
ServerEvents.tick(function(event) {
  if (++tncBellTicks < 40) return
  tncBellTicks = 0
  var catalog = TncBellDefinitions.INSTANCE
  if (!catalog.getQuest(tncBellQuest).isPresent() || !catalog.getQuest(tncBellNext).isPresent()) return
  event.server.players.forEach(function(player) {
    try { tncCheckBellHandoff(player) }
    catch (err) {
      if (!tncBellWarned) console.warn('[TN-C] Bell handoff deferred: '+err)
      tncBellWarned = true
    }
  })
})
