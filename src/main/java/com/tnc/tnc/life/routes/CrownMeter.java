package com.tnc.tnc.life.routes;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.fml.ModList;

final class CrownMeter {
    record State(int menu,int used,int capacity,int rate,int asleep){}
    static State latest;
    static void register(SimpleChannel channel){
        channel.registerMessage(1,State.class,(s,b)->b.writeInt(s.menu).writeInt(s.used).writeInt(s.capacity).writeInt(s.rate).writeInt(s.asleep),
            b->new State(b.readInt(),b.readInt(),b.readInt(),b.readInt(),b.readInt()),(s,ctx)->{
                var c=ctx.get();c.enqueueWork(()->latest=s);c.setPacketHandled(true);
            },java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        if(ModList.get().isLoaded("ae2"))TreeME.register();
        if(ModList.get().isLoaded("ae2"))net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
            (TickEvent.PlayerTickEvent e)->{
                if(e.phase==TickEvent.Phase.END&&e.player instanceof ServerPlayer p&&p.tickCount%10==0)TreeME.report(p,channel);
            });
    }
}
