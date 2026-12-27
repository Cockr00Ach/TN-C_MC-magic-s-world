package com.tnc.tnc.npc;

import com.tnc.tnc.dialogue.compat.WhisperingQuestBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.Optional;

@Mod.EventBusSubscriber(modid="tnc")
public final class IslandErrands {
    private record Job(String npc, String name, int first, int second, String intro, String turn, String end) {
        ResourceLocation id() { return ResourceLocation.parse("tnc:side/island_" + npc); }
    }
    private static final Job SMITH = new Job("cava","卡瓦",1,1,
        "槐小时候第一锤就把坯子打飞了。来，烧热一块坯，放上砧，先落一锤。","听见没？声儿实了。把形打完，再送进淬火槽。","好钢出水，听着像一声短笛。铁留给你，下回给自己打一把。");
    private static final Job GUARD = new Job("huai","槐",3,1,
        "昨晚巡路，三盏灯都灭了。替我近身解决三只敌怪，留心林子里的弓弦。","弓声还在。再贴身击败一只骷髅，别让它拉开距离。","路上又亮了三盏灯。我爹问起，就说咱俩一起守的。");
    private static final Job MAGIC = new Job("zhuangquerang","庄鹊让",2,2,
        "同一页纸，白天吸墨，夜里却往外渗。白天去主世界或天空岛，施两次法给我看看。","墨迹沉下去了。等入夜，在同一片天底下再施两次法。","原来夜里浮出来的是背面的字。给，拿这点青金石压住纸角。");
    private static final Job[] JOBS = {SMITH, GUARD, MAGIC};
    private static final String[] KEYS = {"first","second","report"};
    private static final Class<?> PLAYER = ServerPlayer.class, ID = ResourceLocation.class;
    private static boolean warned;

    private static Object manager(String method, Class<?>[] signature, Object... args) throws ReflectiveOperationException {
        return Class.forName("com.lirxowo.whisperingquests.quest.QuestManager").getMethod(method,signature).invoke(null,args);
    }
    private static void failure(Exception ex) {
        if (!warned) com.mojang.logging.LogUtils.getLogger().warn("Island errands unavailable",ex);
        warned = true;
    }
    private static int stage(ServerPlayer p, Job job) throws ReflectiveOperationException {
        var state = (Optional<?>)manager("getPlayerState",new Class[]{Player.class},p);
        if (state.isEmpty()) return -1;
        var data = state.get().getClass().getMethod("questState").invoke(state.get());
        var get = data.getClass().getMethod("getProgress",ID,String.class);
        if ((int)get.invoke(data,job.id(),KEYS[0]) < job.first) return 0;
        return (int)get.invoke(data,job.id(),KEYS[1]) < job.second ? 1 : 2;
    }
    private static void say(ServerPlayer p, Job job, String line) {
        p.sendSystemMessage(Component.literal("§6〔委托 · "+job.name+"〕§f"+line));
    }
    private static void advance(ServerPlayer p, Job job, int step) {
        try {
            if (!WhisperingQuestBridge.isQuestActive(p,job.id()) || stage(p,job)!=step) return;
            manager("addObjectiveProgress",new Class[]{PLAYER,ID,String.class,int.class},p,job.id(),KEYS[step],1);
            if (stage(p,job)>step) say(p,job,step==0 ? job.turn : "办妥了。空手蹲下右键找我交差。");
        } catch (ReflectiveOperationException | RuntimeException ex) { failure(ex); }
    }
    public static void smith(ServerPlayer p, boolean quench) { advance(p,SMITH,quench?1:0); }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void kill(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof Enemy) || !(e.getSource().getDirectEntity() instanceof ServerPlayer p)
            || !"player".equals(e.getSource().getMsgId()) || p.distanceToSqr(e.getEntity())>36) return;
        try {
            if (!WhisperingQuestBridge.isQuestActive(p,GUARD.id())) return;
            if (stage(p,GUARD)==0) advance(p,GUARD,0);
            else if (e.getEntity() instanceof AbstractSkeleton) advance(p,GUARD,1);
        } catch (ReflectiveOperationException | RuntimeException ex) { failure(ex); }
    }
    public static void cast(ServerPlayer p) {
        if (p.level().dimensionType().natural()) advance(p,MAGIC,p.level().isDay()?0:1);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void interact(PlayerInteractEvent.EntityInteract e) {
        if (e.getHand()!=InteractionHand.MAIN_HAND || !e.getEntity().getMainHandItem().isEmpty()
                || e.getEntity().isSpectator() || !e.getTarget().isAlive()) return;
        var key=ForgeRegistries.ENTITY_TYPES.getKey(e.getTarget().getType());
        if (key==null || !key.getNamespace().equals("tnc")) return;
        for (var job:JOBS) {
            if (!key.getPath().equals(job.npc)) continue;
            boolean accept=e.getEntity().isShiftKeyDown();
            if (accept) {
                e.setCanceled(true);
                e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide()));
            }
            if (!(e.getEntity() instanceof ServerPlayer p) || p.distanceToSqr(e.getTarget())>64) return;
            try {
                if (WhisperingQuestBridge.isQuestCompleted(p,job.id())) {
                    if (accept) say(p,job,"这份委托已经结清了。");
                    return;
                }
                if (!accept) {
                    p.displayClientMessage(Component.literal("§6"+job.name+"有支线委托 · 空手蹲下右键"),true);
                    return;
                }
                if (!WhisperingQuestBridge.isQuestActive(p,job.id()) &&
                    !Boolean.TRUE.equals(manager("startQuest",new Class[]{PLAYER,ID},p,job.id()))) {
                    say(p,job,"暂时无法接取，请检查任务书。"); return;
                }
                int s=stage(p,job);
                if (s==2) {
                    manager("completeObjective",new Class[]{PLAYER,ID,String.class},p,job.id(),"report");
                    if (Boolean.TRUE.equals(manager("claimReward",new Class[]{PLAYER,ID},p,job.id()))
                        || WhisperingQuestBridge.isQuestCompleted(p,job.id())) say(p,job,job.end);
                } else say(p,job,s==0?job.intro:job.turn);
            } catch (ReflectiveOperationException | RuntimeException ex) { failure(ex); }
            return;
        }
    }
}
