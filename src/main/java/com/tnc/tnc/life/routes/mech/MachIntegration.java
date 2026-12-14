package com.tnc.tnc.life.routes.mech;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

/** Delegates to the real MACH drive while keeping the TN-C chest item equipped. */
public final class MachIntegration {
    private static final ResourceLocation DRIVE=ResourceLocation.fromNamespaceAndPath("projectmach","mach_drive");

    private MachIntegration(){}

    public static Item drive(){
        return ForgeRegistries.ITEMS.containsKey(DRIVE)?ForgeRegistries.ITEMS.getValue(DRIVE):null;
    }

    public static boolean active(){
        return drive()!=null;
    }
}
