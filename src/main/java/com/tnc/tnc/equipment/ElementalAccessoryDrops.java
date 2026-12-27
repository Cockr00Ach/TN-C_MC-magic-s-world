package com.tnc.tnc.equipment;

import com.tnc.tnc.TNMod;
import com.tnc.tnc.magic.Element;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;

@Mod.EventBusSubscriber(modid = TNMod.MODID)
public final class ElementalAccessoryDrops {
    @SubscribeEvent
    public static void drop(LivingDropsEvent event) {
        if (event.getEntity().level().isClientSide) return;
        String id = String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(event.getEntity().getType()));
        var drop = boss(id);
        if (drop == null) return;
        var def = choose(drop.element(), drop.tier(), event.getEntity().getRandom());
        var item = ElementalAccessoryRegistration.item(def.id());
        if (item != null) event.getDrops().add(new ItemEntity(event.getEntity().level(), event.getEntity().getX(), event.getEntity().getY(), event.getEntity().getZ(), new net.minecraft.world.item.ItemStack(item)));
    }
    private record Boss(Element element, int tier) {}
    private static Boss boss(String id) {
        String s = id.toLowerCase(Locale.ROOT);
        if (s.contains("flame_titan") || s.contains("volcanic_tortoise")) return new Boss(com.tnc.tnc.magic.Element.FIRE, 5);
        if (s.contains("water_leviathan") || s.contains("water_orb")) return new Boss(com.tnc.tnc.magic.Element.WATER, 5);
        if (s.contains("yan_dark") || s.contains("thunder") || s.contains("nail")) return new Boss(com.tnc.tnc.magic.Element.LIGHTNING, 5);
        if (s.contains("wind_general") || s.contains("canglan") || s.contains("winged_tiger")) return new Boss(com.tnc.tnc.magic.Element.WIND, 4);
        if (s.contains("stone_lancer") || s.contains("earth_pillar")) return new Boss(com.tnc.tnc.magic.Element.EARTH, 4);
        if (s.contains("apollo") || s.contains("angel")) return new Boss(com.tnc.tnc.magic.Element.LIGHT, 4);
        if (s.contains("dark_giant") || s.contains("dark_mage") || s.contains("void_devourer")) return new Boss(com.tnc.tnc.magic.Element.DARK, 4);
        return null;
    }
    private static ElementalAccessoryContent.Definition choose(com.tnc.tnc.magic.Element element, int tier, net.minecraft.util.RandomSource random) {
        var slots = ElementalAccessoryContent.Slot.values();
        return ElementalAccessoryContent.ALL.stream().filter(d -> d.element() == element && d.tier() == tier && d.slot() == slots[random.nextInt(slots.length)]).findFirst().orElseThrow();
    }
    private ElementalAccessoryDrops() {}
}
