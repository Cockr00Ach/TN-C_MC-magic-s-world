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

    // Positions come from saved placements, even before the client has seen a single entity.
    private static void waypoints(ServerPlayer player) {
        var level = player.serverLevel();
        var island = SkyIslandWorlds.island(player.server);
        var packet = new net.minecraft.nbt.CompoundTag();
        packet.putString("Dimension",level.dimension().location().toString());
        var points = new net.minecraft.nbt.CompoundTag();
        if (level == island) {
            var smithy=com.tnc.tnc.warrior.forge.IslandSmithy.floorCenter(island);
            if (smithy!=null) points.putLong("warriorGuild",smithy.offset(5,1,0).asLong());
            var origin = SkyIslandSavedData.get(island).anchorPos("ORIGIN");
            if (origin != null) points.putLong("tnc:casino_guest",origin.offset(com.tnc.tnc.casino.machine.CasinoPopulation.FRONT_LOCAL).asLong());
            var registry = NpcPlacementSavedData.get(island);
            for (var placement : registry.all().values()) {
                BlockPos pos = registry.storyPost(island, placement);
                if (pos != null) points.putLong("tnc:"+placement.npcId(),pos.asLong());
            }
        } else if (island != null && level.dimension().equals(Level.OVERWORLD)) {
            var portal = SkyIslandSavedData.get(island).anchorPos("GROUND_PORTAL");
            if (portal != null) points.putLong("return",portal.offset(7,2,7).asLong());
        }
        com.tnc.tnc.story.InkFinale.waypoints(player,points);
        packet.put("Points",points);
        com.tnc.tnc.story.StoryNetwork.send(player,packet);
    }

    @SubscribeEvent public static void joined(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if(event.getEntity() instanceof ServerPlayer player) waypoints(player);
    }
    @SubscribeEvent public static void changed(net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent event) {
        if(event.getEntity() instanceof ServerPlayer player) waypoints(player);
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.tickCount % 20 != 0) return;
        if (player.tickCount % 100 == 0 || player.getPersistentData().contains("TncStoryDirectionPending")) waypoints(player);
        var tag = player.getPersistentData();
        String pending = tag.getString("TncStoryDirectionPending");
        if (pending.isEmpty()) return;
        var island = SkyIslandWorlds.island(player.server);
        if (island == null) return;
        var anchors = SkyIslandSavedData.get(island);
        BlockPos pos;
        String hint;
        if (player.serverLevel() != island) {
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

