package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.forge.ForgeSpirit;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Per-summon state shared by direct arrow hits and the swept flight. */
public final class SpiritArt {
    private final ForgeSpirit spirit;
    private boolean triggered;

    SpiritArt(ForgeSpirit spirit) {
        this.spirit=spirit;
    }

    public static String description(ForgeSpirit spirit) {
        return switch (spirit) {
            case DRAGON -> "龙威 · 敌人虚弱 4 秒";
            case CRANE -> "踏云 · 自身速度 II 3 秒";
            case TORTOISE -> "玄甲 · 自身抗性提升 4 秒";
            case FALCON -> "鹰眼 · 敌人发光 8 秒";
            case MANTIS -> "截足 · 敌人缓慢 III 2 秒";
            case TIGER -> "虎啸 · 自身力量 3 秒";
            case FOX -> "匿影 · 自身隐身 3 秒";
            case STAG -> "回春 · 自身恢复 2 点生命";
            case PHOENIX -> "焚羽 · 点燃敌人 3 秒";
            case LUNA -> "月缚 · 敌人虚弱 II、缓慢 I 各 2 秒";
        };
    }

    // Snapshot the pearl at launch. Changing weapons in flight cannot change the art.
    static SpiritArt capture(ServerPlayer owner, WarriorLineMotifs.Motif kind) {
        var pearl=ForgeSpirit.weapon(owner.getMainHandItem());
        return pearl!=null && pearl.motif==kind ? new SpiritArt(pearl) : null;
    }

    boolean activate(boolean playerTarget) {
        if (playerTarget) return false;
        boolean self=switch (spirit) {
            case CRANE, TORTOISE, TIGER, FOX, STAG -> true;
            default -> false;
        };
        if (self && triggered) return false;
        triggered=true;
        return true;
    }

    void hit(ServerPlayer owner, LivingEntity target) {
        if (!owner.isAlive() || owner.isSpectator() || owner.level()!=target.level()) return;
        boolean first=!triggered;
        if (!activate(target instanceof Player)) return;
        LivingEntity recipient=switch (spirit) {
            case CRANE, TORTOISE, TIGER, FOX, STAG -> owner;
            default -> target;
        };
        switch (spirit) {
            case DRAGON -> effect(target,MobEffects.WEAKNESS,4,0);
            case CRANE -> effect(owner,MobEffects.MOVEMENT_SPEED,3,1);
            case TORTOISE -> effect(owner,MobEffects.DAMAGE_RESISTANCE,4,0);
            case FALCON -> effect(target,MobEffects.GLOWING,8,0);
            case MANTIS -> effect(target,MobEffects.MOVEMENT_SLOWDOWN,2,2);
            case TIGER -> effect(owner,MobEffects.DAMAGE_BOOST,3,0);
            case FOX -> effect(owner,MobEffects.INVISIBILITY,3,0);
            case STAG -> owner.heal(2f);
            case PHOENIX -> target.setSecondsOnFire(3);
            case LUNA -> {
                effect(target,MobEffects.WEAKNESS,2,1);
                effect(target,MobEffects.MOVEMENT_SLOWDOWN,2,0);
            }
        }
        if (first) owner.displayClientMessage(Component.literal(spirit.title+" · "+description(spirit))
                .withStyle(net.minecraft.ChatFormatting.AQUA),true);
        var particle=switch (spirit) {
            case DRAGON -> ParticleTypes.DRAGON_BREATH;
            case CRANE -> ParticleTypes.CLOUD;
            case TORTOISE -> ParticleTypes.ENCHANTED_HIT;
            case FALCON -> ParticleTypes.END_ROD;
            case MANTIS -> ParticleTypes.CRIT;
            case TIGER -> ParticleTypes.ANGRY_VILLAGER;
            case FOX -> ParticleTypes.WITCH;
            case STAG -> ParticleTypes.HAPPY_VILLAGER;
            case PHOENIX -> ParticleTypes.FLAME;
            case LUNA -> ParticleTypes.GLOW;
        };
        owner.serverLevel().sendParticles(particle,recipient.getX(),recipient.getY()+recipient.getBbHeight()*.62,
                recipient.getZ(),7,.28,.22,.28,.024);
    }

    private static void effect(LivingEntity entity,MobEffect type,int seconds,int level) {
        entity.addEffect(new MobEffectInstance(type,seconds*20,level,false,false,true));
    }
}
