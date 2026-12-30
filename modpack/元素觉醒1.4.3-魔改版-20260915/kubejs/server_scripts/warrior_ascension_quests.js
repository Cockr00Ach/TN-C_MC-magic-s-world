var $TData = Java.loadClass('com.tnc.tnc.warrior.TemperingData')
var $QMgr = Java.loadClass('com.lirxowo.whisperingquests.quest.QuestManager')
var $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
var $Component = Java.loadClass('net.minecraft.network.chat.Component')
var stages = [ ['root',200], ['forged',1000], ['battle',3000], ['legend',10000] ]

function warriorAscensionTick(player) {
  var d=$TData.get(player.server); var id=player.uuid; var a=d.ascension(id); var pts=d.points(id)
  if (!d.enrolled(id) || a>=4) return
  var personal=$QMgr.getPlayerState(player); if (!personal.isPresent()) return
  var state=personal.get().questState(); var stage=stages[a]
  var entry=$RL.parse('ysjxmodel:main/warrior_entry_title')
  if (!state.activeQuests().contains(entry) && !state.completedQuests().contains(entry)) {
    if ($QMgr.startQuest(player,entry)) player.tell('§6石砧协会：§f检测到战士天赋。任务书已出现入门职称登记，请先与晋级铁砧长见面。')
  }
  if (a===0 && !state.completedQuests().contains(entry)) return
  var visit=$RL.parse('ysjxmodel:main/warrior_guild_visit_'+stage[0])
  var trial=$RL.parse('ysjxmodel:main/warrior_ascension_'+stage[0])
  if (pts>=stage[1] && !state.activeQuests().contains(visit) && !state.completedQuests().contains(visit) && !state.activeQuests().contains(trial) && !state.completedQuests().contains(trial)) {
    if ($QMgr.startQuest(player,visit)) player.tell('§6石砧协会：§f任务书已出现报到通知，请先去找协会负责人。')
  }
  if (state.completedQuests().contains(trial) && d.completeAscension(id,a+1)) {
    var badge=['kubejs:warrior_badge_root','kubejs:warrior_badge_forged','kubejs:warrior_badge_battle','kubejs:warrior_badge_legend'][a]
    player.give(Item.of(badge))
    player.sendSystemMessage($Component.literal('§6石砧协会：§r晋级完成，已授予矮人等级徽章。下一阶段磨砺已解锁。'))
    $QMgr.requestFullSync(player)
  }
}
PlayerEvents.tick(function(e){ if(e.player.tickCount%20==0) try{ warriorAscensionTick(e.player) }catch(err){console.error('[TN-C warrior guild] '+err)} })
