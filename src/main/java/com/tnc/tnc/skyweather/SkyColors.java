package com.tnc.tnc.skyweather;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class SkyColors {
    private static volatile Biome island;
    private static volatile SkyPhase phase;
    public static SkyPhase forBiome(Object biome){return biome==island ? phase : null;}
    static void update(SkyPhase next,int offset){
        var mc=Minecraft.getInstance();
        var level=mc.level;
        if(level==null || !level.dimension().location().toString().equals("tnc:skyhaven"))return;
        SolarClock.bindClient(level.dimensionType(),offset);
        var biome=level.registryAccess().registryOrThrow(Registries.BIOME).get(ResourceLocation.parse("tnc:skyhaven"));
        if(phase==next && island==biome)return;
        phase=next;
        island=biome;
        level.clearTintCaches();
        mc.levelRenderer.allChanged();
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event){
        phase=null; island=null; SolarClock.bindClient(null,0);
    }
    @SubscribeEvent public static void fog(ViewportEvent.ComputeFogColor event){
        var level=Minecraft.getInstance().level;
        var s=phase;
        if(level==null||s==null||!level.dimension().location().toString().equals("tnc:skyhaven")
            ||event.getCamera().getFluidInCamera()!=net.minecraft.world.level.material.FogType.NONE)return;
        float f=.16f*level.getSkyDarken(1);
        event.setRed(event.getRed()*(1-f)+f*(s.mist>>16)/255f);
        event.setGreen(event.getGreen()*(1-f)+f*((s.mist>>8)&255)/255f);
        event.setBlue(event.getBlue()*(1-f)+f*(s.mist&255)/255f);
    }
}
