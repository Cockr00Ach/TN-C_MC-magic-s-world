package com.tnc.tnc.equipment;

import com.tnc.tnc.TNMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;
import java.util.*;

@Mod.EventBusSubscriber(modid = TNMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ElementalAccessoryRegistration {
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ITEM, helper -> {
            for (var def : ElementalAccessoryContent.ALL) {
                var item = new ElementalAccessoryItem(def);
                ITEMS.put(def.id(), item);
                helper.register(ResourceLocation.fromNamespaceAndPath(TNMod.MODID, def.id()), item);
            }
            // Two extreme oddities are deliberately not craftable. They are supplied by adventures.
            helper.register(ResourceLocation.fromNamespaceAndPath(TNMod.MODID, "adventure_sunheart"), new ElementalAccessoryItem(ElementalAccessoryRules.SUNHEART));
            helper.register(ResourceLocation.fromNamespaceAndPath(TNMod.MODID, "adventure_void_oath"), new ElementalAccessoryItem(ElementalAccessoryRules.VOID_OATH));
        });
    }

    @SubscribeEvent
    public static void creative(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(TNMod.TNC_TAB.getKey())) return;
        for (var item : ITEMS.values()) event.accept(item);
        event.accept(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath(TNMod.MODID, "adventure_sunheart")));
        event.accept(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath(TNMod.MODID, "adventure_void_oath")));
    }

    public static Item item(String id) { return ITEMS.get(id); }
    private ElementalAccessoryRegistration() {}
}
