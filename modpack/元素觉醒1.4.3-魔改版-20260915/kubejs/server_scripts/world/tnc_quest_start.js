// Only retire active first-cycle pointers. Completed quests, progress and reward seeds stay intact.
var $TNCQuestManager = Java.loadClass('com.lirxowo.whisperingquests.quest.QuestManager')
var $TNCQuestSavedData = Java.loadClass('com.lirxowo.whisperingquests.quest.QuestSavedData')
var $TNCLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')
var TNC_STARTUP_QUESTS = ['tnc:main/casino_first']
var tncRetiredStory = ('self_talk s1_self s1_guild s1_zhuang s1_shield s1_leave s2_bell s2_wall s2_mountain s2_see s2_door s3_gate s3_him s3_account s3_stone s4_hand s4_lynn s4_ge s4_stones').split(' ')

function tncRetireFirstCycle(player) {
    $TNCQuestManager.getTeamState(player)
    var personal = $TNCQuestManager.getPlayerState(player)
    if (!personal.isPresent()) return
    var state = personal.get().questState()
    var saved = $TNCQuestSavedData.get(player.serverLevel())
    var uuid = player.getUUID()
    var tracked = saved.getPlayerTracked(uuid)
    var changed = false
    tncRetiredStory.forEach(function(name) {
        var id = $TNCLocation.parse('tnc:main/' + name)
        if (state.activeQuests().remove(id)) changed = true
        if (id.equals(tracked)) {
            saved.setPlayerTracked(uuid, null)
            changed = true
        }
    })
    player.persistentData.remove('TncStoryDirectionPending')
    player.persistentData.remove('TncStoryGuideV2')
    player.persistentData.remove('TncCycleGuide')
    if (changed) {
        saved.setDirty()
        $TNCQuestManager.requestFullSync(player)
    }
    var casino = $TNCLocation.parse(TNC_STARTUP_QUESTS[0])
    if (!state.activeQuests().contains(casino) && !state.completedQuests().contains(casino))
        $TNCQuestManager.startQuest(player, casino)
}

PlayerEvents.loggedIn(function (event) { tncRetireFirstCycle(event.player) })
