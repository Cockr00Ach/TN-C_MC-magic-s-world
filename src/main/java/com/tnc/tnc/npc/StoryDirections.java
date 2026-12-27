package com.tnc.tnc.npc;


import com.tnc.tnc.world.SkyIslandSavedData;
import com.tnc.tnc.world.SkyIslandWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** One breadcrumb per handoff, computed from this save even outside entity tracking range. */
@Mod.EventBusSubscriber(modid="tnc")
public final class StoryDirections {
    private StoryDirections() {}

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.tickCount % 20 != 0) return;
        var tag = player.getPersistentData();
        String pending = tag.getString("TncStoryDirectionPending");
        if (pending.isEmpty()) return;
        var island = SkyIslandWorlds.island(player.server);
        if (island == null) return;
        var anchors = SkyIslandSavedData.get(island);
        BlockPos pos;
        String hint;
        if (pending.equals("bell")) {
            if (player.serverLevel() != island || island.dimension().equals(Level.OVERWORLD)) {
                tag.remove("TncStoryDirectionPending");
                return;
            }
            pos = anchors.anchorPos("ARRIVAL");
            hint = "前往岛上传送阵，站定蓄能后去主世界。夜间在野外击败十二只僵尸";
        } else if (player.serverLevel() != island) {
            if (!player.level().dimension().equals(Level.OVERWORLD)) return;
            pos = anchors.anchorPos("GROUND_PORTAL");
            if (pos == null) return;
            pos = pos.offset(7,2,7);
            hint = "从地面传送阵回天空岛";
        } else {
            var placements = NpcPlacementSavedData.get(island);
            var target = placements.get(pending);
            if (target == null) return;
            pos = placements.storyPost(island, target);
            hint = switch(pending) {
                case "self" -> "回酒馆找 Self";
                case "zhuangquerang" -> "找庄鹊让";
                case "huai" -> "找熙永槐";
                case "cava" -> "空手找卡瓦";
                case "zuowang" -> "找周坐望";
                default -> "";
            };
            if (hint.isEmpty()) return;
        }
        if (pos == null) return;
        player.sendSystemMessage(Component.literal("§6〔主线〕§f"+hint+"  §7"+pos.toShortString()));
        tag.remove("TncStoryDirectionPending");
    }
}

