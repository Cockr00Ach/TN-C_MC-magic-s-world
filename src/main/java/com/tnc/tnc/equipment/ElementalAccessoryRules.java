package com.tnc.tnc.equipment;

import com.tnc.tnc.adventure.ElementWands;
import com.tnc.tnc.magic.Element;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import java.util.*;

/** Central, explicit stat rules. No old spell-strength/affinity stat is read here. */
public final class ElementalAccessoryRules {
    public record Totals(int damage, int penetration, int resistance, float toughness, boolean immunity) {}
    public static final ElementalAccessoryContent.Definition SUNHEART = new ElementalAccessoryContent.Definition(
            "adventure_sunheart", Element.LIGHT, 5, ElementalAccessoryContent.Slot.HEAD,
            "奇遇·日心圣冠", 80, 45, 0, .5f, true, 0xFFF3A6);
    public static final ElementalAccessoryContent.Definition VOID_OATH = new ElementalAccessoryContent.Definition(
            "adventure_void_oath", Element.DARK, 5, ElementalAccessoryContent.Slot.NECKLACE,
            "奇遇·虚誓锁链", 115, 60, 0, .65f, true, 0x251A36);

    public static Totals totals(LivingEntity entity, Element element) {
        int damage = 0, penetration = 0, resistance = 0; float toughness = 0; boolean immunity = false;
        for (var d : ElementalAccessoryBridge.equipped(entity)) if (d.element() == element) {
            damage += d.damagePercent(); penetration += d.penetrationPercent(); resistance += d.resistancePercent();
            toughness += d.toughness(); immunity |= d.immunity();
        }
        return new Totals(Math.min(damage, 95), Math.min(penetration, 80), Math.min(resistance, 80), Math.min(toughness, .8f), immunity);
    }
    public static float damageMultiplier(LivingEntity entity, Element element) { return 1f + totals(entity, element).damage() / 100f; }
    public static float penetration(LivingEntity entity, Element element) { return totals(entity, element).penetration() / 100f; }
    public static float incomingMultiplier(LivingEntity entity, Element element) { return 1f - totals(entity, element).resistance() / 100f; }
    public static float toughness(LivingEntity entity, Element element) { return totals(entity, element).toughness(); }
    public static float maxToughness(LivingEntity entity) {
        float best = 0;
        for (Element element : Element.values()) best = Math.max(best, toughness(entity, element));
        return best;
    }
    public static boolean immune(LivingEntity entity, Element element) { return totals(entity, element).immunity(); }

    public static Element fromDamageSource(DamageSource source) {
        var key = source.typeHolder().unwrapKey().map(k -> k.location()).orElse(null);
        if (key != null) {
            String s = key.getPath().toLowerCase(Locale.ROOT);
            if (s.contains("fire") || s.contains("flame") || s.contains("burn") || s.contains("lava")) return Element.FIRE;
            if (s.contains("water") || s.contains("drown") || s.contains("tidal")) return Element.WATER;
            if (s.contains("lightning") || s.contains("thunder") || s.contains("bolt")) return Element.LIGHTNING;
            if (s.contains("air") || s.contains("wind") || s.contains("gale")) return Element.WIND;
            if (s.contains("earth") || s.contains("rock") || s.contains("stone")) return Element.EARTH;
            if (s.contains("heal") || s.contains("holy") || s.contains("radiant") || s.contains("light")) return Element.LIGHT;
            if (s.contains("soul") || s.contains("dark") || s.contains("shadow") || s.contains("void")) return Element.DARK;
        }
        return null;
    }
    public static Element heldElement(LivingEntity entity) {
        for (ItemStack stack : List.of(entity.getMainHandItem(), entity.getOffhandItem()))
            if (stack.getItem() instanceof ElementWands.Wand wand) return wand.design.element();
        return null;
    }
    public static Element infer(DamageSource source) {
        Element found = fromDamageSource(source);
        if (found != null) return found;
        var key = source.typeHolder().unwrapKey().map(k -> k.location()).orElse(null);
        if (key != null && "spell_power".equals(key.getNamespace()) && source.getEntity() instanceof LivingEntity e) return heldElement(e);
        return null;
    }
    private ElementalAccessoryRules() {}
}
