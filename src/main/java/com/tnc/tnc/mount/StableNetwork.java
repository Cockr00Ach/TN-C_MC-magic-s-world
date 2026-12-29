package com.tnc.tnc.mount;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

final class StableNetwork {
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
        ResourceLocation.parse("tnc:stable"),()->"1","1"::equals,"1"::equals);
    private record Request(int npc,String op,String species){}
    private record View(CompoundTag data){}
    static void register(){
        CHANNEL.messageBuilder(Request.class,0,NetworkDirection.PLAY_TO_SERVER)
            .encoder((m,b)->{b.writeInt(m.npc);b.writeUtf(m.op,12);b.writeUtf(m.species,24);})
            .decoder(b->new Request(b.readInt(),b.readUtf(12),b.readUtf(24)))
            .consumerMainThread((m,c)->{
                var sender=c.get().getSender();
                if(sender!=null)StableService.request(sender,m.npc,m.op,m.species);
            }).add();
        CHANNEL.messageBuilder(View.class,1,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((m,b)->b.writeNbt(m.data))
            .decoder(b->new View(b.readNbt()))
            .consumerMainThread((m,c)->StableScreen.accept(m.data)).add();
    }
    static void send(int npc,String op,StableKind kind){
        CHANNEL.sendToServer(new Request(npc,op,kind==null?"":kind.id));
    }
    static void show(ServerPlayer player,CompoundTag data){
        CHANNEL.send(PacketDistributor.PLAYER.with(()->player),new View(data));
    }
    static void close(ServerPlayer p){
        CompoundTag tag=new CompoundTag();
        tag.putBoolean("close",true);
        show(p,tag);
    }
    private StableNetwork(){}
}
