package com.tnc.tnc.magic.domain;

import com.tnc.tnc.combat.DownedCombat;
import com.tnc.tnc.dungeon.mirror.MirrorSilence;
import com.tnc.tnc.dungeon.mirror.MirrorSpellHand;
import com.tnc.tnc.dungeon.mirror.MirrorSpells;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.StaticCharge;
import com.tnc.tnc.magic.TNEffects;
import com.tnc.tnc.magic.fire.FireHeat;
import com.tnc.tnc.magic.water.WaterSpellRules;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The existing seven timed effects are the single source of truth, including dispels and restored saves. */
@Mod.EventBusSubscriber(modid = "tnc")
public final class DomainService {
    private static final Map<UUID, Cast> ACTIVE = new HashMap<>();
    private static final String SPENT = "TncLightDomainSpent";
    private DomainService() {}

    public static boolean cast(ServerPlayer player, ResourceLocation id) {
        if (!DomainSpells.isDomain(id) || !available(player)) return false;
        var domain = DomainSpells.byPath(id.getPath());
        for (DomainSpells.Domain other : DomainSpells.domains()) {
            if (other == domain) continue;
            MobEffect stale = TNEffects.domainEffect(other.element());
            if (player.hasEffect(stale)) player.removeEffect(stale);
        }
        player.addEffect(new MobEffectInstance(TNEffects.domainEffect(domain.element()),
                DomainSpells.DURATION, 0, false, false, true));
        forget(player.getUUID());
        player.getPersistentData().remove(SPENT);
        tickDomain(player);
        player.serverLevel().playSound(null, player.blockPosition(), castSound(domain),
                SoundSource.PLAYERS, .55F, castPitch(domain));
        return true;
    }

    private static boolean available(ServerPlayer player) {
        return !player.isRemoved() && player.isAlive() && !player.isSpectator()
                && !DownedCombat.isDowned(player) && !MirrorSilence.active(player);
    }

