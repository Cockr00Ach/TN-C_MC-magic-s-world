package com.tnc.tnc.story;

import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.*;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class StoryNetwork {
    private static final net.minecraftforge.network.simple.SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
            ResourceLocation.parse("tnc:story_window"),()->"1","1"::equals,"1"::equals);
    public record View(CompoundTag data) {}
    public record Choice(long token, boolean ready) {}

    @SubscribeEvent public static void setup(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event) {
        event.enqueueWork(()->{
            CHANNEL.registerMessage(0,View.class,(v,b)->b.writeNbt(v.data()),b->new View(b.readNbt()),(v,context)->{
                var ctx=context.get();
                ctx.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->{
                    if(v.data()!=null) com.tnc.tnc.client.QuestMarkerTarget.storyUpdate(v.data());
                }));
                ctx.setPacketHandled(true);
            },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
            CHANNEL.registerMessage(1,Choice.class,(v,b)->{b.writeLong(v.token());b.writeBoolean(v.ready());},
                    b->new Choice(b.readLong(),b.readBoolean()),(v,context)->{
                        var ctx=context.get();
                        ctx.enqueueWork(()->{if(ctx.getSender()!=null)InkFinale.choose(ctx.getSender(),v.token(),v.ready());});
                        ctx.setPacketHandled(true);
                    },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        });
    }
    public static void send(ServerPlayer player, CompoundTag data) {
        if (!(player instanceof net.minecraftforge.common.util.FakePlayer))
            CHANNEL.send(PacketDistributor.PLAYER.with(()->player),new View(data));
    }
    public static void answer(long token, boolean ready) { CHANNEL.sendToServer(new Choice(token,ready)); }
    private StoryNetwork() {}
}
