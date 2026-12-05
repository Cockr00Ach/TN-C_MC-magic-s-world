package com.tnc.tnc.warrior.forge;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

/** One visual receipt per successful server-side operation. No client-side reroll. */
public record ForgeResultBurst(BlockPos pos, Kind kind, int smithId, List<Component> lines) {
    public enum Kind { STRIKE, CROWNED_STRIKE, QUENCH, QUALITY, DIVINE, HEAT, HAMMER }

    static void register() {
        ForgeNamingNetwork.CHANNEL.messageBuilder(ForgeResultBurst.class,5,NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ForgeResultBurst::write).decoder(ForgeResultBurst::read)
                .consumerMainThread(ForgeResultBurst::receive).add();
    }

    private static Component label(String value, int color) {
        return Component.literal(value).withStyle(Style.EMPTY.withBold(true).withColor(color));
    }

    static void heat(ServerPlayer smith, BlockPos pos, double points) {
        send(smith.serverLevel(), pos, Kind.HEAT, smith.getId(),
                List.of(label("火候 " + Math.round(points) + " 分", points >= 90 ? 0xffcf56 : 0xfff3d9)));
    }

    static void hammer(ServerPlayer smith, BlockPos pos, ForgeSession job, double gain) {
        Component points = label(String.format(java.util.Locale.ROOT, "锤工 +%.1f", gain), gain >= 9 ? 0xffcf56 : 0xfff3d9);
        if (job.strokes < job.limit()) {
            send(smith.serverLevel(),pos,Kind.HAMMER,smith.getId(),List.of(points));
            return;
        }
        boolean max = job.lastBonus == job.bonusCap();
        int color = job.lastBonus >= 3 ? 0xffcc50 : 0xfffaf1;
        send(smith.serverLevel(),pos,max ? Kind.CROWNED_STRIKE : Kind.STRIKE,smith.getId(),
                List.of(label("末锤 +" + job.lastBonus + " 攻击", color), points));
    }

    static void quench(ServerLevel level, BlockPos pos, ItemStack work) {
        var lines = new ArrayList<Component>();
        for (var mark : work.getOrCreateTag().getList("QuenchRunes",10)) {
            var tag = (net.minecraft.nbt.CompoundTag)mark;
            var id = EnchantmentHelper.getEnchantmentId(tag);
            var enchantment = id == null ? null : ForgeRegistries.ENCHANTMENTS.getValue(id);
            if (enchantment != null) lines.add(enchantment.getFullname(tag.getInt("lvl")).copy()
                    .setStyle(Style.EMPTY.withBold(true).withColor(0x9fe8ff)));
        }
        if (!lines.isEmpty()) send(level,pos,Kind.QUENCH,-1,lines);
    }

    static void assemble(ServerLevel level, BlockPos pos, ForgeSession job) {
        var quality = job.quality();
        send(level,pos,quality == ForgeQuality.PRIMORDIAL ? Kind.DIVINE : Kind.QUALITY,-1,
                List.of(Component.literal(quality.title).withStyle(Style.EMPTY.withBold(true).withColor(quality.color)),
                        Component.literal(Math.round(job.score()) + " 分").withStyle(Style.EMPTY.withColor(0xffe9c7))));
    }

    private static void send(ServerLevel level, BlockPos pos, Kind kind, int smithId, List<Component> lines) {
        ForgeNamingNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,24,level.dimension())),new ForgeResultBurst(pos,kind,smithId,lines));
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeEnum(kind);
        buf.writeVarInt(smithId);
        buf.writeCollection(lines,FriendlyByteBuf::writeComponent);
    }

    private static ForgeResultBurst read(FriendlyByteBuf buf) {
        return new ForgeResultBurst(buf.readBlockPos(),buf.readEnum(Kind.class),buf.readVarInt(),buf.readList(FriendlyByteBuf::readComponent));
    }

    private static void receive(ForgeResultBurst msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,() -> () ->
                com.tnc.tnc.warrior.forge.client.ForgeResultBurstRenderer.show(msg));
        ctx.get().setPacketHandled(true);
    }
}