    @SubscribeEvent public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) tickDomain(player);
    }

    public static void tickDomain(ServerPlayer player) {
        var domain = DomainSpells.active(player);
        UUID id = player.getUUID();
        if (domain == null || !available(player)) {
            forget(id);
            if (domain == null) player.getPersistentData().remove(SPENT);
            return;
        }
        var cast = ACTIVE.get(id);
        if (cast == null || cast.owner != player || cast.domain != domain || cast.level != player.level()) {
            forget(id);
            cast = new Cast(player, domain);
            ACTIVE.put(id, cast);
        }
        cast.tick();
    }

    private static boolean inside(ServerPlayer owner, LivingEntity target) {
        return target.level() == owner.level() && target.isAlive() && !target.isSpectator() && !target.isRemoved()
                && DomainSpells.contains(target.getX()-owner.getX(), target.getY()-owner.getY(), target.getZ()-owner.getZ());
    }

    // Co-op worlds usually don't create scoreboard teams. Explicit opposing teams never share buffs.
    private static boolean friendly(ServerPlayer owner, LivingEntity target) {
        return owner == target || !(owner instanceof MirrorSpellHand) && target instanceof Player ally
                && (owner.isAlliedTo(ally) || owner.getTeam() == null && ally.getTeam() == null);
    }

    private static boolean enemy(ServerPlayer owner, LivingEntity target) {
        if (owner instanceof MirrorSpellHand) return MirrorSpells.enemy(owner, target);
        return WaterSpellRules.enemy(owner, target)
                || target instanceof Mob mob && mob.getTarget() instanceof Player victim && friendly(owner, victim)
                && !owner.isAlliedTo(target) && !(target instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isTame());
    }

    private static final class Cast {
        final ServerPlayer owner;
        final ServerLevel level;
        final DomainSpells.Domain domain;
        DomainField field;
        long nextRefresh, nextPulse;
        boolean dirty;

        Cast(ServerPlayer owner, DomainSpells.Domain domain) {
            this.owner = owner;
            this.level = owner.serverLevel();
            this.domain = domain;
        }

        void tick() {
            long now = level.getGameTime();
            if (field == null || field.isRemoved()) {
                field = DomainField.open(owner, domain);
                dirty = true;
            }
            if (field != null) field.follow(owner);
            if (now < nextRefresh && !dirty) return;
            dirty = false;
            nextRefresh = now + DomainSpells.REFRESH;
            Element element = domain.element();
            boolean pulse = now >= nextPulse;
            if (pulse) nextPulse = now + switch (element) {
                case FIRE -> DomainSpells.FIRE_INTERVAL;
                case LIGHTNING -> DomainSpells.CHARGE_INTERVAL;
                default -> 20;
            };

            var area = owner.getBoundingBox().inflate(DomainSpells.RADIUS, DomainSpells.HEIGHT, DomainSpells.RADIUS);
            var targets = level.getEntitiesOfClass(LivingEntity.class, area, target -> inside(owner, target));
            if (!targets.contains(owner)) targets.add(owner); // mirror spell hand
            int teammates = 0;
            if (element == Element.EARTH)
                for (var target : targets) if (target != owner && friendly(owner, target)) teammates++;

            int[] marks = new int[Math.min(64, targets.size()) * 2];
            int count = 0;
            for (var target : targets) {
                int flag = 0;
                if (friendly(owner, target)) {
                    flag = aid((Player) target, teammates, pulse);
                } else if (enemy(owner, target) || element == Element.DARK && target instanceof Player) {
                    flag = afflict(target, pulse);
                }
                if (flag != 0 && count < marks.length) {
                    marks[count++] = target.getId();
                    marks[count++] = flag;
                }
            }
            if (field != null) field.update(Arrays.copyOf(marks, count));
        }

        int aid(Player ally, int teammates, boolean pulse) {
            switch (domain.element()) {
                case WATER -> buff(ally, MobEffects.MOVEMENT_SPEED, 0);
                case WIND -> {
                    buff(ally, MobEffects.MOVEMENT_SPEED, 0);
                    buff(ally, MobEffects.JUMP, 1);
                    buff(ally, MobEffects.SLOW_FALLING, 0);
                }
                case EARTH -> {
                    if (pulse) ally.setAbsorptionAmount(DomainSpells.renewShield(ally.getAbsorptionAmount(),
                            ally == owner ? teammates : 0));
                    return ally.getAbsorptionAmount() > 0 ? DomainField.ALLY | DomainField.SHIELD : 0;
                }
                case LIGHT -> {
                    if ((remaining(ally) & DomainField.CLEANSE) != 0) {
                        var harmful = ally.getActiveEffects().stream()
                                .filter(e -> e.getEffect().getCategory() == MobEffectCategory.HARMFUL)
                                .map(MobEffectInstance::getEffect).findFirst().orElse(null);
                        if (harmful != null && ally.removeEffect(harmful)) consume(ally, DomainField.CLEANSE);
                    }
                    return remaining(ally) | DomainField.ALLY;
                }
                case DARK -> {
                    if (ally == owner) return 0;
                    blind(ally);
                    return DomainField.ENEMY;
                }
                default -> { return 0; }
            }
            return DomainField.ALLY;
        }

        int afflict(LivingEntity target, boolean pulse) {
            switch (domain.element()) {
                case FIRE -> {
                    if (pulse) {
                        FireHeat.add(target, owner, DomainSpells.HEAT);
                        target.setSecondsOnFire(1);
                        target.hurt(new com.tnc.tnc.equipment.ElementalAccessoryRules.Typed(owner.damageSources().indirectMagic(owner, owner),com.tnc.tnc.magic.Element.FIRE), 1);
                    }
                }
                case LIGHTNING -> {
                    if (pulse) target.addEffect(new MobEffectInstance(StaticCharge.effect(), 120, 0, false, false, true));
                    if (!target.hasEffect(StaticCharge.effect())) return 0;
                }
                case WATER -> buff(target, MobEffects.MOVEMENT_SLOWDOWN, 1);
                case DARK -> blind(target);
                default -> { return 0; }
            }
            return DomainField.ENEMY;
        }

        int remaining(Player ally) {
            return (DomainField.SHIELD | DomainField.CLEANSE)
                    & ~owner.getPersistentData().getCompound(SPENT).getInt(ally.getStringUUID());
        }

        void consume(Player ally, int flag) {
            CompoundTag used = owner.getPersistentData().getCompound(SPENT);
            String key = ally.getStringUUID();
            used.putInt(key, used.getInt(key) | flag);
            owner.getPersistentData().put(SPENT, used);
            dirty = true;
            level.sendParticles(ParticleTypes.END_ROD, ally.getX(), ally.getY(0.55), ally.getZ(), 7, .26, .4, .26, .025);
            level.playSound(null, ally.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, .4F, 1.6F);
        }
    }

    private static void buff(LivingEntity target, MobEffect effect, int amplifier) {
        target.addEffect(new MobEffectInstance(effect, DomainSpells.BUFF_TICKS, amplifier, true, false, true));
    }

    private static void blind(LivingEntity target) {
        buff(target, MobEffects.BLINDNESS, 0);
        // Vanilla blindness only affects a player's view. Break a blinded mob's distant lock too.
        if (target instanceof Mob mob && mob.getTarget() != null && mob.distanceToSqr(mob.getTarget()) > 9)
            mob.setTarget(null);
    }

    private static boolean protect(ServerPlayer ally, int flag) {
        for (Cast cast : ACTIVE.values()) {
            if (cast.domain.element() == Element.LIGHT && available(cast.owner)
                    && DomainSpells.active(cast.owner) == cast.domain && inside(cast.owner, ally)
                    && friendly(cast.owner, ally) && (cast.remaining(ally) & flag) != 0) {
                cast.consume(ally, flag);
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDebuff(MobEffectEvent.Applicable event) {
        if (event.getResult() == Event.Result.DEFAULT && event.getEntity() instanceof ServerPlayer player
                && event.getEffectInstance().getEffect().getCategory() == MobEffectCategory.HARMFUL
                && protect(player, DomainField.CLEANSE)) event.setResult(Event.Result.DENY);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent event) {
        if (event.getAmount() <= 0 || event.getEntity().level().isClientSide) return;
        if (event.getEntity() instanceof ServerPlayer ally && protect(ally, DomainField.SHIELD)) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getSource().getDirectEntity() instanceof ServerPlayer player)
                || !event.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)) return;
        var domain = DomainSpells.active(player);
        if (domain == null || !available(player)) return;
        event.setAmount(event.getAmount() + Math.min(DomainSpells.MELEE_BONUS_CAP,
                event.getAmount() * DomainSpells.MELEE_BONUS));
        meleeFx(player.serverLevel(), domain.element(), event.getEntity());
    }

    /** 战士附伤的命中特效（跟着元素走；刀光颜色在客户端由 {@code WarriorTrail} 换 ✓）。 */
    private static void meleeFx(ServerLevel level, Element element, LivingEntity victim) {
        double x = victim.getX();
        double y = victim.getY() + 1.0D;
        double z = victim.getZ();
        switch (element) {
            case LIGHTNING -> level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 10,
                    0.35D, 0.45D, 0.35D, 0.25D);
            case DARK -> {
                level.sendParticles(ParticleTypes.SCULK_SOUL, x, y, z, 8, 0.3D, 0.4D, 0.3D, 0.02D);
                level.sendParticles(ParticleTypes.SMOKE, x, y - 0.1D, z, 6, 0.25D, 0.3D, 0.25D, 0.01D);
            }
            case FIRE -> {
                level.sendParticles(ParticleTypes.FLAME, x, y, z, 10, 0.3D, 0.4D, 0.3D, 0.03D);
                level.sendParticles(ParticleTypes.LAVA, x, y, z, 2, 0.2D, 0.2D, 0.2D, 0.0D);
            }
            case WIND -> level.sendParticles(ParticleTypes.SWEEP_ATTACK, x, y, z, 2,
                    0.3D, 0.2D, 0.3D, 0.0D);
            case WATER -> level.sendParticles(ParticleTypes.SPLASH, x, y, z, 12,
                    0.35D, 0.4D, 0.35D, 0.08D);
            case EARTH -> level.sendParticles(ParticleTypes.CRIT, x, y, z, 10,
                    0.3D, 0.4D, 0.3D, 0.06D);
            case LIGHT -> level.sendParticles(ParticleTypes.END_ROD, x, y, z, 10,
                    0.3D, 0.5D, 0.3D, 0.03D);
            default -> {
            }
        }
    }

    /** 开领域的音效 ✓。 */
    private static net.minecraft.sounds.SoundEvent castSound(DomainSpells.Domain domain) {
        return switch (domain.element()) {
            case LIGHTNING -> SoundEvents.LIGHTNING_BOLT_THUNDER;
            case DARK -> SoundEvents.SOUL_ESCAPE;
            case FIRE -> SoundEvents.FIRECHARGE_USE;
            case WIND -> SoundEvents.PHANTOM_FLAP;
            case WATER -> SoundEvents.GENERIC_SPLASH;
            case EARTH -> SoundEvents.STONE_BREAK;
            case LIGHT -> SoundEvents.AMETHYST_BLOCK_CHIME;
        };
    }

    private static float castPitch(DomainSpells.Domain domain) {
        return switch (domain.element()) {
            case DARK -> 0.6F;
            case LIGHTNING -> 1.5F;
            case FIRE -> 1.1F;
            case WIND -> 1.3F;
            case WATER -> 0.7F;
            case EARTH -> 0.6F;
            case LIGHT -> 1.3F;
        };
    }

    public static void cancelPending(UUID owner) { forget(owner); }

    public static void forget(UUID owner) {
        var cast = ACTIVE.remove(owner);
        if (cast != null && cast.field != null) cast.field.discard();
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) forget(p.getUUID());
    }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) forget(p.getUUID());
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e) { ACTIVE.clear(); }
}
