package com.tnc.tnc.warrior;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A boss-only weapon with a clearly readable blessing or curse. */
public final class BossRelicWeaponItem extends SwordItem {
    private final BossRelicWeapons.Profile profile;

    public BossRelicWeaponItem(BossRelicWeapons.Profile profile) {
        super(profile.tier(), profile.damage(), profile.speed(), new Properties().durability(profile.durability()));
        this.profile = profile;
    }

    public BossRelicWeapons.Profile profile() {
        return profile;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        if (attacker.level().isClientSide()) return result;
        if (profile.cursed()) {
            if (attacker.getRandom().nextFloat() < .22F) {
                attacker.hurt(attacker.damageSources().magic(), 1.5F);
                attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 35, 0, true, false));
            }
        } else if (attacker.getRandom().nextFloat() < .16F) {
            attacker.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 35, 0, true, false));
        }
        return result;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!profile.cursed() || level.isClientSide() || !isSelected || !(entity instanceof LivingEntity living)) return;
        if (level.getGameTime() % 40L == 0L) {
            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25, 0, true, false));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("首领遗物 · 仅首领掉落").withStyle(profile.cursed() ? ChatFormatting.DARK_RED : ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal((profile.cursed() ? "诅咒 · " : "祝福 · ") + profile.trait())
                .withStyle(profile.cursed() ? ChatFormatting.RED : ChatFormatting.AQUA));
        tooltip.add(Component.literal("掉落首领 · " + profile.bossName()).withStyle(ChatFormatting.GRAY));
    }
}
