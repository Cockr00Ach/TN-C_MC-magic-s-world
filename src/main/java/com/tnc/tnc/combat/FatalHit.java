package com.tnc.tnc.combat;

import net.minecraft.nbt.CompoundTag;

/** Store only the original cause and any needed opponent name, not a world/entity reference. */
record FatalHit(DeathQuip cause, String opponent) {
    private static final String KEY = "fatalHit";

    void remember(CompoundTag combat) {
        var hit = new CompoundTag();
        hit.putString("cause", cause.name());
        if (cause == DeathQuip.PVP) hit.putString("opponent", opponent);
        combat.put(KEY, hit);
    }

    static void clear(CompoundTag combat) {
        combat.remove(KEY);
    }

    static FatalHit forWipe(CompoundTag combat) {
        CompoundTag hit = combat.getCompound(KEY);
        String id = hit.getString("cause");
        for (DeathQuip cause : DeathQuip.values()) {
            if (cause.name().equals(id) && cause != DeathQuip.UNKNOWN) {
                String opponent = hit.getString("opponent");
                if (cause == DeathQuip.PVP && opponent.isBlank()) break;
                return new FatalHit(cause, opponent);
            }
        }
        return new FatalHit(combat.getBoolean("solo") ? DeathQuip.RESCUE : DeathQuip.WIPE, "");
    }
}
