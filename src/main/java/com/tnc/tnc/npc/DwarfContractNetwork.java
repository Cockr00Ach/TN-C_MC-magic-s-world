package com.tnc.tnc.npc;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid = "tnc", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DwarfContractNetwork {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath("tnc", "dwarf_contract"), () -> "1", "1"::equals, "1"::equals);

    public enum Action {
        HIRE("hire"), DISMISS("dismiss");

        private final String id;
        Action(String id) { this.id = id; }
    }

    private record View(CompoundTag data) {}
    private record Request(UUID citizen, Action action) {}

    private DwarfContractNetwork() {}

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            CHANNEL.messageBuilder(View.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                    .encoder((msg, buf) -> buf.writeNbt(msg.data))
                    .decoder(buf -> new View(buf.readNbt()))
                    .consumerMainThread(DwarfContractNetwork::receiveView).add();
            CHANNEL.messageBuilder(Request.class, 1, NetworkDirection.PLAY_TO_SERVER)
                    .encoder((msg, buf) -> {
                        buf.writeUUID(msg.citizen);
                        buf.writeEnum(msg.action);
                    }).decoder(DwarfContractNetwork::readRequest)
                    .consumerMainThread(DwarfContractNetwork::receiveRequest).add();
        });
    }

    /** Limit the client snapshot to public terms and observations the server has already revealed. */
    public static void open(ServerPlayer player, CompoundTag view) {
        if (player instanceof FakePlayer || !view.hasUUID("Citizen")) return;
        var visible = new CompoundTag();
        visible.putUUID("Citizen", view.getUUID("Citizen"));
        for (String key : new String[]{"Name", "Trade", "Talent"}) visible.putString(key, view.getString(key));
        visible.putInt("Price", view.getInt("Price"));
        visible.putInt("Premium", view.getInt("Premium"));
        visible.putLong("Balance", view.getLong("Balance"));
        visible.putLong("Worked", view.getLong("Worked"));
        for (String key : new String[]{"Hired", "Owner", "Revealed", "Outstanding"})
            visible.putBoolean(key, view.getBoolean(key));
        if (visible.getBoolean("Revealed")) {
            visible.putString("Temper", view.getString("Temper"));
            visible.putDouble("Speed", view.getDouble("Speed"));
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new View(visible));
    }

    public static void request(UUID citizen, Action action) {
        CHANNEL.sendToServer(new Request(citizen, action));
    }

    private static Request readRequest(FriendlyByteBuf buf) {
        return new Request(buf.readUUID(), buf.readEnum(Action.class));
    }

    private static void receiveRequest(Request msg, Supplier<NetworkEvent.Context> context) {
        var sender = context.get().getSender();
        if (sender == null || !sender.isAlive() || sender.isSpectator()) return;
        var target = sender.serverLevel().getEntity(msg.citizen);
        if (target instanceof DwarfResident resident && resident.isAlive() && sender.distanceToSqr(resident) <= 36)
            DwarfHiring.action(sender, msg.citizen, msg.action.id);
    }

    private static void receiveView(View msg, Supplier<NetworkEvent.Context> context) {
        if (msg.data == null || !msg.data.hasUUID("Citizen")) return;
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.tnc.tnc.npc.client.DwarfContractScreen.show(msg.data));
    }
}
