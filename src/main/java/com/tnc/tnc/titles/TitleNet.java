package com.tnc.tnc.titles;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.UUID;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class TitleNet {
    private static final SimpleChannel CH=NetworkRegistry.newSimpleChannel(
        ResourceLocation.parse("tnc:titles"),()->"2","2"::equals,"2"::equals);
    record Request(String action,String id){}
    record View(CompoundTag data){}
    record Name(UUID player,String id,String passive,long style){}
    record Customize(String id,long style){}

    @SubscribeEvent public static void setup(FMLCommonSetupEvent e){
        e.enqueueWork(()->{
            CH.messageBuilder(Request.class,0,NetworkDirection.PLAY_TO_SERVER)
              .encoder((m,b)->{b.writeUtf(m.action,12);b.writeUtf(m.id,32);})
              .decoder(b->new Request(b.readUtf(12),b.readUtf(32)))
              .consumerMainThread((m,c)->{
                  var sender=c.get().getSender();
                  if(sender!=null)Titles.action(sender,m.action,m.id);
              }).add();
            CH.messageBuilder(View.class,1,NetworkDirection.PLAY_TO_CLIENT)
              .encoder((m,b)->b.writeNbt(m.data)).decoder(b->new View(b.readNbt()))
              .consumerMainThread((m,c)->TitleClient.view(m.data)).add();
            CH.messageBuilder(Name.class,2,NetworkDirection.PLAY_TO_CLIENT)
              .encoder((m,b)->{b.writeUUID(m.player);b.writeUtf(m.id,32);b.writeUtf(m.passive,32);b.writeLong(m.style);})
              .decoder(b->new Name(b.readUUID(),b.readUtf(32),b.readUtf(32),b.readLong()))
              .consumerMainThread((m,c)->TitleClient.name(m.player,m.id,m.passive,m.style)).add();
            CH.messageBuilder(Customize.class,3,NetworkDirection.PLAY_TO_SERVER)
              .encoder((m,b)->{b.writeUtf(m.id,32);b.writeLong(m.style);})
              .decoder(b->new Customize(b.readUtf(32),b.readLong()))
              .consumerMainThread((m,c)->{
                  var sender=c.get().getSender();
                  if(sender!=null)Titles.style(sender,m.id,m.style);
              }).add();
        });
    }
    static void customize(Title t,TitleStyle style){CH.sendToServer(new Customize(t.id,style.packed()));}
    static void request(String op,String id){CH.sendToServer(new Request(op,id));}
    static void view(ServerPlayer p,boolean open){
        var snapshot=Titles.snapshot(p);
        snapshot.putBoolean("open",open);
        CH.send(PacketDistributor.PLAYER.with(()->p),new View(snapshot));
    }
    private static Name nameplate(ServerPlayer who,boolean self){
        String id=Titles.publicId(who);
        return new Name(who.getUUID(),id,self?Titles.slots(who).active():"",Titles.appearance(who,id));
    }
    static void name(ServerPlayer who,ServerPlayer to){
        CH.send(PacketDistributor.PLAYER.with(()->to),nameplate(who,who==to));
    }
    static void broadcast(ServerPlayer p){
        CH.send(PacketDistributor.TRACKING_ENTITY.with(()->p),nameplate(p,false));
        name(p,p);
    }
}
