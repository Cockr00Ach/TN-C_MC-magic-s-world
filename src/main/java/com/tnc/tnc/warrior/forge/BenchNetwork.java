package com.tnc.tnc.warrior.forge;

import com.tnc.tnc.warrior.forge.client.BenchScreen;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.RegisterEvent;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class BenchNetwork {
    static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(WarriorForgeContent.id("dwarf_workbench"),()->"1","1"::equals,"1"::equals);
    public static MenuType<BenchMenu> MENU;

    @SubscribeEvent public static void register(RegisterEvent event) {
        event.register(Registries.MENU, helper -> {
            MENU = IForgeMenuType.create(BenchMenu::new);
            helper.register(WarriorForgeContent.id("dwarf_workbench"),MENU);
        });
    }

    @SubscribeEvent public static void setup(FMLCommonSetupEvent event) {
        CHANNEL.messageBuilder(Action.class,0,NetworkDirection.PLAY_TO_SERVER)
                .encoder(Action::encode).decoder(Action::decode).consumerMainThread(Action::receive).add();
        CHANNEL.messageBuilder(State.class,1,NetworkDirection.PLAY_TO_CLIENT)
                .encoder(State::encode).decoder(State::decode).consumerMainThread(State::receive).add();
    }

    static void send(ServerPlayer player, State state) {
        CHANNEL.send(PacketDistributor.PLAYER.with(()->player),state);
    }

    static void request(Action action) { CHANNEL.sendToServer(action); }

    public enum Kind { BIND, UNBIND, ORDER, CLAIM, CANCEL, REFRESH }

    public record Action(int container, UUID session, long sequence, @Nullable UUID expectedWorker,
                         Kind kind, @Nullable UUID target, @Nullable ResourceLocation design, ForgeMaterial material, int quantity) {
        void encode(FriendlyByteBuf b) {
            b.writeVarInt(container);
            b.writeUUID(session);
            b.writeVarLong(sequence);
            b.writeNullable(expectedWorker,FriendlyByteBuf::writeUUID);
            b.writeEnum(kind);
            b.writeNullable(target,FriendlyByteBuf::writeUUID);
            b.writeNullable(design,FriendlyByteBuf::writeResourceLocation);
            b.writeEnum(material);
            b.writeVarInt(quantity);
        }

        static Action decode(FriendlyByteBuf b) {
            return new Action(b.readVarInt(),b.readUUID(),b.readVarLong(),b.readNullable(FriendlyByteBuf::readUUID),
                    b.readEnum(Kind.class),b.readNullable(FriendlyByteBuf::readUUID),
                    b.readNullable(FriendlyByteBuf::readResourceLocation),b.readEnum(ForgeMaterial.class),b.readVarInt());
        }

        static void receive(Action action, Supplier<NetworkEvent.Context> ctx) {
            var p = ctx.get().getSender();
            if (p != null && p.containerMenu instanceof BenchMenu menu) menu.accept(p, action);
            ctx.get().setPacketHandled(true);
        }
    }

    public record Worker(UUID id, Component name) {
        void encode(FriendlyByteBuf b) { b.writeUUID(id); b.writeComponent(name); }
        static Worker decode(FriendlyByteBuf b) { return new Worker(b.readUUID(),b.readComponent()); }
    }

    public record State(int container, UUID session, @Nullable UUID bound, Component workerName, List<Worker> candidates,
                        Component product, int seconds, int waiting, int ready, String condition,
                        @Nullable UUID readyOrder, @Nullable UUID cancelOrder, Map<ResourceLocation,Integer> reserved, Component feedback) {
        void encode(FriendlyByteBuf b) {
            b.writeVarInt(container);
            b.writeUUID(session);
            b.writeNullable(bound,FriendlyByteBuf::writeUUID);
            b.writeComponent(workerName);
            b.writeCollection(candidates,(buf,entry)->entry.encode(buf));
            b.writeComponent(product);
            b.writeVarInt(seconds);
            b.writeVarInt(waiting);
            b.writeVarInt(ready);
            b.writeUtf(condition);
            b.writeNullable(readyOrder,FriendlyByteBuf::writeUUID);
            b.writeNullable(cancelOrder,FriendlyByteBuf::writeUUID);
            b.writeMap(reserved,FriendlyByteBuf::writeResourceLocation,FriendlyByteBuf::writeVarInt);
            b.writeComponent(feedback);
        }

        static State decode(FriendlyByteBuf b) {
            return new State(b.readVarInt(),b.readUUID(),b.readNullable(FriendlyByteBuf::readUUID),b.readComponent(),
                    b.readList(Worker::decode),b.readComponent(),b.readVarInt(),b.readVarInt(),b.readVarInt(),
                    b.readUtf(),b.readNullable(FriendlyByteBuf::readUUID),b.readNullable(FriendlyByteBuf::readUUID),
                    b.readMap(FriendlyByteBuf::readResourceLocation,FriendlyByteBuf::readVarInt),b.readComponent());
        }

        static void receive(State state, Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->BenchScreen.update(state));
            ctx.get().setPacketHandled(true);
        }
    }
}
