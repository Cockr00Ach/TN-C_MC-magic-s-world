package com.tnc.tnc.warrior.forge;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "tnc")
public final class ForgeRangedCraft {
    private static final String SHOT = "TncForgeShot";

    private ForgeRangedCraft() {}

    /** Keep the firing weapon's score on the projectile across weapon swaps and world saves. */
    public static void record(Entity shot, ItemStack weapon) {
        if (shot.level().isClientSide || ForgeWeaponData.quality(weapon) == null) return;
        var work = weapon.getTag().getCompound(ForgeWeaponData.KEY);
        if (work.getInt("Version") < 3) return;
        var craft = new CompoundTag();
        craft.putDouble("Scale", ForgeWeaponData.physicalMultiplier(weapon));
        craft.putDouble("LastBonus", work.getInt("LastBonus"));
        shot.getPersistentData().put(SHOT, craft);
    }

    // WarriorBowCharge sets a charged arrow's native impact damage at HIGH priority.
    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void impactDamage(LivingHurtEvent event) {
        var shot = event.getSource().getDirectEntity();
        if (event.getAmount() <= 0 || shot == null
                || !shot.getPersistentData().contains(SHOT, 10)) return;
        var craft = shot.getPersistentData().getCompound(SHOT);
        event.setAmount((float)(event.getAmount() * craft.getDouble("Scale") + craft.getDouble("LastBonus")));
    }
}
