package com.tnc.tnc.combat;

import com.tnc.tnc.network.MagicStoneNetwork;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.Commands;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = "tnc")
public final class QuipEditor {
    private static Set<UUID> developers = Set.of();
    private QuipEditor() {}

    static Set<UUID> readDevelopers(Path file) throws IOException {
        if (!Files.isRegularFile(file)) return Set.of();
        Set<UUID> ids = new HashSet<>();
        for (String row : Files.readAllLines(file)) {
            String line = row.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            UUID id = UUID.fromString(line);
            if (!id.toString().equalsIgnoreCase(line)) throw new IllegalArgumentException("Invalid UUID");
            ids.add(id);
        }
        return Set.copyOf(ids);
    }

    @SubscribeEvent public static void start(ServerStartingEvent e) {
        developers = Set.of();
        Path file = FMLPaths.CONFIGDIR.get().resolve("tnc/quip-developers.txt");
        try {
            developers = readDevelopers(file);
        } catch (IOException | IllegalArgumentException ex) {
            LogUtils.getLogger().warn("Quip editor disabled: cannot read developer UUIDs from {}", file, ex);
        }
    }

    @SubscribeEvent public static void stop(ServerStoppedEvent e) { developers = Set.of(); }

    static boolean permitted(Set<UUID> allowed, UUID id, boolean dedicated, boolean authenticated, boolean owner) {
        return allowed.contains(id) && (dedicated ? authenticated : owner);
    }

    private static boolean allowed(ServerPlayer player) {
        var server = player.server;
        return permitted(developers, player.getUUID(), server.isDedicatedServer(), server.usesAuthentication(),
                server.isSingleplayerOwner(player.getGameProfile()));
    }

    @SubscribeEvent public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("tnc_quips")
                .requires(s -> s.getEntity() instanceof ServerPlayer p && allowed(p))
                .executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    if (!allowed(p)) return 0;
                    send(p, DeathQuip.FALL, true, "");
                    return 1;
                }));
    }

    private static void send(ServerPlayer p, DeathQuip cause, boolean open, String error) {
        var page = QuipBook.get(p.server).page(cause);
        MagicStoneNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),
                new Snapshot(cause, page.revision(), page.lines(), open, error));
    }

    public record Request(DeathQuip cause, long revision, QuipBook.Action action, int index, String text) {
        void encode(FriendlyByteBuf b) {
            b.writeEnum(cause);
            b.writeLong(revision);
            b.writeEnum(action);
            b.writeInt(index);
            b.writeUtf(text, QuipBook.MAX_LENGTH);
        }
        static Request decode(FriendlyByteBuf b) {
            return new Request(b.readEnum(DeathQuip.class), b.readLong(), b.readEnum(QuipBook.Action.class),
                    b.readInt(), b.readUtf(QuipBook.MAX_LENGTH));
        }
        void handle(Supplier<NetworkEvent.Context> context) {
            var ctx = context.get();
            ctx.setPacketHandled(true);
            ServerPlayer sender = ctx.getSender();
            if (sender == null || !allowed(sender)) return;
            String error = QuipBook.get(sender.server).edit(cause, revision, action, index, text);
            send(sender, cause, false, error);
        }
    }

    public record Snapshot(DeathQuip cause, long revision, List<String> lines, boolean open, String error) {
        void encode(FriendlyByteBuf b) {
            b.writeEnum(cause);
            b.writeLong(revision);
            b.writeVarInt(lines.size());
            for (String line : lines) b.writeUtf(line, QuipBook.MAX_LENGTH);
            b.writeBoolean(open);
            b.writeUtf(error, 80);
        }
        static Snapshot decode(FriendlyByteBuf b) {
            var cause = b.readEnum(DeathQuip.class);
            long revision = b.readLong();
            int count = b.readVarInt();
            if (count < 0 || count > QuipBook.MAX_LINES) throw new IllegalArgumentException("Invalid line count");
            var lines = new java.util.ArrayList<String>(count);
            for (int i = 0; i < count; i++) lines.add(b.readUtf(QuipBook.MAX_LENGTH));
            return new Snapshot(cause, revision, List.copyOf(lines), b.readBoolean(), b.readUtf(80));
        }
        void handle(Supplier<NetworkEvent.Context> context) {
            context.get().setPacketHandled(true);
            ClientOnly.receive(this);
        }
    }

    private static final class ClientOnly {
        static void receive(Snapshot page) { com.tnc.tnc.client.QuipEditorScreen.receive(page); }
    }

    public static void register(SimpleChannel channel) {
        channel.messageBuilder(Request.class, 218, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Request::encode).decoder(Request::decode).consumerMainThread(Request::handle).add();
        channel.messageBuilder(Snapshot.class, 219, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Snapshot::encode).decoder(Snapshot::decode).consumerMainThread(Snapshot::handle).add();
    }
}
