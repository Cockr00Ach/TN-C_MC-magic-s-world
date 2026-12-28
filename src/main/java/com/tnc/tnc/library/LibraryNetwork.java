package com.tnc.tnc.library;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.Optional;

@Mod.EventBusSubscriber(modid = "tnc", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class LibraryNetwork {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.parse("tnc:astral_library"), () -> "1", "1"::equals, "1"::equals);

    private record Open(String volume, String recommendation) {}
    private LibraryNetwork() {}

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            CHANNEL.registerMessage(0, Open.class,
                (p, buf) -> { buf.writeUtf(p.volume, 48); buf.writeUtf(p.recommendation, 24); },
                buf -> new Open(buf.readUtf(48), buf.readUtf(24)),
                (p, context) -> {
                    var ctx = context.get();
                    ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                            com.tnc.tnc.library.client.LibraryBookScreen.open(p.volume, p.recommendation)));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        });
    }

    static void open(ServerPlayer player, String volume) {
        if (player instanceof net.minecraftforge.common.util.FakePlayer) return;
        com.tnc.tnc.network.MagicStoneNetwork.syncTo(player);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Open(volume, LibraryAccess.recommend(player)));
        if (java.util.Arrays.stream(com.tnc.tnc.magic.Element.values()).anyMatch(e -> e.id().equals(volume))) {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new ElementBookOpenedEvent(player, volume));
        }
    }
}
