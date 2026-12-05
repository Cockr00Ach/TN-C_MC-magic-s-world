package com.tnc.tnc.warrior.forge;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

@Mod.EventBusSubscriber(modid = "tnc", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ForgeQuenchEnchantment extends Enchantment {
    static final List<ForgeQuenchEnchantment> ALL = List.of(
            new ForgeQuenchEnchantment("forge_lightfoot", Attributes.MOVEMENT_SPEED, .01, AttributeModifier.Operation.MULTIPLY_TOTAL),
            new ForgeQuenchEnchantment("forge_steady_grip", Attributes.KNOCKBACK_RESISTANCE, .02, AttributeModifier.Operation.ADDITION),
            new ForgeQuenchEnchantment("forge_handguard", Attributes.ARMOR, .5, AttributeModifier.Operation.ADDITION));

    private final String path;
    private final UUID modifierId;
    private final Attribute attribute;
    private final double perLevel;
    private final AttributeModifier.Operation operation;

    private ForgeQuenchEnchantment(String path, Attribute attribute, double perLevel, AttributeModifier.Operation operation) {
        super(Rarity.RARE, EnchantmentCategory.WEAPON, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
        this.path = path;
        this.modifierId = UUID.nameUUIDFromBytes(("tnc:" + path).getBytes(StandardCharsets.UTF_8));
        this.attribute = attribute;
        this.perLevel = perLevel;
        this.operation = operation;
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ENCHANTMENT, registry -> {
            for (var enchant : ALL) registry.register(WarriorForgeContent.id(enchant.path), enchant);
        });
    }

    static void apply(ItemAttributeModifierEvent event) {
        for (var enchant : ALL) {
            int rank = EnchantmentHelper.getTagEnchantmentLevel(enchant, event.getItemStack());
            if (rank > 0) event.addModifier(enchant.attribute, new AttributeModifier(enchant.modifierId, enchant.path,
                    Math.min(rank, enchant.getMaxLevel()) * enchant.perLevel, enchant.operation));
        }
    }

    @Override public int getMaxLevel() { return 4; }
    @Override public boolean isTreasureOnly() { return true; }
    @Override public boolean isTradeable() { return false; }
    @Override public boolean isDiscoverable() { return false; }
    @Override public boolean isAllowedOnBooks() { return false; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack) { return false; }
    @Override public boolean canEnchant(ItemStack stack) { return ForgeWeaponData.quality(stack) != null; }
}
