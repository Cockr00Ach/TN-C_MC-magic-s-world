package com.tnc.tnc.light;

import com.tnc.tnc.magic.TnSpellMechanics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * <b>一道实体光线</b>（光系第三条链「光线」✓）—— 作者 2026-10-01：
 * "光线我想要实体的" ✗（粒子撒出来的管看着不像光 ✗）。
 *
 * <h2>为什么用实体而不是粒子</h2>
 * 和魔法阵同一个理由 ✓：粒子撒出来永远是"一串点"✗；实体能把**一整根光柱**当几何画 ✓，
 * 边缘干净、颜色能沿轴线做彩虹渐变 ✓（顶点色 ✓），加粗也只是改一个半径 ✗。
 *
 * <h2>姿态</h2>
 * 实体自己在 {@code (0,0,0)}，光柱沿**本地 +Z** 方向长 {@link #length()} 格 ✓；
 * 生成时用 {@link #configure} 设定朝向（{@code yRot/xRot} ✓）——
 * 渲染器只管把"本地 +Z"那根柱子画出来 ✓（不用管世界朝向 ✓）。
 *
 * <h2>同步</h2>
 * 客户端只要四件事：多粗、多长、活多久、什么形态 ✓（{@link SynchedEntityData} ✓，
 * {@code updateInterval(1)} 见 {@code TNOrbEntities} ✓ —— 不然会"晚半拍才冒出来" ✗）。
 * 伤害判定只在服务端做 ✓（每个敌人每条光线**只挨一次** ✓）。
 */
public class TNLightBeamEntity extends Entity {

    /** 形态：0 = 前射（彩虹渐变 ✓），1 = 天降（更亮、白芯更大 ✓）。 */
    public static final int STYLE_RAY = 0;
    /** Fixed-origin, fixed-direction flash. Does not follow the caster during its afterimage. */
    public static final int STYLE_PULSE = 3;
    public static final int STYLE_REFRACTED = 4;
    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(TNLightBeamEntity.class, EntityDataSerializers.INT);
    private int mirrorDepth;
    private final Set<UUID> visitedMirrors = new HashSet<>();
    private BranchBudget branchBudget = new BranchBudget();
    private static final class BranchBudget { int remaining = LightMirrorRules.MAX_BRANCHES; }
    public int beamColor() { return entityData.get(DATA_COLOR); }

    /**
     * 形态 2 = <b>火系射线</b>（作者 2026-10-05 的「打火链」t1 起）✓。
     *
     * <p>和 {@link #STYLE_RAY} 的区别只有三处，全都<b>只在火系形态下生效</b>
     * （光系原有行为一字不改 ✓）：
     * <ol>
     *   <li><b>撞方块就截断</b>：光柱会穿墙 ✗，火焰射线打到方块就把长度截在那儿 ✓</li>
     *   <li><b>截断后提前消散</b>：再活 {@link #FIRE_DISSOLVE_TICKS} tick 就散成火焰粒子消失 ✓
     *       （作者要求："当无法穿透时，攻击提前消失，不然等出了射程再消失" ✗）</li>
     *   <li><b>命中判据与灼烧</b>：用火系的 {@code FireSpellRules.hittable}（打所有生物 ✓，
     *       而不是光系的 isHostile ✗），并且命中挂焚身 ✓</li>
     * </ol>
     */
    public static final int STYLE_FIRE = 2;

    /** 火系形态：撞到方块后再活几 tick 就散掉 ✓。 */
    public static final int FIRE_DISSOLVE_TICKS = 3;
    public static final int STYLE_DESCENT = 1;

    /**
     * 震动持续几 tick（0.4 秒 ✓）—— <b>只在"刚出现那一下"抖</b> ✓，不是整条光柱都在抖 ✗。
     *
     * <p>为什么：光柱现在活 6 秒 ✗，全程晃会把人晃吐 ✗（雷暴那轮也踩过"一生成就一直晃"✗）。
     * 天降的光柱一出现就是"砸到地上"的那一刻 ✓，所以前 8 tick 抖 = 命中感 ✓。
     */
    public static final int SHAKE_TICKS = 8;

    /**
     * ★ 每 tick 最多转多少度（作者 2026-10-01："就像雷球那样索敌" ✓）。
     *
     * <p>雷球是引擎投射物的 {@code homing_angle: 0.5}（拐弯追人 ✓）；这里用"每 tick 限速转向"达到同样的手感 ✓：
     * 18°/tick ⇒ 转 90° 要 5 tick（0.25 秒 ✓）—— **看得见它拐过去** ✓，而不是瞬移对准 ✗。
     */
    private static final float TURN_PER_TICK = 18.0F;

    /** 半径 × 100（同步用整数 ✓；天降那档半径能到 4~5 格 ✓）。 */
    protected static final EntityDataAccessor<Integer> DATA_RADIUS =
            SynchedEntityData.defineId(TNLightBeamEntity.class, EntityDataSerializers.INT);
    /** 长度 × 100 ✓。 */
    protected static final EntityDataAccessor<Integer> DATA_LENGTH =
            SynchedEntityData.defineId(TNLightBeamEntity.class, EntityDataSerializers.INT);
    /** 存在时长（tick ✓）。 */
    protected static final EntityDataAccessor<Integer> DATA_LIFE =
            SynchedEntityData.defineId(TNLightBeamEntity.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Integer> DATA_STYLE =
            SynchedEntityData.defineId(TNLightBeamEntity.class, EntityDataSerializers.INT);
    /** 施法者的实体 id（判"只打敌人"要用 ✓；-1 = 找不到 ✓）。 */
    protected static final EntityDataAccessor<Integer> DATA_CASTER =
            SynchedEntityData.defineId(TNLightBeamEntity.class, EntityDataSerializers.INT);
    /**
     * ★ <b>锁定目标</b>的实体 id（-1 = 没锁 ✓）。
     *
     * <p>作者 2026-10-01："我是要那种对着敌人释放然后**瞄着敌人**的那种" ✓ ——
     * 光柱不是"朝一个方向射出去就不管了" ✗，而是**每一 tick 都重新瞄准目标** ✓：
     * 目标跑，光柱跟着转 ✓（服务端改朝向/位置 ✓，客户端渲染器也拿这个 id 做平滑跟随 ✓）。
     */
    protected static final EntityDataAccessor<Integer> DATA_TARGET =
            SynchedEntityData.defineId(TNLightBeamEntity.class, EntityDataSerializers.INT);
    /**
     * ★ <b>画面震动强度</b>（度 ×100 ✓；0 = 不震 ✓）—— 作者 2026-10-01："并且加上画面震动" ✓。
     *
     * <p>走的是仓库里已有的那条路 ✓（雷暴/冲击波就是这么震的 ✓）：
     * 服务端同步强度 ✓，客户端每 tick 就近侦测一次 ✓，再在 {@code ComputeCameraAngles} 里抖镜头 ✓
     * —— <b>不需要任何自定义网络包</b> ✓。越粗的光柱给得越大 ✓（数值都在 SPELLS 表里 ✓）。
     */
    protected static final EntityDataAccessor<Integer> DATA_SHAKE =
            SynchedEntityData.defineId(TNLightBeamEntity.class, EntityDataSerializers.INT);

    /** 伤害只在服务端算 ✓（不进同步 ✓）。 */
    private float damage;

    /**
     * 火系形态：命中挂几级焚身（0 = 不挂，1 = I 级，2 = II 级）✓。
     *
     * <p>只在服务端用（不进同步 ✓）—— 由 Java 侧 spawn 时通过
     * {@link #configureFire} 设好 ✓
     * （法术 json 的 SPAWN 动作带不了参数 ✗，所以火系那几档走 Java 派发 ✓）。
     */
    private int fireScorch;
    private boolean firePassive;

    /** 火系形态：已经撞到方块几 tick 了（到 {@link #FIRE_DISSOLVE_TICKS} 就散 ✓）。 */
    private int fireBlockedTicks;

    /**
     * 火系形态：命中时要不要额外来一发**小范围爆炸** ✓
     *
     * <p>t2「爆炸射线」专用（作者定：爆炸伤害 = 本次伤害 × 75%，范围不要太大，
     * 而且**这个爆炸没有震动** ✗ —— 所以走普通伤害 + 粒子，**不 spawn 冲击波** ✓）。
     */
    private boolean fireBlast;

    /**
     * 火系形态：**满射程**（格）✓
     *
     * <p>⚠️ 光柱的 {@code trackTarget()} 会把长度**缩到锁定目标身上** ✗ ——
     * 那是"光柱打在目标上"的语义 ✓；但作者要的射线是**穿透**的 ✗
     * ⇒ 火系形态每 tick 把长度顶回满射程，真正拦截它的是墙面（见 {@link #fireClip}）✓
     *
     * <p>出生时从 {@code configure(...)} 的 length 抄一份 ✓
     */
    private double fireMaxLength;

    /**
     * 火系射线专用初始化：切成火焰形态 + 设好命中挂几级焚身 ✓。
     *
     * @param scorchLevel 0 = 不挂、1 = 焚身 I（t1~t3）、2 = 焚身 II（t4~t5）
     */
    public void configureFire(int scorchLevel, boolean blastOnHit) {
        this.fireScorch = Math.max(0, Math.min(2, scorchLevel));
        this.fireBlast = blastOnHit;
        this.fireMaxLength = this.length();          // 抄下满射程 ✓
        this.entityData.set(DATA_STYLE, STYLE_FIRE);
    }
    private static final EntityDataAccessor<Float> DATA_FAN_OFFSET=
            SynchedEntityData.defineId(TNLightBeamEntity.class,EntityDataSerializers.FLOAT);
    /** 已经挨过这道光的敌人 ✓（只打一次 ✓）。 */
    private final Set<UUID> hit = new HashSet<>();
    public TNLightBeamEntity(EntityType<? extends TNLightBeamEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noPhysics = true;
    }

    /** 生成后调用一次：多粗、多长、多疼、活多久、什么形态、谁放的、锁谁 ✓。 */
    public void configure(Entity caster, double radius, double length, float damage,
                          int lifeTicks, int style, LivingEntity target) {
        this.entityData.set(DATA_RADIUS, (int) Math.round(radius * 100.0D));
        this.entityData.set(DATA_LENGTH, (int) Math.round(length * 100.0D));
        this.entityData.set(DATA_LIFE, Math.max(1, lifeTicks));
        this.entityData.set(DATA_STYLE, style);
        firePassive=com.tnc.tnc.magic.fire.TNScorch.eligible(caster);
        this.entityData.set(DATA_CASTER, caster == null ? -1 : caster.getId());
        this.entityData.set(DATA_TARGET, target == null ? -1 : target.getId());
        this.damage = damage;
        // Light rays use manual look direction; descent columns retain their marked position.
        // Target metadata remains available for legacy fire rays only.
    }

    /** 锁定目标的 id（-1 = 没锁 ✓）。 */
    public int targetId() {
        return this.entityData.get(DATA_TARGET);
    }

    /** 施法者的实体 id（-1 = 找不到 ✓）—— 渲染器要用它拿"眼睛位置" ✓。 */
    public int casterId() {
        return this.entityData.get(DATA_CASTER);
    }
    public void setFanOffset(float degrees){this.entityData.set(DATA_FAN_OFFSET,degrees);}
    public Vec3 aimedDirection(float partialTick) {
        if(style()==STYLE_RAY&&level().getEntity(casterId()) instanceof LivingEntity caster)
            return LightBeamAim.direction(caster.getViewVector(partialTick),entityData.get(DATA_FAN_OFFSET));
        return getLookAngle();
    }

    /** 画面震动强度（度 ✓；0 = 不震 ✓）。 */
    public double shake() {
        return this.entityData.get(DATA_SHAKE) / 100.0D;
    }

    /** 后置设置震幅 ✓（生成时在 {@code configure} 之后调一次 ✓）。 */
    public void setShake(double strength) {
        this.entityData.set(DATA_SHAKE, (int) Math.round(Math.max(0.0D, strength) * 100.0D));
    }

    /** ★ 现在该不该抖：**只在刚出现那几 tick** ✓（活 6 秒全程抖会晃吐人 ✗）。 */
    public boolean isShaking(int age) {
        return this.shake() > 0.0D && age >= 0 && age <= SHAKE_TICKS;
    }

    /** 是不是在"瞄着某个敌人" ✓（渲染器要用它做平滑跟随 ✓）。 */
    public boolean tracking() {
        return this.style()==STYLE_FIRE && this.targetId() >= 0;
    }

    public double radius() {
        return this.entityData.get(DATA_RADIUS) / 100.0D;
    }

    public double length() {
        return this.entityData.get(DATA_LENGTH) / 100.0D;
    }

    public int life() {
        return this.entityData.get(DATA_LIFE);
    }

    public int style() {
        return this.entityData.get(DATA_STYLE);
    }

    /** 光柱末端（世界坐标 ✓）—— 判伤和末端粒子都用它 ✓。 */
    public Vec3 endPoint() {
        return this.position().add(this.getLookAngle().scale(this.length()));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_RADIUS, 20);
        this.entityData.define(DATA_LENGTH, 2000);
        this.entityData.define(DATA_LIFE, 12);
        this.entityData.define(DATA_STYLE, STYLE_RAY);
        this.entityData.define(DATA_CASTER, -1);
        this.entityData.define(DATA_TARGET, -1);
        this.entityData.define(DATA_SHAKE, 0);
        this.entityData.define(DATA_FAN_OFFSET,0F);
        this.entityData.define(DATA_COLOR, 0xffffff);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            return;
        }
        if (this.tickCount > this.life()) {
            this.discard();
            return;
        }
        if(style()==STYLE_RAY) {
            if(!(level().getEntity(casterId()) instanceof LivingEntity caster)||!caster.isAlive()){discard();return;}
            setPos(caster.getEyePosition());
            Vec3 direction=aimedDirection(1);
            setYRot(TNLightBeamMechanics.yawFor(direction));
            setXRot(TNLightBeamMechanics.pitchFor(direction));
        } else if(style()==STYLE_FIRE)trackTarget();
        // Descent beams keep the position and vertical direction chosen with their ground seal.
        if (this.style() == STYLE_FIRE) {
            // ★ 火系：把长度**顶回满射程** ⇒ 射线直接穿过去，而不是停在目标身上 ✗
            //   （trackTarget 会把它缩到目标距离 ✗ —— 那是光柱的语义 ✓）
            if (this.fireMaxLength > 0.0D) {
                this.entityData.set(DATA_LENGTH, (int) Math.round(this.fireMaxLength * 100.0D));
            }
        }
        if (this.style() == STYLE_FIRE && this.fireClip()) {
            return;                              // 已经散掉了 ✓
        }
        if (style() != STYLE_FIRE && (style() == STYLE_DESCENT || tickCount == 1)) interactMirrors();
        if ((style() != STYLE_PULSE && style() != STYLE_REFRACTED) || tickCount == 1) this.damageAlong();
        // ★ 2026-10-01 作者："把烟雾特效去掉" ✗ —— 原来这里每 tick 撒 END_ROD（末端火花）
        //   和 FLASH（起手一团白，看着就像冒烟 ✗）；光柱其实已经是**实体几何**了 ✓，
        //   这些粒子只会互相干扰 ✗ ⇒ 整块删掉，光柱就是干干净净一根柱子 ✓（要加回来说一声 ✓）。
    }

    /** Legacy fire-ray homing. Light rays and descent columns never enter this path. */
    private void trackTarget() {
        LivingEntity target = this.targetEntity();
        if (target == null) {
            target = this.reacquire();           // 目标死了/丢了 ⇒ 再找一个 ✓
        }
        if (target == null) {
            return;                              // 没得追：保持当前朝向飞完 ✓
        }
        if (this.style() == STYLE_DESCENT) {
            double ground = TNLightBeamMechanics.groundY((ServerLevel) this.level(), target.position());
            this.setPos(target.getX(), ground + TNLightBeamMechanics.skyHeight(), target.getZ());
            this.setYRot(0.0F);
            this.setXRot(90.0F);                 // +Z 转到竖直向下 ✓（渲染器同一套约定 ✓）
            return;
        }
        // 前射：起点跟着施法者（找不到施法者就用当前位置 ✓）
        if (this.level() instanceof ServerLevel server) {
            int id = this.entityData.get(DATA_CASTER);
            if (id >= 0 && server.getEntity(id) instanceof LivingEntity caster) {
                Vec3 eye = caster.getEyePosition();
                this.setPos(eye.x, eye.y, eye.z);
            }
        }
        this.turnToward(target);
        double dist = this.position().distanceTo(center(target));
        this.entityData.set(DATA_LENGTH, (int) Math.round(Math.max(1.0D, dist) * 100.0D));
    }

    /**
     * ★ 往目标**拐**（每 tick 最多 {@link #TURN_PER_TICK} 度 ✓）——
     * 这就是"索敌"看得见的那部分 ✓：不瞬间贴上去，而是明显转过去 ✓。
     */
    private void turnToward(LivingEntity target) {
        Vec3 want = center(target).subtract(this.position()).normalize();
        float wantYaw = TNLightBeamMechanics.yawFor(want);
        float wantPitch = TNLightBeamMechanics.pitchFor(want);
        float dy = Mth.wrapDegrees(wantYaw - this.getYRot());
        float dp = wantPitch - this.getXRot();
        this.setYRot(this.getYRot() + Mth.clamp(dy, -TURN_PER_TICK, TURN_PER_TICK));
        this.setXRot(this.getXRot() + Mth.clamp(dp, -TURN_PER_TICK, TURN_PER_TICK));
        this.yRotO = this.getYRot();             // 端上自己插值也顺一点 ✓
        this.xRotO = this.getXRot();
    }

    /** 目标没了 ⇒ 在**当前朝向**的锥里再找一个最近的敌人 ✓（没有就 null ✓）。 */
    private LivingEntity reacquire() {
        if (!(this.level() instanceof ServerLevel server)) {
            return null;
        }
        if (!(server.getEntity(this.entityData.get(DATA_CASTER)) instanceof LivingEntity caster)) {
            return null;
        }
        double reach = Math.max(24.0D, this.length());
        List<LivingEntity> candidates = server.getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(reach));
        List<LivingEntity> found = TNLightBeamMechanics.coneTargets(caster, candidates,
                this.getLookAngle(), reach, TNLightBeamMechanics.HOMING_CONE_DEGREES);
        if (found.isEmpty()) {
            return null;
        }
        LivingEntity next = found.get(0);
        this.entityData.set(DATA_TARGET, next.getId());
        return next;
    }

    /** 当前锁定的目标实体（客户端也能拿到 ⇒ 渲染器做平滑跟随 ✓）。 */
    public LivingEntity targetEntity() {
        int id = this.targetId();
        if (id < 0 || this.level() == null) {
            return null;
        }
        return this.level().getEntity(id) instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    /**
     * 火系形态：<b>撞到方块就把长度截在那儿</b>，再活几 tick 就散成火焰粒子消失 ✓。
     *
     * <p>作者 2026-10-05：「穿透效果只能穿透生物，不能穿透土块的方块，
     * 当无法穿透时，攻击提前消失，不然等出了射程在消失，消失是采用散成火焰粒子」✗
     *
     * <p>⚠️ 只在火系形态下被调用（光柱仍旧穿墙 ✓，行为不变 ✗）。
     *
     * @return true = 这一 tick 已经散掉了 ⇒ 调用方直接 return ✓
     */
    private boolean fireClip() {
        if (!(this.level() instanceof net.minecraft.server.level.ServerLevel server)) {
            return false;
        }
        double len = this.length();
        if (len <= 0.0D) {
            return false;
        }
        Vec3 from = this.position();
        Vec3 to = this.endPoint();
        net.minecraft.world.phys.BlockHitResult wall = server.clip(
                new net.minecraft.world.level.ClipContext(from, to,
                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        if (wall.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
            return false;                       // 这一 tick 没撞到：继续飞 ✓
        }
        // 撞到了：把光柱截到墙面（视觉上就停在墙上 ✓）
        double dist = from.distanceTo(wall.getLocation());
        this.entityData.set(DATA_LENGTH, (int) Math.round(Math.max(0.5D, dist) * 100.0D));
        if (++this.fireBlockedTicks < FIRE_DISSOLVE_TICKS) {
            return false;                       // 还没到消散的时候 ✓
        }
        // 散成粒子（**散开**，不是原地一坨 ✗）——火系是火焰，光系必须是“光” ✗：
        //   以前所有光线撞墙都冒火，光系看着像火法 ✗；现在按 style 分支 ✓
        Vec3 at = wall.getLocation();
        boolean fire = style() == STYLE_FIRE;
        server.sendParticles(fire ? net.minecraft.core.particles.ParticleTypes.FLAME
                        : net.minecraft.core.particles.ParticleTypes.END_ROD,
                at.x, at.y, at.z, fire ? 60 : 46, 0.9D, 0.9D, 0.9D, 0.06D);
        server.sendParticles(fire ? net.minecraft.core.particles.ParticleTypes.LAVA
                        : net.minecraft.core.particles.ParticleTypes.FIREWORK,
                at.x, at.y, at.z, fire ? 20 : 24, 0.7D, 0.7D, 0.7D, 0.05D);
        server.sendParticles(fire ? net.minecraft.core.particles.ParticleTypes.SMALL_FLAME
                        : net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                at.x, at.y, at.z, fire ? 40 : 18, 1.1D, 1.1D, 1.1D, 0.08D);
        this.discard();
        return true;
    }

    /** 实体中心（判伤/瞄准都用它 ✓）。 */
    private static Vec3 center(LivingEntity e) {
        return e.position().add(0.0D, e.getBbHeight() * 0.5D, 0.0D);
    }

    /** All children share one hard budget and ancestor path: no recursive mirror storms. */
    private void interactMirrors() {
        if (!(level() instanceof ServerLevel server) || mirrorDepth >= LightMirrorRules.MAX_DEPTH
                || branchBudget.remaining <= 0 || !(server.getEntity(casterId()) instanceof LivingEntity owner)) return;
        Vec3 from=position(), end=endPoint();
        var mirrors=server.getEntitiesOfClass(TNLightMirrorEntity.class, new AABB(from,end).inflate(radius()+2),
                m -> m.isAlive() && m.belongsTo(owner) && !visitedMirrors.contains(m.getUUID())
                        && LightMirrorRules.intersects(from,end,m.opticalBounds(),radius()));
        mirrors.sort(java.util.Comparator.comparingDouble(m -> m.center().distanceToSqr(from)));
        int processed=0;
        for (var mirror : mirrors) {
            if (++processed > 6 || branchBudget.remaining <= 0) break;
            visitedMirrors.add(mirror.getUUID());
            boolean shatter=style()==STYLE_DESCENT;
            Vec3 origin=mirror.center();
            var directions=shatter ? LightMirrorRules.sixDirections(mirror.getYRot())
                    : LightMirrorRules.split(mirror.axis(),mirror.tier());
            if (branchBudget.remaining < directions.size()) break;
            mirror.flash();
            if(shatter) mirror.discard();
            else {
                // The incident ray terminates on the prism; coloured rays begin there.
                entityData.set(DATA_LENGTH, (int)Math.round(from.distanceTo(origin)*100));
            }
            for(int i=0;i<directions.size() && branchBudget.remaining>0;i++) {
                var child=com.tnc.tnc.magic.TNOrbEntities.LIGHT_BEAM.get().create(server);
                if(child==null) continue;
                Vec3 direction=directions.get(i);
                child.moveTo(origin.x,origin.y,origin.z,TNLightBeamMechanics.yawFor(direction),TNLightBeamMechanics.pitchFor(direction));
                child.configure(owner, Math.min(.6,Math.max(.12,radius()*.42)), shatter ? 36 : 26+mirror.tier()*5,
                        damage*(shatter ? .35F : .45F), LightMirrorRules.afterimageTicks(mirror.tier()),
                        STYLE_REFRACTED,null);
                child.entityData.set(DATA_COLOR, LightMirrorRules.color(i));
                child.mirrorDepth=mirrorDepth+1; child.branchBudget=branchBudget;
                child.visitedMirrors.addAll(visitedMirrors);
                branchBudget.remaining--; server.addFreshEntity(child);
            }
            server.playSound(null,origin.x,origin.y,origin.z,net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
                    net.minecraft.sounds.SoundSource.PLAYERS,.8F,shatter ? .75F : 1.5F);
            if(!shatter) break;
        }
    }

    /** 沿柱子打伤害 ✓ —— 敌人**每条光线只挨一次** ✓（否则贴脸会被打几十下 ✗）。 */
    private void damageAlong() {
        Vec3 from = this.position();
        Vec3 to = this.endPoint();
        AABB box = new AABB(from, to).inflate(this.radius() + 0.6D);
        LivingEntity owner = null;
        if (this.level() instanceof ServerLevel server) {
            int id = this.entityData.get(DATA_CASTER);
            if (id >= 0 && server.getEntity(id) instanceof LivingEntity living) {
                owner = living;
            }
        }
        if (owner == null) {
            return;
        }
        for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (target == owner || !target.isAlive()) {
                continue;
            }
            if (!LightMirrorRules.intersects(from, to, target.getBoundingBox(), this.radius())) continue;
            // ★ 统一用 isHostile ✓：玩家施法按老规矩（村民/动物/剧情NPC 不打 ✓）；
            //   怪物（阿波罗那种 Boss）施法时**只打玩家** ✓ —— 不然它自己会把自己的小怪一起轰 ✗
            // 火系形态走火系的判据（打所有生物 ✓）；光系原有行为不变 ✓
            if (this.style() == STYLE_FIRE) {
                if (!com.tnc.tnc.magic.fire.FireSpellRules.hittable(owner, target)) {
                    continue;
                }
            } else if (!TNLightBeamMechanics.isHostile(owner, target)) {
                continue;
            }
            if (!this.hit.add(target.getUUID())) {
                continue;
            }
            target.hurt(new com.tnc.tnc.magic.wind.WindPulse.Hit(this.level().damageSources().indirectMagic(owner, owner),com.tnc.tnc.magic.Element.LIGHT,false), this.damage);
            // 火系形态：命中挂焚身 ✓（作者 2026-10-05：t1~t3 = I 级，t4~t5 = II 级 ✓）
            // ⚠️ TNScorch 只接受玩家施法者（它要按玩家火法强算基数 ✓）⇒ 非玩家就跳过 ✓
            if (this.style() == STYLE_FIRE && this.fireScorch > 0
                    && owner instanceof net.minecraft.server.level.ServerPlayer player) {
                com.tnc.tnc.magic.fire.TNScorch.apply(target, player, this.damage,
                        this.fireScorch >= 2,firePassive);
            }
            // t2 爆炸射线：命中时额外来一发**小范围爆炸** ✓
            // ⚠️ 作者要求"该处爆炸没有震动效果" ✗ ⇒ 只做伤害 + 粒子，**不 spawn 冲击波** ✓
            if (this.style() == STYLE_FIRE && this.fireBlast
                    && this.level() instanceof ServerLevel server2) {
                float blast = this.damage * com.tnc.tnc.magic.fire.FireSpellRules.RAY_BLAST_PERCENT;
                double r = com.tnc.tnc.magic.fire.FireSpellRules.RAY_BLAST_RADIUS;
                for (LivingEntity victim : server2.getEntitiesOfClass(LivingEntity.class,
                        target.getBoundingBox().inflate(r))) {
                    if (victim == owner || !victim.isAlive() || victim == target) {
                        continue;                        // 直击的那个上面已经打过了 ✓
                    }
                    if (!com.tnc.tnc.magic.fire.FireSpellRules.hittable(owner, victim)) {
                        continue;
                    }
                    victim.hurt(new com.tnc.tnc.magic.wind.WindPulse.Hit(this.level().damageSources().indirectMagic(owner, owner),com.tnc.tnc.magic.Element.LIGHT,false), blast);
                }
                server2.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION,
                        target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
                server2.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,
                        target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                        24, r * 0.5D, r * 0.5D, r * 0.5D, 0.06D);
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        // 纯表现实体，不存档 ✓
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        // 同上
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        return distanceSqr < 65536.0D;           // 光柱很长，别被早早剔掉 ✓
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // ★ 实体自己只有 0.1 格，但画出来是几十格长的柱子 ✗ ⇒ 剔除盒必须撑到整根柱子 ✓
        return new AABB(this.position(), this.endPoint()).inflate(this.radius() + 1.0D);
    }
}
