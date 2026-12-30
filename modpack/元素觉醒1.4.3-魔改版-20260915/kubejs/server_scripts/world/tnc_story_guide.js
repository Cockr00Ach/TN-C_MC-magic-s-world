// Personal story only. Keep a deliberately tracked side quest and never replay a reward.
var TncStoryManager = Java.loadClass('com.lirxowo.whisperingquests.quest.QuestManager')
var TncStorySaved = Java.loadClass('com.lirxowo.whisperingquests.quest.QuestSavedData')
var TncStoryId = Java.loadClass('net.minecraft.resources.ResourceLocation')
var tncCyclePosts = {'cup':'self','clasp':'huai','index':'zhuangquerang','02':'self','03':'zhuangquerang','04':'huai','05':'zuowang','07':'huai','08':'self','15':'self','16':'self'}
var tncCycleNames = 'cup clasp index permit 02 03 rank_2 04 05 rank_3 06 07 rank_4 08 09 10 11 12 13 14 15 16 17'.split(' ')
var tncCycleGates = ['gate_magic','gate_warrior'].map(function(n) { return TncStoryId.parse('tnc:main/s2_' + n) })
var tncCycleIds = tncCycleNames.map(function(n) { return TncStoryId.parse('tnc:main/s2_' + n) })

function tncStoryGuide(player) {
    var holder = TncStoryManager.getPlayerState(player)
    if (!holder.isPresent()) return
    var state = holder.get().questState()
    var data = player.persistentData
    var promoted = tncCycleGates.some(function(id) { return state.completedQuests().contains(id) })
    for (var i = promoted ? 4 : 0; i < tncCycleIds.length; i++) {
        var id = tncCycleIds[i]
        if (state.completedQuests().contains(id)) continue
        if (!state.activeQuests().contains(id)) return
        var stamp = String(id) + '@' + String(player.level.dimension)
        if (String(data.getString('TncCycleGuide')) === stamp) return
        var tracked = TncStorySaved.get(player.serverLevel()).getPlayerTracked(player.getUUID())
        if (tracked != null && !tncCycleIds.some(function(q) { return q.equals(tracked) })) return
        if (!id.equals(tracked)) TncStoryManager.setTracked(player, id)
        data.remove('TncStoryDirectionPending')
        var post = tncCyclePosts[tncCycleNames[i]]
        if (post) data.putString('TncStoryDirectionPending', post)
        data.putString('TncCycleGuide', stamp)
        return
    }
}
PlayerEvents.tick(function(event) {
    if (event.player.tickCount % 20 === 0) tncStoryGuide(event.player)
})
