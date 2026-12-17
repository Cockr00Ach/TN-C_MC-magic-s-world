package com.tnc.tnc.skyweather;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class SeasonLink {
    private static final SimpleChannel LINK=NetworkRegistry.newSimpleChannel(
        ResourceLocation.parse("tnc:sky_season"),()->"2","2"::equals,"2"::equals);
    private record Change(SkyPhase phase,int offset){}
    @SubscribeEvent public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(()->LINK.messageBuilder(Change.class,0,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((m,b)->b.writeEnum(m.phase()).writeVarInt(m.offset()))
            .decoder(b->new Change(b.readEnum(SkyPhase.class),b.readVarInt()))
            .consumerMainThread((m,c)->{ SkyColors.update(m.phase(),m.offset()); c.get().setPacketHandled(true); }).add());
    }
    static void send(ServerPlayer player,SkyPhase phase,int offset){
        LINK.send(PacketDistributor.PLAYER.with(()->player),new Change(phase,offset));
    }
}
