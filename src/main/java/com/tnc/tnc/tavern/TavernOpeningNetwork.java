package com.tnc.tnc.tavern;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class TavernOpeningNetwork {
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
            ResourceLocation.parse("tnc:tavern_opening"),()->"1","1"::equals,"1"::equals);

    private record Skip(long token) {}

    @SubscribeEvent public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(()->CHANNEL.messageBuilder(Skip.class,0,NetworkDirection.PLAY_TO_SERVER)
                .encoder((packet,buffer)->buffer.writeLong(packet.token()))
                .decoder(buffer->new Skip(buffer.readLong()))
                .consumerMainThread((packet,context)->{
                    var player=context.get().getSender();
                    if(player!=null)TavernOpening.skip(player,packet.token());
                    context.get().setPacketHandled(true);
                }).add());
    }

    public static void skip(long token) {
        CHANNEL.sendToServer(new Skip(token));
    }

    private TavernOpeningNetwork() {}
}
