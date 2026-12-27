package com.tnc.tnc.magic;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class MaulChannel {
    private static final SimpleChannel NET=NetworkRegistry.newSimpleChannel(
        ResourceLocation.fromNamespaceAndPath("tnc","maul_combo"),()->"1","1"::equals,"1"::equals);
    private record Swing(){}
    private record Step(int id,int step){}
    @SubscribeEvent
    public static void setup(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event){
        event.enqueueWork(()->{
            NET.messageBuilder(Swing.class,0,NetworkDirection.PLAY_TO_SERVER)
                .encoder((m,b)->{}).decoder(b->new Swing())
                .consumerMainThread((m,c)->{
                    var p=c.get().getSender();
                    if(p!=null)RockMaul.attack(p);
                    c.get().setPacketHandled(true);
                }).add();
            NET.messageBuilder(Step.class,1,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m,b)->b.writeVarInt(m.id()).writeVarInt(m.step()))
                .decoder(b->new Step(b.readVarInt(),b.readVarInt()))
                .consumerMainThread((m,c)->{
                    com.tnc.tnc.client.MaulClient.show(m.id(),m.step());
                    c.get().setPacketHandled(true);
                }).add();
        });
    }
    public static void swing(){NET.sendToServer(new Swing());}
    static void show(ServerPlayer p,int step){
        NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->p),new Step(p.getId(),step));
    }
}
