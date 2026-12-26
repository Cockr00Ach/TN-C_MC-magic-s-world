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
        channel.messageBuilder(Library.class,7,NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Library::encode).decoder(Library::decode).consumerMainThread(Library::handle).add();
        channel.messageBuilder(Buy.class,8,NetworkDirection.PLAY_TO_SERVER)
                .encoder(Buy::encode).decoder(Buy::decode).consumerMainThread(Buy::handle).add();
        channel.messageBuilder(Make.class, 6, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Make::encode).decoder(Make::decode).consumerMainThread(Make::handle).add();
        channel.messageBuilder(Open.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Open::encode).decoder(Open::decode).consumerMainThread(Open::handle).add();
        channel.messageBuilder(Select.class, 3, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Select::encode).decoder(Select::decode).consumerMainThread(Select::handle).add();
        channel.messageBuilder(Preferences.class, 4, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Preferences::encode).decoder(Preferences::decode).consumerMainThread(Preferences::handle).add();
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onLogin(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncPreferences(player);
            ForgeBlueprints.sync(player,-1);
        }
    }

    public static void syncPreferences(ServerPlayer player) {
        ForgeNamingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new Preferences(WarriorForgeEntity.getCommissionDesign(player), WarriorForgeEntity.getCommissionMaterial(player)));
    }

    public record Library(java.util.List<ResourceLocation> learned,int seller,long balance) {
        void encode(FriendlyByteBuf b){
            b.writeCollection(learned,FriendlyByteBuf::writeResourceLocation);
            b.writeInt(seller);b.writeLong(balance);
        }
        static Library decode(FriendlyByteBuf b){
            return new Library(b.readList(FriendlyByteBuf::readResourceLocation),b.readInt(),b.readLong());
        }
        static void handle(Library msg,Supplier<NetworkEvent.Context> ctx){
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.tnc.tnc.warrior.forge.client.ForgeDesignScreen.library(msg));
            ctx.get().setPacketHandled(true);
        }
    }
    public record Buy(int seller,ResourceLocation design) {
        void encode(FriendlyByteBuf b){b.writeInt(seller);b.writeResourceLocation(design);}
        static Buy decode(FriendlyByteBuf b){return new Buy(b.readInt(),b.readResourceLocation());}
        static void handle(Buy msg,Supplier<NetworkEvent.Context> ctx){
            var p=ctx.get().getSender();
            if(p!=null)ForgeBlueprints.buy(p,msg.seller,msg.design);
            ctx.get().setPacketHandled(true);
        }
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
        open(player,hearth.getBlockPos());
    }
    static void open(ServerPlayer player,BlockPos pos) {
        ForgeNamingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new Open(pos, WarriorForgeEntity.getCommissionDesign(player)));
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

    public record Make(BlockPos pos, ResourceLocation design, int slot, net.minecraft.world.item.ItemStack source) {
        void encode(FriendlyByteBuf b) {
            b.writeBlockPos(pos); b.writeResourceLocation(design); b.writeInt(slot); b.writeItemStack(source,false);
        }
        static Make decode(FriendlyByteBuf b) {
            return new Make(b.readBlockPos(),b.readResourceLocation(),b.readInt(),b.readItem());
        }
        static void handle(Make msg,Supplier<NetworkEvent.Context> ctx) {
            var p=ctx.get().getSender();
            if (p!=null) BlankBenchBlock.make(p,msg.pos,ForgeWeaponCatalog.find(msg.design),msg.slot,msg.source);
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
                var entry=ForgeWeaponCatalog.find(msg.design);
                if (entry!=null && hearth.mayUse(player) && hearth.work.isEmpty() && ForgeBlueprints.require(player,entry)) {
                    if (hearth.kind()!=WarriorForgeBlock.Kind.HEARTH) WarriorForgeEntity.remember(player,entry);
                    else if (hearth.selectDesign(player,msg.design) && !player.getMainHandItem().isEmpty()
                            && !player.isShiftKeyDown() && (WarriorForgeEntity.isSpiritIron(player.getMainHandItem())
                            || player.getMainHandItem().is(net.minecraft.world.item.Items.IRON_INGOT)
                            || BlankBenchBlock.isBlank(player.getMainHandItem())))
                        hearth.interact(player,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(msg.pos),
                                net.minecraft.core.Direction.UP,msg.pos,false));
                }
            }
            ctx.get().setPacketHandled(true);
        }
    }
}
