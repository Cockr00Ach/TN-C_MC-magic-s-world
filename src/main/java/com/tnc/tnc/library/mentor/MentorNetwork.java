package com.tnc.tnc.library.mentor;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid = "tnc", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MentorNetwork {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.parse("tnc:library_mentor"), () -> "1", "1"::equals, "1"::equals);

    public record Scene(String cue, int actor, long token, String element, int stage, long start, Vec3 point) {
        void write(FriendlyByteBuf b) {
            b.writeUtf(cue, 20); b.writeVarInt(actor); b.writeLong(token); b.writeUtf(element, 16);
            b.writeVarInt(stage); b.writeLong(start); b.writeDouble(point.x); b.writeDouble(point.y); b.writeDouble(point.z);
        }
        static Scene read(FriendlyByteBuf b) {
            return new Scene(b.readUtf(20), b.readVarInt(), b.readLong(), b.readUtf(16), b.readVarInt(), b.readLong(),
                    new Vec3(b.readDouble(), b.readDouble(), b.readDouble()));
        }
    }
    public record Action(int actor, long token, String choice, String words) {
        void write(FriendlyByteBuf b) {
            b.writeVarInt(actor); b.writeLong(token); b.writeUtf(choice, 16); b.writeUtf(words, 128);
        }
        static Action read(FriendlyByteBuf b) {
            return new Action(b.readVarInt(), b.readLong(), b.readUtf(16), b.readUtf(128));
        }
    }

    @SubscribeEvent public static void setup(FMLCommonSetupEvent event) {
        CHANNEL.messageBuilder(Scene.class, 0, NetworkDirection.PLAY_TO_CLIENT).encoder(Scene::write)
                .decoder(Scene::read).consumerMainThread((scene, ctx) -> {
                    Client.receive(scene); ctx.get().setPacketHandled(true);
                }).add();
        CHANNEL.messageBuilder(Action.class, 1, NetworkDirection.PLAY_TO_SERVER).encoder(Action::write)
                .decoder(Action::read).consumerMainThread((action, ctx) -> {
                    var p = ctx.get().getSender();
                    if (p != null) MentorLessons.act(p, action);
                    ctx.get().setPacketHandled(true);
                }).add();
    }
    static void send(ServerPlayer p, Scene scene) {
        if (!(p instanceof net.minecraftforge.common.util.FakePlayer))
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), scene);
    }
    public static void answer(Scene s, String choice, String words) {
        CHANNEL.sendToServer(new Action(s.actor(), s.token(), choice, words));
    }
    private static final class Client { static void receive(Scene s) { MentorClient.receive(s); } }
    private MentorNetwork() {}
}
