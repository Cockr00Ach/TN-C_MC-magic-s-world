package com.tnc.tnc.journey;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** A single bookmark in the player's own journal. */
final class CommissionTrail {
    private static final String KEY = "CommissionTrail";

    private CommissionTrail() {}

    private static CompoundTag profile(ServerPlayer player) {
        return JourneyData.get(player.server).player(player.getUUID());
    }

    static CompoundTag current(ServerPlayer player) {
        return profile(player).getCompound(KEY).copy();
    }

    static void remember(ServerPlayer player, String id, ResourceLocation dimension, String label, BlockPos point) {
        var data = profile(player);
        var previous = data.getCompound(KEY);
        if (point == null && previous.getString("Id").equals(id)
                && previous.getString("Dimension").equals(dimension.toString()) && previous.contains("Pos",4)) {
            sync(player);
            return;
        }
        var trail = new CompoundTag();
        trail.putString("Id", id);
        trail.putString("Dimension", dimension.toString());
        trail.putString("Label", label);
        if (point != null) trail.putLong("Pos", point.asLong());
        if (!trail.equals(previous)) {
            data.put(KEY, trail);
            JourneyData.get(player.server).setDirty();
        }
        sync(player);
    }

    static void sync(ServerPlayer player) {
        JourneyNetwork.view(player,"commission_route",current(player));
    }

    static void clear(ServerPlayer player, String onlyIf) {
        var data=profile(player);
        var existing=data.getCompound(KEY);
        if (existing.isEmpty() || !onlyIf.isEmpty() && !onlyIf.equals(existing.getString("Id"))) return;
        data.remove(KEY);
        JourneyData.get(player.server).setDirty();
        sync(player);
    }

    static void feedback(ServerPlayer player, String message) {
        CommissionService.message(player,message);
        var response = new CompoundTag();
        response.putString("Message",message);
        JourneyNetwork.view(player,"journal_notice",response);
    }
}
