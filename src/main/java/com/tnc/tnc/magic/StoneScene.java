package com.tnc.tnc.magic;

import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.*;
import java.util.*;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
public record StoneScene(String key,int tier,int anchor,Vec3 point,long start,int duration) {
    private static final net.minecraftforge.network.simple.SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
        ResourceLocation.fromNamespaceAndPath("tnc","stone_scene"),()->"1","1"::equals,"1"::equals);
    @SubscribeEvent public static void register(FMLCommonSetupEvent e){
        CHANNEL.registerMessage(0,StoneScene.class,StoneScene::write,StoneScene::read,(scene,ctx)->{
            var c=ctx.get();
            c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.tnc.tnc.client.StoneStage.add(scene)));
            c.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    private void write(FriendlyByteBuf b){
        b.writeUtf(key);b.writeVarInt(tier);b.writeInt(anchor);b.writeDouble(point.x);b.writeDouble(point.y);
        b.writeDouble(point.z);b.writeLong(start);b.writeVarInt(duration);
    }
    private static StoneScene read(FriendlyByteBuf b){
        return new StoneScene(b.readUtf(32),b.readVarInt(),b.readInt(),new Vec3(b.readDouble(),b.readDouble(),b.readDouble()),b.readLong(),b.readVarInt());
    }
    public static void show(ServerLevel world,String key,int tier,Entity entity,Vec3 at,int life){
        var fx=new StoneScene(key,tier,entity==null?-1:entity.getId(),at,world.getGameTime(),life);
        CHANNEL.send(PacketDistributor.NEAR.with(()->new PacketDistributor.TargetPoint(at.x,at.y,at.z,128,world.dimension())),fx);
    }
    public static void follow(LivingEntity p,String key,int tier,int life){
        show((ServerLevel)p.level(),key,tier,p,p.position(),life);
    }
}
