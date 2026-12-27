package com.tnc.tnc.dark;

import com.tnc.tnc.magic.TNOrbEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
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

import java.util.UUID;

/**
 * <b>暗系第五条链「召唤」的召唤物</b> ✓ —— 小恶魔 / 暗卫 / 暗之统领 / 暗之国王 / 邪神 ✓
 * （作者 2026-10-02："把暗魔法里面的五个召唤物都配上动作吧" ✓；
 * 2026-10-04："暗魔法的召唤流没实装吗" ⇒ 这就是实装 ✓）。
 *
 * <h2>一个类管五档 ✓ —— 档位由**实体类型**决定 ✗ 不是同步字段</h2>
 * 五个 geo 差别很大（5 / 8 / 10 / 11 / 18 骨骼 ✗），所以注册的是**五个实体类型** ✓
 * （{@code tnc:dark_imp} … {@code tnc:evil_god} ✓），渲染器按类型挑 geo/贴图/动画 ✓
 * —— 这样每档还能有自己的名字（小恶魔 / 暗卫 / … ✓）和中英文 lang ✓。
 *
 * <h2>行为（和光系的战斗天使同一套 ✓）</h2>
 * <ul>
 *   <li><b>悬空跟着主人</b> ✓：无重力 + 飞行移动控制 + 飞行寻路（它们是暗影，飘着走 ✓
 *       和 {@code walk} 动画那段"滑行"对得上 ✓）；</li>
 *   <li><b>替你打敌对生物</b> ✓（不打玩家、不打同类召唤物、不打天使/龙/阿波罗 ✓）；</li>
 *   <li>攻击时触发 {@code attack} 动作 ✓、寿命到点播 {@code death} 后消散 ✓。</li>
 * </ul>
 */
public class TNDarkSummonEntity extends Monster implements GeoEntity {

    /** 个头微调（×100 同步 ✓）—— 法术召唤时写入 ✓（默认 1.0 = 模型原尺寸 ✓）。 */
    private static final EntityDataAccessor<Integer> DATA_SCALE =
            SynchedEntityData.defineId(TNDarkSummonEntity.class, EntityDataSerializers.INT);

