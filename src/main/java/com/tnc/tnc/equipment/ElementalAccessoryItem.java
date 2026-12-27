package com.tnc.tnc.equipment;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;

/** Plain item deliberately kept free of a hard Accessories API dependency. */
public final class ElementalAccessoryItem extends Item {
    public final ElementalAccessoryContent.Definition definition;
    public ElementalAccessoryItem(ElementalAccessoryContent.Definition definition) {
        super(new Properties().stacksTo(1).rarity(definition.adventure() || definition.tier() >= 4 ? Rarity.EPIC : definition.tier() >= 2 ? Rarity.RARE : Rarity.UNCOMMON));
        this.definition = definition;
    }
    @Override public Component getName(ItemStack stack) { return Component.literal(definition.name()); }
    @Override public boolean isFoil(ItemStack stack) { return definition.tier() == 5 || definition.adventure(); }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        var d=definition;
        var title=d.adventure()?"奇遇 · "+d.fate().cn:"T"+d.tier()+" · "+ElementalAccessoryContent.epithet(d.element());
        lines.add(Component.literal(title+"  /  "+d.slot().cn()).withStyle(s->s.withColor(d.colour())));
        for(String line:d.detail().split(" · "))lines.add(Component.literal(line).withStyle(
            line.contains(" -")?net.minecraft.ChatFormatting.RED:net.minecraft.ChatFormatting.AQUA));
        if(d.fate()==ElementalAccessoryContent.Fate.GAMBIT)
            lines.add(Component.literal("生命不高于一半时，本件的伤害加成翻倍").withStyle(net.minecraft.ChatFormatting.GOLD));
        if(d.adventure())lines.add(Component.literal(d.lore()).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        lines.add(Component.literal(d.adventure()?"奇遇 · 首领与探索宝箱限定":"工作台合成 · 同系首领掉落").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
