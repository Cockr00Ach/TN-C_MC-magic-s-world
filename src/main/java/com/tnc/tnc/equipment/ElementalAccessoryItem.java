package com.tnc.tnc.equipment;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.List;

/** Plain item deliberately kept free of a hard Accessories API dependency. */
public final class ElementalAccessoryItem extends Item {
    public final ElementalAccessoryContent.Definition definition;
    public ElementalAccessoryItem(ElementalAccessoryContent.Definition definition) {
        super(new Properties().stacksTo(1).rarity(definition.tier() >= 4 ? Rarity.EPIC : definition.tier() >= 2 ? Rarity.RARE : Rarity.UNCOMMON));
        this.definition = definition;
    }
    @Override public Component getName(ItemStack stack) { return Component.literal(definition.name()); }
    @Override public boolean isFoil(ItemStack stack) { return definition.tier() == 5; }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal(definition.slot().cn() + " · " + ElementalAccessoryContent.Slot.values()[definition.slot().ordinal()].key()));
        lines.add(Component.literal(definition.detail()));
        lines.add(Component.literal("可在铸器台用材料合成 · 仅占用对应 Accessories 槽位"));
        if (definition.tier() == 5) lines.add(Component.literal("神级效果：穿透、免疫与韧性不会因旧元素强度系统改变"));
    }
}
