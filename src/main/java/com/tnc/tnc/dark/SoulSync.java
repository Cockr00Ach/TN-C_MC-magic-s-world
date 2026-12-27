package com.tnc.tnc.dark;

import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class SoulSync {
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
        ResourceLocation.fromNamespaceAndPath("tnc","soul_energy"),()->"1","1"::equals,"1"::equals);
    record State(int energy,int progress,int required,int seconds){}
    private static final WeakHashMap<ServerPlayer,State> LAST=new WeakHashMap<>();
    static State client;

    @SubscribeEvent
    public static void setup(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event){
        event.enqueueWork(()->CHANNEL.messageBuilder(State.class,0,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((m,b)->b.writeVarInt(m.energy()).writeVarInt(m.progress()).writeVarInt(m.required()).writeVarInt(m.seconds()))
            .decoder(b->new State(b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt()))
            .consumerMainThread((m,ctx)->{client=m;ctx.get().setPacketHandled(true);}).add());
    }

    static void update(ServerPlayer p,CompoundTag data,String energy,String lockKey){
        if(SoulPact.held(p)==0){LAST.remove(p);return;}
        var lock=data.getCompound(lockKey);
        int need=data.contains(lockKey)?SoulRules.required(lock.getInt("tier")):0;
        long ticks=lock.getLong("until")-p.server.overworld().getGameTime();
        State next=new State(data.getInt(energy),lock.getInt("energy"),need,(int)Math.max(0,(ticks+19)/20));
        if(!next.equals(LAST.put(p,next)))CHANNEL.send(PacketDistributor.PLAYER.with(()->p),next);
    }
}
