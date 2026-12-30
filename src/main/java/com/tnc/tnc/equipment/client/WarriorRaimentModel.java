package com.tnc.tnc.equipment.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Compatibility client extension for the warrior coat item.
 *
 * The authored coat renderer is supplied by {@link GearModels.Extension}.  A
 * few integrations still look up this historical class by name, so keep the
 * small adapter available and preserve the vanilla humanoid model when those
 * integrations call it directly.
 */
public final class WarriorRaimentModel implements IClientItemExtensions {
    @Override
    public HumanoidModel<?> getGenericArmorModel(LivingEntity entity, ItemStack stack,
                                                  EquipmentSlot slot, HumanoidModel<?> original) {
        return original;
    }
}
