package com.tnc.tnc.warrior;

import static com.tnc.tnc.warrior.WarriorQiFlight.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Server-authoritative waves and free-flying blades. One hit ledger per release. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid="tnc")
public final class WarriorWaves {

    static final int WOUND_TICKS=240, MAX_STACKS=5;
    private record WoundKey(UUID owner, UUID target) {}
    private record Wound(int stacks,long until,long nextPulse) {}
    private static final Map<ServerLevel,Map<WoundKey,Wound>> WOUNDS=new java.util.HashMap<>();

    private WarriorWaves() {
    }

    public enum Kind {
        /** 竖直月牙，飞在半空。 */
        AIR,
        /** 贴地新月，横扫地面。 */
        GROUND
    }

    /**
     * 一招的剑气规格。
     *
     * @param kind     形态
     * @param range    飞行距离（格）
     * @param speed    每 tick 前进的格数
     * @param damage   伤害倍率（乘玩家攻击力）
     * @param halfWidth 判定半宽（格）：路过时离中心线多近算被打到
     * @param core     内芯颜色（亮）
     * @param edge     外圈颜色（暗）
     */
    public record Spec(Kind kind, double range, double speed, float damage, double halfWidth,
                       float[] core, float[] edge) {
    }

    private static final float[] SWORD_CORE = {0.78f, 0.94f, 1.0f};
    private static final float[] SWORD_EDGE = {0.22f, 0.46f, 0.86f};
    private static final float[] GREAT_CORE = {1.0f, 0.72f, 0.24f};
    private static final float[] GREAT_EDGE = {0.30f, 0.20f, 0.14f};
    private static final float[] HAMMER_CORE = {1.0f, 0.86f, 0.46f};
    private static final float[] HAMMER_EDGE = {0.42f, 0.30f, 0.16f};
    private static final float[] SPEAR_CORE = {0.80f, 1.0f, 0.92f};
    private static final float[] SPEAR_EDGE = {0.16f, 0.62f, 0.52f};

    private static final Map<String, Spec> SPECS = Map.ofEntries(
            // 长剑：细月牙剑气
            Map.entry("sword_combo_1", new Spec(Kind.AIR, 5.0, 0.95, 0.55f, 1.0, SWORD_CORE, SWORD_EDGE)),
            Map.entry("sword_combo_2", new Spec(Kind.AIR, 4.2, 1.05, 0.45f, 1.3, SWORD_CORE, SWORD_EDGE)),
            Map.entry("sword_combo_3", new Spec(Kind.AIR, 6.0, 1.10, 0.60f, 1.1, SWORD_CORE, SWORD_EDGE)),
            Map.entry("sword_combo_6", new Spec(Kind.AIR, 12.0, 1.10, 0.70f, 1.4, SWORD_CORE, SWORD_EDGE)),
            // 重剑：贴地剑波（例图那一张）
            Map.entry("greatsword_combo_1", new Spec(Kind.GROUND, 7.0, 0.55, 0.80f, 1.8, GREAT_CORE, GREAT_EDGE)),
            Map.entry("greatsword_combo_2", new Spec(Kind.GROUND, 7.0, 0.50, 0.90f, 1.9, GREAT_CORE, GREAT_EDGE)),
            Map.entry("greatsword_combo_5", new Spec(Kind.GROUND, 9.0, 0.60, 1.00f, 2.2, GREAT_CORE, GREAT_EDGE)),
            Map.entry("greatsword_combo_6", new Spec(Kind.GROUND, 6.0, 0.60, 0.70f, 1.8, GREAT_CORE, GREAT_EDGE)),
            // 战锤：贴地冲击波
            Map.entry("hammer_combo_2", new Spec(Kind.GROUND, 7.0, 0.55, 0.85f, 2.0, HAMMER_CORE, HAMMER_EDGE)),
            Map.entry("hammer_combo_5", new Spec(Kind.GROUND, 8.0, 0.55, 0.95f, 2.1, HAMMER_CORE, HAMMER_EDGE)),
            // 长枪：又细又快的枪气
            Map.entry("spear_combo_1", new Spec(Kind.AIR, 7.0, 1.35, 0.60f, 0.7, SPEAR_CORE, SPEAR_EDGE)),
            Map.entry("spear_combo_2", new Spec(Kind.AIR, 8.0, 1.45, 0.55f, 0.7, SPEAR_CORE, SPEAR_EDGE)));

