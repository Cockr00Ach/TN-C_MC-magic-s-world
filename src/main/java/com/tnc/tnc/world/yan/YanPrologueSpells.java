package com.tnc.tnc.world.yan;

import com.tnc.tnc.adventure.ElementWands;
import com.tnc.tnc.magic.MagicStone;
import com.tnc.tnc.magic.MagicStoneData;
import com.tnc.tnc.magic.SpellCatalog;
import com.tnc.tnc.magic.TnSpellMechanics;
import com.tnc.tnc.magic.compat.SpellEngineBridge;
import com.tnc.tnc.network.MagicStoneNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class YanPrologueSpells {
    static final int MAX_MANA = 1000;
    private static final String WAND_MARK = "TncYanPrologueWand";
    static final List<ResourceLocation> SPELLS = List.of(
            "rainfall", "solar_judgment", "lightning_storm", "giant_gale", "earth_god_spear"
    ).stream().map(path -> ResourceLocation.fromNamespaceAndPath("tnc", path)).toList();

    static ItemStack wand() {
        var wand = ElementWands.stack(ElementWands.find("water_wand_5"));
        wand.getOrCreateTag().putBoolean(WAND_MARK, true);
        SpellEngineBridge.writePrologueContainer(wand, SPELLS);
        return wand;
    }

    static ItemStack fusedWand(){
        var wand=ElementWands.stack(ElementWands.find("water_wand_5"));
        wand.setHoverName(Component.literal("傲慢的水龙王 · 五行归墟·寂世崩解之万象噬灭本源"));
        wand.getOrCreateTag().putBoolean(WAND_MARK,true);
        wand.getOrCreateTag().putBoolean("TncYanFused",true);
        SpellEngineBridge.writePrologueContainer(wand,List.of());
        return wand;
    }

    public static boolean isFusedWand(ItemStack stack){
        return isWand(stack)&&stack.getTag().getBoolean("TncYanFused");
    }

    public static boolean isWand(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(WAND_MARK);
    }

    public static boolean blocksCast(ServerPlayer player, ResourceLocation id) {
        if (!YanPrologue.canCast(player) || !isWand(player.getMainHandItem()) || !SPELLS.contains(id)) return true;
        var entry = SpellCatalog.byId(id);
        var stone = MagicStone.getOrNull(player);
        if (entry == null || stone == null) return true;
        if (stone.getMana() >= entry.manaCost()) return false;
        player.displayClientMessage(Component.literal("魔力不足（" + stone.getMana() + " / " + entry.manaCost() + "）"), true);
        return true;
    }

    public static void release(ServerPlayer player, MagicStoneData stone, SpellCatalog.Entry entry) {
        if (blocksCast(player, entry.id()) || !stone.spendMana(entry.manaCost())) return;
        MagicStone.markCast(player);
        YanPrologue.recordSpell(player,SPELLS.indexOf(entry.id()));
        TnSpellMechanics.onSpellCast(player, entry.id(), stone);
        stone.setMana(MAX_MANA);
        MagicStoneNetwork.syncTo(player);

    }

    private YanPrologueSpells() {}
}
