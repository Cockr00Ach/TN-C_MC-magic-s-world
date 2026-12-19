package com.tnc.tnc.mount;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.Optional;

@Mod.EventBusSubscriber(modid="tnc")
public final class VoyageInput {
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
        ResourceLocation.fromNamespaceAndPath("tnc","voyage_input"),()->"2","2"::equals,"2"::equals);
    private record Input(int id,int mask){}
    static void register(){
        CHANNEL.registerMessage(0,Input.class,(v,b)->b.writeVarInt(v.id).writeByte(v.mask),
            b->new Input(b.readVarInt(),b.readUnsignedByte()),(v,s)->{
                var ctx=s.get();
                ctx.enqueueWork(()->{
                    var sender=ctx.getSender();
                    if (sender == null || !(sender.getVehicle() instanceof LandMount mount)
                            || mount.getId() != v.id || (v.mask & ~127) != 0) return;
                    if (mount instanceof VoyageMount voyage) voyage.accept(sender, v.mask);
                    else mount.acceptTrail(sender, v.mask);
                });
                ctx.setPacketHandled(true);
            },Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    public static void send(int id,int mask){CHANNEL.sendToServer(new Input(id,mask));}
    @SubscribeEvent public static void breathe(LivingBreatheEvent event){
        var entity=event.getEntity();
        if(entity instanceof VoyageMount mount&&mount.suppliesAir()
                ||entity.getVehicle() instanceof VoyageMount vehicle&&vehicle.getControllingPassenger()==entity&&vehicle.suppliesAir()){
            if(!event.canBreathe()){
                event.setCanBreathe(true);
                event.setCanRefillAir(false);
            }
        }
    }
    private VoyageInput(){}
}