    private record Wave(ResourceKey<Level> dimension, Vec3 origin, Vec3 dir, Spec spec, float damage,
                        UUID owner, long startedAt, boolean crescent, WarriorQiFlight flight, Set<Integer> hit) {
    }

    record Shot(WarriorQiFlight flight, double damage, double width, double speed) {}
    private static final Shot FRONT=new Shot(WAVE,1,1,1);
    private static final Shot POINT=new Shot(JIAN,1,.58,1.16);
    private static final List<Shot> SINGLE=List.of(FRONT);

    static List<Shot> shotPlan(WarriorWaveStyle style,WarriorSkill skill) {
        if (style==null || skill==null || skill.slot()<3 || specFor(skill)==null) return SINGLE;
        int slot=skill.slot();
        return switch(style) {
            case SWORD -> slot==6
                    ? flank(FRONT,FEATHER_LEFT,FEATHER_RIGHT,.65,.42,1.08)
                    : flank(isCrescent(skill)?FRONT:POINT,SPLIT_LEFT,SPLIT_RIGHT,.62,.45,.91);
            case SABRE -> flank(FRONT,RETURN_LEFT,RETURN_RIGHT,.62,.63,1.13);
            case GREAT -> slot==6 ? flank(FRONT,SPLIT_LEFT,SPLIT_RIGHT,.65,.64,1.12) : SINGLE;
            case GUANDAO -> flank(FRONT,CROSS_LEFT,CROSS_RIGHT,.58,.58,1.13);
            case SPEAR -> flank(FRONT,PIN_LEFT,PIN_RIGHT,.55,.36,1);
            case HALBERD -> flank(FRONT,CROSS_LEFT,CROSS_RIGHT,.6,.52,1.12);
            case SCYTHE -> List.of(new Shot(RETURN_LEFT,1,.85,1),new Shot(RETURN_RIGHT,1,.85,1));
            default -> SINGLE;
        };
    }
    private static List<Shot> flank(Shot point,WarriorQiFlight left,WarriorQiFlight right,
                                    double damage,double width,double speed) {
        return List.of(point,new Shot(left,damage,width,speed),new Shot(right,damage,width,speed));
    }

    /** The launch snapshot fixes both the aim and the range. No client-side target search. */
    private static Vec3 featherAim(ServerPlayer player,Vec3 origin,Vec3 facing,double range,double speed) {
        LivingEntity best=null;
        double bestScore=Double.MAX_VALUE;
        for(var candidate:WarriorComboService.targets(player,range)) {
            if(!(candidate instanceof net.minecraft.world.entity.monster.Enemy ||
                 candidate instanceof TestDummyEntity || candidate instanceof WeaponChampionEntity)) continue;
            Vec3 delta=candidate.getBoundingBox().getCenter().subtract(origin);
            double distance=delta.length(), alignment=delta.normalize().dot(facing);
            if(distance<4 || alignment<.87) continue;
            double score=distance+36*(1-alignment);
            if(score<bestScore){ best=candidate; bestScore=score; }
        }
        if(best==null)return facing.scale(range);
        Vec3 offset=best.getBoundingBox().getCenter().subtract(origin);
        Vec3 lead=best.getDeltaMovement().multiply(1,0,1).scale(Math.min(6,offset.length()/speed));
        if(lead.lengthSqr()>2.25)lead=lead.normalize().scale(1.5);
        Vec3 aim=offset.add(lead);
        return aim.normalize().scale(Math.min(range,aim.length()+.35));
    }

