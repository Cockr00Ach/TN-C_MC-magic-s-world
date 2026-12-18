package com.tnc.tnc.warrior.forge;

import net.minecraft.server.level.ServerPlayer;
import java.util.Locale;

/** Server milestones consumed by the optional FTB chapter through vanilla advancements. */
public enum ForgeQuest {
    FIRE, DRAW, ANVIL, STRIKE, SHAPE, QUENCH, GRIP, FINISH, INFUSE, BOUND, SUMMON;

    public void award(ServerPlayer player) {
        if (this == STRIKE || this == QUENCH)
            recordErrand(player, this == QUENCH);
        var id = WarriorForgeContent.id("smithy/" + name().toLowerCase(Locale.ROOT));
        var advancement = player.server.getAdvancements().getAdvancement(id);
        if (advancement != null) player.getAdvancements().award(advancement, "done");
    }

    // Some distributions include the optional island errand handler.
    private static void recordErrand(ServerPlayer player, boolean quenched) {
        try {
            Class.forName("com.tnc.tnc.npc.IslandErrands")
                .getMethod("smith", ServerPlayer.class, boolean.class).invoke(null, player, quenched);
        } catch (ClassNotFoundException absent) {
            // Vanilla advancement credit still applies.
        } catch (ReflectiveOperationException failure) {
            com.mojang.logging.LogUtils.getLogger().warn("Island smith milestone failed", failure);
        }
    }

    static void finished(ServerPlayer player, ForgeSession job) {
        FINISH.award(player);
        if (job.spirit != null) BOUND.award(player);
    }
}
