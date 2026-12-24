package com.tnc.tnc.warrior.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.registries.ForgeRegistries;

public final class BlankBenchBlock extends Block {
    public BlankBenchBlock() {
        super(Properties.of().strength(3.5f).sound(SoundType.METAL));
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                            InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p && allowed(p,pos)) ForgeDesignNetwork.open(p,pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    private static boolean allowed(ServerPlayer p, BlockPos pos) {
        var level = p.serverLevel();
        return p.isAlive() && !p.isSpectator() && p.distanceToSqr(Vec3.atCenterOf(pos)) <= 36
                && level.hasChunkAt(pos) && level.getBlockState(pos).is(WarriorForgeContent.BLANK_BENCH)
                && !com.tnc.tnc.combat.DownedCombat.isDowned(p)
                && (!com.tnc.tnc.home.TownProtection.denied(p,pos) || IslandSmithy.isPublicStation(level,pos));
    }
    public static Item metal(int rank) {
        return switch(rank) {
            case 1,2 -> Items.IRON_INGOT;
            case 3 -> Items.GOLD_INGOT;
            case 4 -> ForgeRegistries.ITEMS.getValue(WarriorForgeContent.id("spirit_iron"));
            case 5 -> ForgeRegistries.ITEMS.getValue(WarriorForgeContent.id("radiant_gold"));
            default -> Items.AIR;
        };
    }
    private static final int[] METALS = {0,4,6,8,12,16};
    public static int metalCount(int rank) { return METALS[rank]; }
    public record Trophy(String id, String boss, String name, int count) {
        public Item item() {
            return ForgeRegistries.ITEMS.getValue(net.minecraft.resources.ResourceLocation.tryParse(id));
        }
    }
    public static java.util.List<Trophy> trophies(int rank) {
        return switch(rank) {
            case 2 -> java.util.List.of(new Trophy("dodosmobs:chimera_claw","骨奇美拉","奇美拉之爪",1));
            case 3 -> java.util.List.of(new Trophy("iceandfire:hydra_fang","九头蛇","九头蛇毒牙",2));
            case 4 -> java.util.List.of(new Trophy("cataclysm:ignitium_ingot","焰魔","腾炎锭",3));
            case 5 -> java.util.List.of(new Trophy("cataclysm:cursium_ingot","咒翼灵骸","咒魂锭",2),
                    new Trophy("cataclysm:essence_of_the_storm","斯库拉","风暴精华",2));
            default -> java.util.List.of();
        };
    }
    public static boolean isBlank(ItemStack held) {
        for (int i=1;i<WarriorForgeContent.CORES.length;i++) if (held.is(WarriorForgeContent.CORES[i])) return true;
        return false;
    }
    public static boolean source(ItemStack stack,int rank) {
        if (rank<2 || stack.isEmpty()) return false;
        var e=ForgeWeaponCatalog.find(ForgeRegistries.ITEMS.getKey(stack.getItem()));
        return e!=null && e.rank()==rank-1;
    }
    private static boolean reserve(Player p,int[] take,Item item,int remaining) {
        if (item==null || item==Items.AIR) return false;
        for (int i=0;i<take.length && remaining>0;i++) {
            var stack=p.getInventory().getItem(i);
            if (!stack.is(item)) continue;
            int used=Math.min(remaining,stack.getCount()-take[i]);
            remaining-=used;
            take[i]+=used;
        }
        return remaining==0;
    }
    // Plan the entire payment before modifying inventory. Only the explicitly selected weapon may be spent.
    public static int[] plan(Player p,int rank,int slot) {
        int[] take=new int[36];
        var inv=p.getInventory();
        if (rank>1) {
            if (slot<0 || slot>=36 || !source(inv.getItem(slot),rank)) return null;
            take[slot]=1;
        }
        if (!reserve(p,take,metal(rank),metalCount(rank))) return null;
        for (var t:trophies(rank)) if (!reserve(p,take,t.item(),t.count())) return null;
        return take;
    }
    static void make(ServerPlayer p,BlockPos pos,ForgeWeaponCatalog.Entry design,int slot,ItemStack expected) {
        if (!allowed(p,pos) || design==null || design.rank()<1 || !ForgeBlueprints.require(p,design)) return;
        int rank=design.rank();
        var inv=p.getInventory();
        var costs=plan(p,rank,slot);
        if (costs==null || (rank>1 && !ItemStack.matches(inv.getItem(slot),expected))) {
            p.displayClientMessage(Component.literal("材料不足或所选武器已变化，请重新选料"),true);
            return;
        }
        if (!p.isCreative()) for (int i=0;i<36;i++) if (costs[i]>0) inv.removeItem(i,costs[i]);
        var result=new ItemStack(WarriorForgeContent.CORES[rank]);
        if (!inv.add(result)) p.drop(result,false);
        WarriorForgeEntity.remember(p,design);
        p.serverLevel().playSound(null,pos,SoundEvents.ANVIL_USE,SoundSource.BLOCKS,.65f,1.2f);
        p.displayClientMessage(Component.literal("已制成"+rank+"级武器胚 · 下一步到赤膛炉"),true);
    }
}
