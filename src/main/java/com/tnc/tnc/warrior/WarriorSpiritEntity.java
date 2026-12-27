package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;
import static com.tnc.tnc.warrior.WarriorSpiritFlight.*;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;

/** A short-lived server-owned combo flight. Render the tracked position, never the owner's animation clock. */
public final class WarriorSpiritEntity extends Entity {
    private static final EntityDataAccessor<Float> SPIRIT_SIZE=SynchedEntityData.defineId(WarriorSpiritEntity.class,EntityDataSerializers.FLOAT);
    public float spiritSize() { return entityData.get(SPIRIT_SIZE); }
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(
            WarriorSpiritEntity.class, EntityDataSerializers.INT);
    private final Set<Integer> struck = new HashSet<>();
    private ServerPlayer owner;
    private WarriorSkill skill;
    private Vec3 launch, aim;
    private float damage;
    private SpiritArt art;

    public WarriorSpiritEntity(EntityType<? extends WarriorSpiritEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    private static CompoundTag cooldownData(ServerPlayer player) {
        var root = player.getPersistentData();
        String key = net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG;
        if (!root.contains(key)) root.put(key, new CompoundTag());
        return root.getCompound(key);
    }

    static void started(ServerPlayer player) {
        WarriorSpiritFlight.started(cooldownData(player), WarriorComboService.gameTime(player));
        if (com.tnc.tnc.warrior.forge.ForgeSpirit.weapon(player.getMainHandItem()) != null)
            com.tnc.tnc.warrior.forge.ForgeQuest.SUMMON.award(player);
    }

    static Motif select(ServerPlayer player, WarriorSkill skill) {
        if (!ready(cooldownData(player), WarriorComboService.gameTime(player))) return null;
        var id = ForgeRegistries.ITEMS.getKey(player.getMainHandItem().getItem());
        if (id == null || skill.slot() == 1) return null;
        var base=WarriorLineMotifs.select(id.toString(), skill.family(), skill.animation(), false);
        var inlay=com.tnc.tnc.warrior.forge.ForgeSpirit.weapon(player.getMainHandItem());
        return base!=null && inlay!=null ? inlay.motif : base;
    }

    static float sizeFor(ServerPlayer player) {
        return WarriorLineMotifs.flightScale(TemperingData.get(player.server).points(player.getUUID()));
    }

    static void summon(ServerPlayer player, WarriorSkill skill, float power) {
        Motif kind = select(player, skill);
        if (kind == null || kind == Motif.GUAN_YU || power <= 0) return;
        var spirit = new WarriorSpiritEntity(WarriorEntities.COMBO_SPIRIT.get(), player.level());
        spirit.owner = player;
        spirit.art = SpiritArt.capture(player,kind);
        spirit.entityData.set(SPIRIT_SIZE,sizeFor(player));
        spirit.skill = skill;
        spirit.damage = power * .35f;
        spirit.aim = player.getLookAngle().normalize();
        spirit.entityData.set(KIND, kind.ordinal());
        Vec3 origin=player.position().add(0,1,0);
        var first=player.level().clip(new ClipContext(origin,origin.add(path(kind,spirit.aim,0)),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player));
        spirit.setPos(first.getLocation());
        if (player.level().addFreshEntity(spirit)) started(player);
    }

    public Motif motif() { return Motif.values()[entityData.get(KIND)]; }
    @Override protected void defineSynchedData() { entityData.define(SPIRIT_SIZE,1.5f); entityData.define(KIND, Motif.DRAGON.ordinal()); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    // Vanilla Entity.lerpTo teleports; keep the previous server sample for partial ticks.
    private Vec3 pending;
    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        pending=new Vec3(x,y,z);
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (pending!=null) { setPos(pending); pending=null; }
            return;
        }
        if (owner == null || owner.isRemoved() || !owner.isAlive() || owner.isSpectator()
                || owner.level()!=level() || tickCount>LIFE) { discard(); return; }
        if (tickCount<=WINDUP) launch=owner.position().add(0,1,0);
        Vec3 next=launch.add(path(motif(),aim,tickCount));
        Vec3 from=tickCount<=WINDUP?launch:position();
        var block=level().clip(new ClipContext(from,next,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,owner));
        boolean blocked=block.getType()==HitResult.Type.BLOCK;
        if (blocked) next=block.getLocation();
        if (tickCount>=WINDUP) {
            if (!blocked || tickCount>WINDUP) sweep(owner,from,next,damage,struck,skill,false,motif(),art);
            if (blocked) { discard(); return; }
        }
        setPos(next);
    }

    static void sweep(ServerPlayer owner, Vec3 a, Vec3 b, float damage, Set<Integer> struck,
                      WarriorSkill skill, boolean arrow, Motif motif, SpiritArt art) {
        double radius=arrow?.94:1.22;
        for (var target:owner.level().getEntitiesOfClass(LivingEntity.class,new AABB(a,b).inflate(radius))) {
            if (struck.contains(target.getId()) || !WarriorComboService.validTarget(owner,target)) continue;
            AABB box=target.getBoundingBox();
            if (!intersects(box.inflate(radius),a,b)) continue;
            // The centre lane already receives the direct arrow's damage multiplier.
            if (arrow && intersects(box.inflate(.36),a,b.add(b.subtract(a).normalize().scale(1.2)))) continue;
            Vec3 center=box.getCenter();
            Vec3 ray=b.subtract(a);
            double u=Math.max(0,Math.min(1,center.subtract(a).dot(ray)/Math.max(1e-8,ray.lengthSqr())));
            if (owner.level().clip(new ClipContext(a.lerp(b,u),center,ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,owner)).getType()!=HitResult.Type.MISS) continue;
            struck.add(target.getId());
            var source=owner.damageSources().playerAttack(owner);
            boolean hit=target instanceof WeaponChampionEntity boss ? boss.hurtBySkill(source,damage,skill,false)
                    : target.hurt(source,damage);
            if (hit) {
                WarriorCombatEffects.hitSpark(owner,target,false);
                if(struck.size()<=3)WarriorImpactPacket.recall(owner,center,motif);
                if (art!=null) { art.hit(owner,target); continue; }
                // A short, motif-specific contact burst gives the apparition a physical bite.
                var p = target.position().add(0, target.getBbHeight()*.52, 0);
                var type = switch (motif) {
                    case DRAGON -> ParticleTypes.DRAGON_BREATH;
                    case PHOENIX -> ParticleTypes.FLAME;
                    case TORTOISE -> ParticleTypes.END_ROD;
                    case MANTIS, FALCON -> ParticleTypes.CRIT;
                    default -> ParticleTypes.SOUL_FIRE_FLAME;
                };
                owner.serverLevel().sendParticles(type,p.x,p.y,p.z,6,.22,.28,.22,.035);
            }
        }
    }

}