    private static final List<Wave> ACTIVE = new ArrayList<>();
    private static boolean warned;
    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    /** 这一招要不要带剑气/剑波；没有就不发。 */
    static void onFinisher(ServerPlayer player, WarriorSkill skill, double reach) {
        Spec spec = specFor(skill);
        if (spec == null || player == null) {
            return;
        }
        double yaw = Math.toRadians(player.getYRot());
        Vec3 dir = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)).normalize();
        Vec3 origin = player.position().add(0,.35,0).add(dir.scale(.8));
        float base = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        boolean crescent=isCrescent(skill);
        var stack=player.getMainHandItem();
        var key=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        String element=stack.hasTag()?stack.getTag().getString(WindInfusion.ELEMENT_KEY):"";
        // ★ 2026-11-08 领域法术：剑波也跟着领域换色（雷＝紫电、暗＝近黑）✓
        String domain=com.tnc.tnc.magic.domain.DomainSpells.activeElementId(player);
        if(domain!=null)element=domain;
        String path=key==null?"":key.getPath();
        var appearance=WarriorTrailAppearance.of(path,skill.family(),element);
        var pattern=WarriorWaveStyle.select(path,skill.family().name());
        long started = player.level().getGameTime();
        Set<Integer> hit=new HashSet<>();
        Vec3 aim=null;
        double distance=Math.min(128,spec.range()*Math.max(1,reach));
        for (Shot shot : shotPlan(pattern.style(),skill)) {
            var flight=shot.flight();
            boolean flying=flight!=WAVE;
            Vec3 start=flying?origin.add(0,.82,0):origin;
            Vec3 shotDir=dir;
            double speed=flying?Math.max(1.02,spec.speed())*shot.speed():spec.speed();
            double range=flying?Math.min(28,Math.max(12,distance)):distance;
            if(flight.returning())range=Math.min(34,Math.max(16,distance*1.45));
            if(flight.feather()){
                if(aim==null)aim=featherAim(player,start,dir,Math.min(20,range),speed);
                shotDir=aim.normalize();
                range=aim.length();
            }
            // Do not let the initial hand-to-muzzle offset skip a thin wall.
            if(blocked(player.serverLevel(),start.subtract(dir.scale(.8)),start))continue;
            Spec shotSpec=new Spec(flying?Kind.AIR:spec.kind(),range,speed,spec.damage()*(float)shot.damage(),
                    flying?shot.width():spec.halfWidth(),spec.core(),spec.edge());
            ACTIVE.add(new Wave(player.level().dimension(),start,shotDir,shotSpec,base*shotSpec.damage(),
                    player.getUUID(),started,crescent,flight,hit));
            com.tnc.tnc.network.MagicStoneNetwork.CHANNEL.send(
                    net.minecraftforge.network.PacketDistributor.NEAR.with(() ->
                            new net.minecraftforge.network.PacketDistributor.TargetPoint(start.x,start.y,start.z,
                                    96,player.level().dimension())),
                    new WarriorWavePacket(player.level().dimension().location(),start,shotDir,
                            shotSpec.kind()==Kind.GROUND,crescent,speed,range,shotSpec.halfWidth(),
                            flight.pack(appearance.core()),pattern.pack(appearance.shell()),started,skill.animation()));
        }
        player.serverLevel().playSound(null, player.blockPosition(),
                spec.kind() == Kind.GROUND ? SoundEvents.GENERIC_EXPLODE : SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, spec.kind() == Kind.GROUND ? 0.45f : 0.8f,
                spec.kind() == Kind.GROUND ? 0.85f : 1.35f);
    }

    /** Own level hook: removing arrow particle code must never remove moving damage simulation. */
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void levelTick(net.minecraftforge.event.TickEvent.LevelTickEvent event) {
        if(event.phase==net.minecraftforge.event.TickEvent.Phase.END && event.level instanceof ServerLevel level) {
            tick(level,level.getGameTime());
            tickWounds(level);
        }
    }
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void stopped(net.minecraftforge.event.server.ServerStoppedEvent event){ACTIVE.clear();WOUNDS.clear();warned=false;}
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void unloaded(net.minecraftforge.event.level.LevelEvent.Unload event){
        if(event.getLevel() instanceof ServerLevel level){
            ACTIVE.removeIf(w->w.dimension.equals(level.dimension()));
            WOUNDS.remove(level);
        }
    }
    public static Spec specFor(WarriorSkill skill) {
        if(isCrescent(skill))return SPECS.get("sword_combo_6");
        if(skill==null || skill.ranged() || !skill.family().melee() || skill.slot()==1 || skill.slot()==2 || skill.backsteps())return null;
        Spec original=SPECS.get(skill.id());if(original!=null)return original;
        return switch(skill.family()) {
            case LONGSWORD->SPECS.get("sword_combo_1");
            case GREATSWORD->SPECS.get("greatsword_combo_1");
            case HAMMER->SPECS.get("hammer_combo_2");
            case SPEAR->SPECS.get("spear_combo_1");
            default->null;
        };
    }
    /** The late sword finishers throw a separate scimitar-shaped travelling edge. */
    static boolean isCrescent(WarriorSkill skill) {
        return skill != null && skill.family() == WarriorWeaponFamily.LONGSWORD
                && ("sword_combo_6".equals(skill.id()) || "sword_combo_7".equals(skill.id()));
    }

    /** Horizontal normal plus vertical lift, also used by the client for curved flight. */
    public static Vec3 position(Vec3 origin,Vec3 dir,WarriorQiFlight flight,double distance,double range) {
        if(flight==WAVE)return origin.add(dir.scale(Math.min(range,Math.max(0,distance))));
        var offset=flight.at(distance,range);
        Vec3 side=new Vec3(-dir.z,0,dir.x).normalize();
        return origin.add(dir.scale(offset.forward())).add(side.scale(offset.side())).add(0,offset.up(),0);
    }

    private static boolean blocked(Level level,Vec3 from,Vec3 to) {
        return level.clip(new net.minecraft.world.level.ClipContext(from,to,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,null)).getType()!=net.minecraft.world.phys.HitResult.Type.MISS;
    }

    static void tick(ServerLevel level,long now) {
        var it=ACTIVE.iterator();
        while(it.hasNext()){
            Wave wave=it.next();
            if(!wave.dimension.equals(level.dimension()))continue;
            if(!(level.getEntity(wave.owner) instanceof ServerPlayer player) || !player.isAlive()){
                it.remove();
                continue;
            }
            double age=now-wave.startedAt,speed=wave.spec.speed(),range=wave.spec.range();
            if(age<0 || (age-1)*speed>=range){it.remove();continue;}
            Vec3 previous=position(wave.origin,wave.dir,wave.flight,(age-1)*speed,range);
            Vec3 center=position(wave.origin,wave.dir,wave.flight,age*speed,range);
            if(blocked(level,previous,center)){it.remove();continue;}
            try {
                damage(level,player,wave,previous,center);
            } catch(RuntimeException error) {
                it.remove();
                if(!warned) {
                    warned=true;
                    LOGGER.error("[tnc] 剑气结算出错，已丢弃这一道波：",error);
                }
                continue;
            }
            if(age*speed>=range)it.remove();
        }
    }

    private static void damage(ServerLevel level,ServerPlayer player,Wave wave,Vec3 previous,Vec3 center) {
        boolean flying=wave.flight!=WAVE,ground=wave.spec.kind()==Kind.GROUND;
        double radius=wave.spec.halfWidth();
        double reach=Math.max(1.2,radius+.6);
        Vec3 side=new Vec3(-wave.dir.z,0,wave.dir.x);
        AABB box=flying?new AABB(previous,center).inflate(radius)
                :new AABB(center.x-reach,center.y-1,center.z-reach,center.x+reach,center.y+(ground?1:1.9),center.z+reach);
        for(var target : level.getEntitiesOfClass(LivingEntity.class,box,
                e -> !wave.hit.contains(e.getId()) && WarriorComboService.validTarget(player,e))) {
            if(flying){
                var hull=target.getBoundingBox().inflate(radius);
                if(!hull.contains(previous) && !hull.contains(center) && hull.clip(previous,center).isEmpty())continue;
            }else{
                Vec3 offset=target.position().subtract(center);
                double along=offset.dot(wave.dir);
                if(along<-.8 || along>1.4 || Math.abs(offset.dot(side))>reach)continue;
            }
            if(!player.hasLineOfSight(target))continue;
            if(target.hurt(player.damageSources().playerAttack(player),wave.damage)){
                wave.hit.add(target.getId());
                if(wave.crescent)applyCrescentWound(player,target);
                Vec3 direction=flying && !previous.equals(center)?center.subtract(previous).normalize():wave.dir;
                Vec3 push=direction.scale(ground?.75:.45).add(0,.18,0);
                target.push(push.x,push.y,push.z);
                WarriorCombatEffects.hitSpark(player,target,false);
            }
        }
    }

    static int woundStacks(ServerPlayer player,LivingEntity target) {
        var level=player.serverLevel();
        var wound=WOUNDS.getOrDefault(level,Map.of()).get(new WoundKey(player.getUUID(),target.getUUID()));
        return wound==null || level.getGameTime()>=wound.until()?0:wound.stacks();
    }

    private static void applyCrescentWound(ServerPlayer player,LivingEntity target) {
        if(!target.isAlive())return;
        var level=player.serverLevel();
        long now=level.getGameTime();
        var wounds=WOUNDS.computeIfAbsent(level,ignored->new java.util.HashMap<>());
        var key=new WoundKey(player.getUUID(),target.getUUID());
        var old=wounds.get(key);
        boolean refresh=old!=null && old.until()>now;
        int count=refresh?Math.min(MAX_STACKS,old.stacks()+1):1;
        wounds.put(key,new Wound(count,now+WOUND_TICKS,refresh?old.nextPulse():now+20));
        WarriorExecutionFx.send(player,target,0,WOUND_TICKS);
        player.displayClientMessage(net.minecraft.network.chat.Component.literal("§b毁伤 × "+count+" §7· 12 秒"),true);
    }

    // Track only wounded pairs. Refreshing a cut never pushes its next pulse back.
    private static void tickWounds(ServerLevel level) {
        var wounds=WOUNDS.get(level);
        if(wounds==null)return;
        long now=level.getGameTime();
        var it=wounds.entrySet().iterator();
        while(it.hasNext()){
            var entry=it.next();
            var key=entry.getKey();
            var wound=entry.getValue();
            if(now<wound.nextPulse() && now<wound.until())continue;
            if(now>wound.until() || !(level.getEntity(key.owner()) instanceof ServerPlayer player)
                    || !player.isAlive() || player.isSpectator()
                    || !(level.getEntity(key.target()) instanceof LivingEntity target)
                    || !target.isAlive() || !WarriorComboService.validTarget(player,target)){
                it.remove();continue;
            }
            if(now>=wound.nextPulse()){
                float amount=Math.min(24f,target.getMaxHealth()*.006f*wound.stacks());
                target.hurt(player.damageSources().playerAttack(player),amount);
                entry.setValue(new Wound(wound.stacks(),wound.until(),now+20));
            }
            if(now>=wound.until())it.remove();
        }
        if(wounds.isEmpty())WOUNDS.remove(level);
    }

    /** 当前有多少道剑气在飞（GameTest/调试用）。 */
    public static int activeCount() {
        return ACTIVE.size();
    }
    static long activeCount(UUID owner){return ACTIVE.stream().filter(w->w.owner.equals(owner)).count();}

}
