package com.tnc.tnc.warrior.forge;

import java.util.UUID;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.network.chat.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc")
public final class ForgeWeaponData {
    public static final String KEY="TncForgeCraft";
    private ForgeWeaponData() {}
    static void rollEnchantments(ItemStack work, ForgeSession s, net.minecraft.util.RandomSource rng) {
        if (work.getOrCreateTag().contains("QuenchRunes")) return;
        rollFreshQuench(work,s,rng);
    }

    // Called only after a bath has accepted a new complete quench. Replace its previous list in one write.
    static void rollFreshQuench(ItemStack work, ForgeSession s, net.minecraft.util.RandomSource rng) {
        var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(s.weaponId());
        if (item == null) return;
        var blank = item.getDefaultInstance().copy();
        // Keep the original eight outcomes on swords. Ranged weapons and spell tools
        // draw from their own registry-compatible enchantments instead.
        java.util.ArrayList<net.minecraft.world.item.enchantment.Enchantment> pool = new java.util.ArrayList<>();
        if (item instanceof net.minecraft.world.item.SwordItem) {
            pool.addAll(java.util.List.of(Enchantments.SHARPNESS, Enchantments.SMITE,
                    Enchantments.BANE_OF_ARTHROPODS, Enchantments.UNBREAKING, Enchantments.KNOCKBACK,
                    Enchantments.FIRE_ASPECT, Enchantments.MOB_LOOTING, Enchantments.SWEEPING_EDGE));
        } else {
            for (var enchant : net.minecraftforge.registries.ForgeRegistries.ENCHANTMENTS) {
                if (!enchant.isCurse() && enchant.isDiscoverable() && !enchant.isTreasureOnly()
                        && enchant.canApplyAtEnchantingTable(blank)) pool.add(enchant);
            }
        }
        var applied = new java.util.ArrayList<>(net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(blank).keySet());
        pool.removeIf(e -> !e.canEnchant(blank) || applied.stream().anyMatch(existing -> !existing.isCompatibleWith(e)));
        boolean precise = s.quenchScore == 100;
        boolean gold = s.pose == s.pattern.pose() && s.quenchReady(s.quenchTicks);
        int count = precise ? 2 + (rng.nextInt(4) == 0 ? 1 : 0) : 1;
        var marks = new net.minecraft.nbt.ListTag();
        while (marks.size() < count) {
            if (pool.isEmpty()) {
                for (var fallback : ForgeQuenchEnchantment.ALL) {
                    if (applied.stream().allMatch(existing -> existing.isCompatibleWith(fallback))) pool.add(fallback);
                }
                if (pool.isEmpty()) break;
            }
            var e = pool.remove(rng.nextInt(pool.size()));
            applied.add(e);
            int rank = gold ? Math.min(e.getMaxLevel(), 2 + rng.nextInt(precise ? 3 : 2)) : 1;
            marks.add(net.minecraft.world.item.enchantment.EnchantmentHelper.storeEnchantment(
                    net.minecraft.core.registries.BuiltInRegistries.ENCHANTMENT.getKey(e),rank));
            pool.removeIf(other -> !other.isCompatibleWith(e));
        }
        s.enchantCount = marks.size();
        work.getOrCreateTag().put("QuenchRunes",marks);
    }

