package com.tnc.tnc.equipment;

import com.tnc.tnc.TNMod;
import com.tnc.tnc.magic.Element;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TNMod.MODID)
public final class ElementalAccessoryEvents {
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void incoming(LivingAttackEvent event) {
        Element element = ElementalAccessoryRules.infer(event.getSource());
        if (element != null && ElementalAccessoryRules.immune(event.getEntity(), element)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void hurt(LivingHurtEvent event) {
        Element element = ElementalAccessoryRules.infer(event.getSource());
        if (element == null) return;
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            float multiplier = ElementalAccessoryRules.damageMultiplier(attacker, element);
            if (multiplier > 1f) event.setAmount(event.getAmount() * multiplier);
            float penetration = ElementalAccessoryRules.penetration(attacker, element);
            if (penetration > 0f) event.setAmount(event.getAmount() * (1f + penetration * .4f));
        }
        float incoming = ElementalAccessoryRules.incomingMultiplier(event.getEntity(), element);
        if (incoming < 1f) event.setAmount(event.getAmount() * incoming);
    }

    @SubscribeEvent
    public static void knockback(LivingKnockBackEvent event) {
        float resilience = ElementalAccessoryRules.maxToughness(event.getEntity());
        if (resilience > 0) event.setStrength(event.getStrength() * (1f - resilience));
    }
    private ElementalAccessoryEvents() {}
}
