package com.tnc.tnc.warrior.forge.client;

import com.tnc.tnc.warrior.forge.ForgeJobData;
import com.tnc.tnc.warrior.forge.WarriorForgeContent;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ForgeBilletAppearance {
    @SubscribeEvent
    public static void registerModels(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(WarriorForgeContent.BILLET,
                WarriorForgeContent.id("billet_form"), (stack, level, holder, seed) -> form(stack)));
    }

    private static float form(ItemStack stack) {
        CompoundTag job = stack.getTagElement(ForgeJobData.KEY);
        if (job == null) return 0;
        return switch (job.getString("Pattern")) {
            case "JIAN" -> .25f;
            case "GUANDAO" -> .5f;
            case "SPEAR" -> .75f;
            case "MACE" -> 1;
            default -> 0;
        };
    }

    @SubscribeEvent
    public static void registerColors(RegisterColorHandlersEvent.Item event) {
        event.register(ForgeBilletAppearance::tint, WarriorForgeContent.BILLET);
    }

    private static int tint(ItemStack stack, int layer) {
        CompoundTag job = stack.getTagElement(ForgeJobData.KEY);
        if (job == null || layer < 0 || layer > 1) return -1;
        boolean accent = layer == 1;
        int cold = switch (job.getString("Material")) {
            case "SPIRIT" -> accent ? 0xc5eeef : 0x94bdce;
            case "RADIANT" -> accent ? 0xf0c46f : 0x8a92a2;
            default -> accent ? 0xd0d9d8 : 0xc5c9c8;
        };
        float heat = job.getBoolean("Quenched") ? 0 : Mth.clamp((job.getInt("Heat") - 380) / 480f, 0, 1);
        int hot = accent ? 0xffde94 : 0xff9552;
        return net.minecraft.util.FastColor.ARGB32.lerp(heat, cold | 0xff000000, hot | 0xff000000);
    }
}