    public static void finish(ItemStack out, ItemStack billet, ForgeSession s) {
        var data=ForgeJobData.save(s);
        var source=billet.getOrCreateTag();
        data.putUUID("WeaponId",source.hasUUID("WorkId")?source.getUUID("WorkId"):UUID.randomUUID());
        if(source.hasUUID("Maker"))data.putUUID("Maker",source.getUUID("Maker"));
        data.putString("MakerName",source.getString("MakerName"));data.putInt("Quality",s.quality().ordinal());
        data.putBoolean("Named",false);data.putBoolean("DivineRecorded",s.quality()==ForgeQuality.PRIMORDIAL);
        out.getOrCreateTag().put(KEY,data);
        // Keep native enchantments and other default NBT supplied by the item's mod.
        if (source.contains("QuenchRunes")) {
            var runes = source.getList("QuenchRunes",10);
            var marks = out.getEnchantmentTags().copy();
            for (var rune : runes) marks.add(rune.copy());
            if (!marks.isEmpty()) out.getOrCreateTag().put("Enchantments",marks);
        }
        out.setHoverName(Component.literal(s.quality().title+"·").append(out.getHoverName().copy()).withStyle(Style.EMPTY.withColor(s.quality().color)));
    }
    public static ForgeQuality quality(ItemStack s) {
        if(!s.hasTag()||!s.getTag().contains(KEY,10))return null;
        int i=s.getTag().getCompound(KEY).getInt("Quality");
        return i<0||i>=ForgeQuality.values().length?null:ForgeQuality.values()[i];
    }
    public static ForgeMaterial material(ItemStack stack) {
        return quality(stack) == null ? ForgeMaterial.BASE : ForgeMaterial.load(stack.getTag().getCompound(KEY).getString("Material"));
    }
    public static double physicalMultiplier(ItemStack stack) {
        double coverage = ForgeQuality.clamp(stack.getTag().getCompound(KEY).getDouble("S"));
        return (.72 + .28 * coverage / 100) * (1 + material(stack).attack);
    }
    public static double durabilityMultiplier(ItemStack stack) {
        var q = quality(stack);
        if (q != null && stack.getTag().getCompound(KEY).getInt("Version") >= 3)
            return (.75 + .55 * stack.getTag().getCompound(KEY).getDouble("H") / 100) * material(stack).durability;
        return q == null ? 1 : q.durability * material(stack).durability;
    }
    public static boolean needsName(ItemStack s) { return quality(s)==ForgeQuality.PRIMORDIAL&&!s.getTag().getCompound(KEY).getBoolean("Named"); }
    public static boolean name(ServerPlayer p, ItemStack stack, UUID id, String raw) {
        if(!needsName(stack))return false;
        var t=stack.getTag().getCompound(KEY);
        if(!t.hasUUID("WeaponId")||!t.getUUID("WeaponId").equals(id)||!t.hasUUID("Maker")||!t.getUUID("Maker").equals(p.getUUID()))return false;
        String name=raw.strip();
        if(name.codePointCount(0,name.length())<2||name.codePointCount(0,name.length())>16
                ||name.codePoints().anyMatch(c->Character.isISOControl(c)||c==167))return false;
        t.putString("DivineName",name);t.putBoolean("Named",true);
        var title = Component.literal("原初·神铸「").withStyle(Style.EMPTY.withColor(ForgeQuality.PRIMORDIAL.color));
        int[] letters = name.codePoints().toArray();
        for (int i=0; i<letters.length; i++) {
            float fraction = i/(float)(letters.length-1);
            int red = Math.round(255-105*fraction), green = Math.round(204+31*fraction), blue = Math.round(111+139*fraction);
            title.append(Component.literal(new String(Character.toChars(letters[i])))
                    .withStyle(Style.EMPTY.withColor(red<<16 | green<<8 | blue)));
        }
        stack.setHoverName(title.append("」"));
        p.getInventory().setChanged();return true;
    }
    @SubscribeEvent public static void attributes(ItemAttributeModifierEvent e) {
        var q=quality(e.getItemStack());if(q==null||e.getSlotType()!=EquipmentSlot.MAINHAND)return;
        ForgeQuenchEnchantment.apply(e);
        double extra=q.attack+material(e.getItemStack()).attack;var data=e.getItemStack().getTag().getCompound(KEY);
        boolean modern=data.getInt("Version")>=3;
        if(extra==0 && !modern)return;
        var original=java.util.List.copyOf(e.getModifiers().get(Attributes.ATTACK_DAMAGE));
        for(var modifier:original)if(modifier.getOperation()==AttributeModifier.Operation.ADDITION){
            e.removeModifier(Attributes.ATTACK_DAMAGE,modifier);
            e.addModifier(Attributes.ATTACK_DAMAGE,new AttributeModifier(modifier.getId(),modifier.getName(),modern ? modifier.getAmount()*physicalMultiplier(e.getItemStack())+data.getInt("LastBonus") : modifier.getAmount()*(1+extra),modifier.getOperation()));
        }
    }
    private static void spiritHint(ItemTooltipEvent event, ForgeSpirit spirit) {
        event.getToolTip().add(Component.literal(com.tnc.tnc.warrior.SpiritArt.description(spirit))
                .withStyle(net.minecraft.ChatFormatting.GREEN));
        event.getToolTip().add(Component.literal("幻兽命中非玩家目标时触发，自身增益每次召唤限一次")
                .withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    @SubscribeEvent public static void tooltip(ItemTooltipEvent e) {
        var stack=e.getItemStack();
        for (var type:ForgeSpirit.values()) {
            if (stack.is(type.shard) || stack.is(type.pearl)) {
                spiritHint(e,type);
                e.getToolTip().add(Component.literal(stack.is(type.shard) ? "九枚同种碎片铺满工作台，合成一颗幻兽珠"
                        : "赤膛炉 · 铁坯首次达到"+ForgeSession.FULL_RED+"°前持珠右键，每坯限一颗").withStyle(net.minecraft.ChatFormatting.GOLD));
                return;
            }
        }
        var spirit=ForgeSpirit.weapon(stack);
        if (spirit==null && stack.is(WarriorForgeContent.BILLET) && stack.hasTag())
            spirit=ForgeSpirit.read(stack.getTag().getCompound(ForgeJobData.KEY));
        if (spirit!=null) e.getToolTip().add(Component.literal("幻兽 · "+spirit.title+"  /  连招召唤 · 共用冷却 10 秒").withStyle(net.minecraft.ChatFormatting.AQUA));
        if (spirit!=null) spiritHint(e,spirit);
        var q=quality(e.getItemStack());if(q==null)return;
        var t=e.getItemStack().getTag().getCompound(KEY);
        String provenance = t.getBoolean("Commissioned") ? "工坊代工 · " + t.getString("ForgeWorkerName") : "手工锻造 · " + t.getString("MakerName");
        e.getToolTip().add(Component.literal(q.title+"  /  "+provenance).withStyle(Style.EMPTY.withColor(q.color)));
        e.getToolTip().add(Component.literal("锻造材质 · "+material(e.getItemStack()).title).withStyle(net.minecraft.ChatFormatting.GRAY));
        if(t.getInt("Version")>=3) e.getToolTip().add(Component.literal(String.format(java.util.Locale.ROOT,
                "火候 %.0f · 覆盖 %.0f%% · 末锤 +%d · 淬火 %.0f",t.getDouble("H"),t.getDouble("S"),t.getInt("LastBonus"),t.getDouble("Q"))).withStyle(net.minecraft.ChatFormatting.GRAY));
        else e.getToolTip().add(Component.literal(String.format(java.util.Locale.ROOT,"火候%.0f  锻打%.0f  定形%.0f  淬火%.0f  装配%.0f",t.getDouble("H"),t.getDouble("P"),t.getDouble("S"),t.getDouble("Q"),t.getDouble("A"))).withStyle(net.minecraft.ChatFormatting.GRAY));
        if(t.getInt("Version")>=3) {
            if(e.getItemStack().getItem() instanceof net.minecraft.world.item.SwordItem sword) {
                double attack = sword.getDamage()*physicalMultiplier(e.getItemStack());
                e.getToolTip().add(Component.literal(String.format(java.util.Locale.ROOT,
                        "兵器攻击 %.2f + %d（末锤）",attack,t.getInt("LastBonus"))).withStyle(net.minecraft.ChatFormatting.GOLD));
            }
            e.getToolTip().add(Component.literal(String.format(java.util.Locale.ROOT,
                    "工艺 %.1f 分 · 白值塑形 %.1f%% · 耐久上限 %d",
                    .30*t.getDouble("H")+.45*(.8*t.getDouble("S")+.2*t.getDouble("P"))+.25*t.getDouble("Q"),
                    72+.28*t.getDouble("S"),e.getItemStack().getMaxDamage())).withStyle(net.minecraft.ChatFormatting.DARK_AQUA));
        }
        if(needsName(e.getItemStack()))e.getToolTip().add(Component.literal("主手持握，对空右键为神铸兵器命名").withStyle(net.minecraft.ChatFormatting.GOLD));
    }
    @SubscribeEvent public static void nameAgain(PlayerInteractEvent.RightClickItem e) {
        if(e.getEntity() instanceof ServerPlayer p&&e.getHand()==net.minecraft.world.InteractionHand.MAIN_HAND&&needsName(e.getItemStack()))ForgeNamingNetwork.open(p,e.getItemStack());
    }
}
