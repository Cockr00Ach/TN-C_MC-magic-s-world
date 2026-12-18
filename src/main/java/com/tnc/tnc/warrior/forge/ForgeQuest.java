package com.tnc.tnc.warrior.forge;

import net.minecraft.server.level.ServerPlayer;
import java.util.Locale;

/** Server milestones consumed by the optional FTB chapter through vanilla advancements. */
public enum ForgeQuest {
    FIRE, DRAW, ANVIL, STRIKE, SHAPE, QUENCH, GRIP, FINISH, INFUSE, BOUND, SUMMON;

    public void award(ServerPlayer player) {
        if (this == STRIKE || this == QUENCH)
            com.tnc.tnc.npc.IslandErrands.smith(player, this == QUENCH);
        var id = WarriorForgeContent.id("smithy/" + name().toLowerCase(Locale.ROOT));
        var advancement = player.server.getAdvancements().getAdvancement(id);
        if (advancement != null) player.getAdvancements().award(advancement, "done");
    }

    static void finished(ServerPlayer player, ForgeSession job) {
        FINISH.award(player);
        if (job.spirit != null) BOUND.award(player);
    }
}
