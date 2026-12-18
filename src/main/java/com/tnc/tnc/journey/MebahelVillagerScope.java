package com.tnc.tnc.journey;

import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;

/** Keeps authored villagers with their existing TN-C dialogue and services. */
public final class MebahelVillagerScope {
    private MebahelVillagerScope() {}

    public static boolean isReserved(Entity entity, Level level) {
        return entity instanceof Villager
                && ("tnc".equals(level.dimension().location().getNamespace())
                || "tnc".equals(ForgeRegistries.ENTITY_TYPES.getKey(entity.getType()).getNamespace())
                || entity.isInvulnerable());
    }
}
