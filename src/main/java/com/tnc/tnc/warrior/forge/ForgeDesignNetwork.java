package com.tnc.tnc.warrior.forge;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/** Opens a picker at an actual hearth. Only the server may change its design. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = "tnc")
public final class ForgeDesignNetwork {
    private ForgeDesignNetwork() {}

    static void register() {
        var channel = ForgeNamingNetwork.CHANNEL;
        channel.messageBuilder(Open.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Open::encode).decoder(Open::decode).consumerMainThread(Open::handle).add();
        channel.messageBuilder(Select.class, 3, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Select::encode).decoder(Select::decode).consumerMainThread(Select::handle).add();
        channel.messageBuilder(Preferences.class, 4, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Preferences::encode).decoder(Preferences::decode).consumerMainThread(Preferences::handle).add();
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onLogin(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) syncPreferences(player);
    }

    public static void syncPreferences(ServerPlayer player) {
        ForgeNamingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new Preferences(WarriorForgeEntity.getCommissionDesign(player), WarriorForgeEntity.getCommissionMaterial(player)));
    }

    public record Preferences(ResourceLocation design, ForgeMaterial material) {
        void encode(FriendlyByteBuf buf) { buf.writeResourceLocation(design); buf.writeEnum(material); }
        static Preferences decode(FriendlyByteBuf buf) { return new Preferences(buf.readResourceLocation(),buf.readEnum(ForgeMaterial.class)); }
        static void handle(Preferences msg, Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.tnc.tnc.warrior.forge.client.WarriorForgeClient.updatePreferences(msg.design,msg.material));
            ctx.get().setPacketHandled(true);
        }
    }

    public static void open(ServerPlayer player, WarriorForgeEntity hearth) {
        ForgeNamingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new Open(hearth.getBlockPos(), WarriorForgeEntity.getCommissionDesign(player)));
    }

    public record Open(BlockPos pos, ResourceLocation design) {
        void encode(FriendlyByteBuf buf) { buf.writeBlockPos(pos); buf.writeResourceLocation(design); }
        static Open decode(FriendlyByteBuf buf) { return new Open(buf.readBlockPos(),buf.readResourceLocation()); }
        static void handle(Open msg, Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.tnc.tnc.warrior.forge.client.ForgeDesignScreen.open(msg.pos,msg.design));
            ctx.get().setPacketHandled(true);
        }
    }

    public record Select(BlockPos pos, ResourceLocation design) {
        void encode(FriendlyByteBuf buf) { buf.writeBlockPos(pos); buf.writeResourceLocation(design); }
        static Select decode(FriendlyByteBuf buf) { return new Select(buf.readBlockPos(),buf.readResourceLocation()); }
        static void handle(Select msg, Supplier<NetworkEvent.Context> ctx) {
            var player = ctx.get().getSender();
            if (player != null && player.serverLevel().hasChunkAt(msg.pos)
                    && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(msg.pos)) <= 36
                    && player.serverLevel().getBlockEntity(msg.pos) instanceof WarriorForgeEntity hearth) {
                hearth.selectDesign(player,msg.design);
            }
            ctx.get().setPacketHandled(true);
        }
    }
}