    private static final double HOVER_DISTANCE = 2.2D;
    private static final EntityDataAccessor<String> SOUL=SynchedEntityData.defineId(TNDarkSummonEntity.class,EntityDataSerializers.STRING);
    private int soulAttack;
    public EntityType<?> soul(){
        String key=entityData.get(SOUL);
        return key.isEmpty()?null:net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.parse(key));
    }
    public void soul(String id){
        entityData.set(SOUL,id);
        setNoAi(true);
        refreshDimensions();
    }
    private net.minecraft.world.level.pathfinder.Path soulRoute;
    private int nextRoute;
    private boolean soulEnemy(LivingEntity e,Player p){
        if(e==this || e instanceof Player || e instanceof TNDarkSummonEntity
                || e instanceof com.tnc.tnc.light.TNAngelEntity || e instanceof com.tnc.tnc.light.TNFightingAngelEntity
                || e instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isTame()
                || !e.isAlive() || e.level()!=level() || e.isSpectator() || !e.isAttackable()
                || e.isAlliedTo(p) || p.isAlliedTo(e) || e.distanceToSqr(p)>32*32)return false;
        return e instanceof net.minecraft.world.entity.monster.Enemy
            || e instanceof net.minecraft.world.entity.Mob mob && mob.getTarget()==p || e==p.getLastHurtMob();
    }

    private void soulStep(ServerLevel w,net.minecraft.server.level.ServerPlayer p) {
        if(!SoulPact.bound(p,this)){discard();return;}
        if(distanceToSqr(p)>40*40){
            teleportTo(p.getX(),p.getY()+.5,p.getZ());
            prey=null;
            soulRoute=null;
        }
        if(prey!=null && !soulEnemy(prey,p)){
            prey=null;
            soulRoute=null;
        }
        if(tickCount==1 || (tickCount+getId())%8==0){
            var nearest=w.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(22),
                e->soulEnemy(e,p) && hasLineOfSight(e)).stream()
                .min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
            if(nearest!=null && nearest!=prey){
                prey=nearest;
                soulRoute=null;
            }
        }
        LivingEntity to=prey==null?p:prey;
        var delta=to.position().subtract(position());
        double range=prey==null?3+getBbWidth()*.5:1.45+(getBbWidth()+to.getBbWidth())*.5;
        double speed=Math.min(.7,Math.max(.12,getAttributeValue(Attributes.MOVEMENT_SPEED)));
        boolean visible=hasLineOfSight(to);
        boolean approach=delta.lengthSqr()>range*range || !visible;
        // NoAI prevents vanilla melee from double-hitting, but also skips vanilla travel.
        // Move once on the server, with block collision, and use flight paths only for detours.
        Vec3 motion=Vec3.ZERO;
        if(approach){
            if(tickCount>=nextRoute && (horizontalCollision || !visible)){
                nextRoute=tickCount+15;
                soulRoute=getNavigation().createPath(to,0);
            }
            if(soulRoute!=null){
                while(!soulRoute.isDone() && distanceToSqr(soulRoute.getNextEntityPos(this))<.16)
                    soulRoute.advance();
                if(soulRoute.isDone())soulRoute=null;
                else delta=soulRoute.getNextEntityPos(this).subtract(position());
            }
            motion=delta.normalize().scale(Math.min(speed,delta.length()));
        }else soulRoute=null;
        setDeltaMovement(motion);
        if(motion.lengthSqr()>0)move(net.minecraft.world.entity.MoverType.SELF,motion);
        if(delta.horizontalDistanceSqr()>.01) {
            setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));
            yBodyRot=yHeadRot=getYRot();
        }
        if(prey!=null && !approach && tickCount>=soulAttack){
            soulAttack=tickCount+Math.max(8,(int)(20/Math.max(.5,getAttributeValue(Attributes.ATTACK_SPEED))));
            swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            float attack=(float)getAttributeValue(Attributes.ATTACK_DAMAGE);
            prey.hurt(damageSources().mobAttack(this),attack>0?attack:1.6f);
        }
    }
    private static final double HOVER_HEIGHT = 1.4D;
    private static final double TELEPORT_DISTANCE = 20.0D;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerId;
    private Vec3 anchor;
    private LivingEntity prey;
    private int nextHunt,started,gesture=-100;
    private int span(){return switch(tier()){case 1->19;case 2->28;case 3->25;case 4->36;default->52;};}
    @Override public void handleEntityEvent(byte event){
        if(event==91)gesture=tickCount;else super.handleEntityEvent(event);
    }
    public double motion(float partial){
        double u=(tickCount-gesture+partial)/span();
        if(u<0||u>1)return 0;
        return u<.32?-.42*Math.sin(u/.32*Math.PI):Math.sin((u-.32)/.68*Math.PI);
    }
    private boolean hostile(LivingEntity e,LivingEntity owner,double reach){
        return e instanceof net.minecraft.world.entity.monster.Enemy && e!=this && e.isAlive() &&
            e.level()==level() && !e.isSpectator() && !e.isAlliedTo(owner) && isValidDarkTarget(e) &&
            distanceToSqr(e)<=reach*reach;
    }
    private void hunt(ServerLevel w,LivingEntity owner){
        int k=tier(),life=span();
        double reach=switch(k){case 1->8;case 2->14;case 3->11;case 4->24;default->72;};
        if(prey==null){
            if(tickCount<nextHunt||tickCount%6!=0||k==5&&tickCount<54)return;
            prey=w.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(reach),
                e->hostile(e,owner,reach)&&(k==5||hasLineOfSight(e))).stream()
                .min(java.util.Comparator.comparingDouble(e->distanceToSqr(e))).orElse(null);
            if(prey==null)return;
            started=tickCount;nextHunt=started+life+10;
            w.broadcastEntityEvent(this,(byte)91);
            com.tnc.tnc.magic.StoneScene.show(w,"hunt",prey.getId(),this,prey.getBoundingBox().getCenter(),life);
        }
        int t=tickCount-started;
        if(t>=life||!hostile(prey,owner,reach+4)){prey=null;return;}
        lookAt(prey,25,20);
        if(k==1&&t==6)setDeltaMovement(prey.position().subtract(position()).normalize().scale(1.04).add(0,.25,0));
        if(t!=(int)Math.round((life-1)*.6))return;
        if(k!=5&&!hasLineOfSight(prey))return;
        double radius=k==5?6:k==3?3.8:0;
        var victims=radius==0?java.util.List.of(prey):w.getEntitiesOfClass(LivingEntity.class,prey.getBoundingBox().inflate(radius),
            e->hostile(e,owner,reach+radius)&&e.distanceToSqr(prey)<=radius*radius);
        for(var v:victims){
            if(k==1&&distanceTo(v)>3.5)continue;
            float damage=(float)getAttributeValue(Attributes.ATTACK_DAMAGE);
            if(!v.hurt(damageSources().mobAttack(this),damage))continue;
            if(k==2||k==4)v.addEffect(new net.minecraft.world.effect.MobEffectInstance(k==2?
                net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN:net.minecraft.world.effect.MobEffects.WITHER,60,k==2?3:1));
            if(k==3||k==5){
                var away=v.position().subtract(position()).multiply(1,0,1).normalize();
                v.push(away.x*.72,k==5?.96:.35,away.z*.72);
            }
        }
    }
    private int lifeTicks;

    public TNDarkSummonEntity(EntityType<? extends TNDarkSummonEntity> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setPersistenceRequired();
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
        this.setCanPickUpLoot(false);
    }

    /**
     * 五档的属性表 ✓（作者没给数值，这张表是我定的 ✓，要改就改这里 ✓）。
     * 档位越高：血越厚、打得越疼 ✓。
     */
    public static AttributeSupplier.Builder createAttributes(int tier) {
        double hp = switch (tier) {
            case 1 -> 20.0D;
            case 2 -> 45.0D;
            case 3 -> 80.0D;
            case 4 -> 130.0D;
            default -> 220.0D;
        };
        double dmg = switch (tier) {
            case 1 -> 4.0D;
            case 2 -> 7.0D;
            case 3 -> 11.0D;
            case 4 -> 15.0D;
            default -> 21.0D;
        };
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, hp)
                .add(Attributes.ATTACK_DAMAGE, dmg)
                .add(Attributes.ATTACK_SPEED,1)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.FLYING_SPEED, 0.6D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.ARMOR, 2.0D * tier);
    }

    /** ★ 档位从**实体类型**读 ✓（一个类管五档 ✓）。 */
    public int tier() {
        EntityType<?> t = this.getType();
        if (t == TNOrbEntities.DARK_IMP.get()) return 1;
        if (t == TNOrbEntities.DARK_GUARD.get()) return 2;
        if (t == TNOrbEntities.DARK_LORD.get()) return 3;
        if (t == TNOrbEntities.DARK_KING.get()) return 4;
        return 5;
    }

    /** 这一档的 geo / 贴图 / 动画 ✓（文件名和档位一一对应 ✓，见 {@code dark/client}）。 */
    public String modelName() {
        return switch (tier()) {
            case 1 -> "dark_imp";
            case 2 -> "dark_guard";
            case 3 -> "dark_lord";
            case 4 -> "dark_king";
            default -> "evil_god";
        };
    }

    public static ResourceLocation geoOf(String name) {
        return ResourceLocation.fromNamespaceAndPath("tnc", "geo/entity/" + name + ".geo.json");
    }

    public static ResourceLocation textureOf(String name) {
        return ResourceLocation.fromNamespaceAndPath("tnc", "textures/entity/" + name + "_bedrock.png");
    }

    public static ResourceLocation animationOf(String name) {
        return ResourceLocation.fromNamespaceAndPath("tnc", "animations/entity/" + name + ".animation.json");
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_SCALE, 100);
        this.entityData.define(SOUL,"");
    }

    public double scale() {
        return this.entityData.get(DATA_SCALE) / 100.0D;
    }

    public void setScale(double scale) {
        this.entityData.set(DATA_SCALE, (int) Math.round(Mth.clamp(scale, 0.1D, 16.0D) * 100.0D));
    }

    @Override
    public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose){
        var original=soul();
        if(original!=null)return original.getDimensions();
        return getType().getDimensions().scale((float)scale());
    }
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key){
        super.onSyncedDataUpdated(key);
        if(DATA_SCALE.equals(key)||SOUL.equals(key))refreshDimensions();
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling(){
        if(tier()==5)return getBoundingBox().inflate(94,38,94).expandTowards(0,195,0);
        return super.getBoundingBoxForCulling().inflate(Math.max(2,scale()*2));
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

    public void setOwner(UUID owner) {
        this.ownerId = owner;
    }

    public UUID owner() {
        return this.ownerId;
    }

    public void setLifetime(int ticks) {
        this.lifeTicks = Math.max(0, ticks);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2,new com.tnc.tnc.boss.GiantApproachGoal(this,1.15D,()->getBbWidth()>4));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15D, true){
            @Override public boolean canUse(){return getBbWidth()<=4&&super.canUse();}
            @Override public boolean canContinueToUse(){return getBbWidth()<=4&&super.canContinueToUse();}
        });
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        // 只打敌对生物 ✓（不打玩家、不打别的暗召/天使/龙/阿波罗 ✓）
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, true,
                this::isValidDarkTarget));
    }

    /** 这个召唤物能打谁 ✓（不打玩家、不打别的召唤物/天使/阿波罗 ✓）。 */
    public boolean isValidDarkTarget(LivingEntity target) {
        // ⚠️ 这里**不能**写 instanceof TNDragonEntity ✗ —— 龙是投射物（不是 LivingEntity ✗），
        //    对 LivingEntity 写"不相干类型的 instanceof"是**编译错误** ✓（而且它本来也进不了这个目标表 ✓）
        if (target instanceof TNDarkSummonEntity || target instanceof com.tnc.tnc.light.TNFightingAngelEntity
                || target instanceof com.tnc.tnc.light.TNAngelEntity
                || target instanceof com.tnc.tnc.boss.TNApolloEntity) {
            return false;
        }
        return this.ownerId == null || !this.ownerId.equals(target.getUUID());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if(soul()!=null)tag.putString("SoulModel",entityData.get(SOUL));
        if (this.ownerId != null) {
            tag.putUUID("Owner", this.ownerId);
        }
        tag.putInt("Life", this.lifeTicks);
        tag.putInt("Scale", this.entityData.get(DATA_SCALE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if(tag.contains("SoulModel"))soul(tag.getString("SoulModel"));
        if (tag.hasUUID("Owner")) {
            this.ownerId = tag.getUUID("Owner");
        }
        this.lifeTicks = tag.getInt("Life");
        if (tag.contains("Scale")) {
            this.entityData.set(DATA_SCALE, tag.getInt("Scale"));
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** 主人的伤害不生效 ✓（自己人 ✗）。 */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (this.ownerId != null && attacker != null && this.ownerId.equals(attacker.getUUID())) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        // 寿命（走 tick 递减 ✓ —— 读档后 tickCount 归零 ✗）
        if (this.lifeTicks > 0) {
            this.lifeTicks--;
            if (this.lifeTicks == 0) {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
                        this.getX(), this.getY() + this.getBbHeight() * 0.5D, this.getZ(),
                        24, 0.5D, 0.6D, 0.5D, 0.03D);
                this.discard();
                return;
            }
        }
        // 暗影拖尾 ✓（黑烟 + 一点灵魂火 ✓）
        if (this.tickCount % 5 == 0) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
                    this.getX(), this.getY() + this.getBbHeight() * 0.5D, this.getZ(),
                    1, 0.3D, 0.35D, 0.3D, 0.006D);
        }
        if (this.ownerId == null) {
            return;
        }
        Entity ownerEntity = level.getEntity(this.ownerId);
        if (!(ownerEntity instanceof LivingEntity owner) || !owner.isAlive() || owner.level() != this.level()) {
            this.discard();
            return;
        }
        if(getPersistentData().getBoolean("TncPactCompanion")
                && (!(owner instanceof net.minecraft.server.level.ServerPlayer summoner)
                || !SoulPact.companionBound(summoner,this))){
            discard();
            return;
        }
        if(soul()!=null && owner instanceof net.minecraft.server.level.ServerPlayer master){
            soulStep(level,master);
            return;
        }
        if(owner instanceof Player){
            if(tier()==5){
                setNoGravity(true);setDeltaMovement(Vec3.ZERO);
                if(anchor==null){
                    anchor=position();
                    getNavigation().stop();
                    goalSelector.removeAllGoals(goal->true);
                    targetSelector.removeAllGoals(goal->true);
                    setTarget(null);
                }
                setPos(anchor);
            }
            hunt(level,owner);
            if(tier()==5||prey!=null)return;
        }
        if(owner instanceof net.minecraft.world.entity.Mob ownerMob){
            LivingEntity commanded=ownerMob.getTarget();
            this.setTarget(commanded!=null&&commanded.isAlive()&&commanded!=this&&!commanded.isAlliedTo(owner)?commanded:null);
        }
        double escort=owner instanceof com.tnc.tnc.boss.TNDarkGiantEntity?owner.getBbWidth()+4:tier()==5?23:HOVER_DISTANCE;
        double d = this.distanceTo(owner);
        if (d > TELEPORT_DISTANCE+(owner instanceof net.minecraft.world.entity.Mob||tier()==5?escort:0)) {
            this.getNavigation().stop();
            this.teleportTo(owner.getX()+(owner instanceof net.minecraft.world.entity.Mob||tier()==5?escort:0), owner.getY() + HOVER_HEIGHT, owner.getZ());
        } else if (this.getTarget() == null) {
            double angle = Math.toRadians(owner.getYRot() + 135.0F);
            this.getMoveControl().setWantedPosition(
                    owner.getX() + Math.cos(angle) * escort,
                    owner.getY() + HOVER_HEIGHT + Math.sin(this.tickCount * 0.09D) * 0.15D,
                    owner.getZ() + Math.sin(angle) * escort, 1.0D);
        } else if (this.tickCount % 20 == 0) {
            this.triggerAnim("action", "attack");
        }
    }

    @Override
    public void die(DamageSource source) {
        this.triggerAnim("action", "death");
        super.die(source);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // 体态：移动播 walk（滑行 ✓）、静止播 idle ✓
        controllers.add(new AnimationController<>(this, "move", 4, state ->
                state.setAndContinue(RawAnimation.begin().thenLoop(
                        this.walkAnimation.isMoving() || this.getDeltaMovement().lengthSqr() > 0.0025D
                                ? "walk" : "idle"))));
        // 一次性动作 ✓（动作文件是这一档自己那份 ✓）
        AnimationController<TNDarkSummonEntity> action = new AnimationController<>(this, "action", 2,
                state -> PlayState.STOP);
        action.triggerableAnim("attack", RawAnimation.begin().thenPlay("attack"));
        action.triggerableAnim("cast", RawAnimation.begin().thenPlay("cast"));
        action.triggerableAnim("death", RawAnimation.begin().thenPlay("death"));
        controllers.add(action);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }
}
