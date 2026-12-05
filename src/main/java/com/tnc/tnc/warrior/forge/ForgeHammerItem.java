package com.tnc.tnc.warrior.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Vanilla held-use packets supply server-measured pressure duration, never client scores. */
public final class ForgeHammerItem extends Item {
    private static final String HOLD = "TncForgeHold";
    public ForgeHammerItem() { super(new Properties().stacksTo(1)); }
    public int strikeBudget() { return this == WarriorForgeContent.FINE_HAMMER ? ForgeSession.FINE_STRIKES : ForgeSession.STANDARD_STRIKES; }
    @Override public void appendHoverText(ItemStack stack, @javax.annotation.Nullable Level level,
            java.util.List<net.minecraft.network.chat.Component> lines, TooltipFlag flags) {
        lines.add(net.minecraft.network.chat.Component.literal("首锤定额 · 每坯 " + strikeBudget() + " 锤")
                .withStyle(net.minecraft.ChatFormatting.GRAY));
    }
    @Override public int getUseDuration(ItemStack stack) { return 72000; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.NONE; }
    @Override public InteractionResult useOn(UseOnContext c) {
        if (!(c.getLevel().getBlockEntity(c.getClickedPos()) instanceof WarriorForgeEntity be)) return InteractionResult.PASS;
        if (c.getHand() != InteractionHand.MAIN_HAND) return InteractionResult.FAIL;
        if(c.getPlayer() instanceof ServerPlayer p && p.isShiftKeyDown()) {
            // Sneaking bypasses block.use in vanilla; keep pose/correction accessible here too.
            be.interact(p,new net.minecraft.world.phys.BlockHitResult(c.getClickLocation(),c.getClickedFace(),c.getClickedPos(),false));
            return InteractionResult.CONSUME;
        }
        if (c.getLevel().isClientSide && c.getPlayer() != null && be.canHoldHammer(c.getPlayer())
                && be.billetHit(c.getClickLocation())
                && (be.kind() != WarriorForgeBlock.Kind.ANVIL || be.session.pattern.zoneAt(
                        WarriorForgeBlock.localX(be.getBlockState(), be.getBlockPos(), c.getClickLocation()), be.session.profileStep()) >= 0)) {
            c.getPlayer().startUsingItem(c.getHand());
        }
        if (c.getPlayer() instanceof ServerPlayer p && be.beginHold(p)) {
            var t = new net.minecraft.nbt.CompoundTag();
            t.putLong("Pos", c.getClickedPos().asLong()); t.putString("Dimension", c.getLevel().dimension().location().toString());
            t.putLong("Started", be.lastHoldStart);
            p.getPersistentData().put(HOLD, t); p.startUsingItem(c.getHand());
        }
        return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }
    @Override public void onUseTick(Level l, LivingEntity entity, ItemStack stack, int remaining) {
        if (!(entity instanceof ServerPlayer p)) return;
        var be = target(p);
        if (be == null || !be.mayUse(p) || !be.watching(p) || !be.canHoldHammer(p)) {
            p.getPersistentData().remove(HOLD); p.stopUsingItem();
        }
    }
    @Override public void releaseUsing(ItemStack stack, Level l, LivingEntity entity, int remaining) {
        if (!(entity instanceof ServerPlayer p)) return;
        var be = target(p); p.getPersistentData().remove(HOLD);
        if (be != null) be.release(p, Math.min(72000, getUseDuration(stack) - remaining));
    }
    private static WarriorForgeEntity target(ServerPlayer p) {
        var t = p.getPersistentData().getCompound(HOLD);
        if (!t.contains("Pos") || !t.getString("Dimension").equals(p.level().dimension().location().toString())) return null;
        var pos = BlockPos.of(t.getLong("Pos"));
        return p.serverLevel().hasChunkAt(pos) && p.serverLevel().getBlockEntity(pos) instanceof WarriorForgeEntity be
                && isHoldingAt(p, be) ? be : null;
    }
    static boolean isHoldingAt(ServerPlayer player, WarriorForgeEntity station) {
        var hold = player.getPersistentData().getCompound(HOLD);
        return hold.contains("Started", 4) && hold.getLong("Started") == station.lastHoldStart
                && hold.getLong("Pos") == station.getBlockPos().asLong()
                && hold.getString("Dimension").equals(player.level().dimension().location().toString());
    }
}
