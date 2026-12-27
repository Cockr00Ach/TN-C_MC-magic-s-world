// Personal story only. Keep a deliberately tracked side quest and never replay a reward.
var TncStoryManager = Java.loadClass('com.lirxowo.whisperingquests.quest.QuestManager')
var TncStorySaved = Java.loadClass('com.lirxowo.whisperingquests.quest.QuestSavedData')
var TncStoryId = Java.loadClass('net.minecraft.resources.ResourceLocation')
var tncStoryPosts = ('self zhuangquerang cava huai zhuangquerang bell zhuangquerang zuowang huai zuowang ' +
    'zhuangquerang zuowang huai zuowang zuowang zuowang zuowang self').split(' ')
var tncStorySteps = ('s1_self s1_guild s1_zhuang s1_shield s1_leave s2_bell s2_wall s2_mountain s2_see s2_door ' +
    's3_gate s3_him s3_account s3_stone s4_hand s4_lynn s4_ge s4_stones').split(' ').map(function (name) {
        return TncStoryId.parse('tnc:main/' + name)
    })

function tncStoryGuide(player) {
    var personal = TncStoryManager.getPlayerState(player)
    if (!personal.isPresent()) return
    var state = personal.get().questState()
    var done = state.completedQuests()
    if (done.contains(tncStorySteps[tncStorySteps.length-1])) {
        if (player.persistentData.contains('TncStoryDirectionPending')) player.persistentData.remove('TncStoryDirectionPending')
        return
    }
    var active = state.activeQuests()
    // Migration of self_talk belongs to tnc_quest_start.js.
    if (!active.contains(tncStorySteps[0]) && !done.contains(tncStorySteps[0])) return
    for (var i = 0; i < tncStorySteps.length; i++) {
        var id = tncStorySteps[i]
        if (done.contains(id)) continue
        if (!active.contains(id)) {
            // Repair missing hand-offs in old saves without skipping or granting objectives.
            if (!TncStoryManager.startQuest(player, id)) return
        }
        if (i === 5 && state.getProgress(id, 'thin_the_tide') >= 12) {
            if (TncStoryManager.claimReward(player, id)) return
        }
        var key = 'TncStoryGuideV2'
        var data = player.persistentData
        var dim = String(player.level.dimension)
        var stamp = String(id) + '@' + dim
        if (String(data.getString(key)) === stamp) return
        var tracked = TncStorySaved.get(player.serverLevel()).getPlayerTracked(player.getUUID())
        if (tracked == null || tncStorySteps.some(function (q) { return q.equals(tracked) })) {
            if (!id.equals(tracked)) TncStoryManager.setTracked(player, id)
            if (i > 0 && (tncStoryPosts[i] !== tncStoryPosts[i-1] || i === 6)) {
                data.putString('TncStoryDirectionPending', tncStoryPosts[i])
            }
        }
        data.putString(key, stamp)
        return
    }
}
PlayerEvents.tick(function (event) {
    var player = event.player
    if (player.tickCount % 20 === 0) tncStoryGuide(player)
})
