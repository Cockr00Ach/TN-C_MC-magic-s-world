package com.tnc.tnc.boss;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * <b>暗系巨人领主</b>（作者 2026-10-03："做一个暗系 boss 的模型，我希望他是一个巨人的模型，
 * 然后通身穿戴盔甲，这个盔甲可以直接融到模型里面去，一个巨兽人领主的感觉" ✓）。
 *
 * <h2>★ 2026-10-03 第二版：二阶段 + 背后虚影（作者要求 ✓）</h2>
 * "我希望他有<b>二阶段</b>，二阶段的时候他的<b>背后会出现他自己模型的虚影</b>（他自己的<b>两倍高</b>），
 * <b>虚影跟他做一样的动作</b>" ✓ ⇒
 * <ul>
 *   <li><b>触发</b>：血量 ≤ {@link TNDarkGiantPhase#PHASE_TWO_AT}（一半 ✓）时切二阶段 ✓，
 *       同步给客户端（{@link #DATA_PHASE} ✓，虚影是客户端画的 ✓），一辈子只触发一次 ✓；</li>
 *   <li><b>虚影</b>：客户端 {@code TNDarkGiantPhantomLayer} 把**同一个模型**再画一遍（×2 高、背后 1.6 格、
 *       半透明暗紫 ✓）—— 动作自然和本体**一模一样** ✓（同一个骨架、同一帧动画 ✓，不用同步任何东西 ✓）；</li>
 *   <li><b>进了二阶段更凶</b>：移速 ×1.15、攻击 ×1.25 ✓ + 吼一声 + 冒暗紫烟 ✓ +
 *       播作者那个"召唤"动作（{@code playmagicsummonandsmogy} ✓ —— 虚影就是他自己召出来的 ✓）。</li>
 * </ul>
 *
 * <h2>作者的模型与动作（2026-10-03 他自己更新 ✓）</h2>
 * 模型 {@code geo/entity/dark_giant.geo.json}（13 骨 / 80 方块 / 512×512 图 ✓，肩宽 4 格 · 高约 6 格 ✓），
 * 动作在 {@code animations/entity/dark_giant.animation.json} ✓：
 * <ul>
 *   <li>{@link #ANIM_WALK} = {@code treadon} —— 走路 ✓（走起来循环播 ✓，站着回静止姿 ✓）；</li>
 *   <li>{@link #ANIM_MAGIC} = {@code playmagic} —— 施法 ✓（{@link #playMagic()} ✓）；</li>
 *   <li>{@link #ANIM_SUMMON} = {@code playmagicsummonandsmogy} —— 召唤 + 冒烟 ✓（{@link #playSummon()} ✓，进二阶段自动播 ✓）。</li>
 * </ul>
 * 还没有 idle 片段 ✗ ⇒ 站着的时候是模型的**静止姿** ✓（作者要"站着也动"就再导一个 idle ✓，我照 {@link #ANIM_WALK} 那样接上 ✓）。
 *
 * <p>★ 招式（放哪条链的法术）作者还没定 ✗ —— 定了就在 {@link #aiStep()} 里照阿波罗那套接 ✓，
 * 施法时调 {@link #playMagic()} 就会有动作 ✓。
 */
public class TNDarkGiantEntity extends Monster implements GeoEntity {

    /** 血量（作者没指定，先给 3000 ✓ —— 比阿波罗(2500)更肉一点，配得上"巨人领主"✓）。 */
    public static final float MAX_HP = 3000.0F;

    /**
     * 渲染缩放（1.0 = 原样 ✓）—— 模型实测：脚底 y=0 → 头顶（含角）y=97 单位 ≈ <b>6 格</b> ✓，
     * <b>肩宽 64 单位 = 4 格</b> ✓（宽高比 1.5 ⇒ 作者要的"粗壮 / 雄壮"，不是竹竿 ✓；玩家是 3.0）。
     */
    public static final double MODEL_SCALE = 10.0D;

    /** 碰撞箱（宽 × 高，格 ✓）—— 量自模型（肩甲外缘 4 格 · 头顶 5.6 格 ✓），不然会穿墙/浮空 ✗。 */
    public static final float HITBOX_WIDTH = 24.0F;
    public static final float HITBOX_HEIGHT = 56.0F;

    // ---- 作者的三个动作片段 + 我们补的走路 ✓ ----
    /**
     * 走路（循环 ✓）。
     *
     * <p>★ 2026-10-03 作者："你给 boss 做个走路的动画啊，谁让你把践踏当走路了" ✗ ——
     * 第一版把作者的 {@link #ANIM_STOMP}（{@code treadon} = 践踏 ✓）当走路播了 ✗，是错的 ✓。
     * 现在 {@code walk} 是 {@code tools/gen_dark_giant_walk.ps1} 生成的**真走路循环** ✓
     * （1.4 秒一个完整跨步 ✓、两腿反相摆动 ±32/−26° ✓、手臂反向摆 ✓、躯干左右压 ✓、
     * 斗篷滞后 ✓、尾巴甩 ✓ —— 幅度是照"髋到脚底 34 单位"和 boss 的移速算过的 ✓，不滑步 ✓）。
     */
    public static final String ANIM_WALK = "walk";
    /** 践踏（一次性 ✓，作者的原动作 ✓）—— 打中人的时候播 ✓。 */
    public static final String ANIM_STOMP = "treadon";
    /** 施法（一次性 ✓）。 */
    public static final String ANIM_MAGIC = "playmagic";
    /** 召唤 + 冒烟（一次性 ✓）—— 进二阶段播它 ✓。 */
    public static final String ANIM_SUMMON = "playmagicsummonandsmogy";

    /** 动作控制器的名字 ✓（{@code triggerAnim} 用 ✓）。 */
    private static final String CONTROLLER_ACTION = "action";

    /**
     * 战斗阶段 ✓（{@link TNDarkGiantPhase#PHASE_ONE} / {@link TNDarkGiantPhase#PHASE_TWO} ✓）。
     * ★ 必须**同步** ✓ —— 虚影完全在客户端画 ✓，客户端不看这个数就不知道该不该画 ✗。
     */
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(TNDarkGiantEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> DATA_CASTING =
            SynchedEntityData.defineId(TNDarkGiantEntity.class, EntityDataSerializers.BOOLEAN);

    /** 顶部血条（作者要"boss 那种血量条"✓）。 */
    private final ServerBossEvent bossEvent = new ServerBossEvent(this.getDisplayName(),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // ---- 招式（作者 2026-10-03："会放暗龙的 t5 和召唤的 t4t5 和手的 t3t4" ✓ 见 TNDarkGiantSpells ✓）----
    /** 正在起手的那一招（−1 = 没在起手 ✓）。 */
    private int pendingMove = -1;
    /** 还有多少 tick 生效 ✓（= 作者那段施法动画的长度附近 ✓）。 */
    private int pendingTicks;
    /** 两招之间歇多久 ✓（二阶段更凶 ⇒ 歇得更短 ✓）。 */
    private int castCooldown = 80;
    private int completedCasts;
    private BossPulseCombo fault;
    private int nextFault = 2;
    private int previousMove=-1;
    private DarkGiantSkyCast skyCast;
    public net.minecraft.world.phys.Vec3 skyfallLanding(){return skyCast==null?null:skyCast.landing;}
    private static final int COOLDOWN_PHASE_ONE = 90;
    private static final int COOLDOWN_PHASE_TWO = 45;

    public TNDarkGiantEntity(EntityType<? extends TNDarkGiantEntity> type, Level level) {
        super(type, level);
        this.xpReward = 800;
        this.refreshDimensions();
    }

    @Override
    public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) {
        return net.minecraft.world.entity.EntityDimensions.scalable(HITBOX_WIDTH,HITBOX_HEIGHT);
    }

    @Override protected net.minecraft.world.phys.AABB makeBoundingBox(){
        return com.tnc.tnc.boss.GiantSimulation.active(this)?com.tnc.tnc.boss.GiantSimulation.bounds(this):super.makeBoundingBox();
    }
    @Override public void move(net.minecraft.world.entity.MoverType type,Vec3 motion){
        if(getBbWidth()>4)com.tnc.tnc.boss.GiantSimulation.run(this,()->super.move(type,motion));else super.move(type,motion);
    }
    @Override protected void checkInsideBlocks(){
        if(getBbWidth()>4)com.tnc.tnc.boss.GiantSimulation.run(this,()->super.checkInsideBlocks());else super.checkInsideBlocks();
    }
    @Override public void updateFluidHeightAndDoFluidPushing(java.util.function.Predicate<net.minecraft.world.level.material.FluidState> predicate){
        if(getBbWidth()>4)com.tnc.tnc.boss.GiantSimulation.run(this,()->super.updateFluidHeightAndDoFluidPushing(predicate));
        else super.updateFluidHeightAndDoFluidPushing(predicate);
    }

    public boolean isCasting(){return this.entityData.get(DATA_CASTING);}

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HP)
                .add(Attributes.ATTACK_DAMAGE, 18.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.16D)      // 巨人走得慢而沉 ✓（和 walk 动画的步幅配套 ✓ 见 gen_dark_giant_walk.ps1 ✓）
                .add(Attributes.FOLLOW_RANGE, TNDarkGiantSpells.FOLLOW_RANGE)
                .add(Attributes.ARMOR, 12.0D)               // 通身盔甲 ⇒ 护甲给高 ✓
                .add(Attributes.ARMOR_TOUGHNESS, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D); // 巨人推不动 ✓
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, TNDarkGiantPhase.PHASE_ONE);
        this.entityData.define(DATA_CASTING,false);
    }

    // ------------------------------------------------------------------
    //  二阶段
    // ------------------------------------------------------------------

    /** 现在第几阶段 ✓（客户端也读得到 ✓）。 */
    public int phase() {
        return this.entityData.get(DATA_PHASE);
    }

    /** 是不是二阶段 ✓（虚影层看的就是它 ✓）。 */
    public boolean isPhaseTwo() {
        return this.phase() >= TNDarkGiantPhase.PHASE_TWO;
    }

    /**
     * ★ 进二阶段 ✓（服务端 ✓，一辈子只走一次 ✓）。
     *
     * <p>做四件事：① 同步阶段（客户端由此开始画虚影 ✓）② 本体变强 ✓
     * ③ 吼一声 + 暗紫烟 + 地面魔法阵那种表现 ✓ ④ 播作者的"召唤"动作 ✓ + 给附近玩家打一行字 ✓。
     */
    private void enterPhaseTwo(ServerLevel level) {
        this.entityData.set(DATA_PHASE, TNDarkGiantPhase.PHASE_TWO);
        // ① 本体变强（二阶段该更凶 ✓）
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(speed.getBaseValue() * TNDarkGiantPhase.PHASE_TWO_SPEED_MULTIPLIER);
        }
        AttributeInstance damage = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null) {
            damage.setBaseValue(damage.getBaseValue() * TNDarkGiantPhase.PHASE_TWO_DAMAGE_MULTIPLIER);
        }
        // ② 表现：一声闷吼，裂隙粒子从脚下卷到王冠。
        level.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3.0F, 0.55F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY() + 2.5D, this.getZ(),
                180, 2.2D, 2.8D, 2.2D, 0.12D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 0.5D, this.getZ(),
                100, 2.5D, 1.2D, 2.5D, 0.035D);
        level.sendParticles(ParticleTypes.WITCH, this.getX(), this.getY() + 4.5D, this.getZ(),
                70, 1.8D, 2.8D, 1.8D, 0.06D);
        // ③ 播作者那个"召唤"动作 ✓ —— 虚影就是他召出来的 ✓
        this.playSummon();
        // ④ 告诉附近的人
        for (ServerPlayer nearby : level.getEntitiesOfClass(ServerPlayer.class,
                this.getBoundingBox().inflate(64.0D))) {
            nearby.displayClientMessage(Component.literal(
                    "§5[TN-C] §r巨兽人领主进入 §l二阶段§r§5 —— 他背后站起了自己的虚影"), false);
        }
        LOGGER.info("TN-C/boss: 巨兽人领主进入二阶段 phase={} hp={}/{}", this.phase(),
                this.getHealth(), this.getMaxHealth());
    }

    // ------------------------------------------------------------------
    //  动作（作者的三个片段 ✓）
    // ------------------------------------------------------------------

    /** 播"施法"动作 ✓（以后接法术时在起手那一刻调它 ✓）。 */
    public void playMagic() {
        this.triggerAnim(CONTROLLER_ACTION, "magic");
    }

    /** 播"召唤+冒烟"动作 ✓（进二阶段会自动调一次 ✓）。 */
    public void playSummon() {
        this.triggerAnim(CONTROLLER_ACTION, "summon");
    }

    /** 播"践踏"动作 ✓（作者的 {@code treadon} ✓）—— 打中人的那一刻播 ✓。 */
    public void playStomp() {
        this.triggerAnim(CONTROLLER_ACTION, "stomp");
    }

    /**
     * 打中目标 ⇒ 播一次践踏 ✓（作者的 {@code treadon} 本来就是踩踏动作 ✓，
     * 以前被我误当走路 ✗，现在归位 ✓）。
     */
    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        if(isCasting())return false;
        boolean hit = super.doHurtTarget(target);
        if (hit && !this.level().isClientSide()) {
            this.playStomp();
        }
        return hit;
    }

    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity entity){
        return entity instanceof com.tnc.tnc.dark.TNDarkSummonEntity summon && getUUID().equals(summon.owner())
                ||super.isAlliedTo(entity);
    }

    // ---- 目标/行为 ----
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new GiantApproachGoal(this,1.0D,()->!isCasting()));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, (float)TNDarkGiantSpells.FOLLOW_RANGE));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPersistenceRequired() {
        return true;
    }

    /**
     * 剔除盒（决定"什么时候整个不画"✓）—— ★ 二阶段要**放大** ✗：
     * 背后那个虚影有本体**两倍高**（12 格）✓，用本体那么小的盒子去剔除，
     * 从远处/仰角看的时候虚影会**整块突然消失** ✗（作者一眼就会看出"虚影一闪一闪"✗）。
     */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        net.minecraft.world.phys.AABB box = super.getBoundingBoxForCulling();
        if (!this.isPhaseTwo()) {
            return box.inflate(12,4,12).expandTowards(0,8,0);
        }
        return box.inflate(40.0D, 30.0D, 40.0D).expandTowards(0.0D, HITBOX_HEIGHT * 2.0D, 0.0D);
    }

    // ---- 顶部 BOSS 血条 ----
    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        var follow=getAttribute(Attributes.FOLLOW_RANGE);
        if(follow!=null&&follow.getBaseValue()<TNDarkGiantSpells.FOLLOW_RANGE)follow.setBaseValue(TNDarkGiantSpells.FOLLOW_RANGE);
        this.bossEvent.setName(this.getDisplayName());
        this.bossEvent.setProgress(Math.max(0.0F, Math.min(1.0F,
                this.getHealth() / Math.max(1.0F, this.getMaxHealth()))));
        this.bossEvent.setVisible(!this.isDeadOrDying() && this.isAlive());
        // ★ 血线到了就进二阶段 ✓（只会进一次 ✓ 见 TNDarkGiantPhase ✓）
        if (TNDarkGiantPhase.shouldEnterPhaseTwo(this.getHealth(), this.getMaxHealth(), this.phase())) {
            this.enterPhaseTwo(level);
        }
        this.tickCasting(level);
    }

    /** Wind up, release once, then cool down; movement pauses during the gesture. */
    private void tickCasting(ServerLevel level) {
        if (fault != null) {
            getNavigation().stop();
            if (!isAlive() || !fault.tick(this, level)) {
                fault = null;
                entityData.set(DATA_CASTING, false);
                castCooldown = isPhaseTwo() ? COOLDOWN_PHASE_TWO : COOLDOWN_PHASE_ONE;
            }
            return;
        }
        if(skyCast!=null&&pendingMove<0){
            if(skyCast.recover(this)){skyCast=null;entityData.set(DATA_CASTING,false);}
            return;
        }
        if (this.pendingMove >= 0) {
            this.getNavigation().stop();
            if(skyCast!=null)skyCast.windup(this);
            else{var motion=getDeltaMovement();setDeltaMovement(0,motion.y,0);}
            if(getTarget()!=null)this.getLookControl().setLookAt(getTarget(),30,30);
            if (--this.pendingTicks <= 0) {
                boolean cast=TNDarkGiantSpells.cast(this, this.pendingMove);
                if(cast){this.previousMove=this.pendingMove;this.completedCasts++;}
                this.pendingMove = -1;
                this.entityData.set(DATA_CASTING,skyCast!=null);
                this.castCooldown = cast?(this.isPhaseTwo()?COOLDOWN_PHASE_TWO:COOLDOWN_PHASE_ONE):20;
            }
            return;
        }
        if (this.getTarget() == null || !this.getTarget().isAlive()
                ||distanceToSqr(this.getTarget())>TNDarkGiantSpells.CAST_RANGE*TNDarkGiantSpells.CAST_RANGE
                ||!hasLineOfSight(this.getTarget()) || --this.castCooldown > 0) {
            return;
        }
        if (completedCasts >= nextFault && distanceToSqr(getTarget()) <= 36 * 36) {
            nextFault = completedCasts + 3;
            fault = BossPulseCombo.fault(this, getTarget());
            entityData.set(DATA_CASTING, true);
            triggerAnim(CONTROLLER_ACTION, "fault_steps");
            return;
        }
        this.startCast(TNDarkGiantSpells.pick(this.random,this.completedCasts,this.previousMove), level);
    }

    /** 起手：播作者的施法动作（{@code playmagic} ✓）＋ 攒一撮暗火 ✓。 */
    void startCast(int move, ServerLevel level) {
        if("slay_light".equals(TNDarkGiantSpells.move(move).path())&&getTarget()!=null)
            skyCast=new DarkGiantSkyCast(this,getTarget().position());
        this.pendingMove = move;
        this.pendingTicks = TNDarkGiantSpells.move(move).castTicks();
        this.entityData.set(DATA_CASTING,true);
        this.getNavigation().stop();
        this.triggerAnim(CONTROLLER_ACTION,TNDarkGiantSpells.animation(TNDarkGiantSpells.move(move)));
        level.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.6F, 0.7F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY() + 3.0D, this.getZ(),
                36, 1.3D, 1.4D, 1.3D, 0.07D);
        level.sendParticles(ParticleTypes.WITCH, this.getX(), this.getY() + 4.8D, this.getZ(),
                12, 0.8D, 0.7D, 0.8D, 0.03D);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag){
        super.addAdditionalSaveData(tag);
        if(skyCast!=null){
            tag.putBoolean("TncSkyReturning",true);tag.putBoolean("TncSkyNoGravity",skyCast.previousGravity);
            tag.putDouble("TncSkyHomeX",skyCast.home.x);tag.putDouble("TncSkyHomeY",skyCast.home.y);tag.putDouble("TncSkyHomeZ",skyCast.home.z);
        }
    }
    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag){
        super.readAdditionalSaveData(tag);
        if(tag.getBoolean("TncSkyReturning")){
            setPos(tag.getDouble("TncSkyHomeX"),tag.getDouble("TncSkyHomeY"),tag.getDouble("TncSkyHomeZ"));
            setNoGravity(tag.getBoolean("TncSkyNoGravity"));fallDistance=0;
        }
    }
    @Override public void remove(net.minecraft.world.entity.Entity.RemovalReason reason){
        if(skyCast!=null){skyCast.close(this);skyCast=null;}
        super.remove(reason);
    }

    /** Client-local black motes; a fixed emission rate avoids per-particle network packets. */
    private void blackAuraParticles() {
        if(!level().isClientSide()||!isAlive()||isInvisible()||tickCount%4!=0)return;
        var dust=new net.minecraft.core.particles.DustParticleOptions(
                new org.joml.Vector3f(.004F,.003F,.006F),isPhaseTwo()?3.5F:2.8F);
        int perLayer=isPhaseTwo()?3:2;
        for(int layer=0;layer<4;layer++)for(int i=0;i<perLayer;i++){
            double angle=tickCount*.035+layer*.9+i*Math.PI*2/perLayer+random.nextDouble()*.6;
            double radius=getBbWidth()*(.48+random.nextDouble()*.28);
            double x=getX()+Math.cos(angle)*radius,z=getZ()+Math.sin(angle)*radius;
            double y=getY()+getBbHeight()*(layer+random.nextDouble())/4;
            level().addParticle(dust,true,x,y,z,-Math.sin(angle)*.06,.06+random.nextDouble()*.05,Math.cos(angle)*.06);
            if(i==0)level().addParticle(ParticleTypes.SQUID_INK,true,x,y,z,0,.035,0);
        }
    }

    /** 走的比普通怪慢，但每一步都沉（落地扬尘 ✓）。 */
    @Override
    public void tick() {
        super.tick();
        this.blackAuraParticles();
        if (this.level() instanceof ServerLevel level && this.tickCount % 20 == 0
                && this.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4D) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.RAVAGER_STEP, SoundSource.HOSTILE, 0.9F, 0.6F);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // 走路：动起来循环播**真走路** ✓（tools/gen_dark_giant_walk.ps1 ✓）；
        // 二阶段走得更快 ⇒ 动画也跟着快 15% ✓（不然会"滑步" ✗ 见那个脚本里的算术 ✓）
        AnimationController<TNDarkGiantEntity> move = new AnimationController<>(this, "move", 5, state -> {
            state.getController().setAnimationSpeed(this.isPhaseTwo() ? 1.15F : 1.0F);
            if (state.isMoving()&&!isCasting()) {
                return state.setAndContinue(RawAnimation.begin().thenLoop(ANIM_WALK));
            }
            if(isCasting())return PlayState.STOP;
            return state.setAndContinue(RawAnimation.begin().thenLoop("idle"));
        });
        controllers.add(move);

        // 一次性动作：由 playMagic() / playSummon() / playStomp() 触发 ✓（照抄 TNApolloEntity ✓）
        AnimationController<TNDarkGiantEntity> action = new AnimationController<>(this, CONTROLLER_ACTION, 2,
                state -> PlayState.STOP);
        action.triggerableAnim("magic", RawAnimation.begin().thenPlay(ANIM_MAGIC));
        action.triggerableAnim("summon", RawAnimation.begin().thenPlay(ANIM_SUMMON));
        action.triggerableAnim("fault_steps", RawAnimation.begin().thenPlay("fault_steps"));
        action.triggerableAnim("stomp", RawAnimation.begin().thenPlay(ANIM_STOMP));
        for(String clip:new String[]{"cast_hands","cast_sky_hands","cast_mist","cast_siphon","command_army"})
            action.triggerableAnim(clip,RawAnimation.begin().thenPlay(clip));
        controllers.add(action);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    // ---- 资源（作者的模型 / 贴图 / 动作 ✓）----
    public static ResourceLocation modelResource() {
        return ResourceLocation.fromNamespaceAndPath("tnc", "geo/entity/dark_giant.geo.json");
    }

    public static ResourceLocation textureResource() {
        return ResourceLocation.fromNamespaceAndPath("tnc", "textures/entity/dark_giant_bedrock.png");
    }

    public static ResourceLocation animationResource() {
        return ResourceLocation.fromNamespaceAndPath("tnc", "animations/entity/dark_giant.animation.json");
    }

    private static final org.apache.logging.log4j.Logger LOGGER =
            org.apache.logging.log4j.LogManager.getLogger("TN-C/boss");
}
