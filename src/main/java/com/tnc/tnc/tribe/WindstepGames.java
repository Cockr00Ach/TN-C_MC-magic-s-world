package com.tnc.tnc.tribe;

import com.tnc.tnc.titles.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.inventory.HorseInventoryMenu;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static com.tnc.tnc.tribe.ArcheryRules.*;

/** One rider per court. Players on the range each have their own five-arrow scorecard. */
@Mod.EventBusSubscriber(modid="tnc")
public final class WindstepGames {
    private static final Map<ServerPlayer,Match> ACTIVE=new HashMap<>();
    private static final String LOAN="tnc.windstep_loan", SHOT="tnc.contest_arrow";

    static boolean active(ServerPlayer p) {return ACTIVE.containsKey(p);}
    static void quit(ServerPlayer p) {
        Match match=ACTIVE.remove(p);
        if(match!=null) match.clear();
    }
    private static void tell(ServerPlayer p,String s) {p.sendSystemMessage(Component.literal("§6逐风  §f"+s));}
    private static void hint(ServerPlayer p,String s) {p.displayClientMessage(Component.literal("§e"+s),true);}

    static void enter(ServerPlayer p, Resident n) {
        boolean ride=n.role==Role.MARSHAL;
        if(ride&&!Titles.earned(p,Title.FEATHER)){n.say(p,"先找巡哨或箭架赢下五靶赛。");return;}
        if(!(p.getMainHandItem().getItem() instanceof BowItem)||p.isPassenger()||p.isSleeping()
                ||!p.isCreative()&&p.getProjectile(p.getMainHandItem()).isEmpty()){
            n.say(p,"请先下马，主手持弓并备好箭再来。");return;
        }
        if(ACTIVE.values().stream().anyMatch(m->m.level==p.level()&&m.home.equals(n.home()))){
            n.say(p,"场内正在比试，请稍候。");return;
        }
        Match game=ride?new Duel(p,n.home()):new Targets(p,n.home());
        if(game.start(p)) ACTIVE.put(p,game);
        else {game.clear();n.say(p,"场地被占用或尚未加载，请清空通道后再试。");}
    }

    private abstract static class Match {
        final ServerLevel level;
        final BlockPos home;
        final long start;
        AbstractArrow arrow;
        int age;
        Match(ServerPlayer p,BlockPos home){
            level=p.serverLevel();this.home=home;start=level.getGameTime();
        }
        abstract boolean start(ServerPlayer p);
        abstract void tick(ServerPlayer p);
        abstract boolean canFire(ServerPlayer p);
        abstract void impact(ServerPlayer p,HitResult hit);
        void clear(){
            if(arrow!=null) arrow.discard();
        }
        void finish(ServerPlayer p,String message,Title won) {
            quit(p);
            if(won!=null) Titles.tribal(p,won,won==Title.RIDER?GOAL:1);
            tell(p,message);
            level.playSound(null,p.blockPosition(),won==null?SoundEvents.NOTE_BLOCK_BASS.value():SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS,.8f,1);
        }
        void movePlayer(ServerPlayer p,Vec3 at,float angle){
            p.getAbilities().flying=false;
            p.onUpdateAbilities();
            p.teleportTo(level,at.x,at.y,at.z,angle,0);
            p.setDeltaMovement(Vec3.ZERO); p.fallDistance=0;
        }
    }

    private static final class Targets extends Match {
        final Round round=new Round();
        final Vec3 line;
        int fired;
        Resident archer;
        Vec3 mark;
        int playerRings, otherRings, flight;
        Targets(ServerPlayer p,BlockPos home){
            super(p,home);
            line=Vec3.atBottomCenterOf(home.offset(3,1,0));
        }
        boolean start(ServerPlayer p) {
            if(!level.hasChunksAt(home.offset(2,0,-14),home.offset(21,7,14))
                    ||!level.noCollision(p,p.getBoundingBox().move(line.subtract(p.position())))
                    ||!level.getBlockState(home.offset(3,0,0)).isSolid())return false;
            Vec3 post=line.add(0,0,-4);
            if (!level.noCollision(Role.OUTRIDER.type.getAABB(post.x,post.y,post.z)))return false;
            archer=Resident.rival(level,home,post);
            if(archer==null)return false;
            archer.setCustomName(Component.literal("白羽巡哨"));
            archer.setYRot(-90);archer.setYBodyRot(-90);archer.setYHeadRot(-90);
            movePlayer(p,line,-90);
            tell(p,"白羽五靶赛  §e由左至右各一箭§f，金光标出当前靶。每靶满分 10 环，脱靶 0 环，总分超过巡哨获胜。限时 90 秒，请留在射击线。");
            return true;
        }
        @Override void clear(){
            super.clear();
            if(archer!=null)archer.discard();
        }
        boolean atLine(ServerPlayer p){return p.position().distanceToSqr(line)<=9&&!p.isPassenger();}
        boolean canFire(ServerPlayer p){return mark==null&&atLine(p);}
        void tick(ServerPlayer p){
            if(!atLine(p)||age>=LIMIT||!archer.isAlive()){finish(p,"离开射击线或超时，本局结束。",null);return;}
            if(mark!=null){
                Vec3 origin=archer.position().add(0,1.96,0);
                Vec3 point=origin.lerp(mark,++flight/10.0);
                level.sendParticles(ParticleTypes.CRIT,point.x,point.y,point.z,5,.05,.05,.05,.01);
                if(flight>=10){mark=null;settle(p,playerRings,otherRings);}
                return;
            }
            if(arrow!=null&&(arrow.isRemoved()||age-fired>=40)){
                arrow.discard();arrow=null;impact(p,null);return;
            }
            if(age%5==0) {
                level.sendParticles(p,ParticleTypes.END_ROD,true,home.getX()+19.87,home.getY()+4.5,
                        home.getZ()+.5+targetZ(round.shots),4,.02,.14,.14,0);
                hint(p,"第 "+(round.shots+1)+" / 5 靶     你 "+round.points+"  ·  巡哨 "+round.rival+"     "+((LIMIT-age+19)/20)+" 秒");
            }
        }
        void impact(ServerPlayer p,HitResult hit) {
            int score=0;
            if(hit instanceof BlockHitResult b && b.getBlockPos().getX()==home.getX()+20
                    && b.getDirection()==net.minecraft.core.Direction.WEST) {
                Vec3 at=b.getLocation();
                score=rings(round.shots,at.y-home.getY(),at.z-home.getZ());
            }
            // The patrol aims near the centre. Score both impacts against the same rings.
            double angle=level.random.nextDouble()*Math.PI*2;
            double radius=.10+level.random.nextDouble()*1.15;
            mark=Vec3.atLowerCornerOf(home).add(19.98,4.5+Math.cos(angle)*radius,
                    targetZ(round.shots)+.5+Math.sin(angle)*radius);
            playerRings=score;
            otherRings=rings(round.shots,mark.y-home.getY(),mark.z-home.getZ());
            flight=0;
            Vec3 aim=mark.subtract(archer.position());
            float yaw=(float)Math.toDegrees(Math.atan2(-aim.x,aim.z));
            archer.setYRot(yaw);archer.setYHeadRot(yaw);archer.setYBodyRot(yaw);
            archer.triggerAnim("body","signal");
            level.playSound(null,archer.blockPosition(),SoundEvents.ARROW_SHOOT,SoundSource.NEUTRAL,.7f,1);
        }
        private void settle(ServerPlayer p, int score,int other){
            int result=round.record(score,other);
            tell(p,"第 "+round.shots+" 靶    "+(score==0?"脱靶":score+" 环")+"    巡哨 "+other+" 环    §e总分 "+round.points+" 比 "+round.rival);
            if(score>0)level.playSound(null,p.blockPosition(),SoundEvents.ARROW_HIT_PLAYER,SoundSource.PLAYERS,.65f,.65f+score*.09f);
            if(result!=0)finish(p,result>0?"五靶赛胜出！带上弓箭去找裁判领马。":"平分或落后，巡哨守擂成功。再来一局吧！",result>0?Title.FEATHER:null);
        }
    }

    private static final class Duel extends Match {
        final RidingCourt court;
        Horse horse;
        Resident rival;
        Vec3 aim, bolt, velocity, previous;
        int hits, enemy, nextShot=READY+32, reverseAt, direction=1, dodgeUntil;
        Duel(ServerPlayer p,BlockPos home){super(p,home);court=RidingCourt.at(level,home);}
        boolean start(ServerPlayer p) {
            Vec3 center=court.center();
            BlockPos mid=BlockPos.containing(center);
            if(!level.hasChunksAt(mid.offset(-court.width()-1,0,-16),mid.offset(court.width()+1,4,16)))return false;
            Vec3 a=center.add(-court.width()*.63,0,3), b=center.add(court.width()*.63,0,-3);
            for(Vec3 pos:List.of(a,b)){
                if(!level.noCollision(new AABB(pos.x-.8,pos.y,pos.z-.8,pos.x+.8,pos.y+4,pos.z+.8))
                        || !level.getBlockState(BlockPos.containing(pos).below()).isSolid())return false;
            }
            horse=EntityType.HORSE.create(level);
            if(horse==null)return false;
            horse.moveTo(a.x,a.y,a.z,-120,0);
            horse.setTamed(true);horse.setOwnerUUID(p.getUUID());horse.equipSaddle(null);
            horse.setInvulnerable(true);horse.setCustomName(Component.literal("逐风赛马"));
            horse.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.265);
            horse.getPersistentData().putBoolean(LOAN,true);
            if(!level.addFreshEntity(horse))return false;
            rival=Resident.rival(level,home,b);
            if(rival==null)return false;
            movePlayer(p,a,-120);
            if(!p.startRiding(horse,true))return false;
            previous=p.position();
            tell(p,"骑射对决  §e先中五箭获胜§f，限时 90 秒。§c越过红线、下马或换马立即判负。§f留意射手的金光，及时变向。比赛只计分。");
            return true;
        }
        @Override void clear(){
            super.clear();
            if(horse!=null){horse.ejectPassengers();horse.discard();}
            if(rival!=null)rival.discard();
        }
        boolean inside(ServerPlayer p){return court.contains(horse.position())&&court.contains(p.position());}
        boolean canFire(ServerPlayer p){return age>=READY&&p.getVehicle()==horse&&inside(p);}
        void tick(ServerPlayer p){
            boolean mounted=horse.isAlive()&&p.getVehicle()==horse;
            if(!mounted||!inside(p)||!rival.isAlive()||age>=READY+LIMIT) {
                finish(p,!mounted?"下马或换马，骑射判负。":!inside(p)?"越过红线，骑射判负。":"比赛时间到或对手离场，本局结束。",null);return;
            }
            court.glow(level,age);
            if(age<READY){hint(p,"红线内骑射    "+((READY-age+19)/20)+" 秒后开始");previous=p.position();return;}
            steer(p);
            if(age==nextShot-10) {
                rival.triggerAnim("body","signal");
                Vec3 lead=p.position().subtract(previous);
                double time=10+rival.distanceTo(p)/1.35;
                aim=p.position().add(0,.94,0).add(lead.x*time*.91,0,lead.z*time*.91);
                level.playSound(null,rival.blockPosition(),SoundEvents.CROSSBOW_LOADING_END,SoundSource.NEUTRAL,1,1);
            }
            if(aim!=null){
                level.sendParticles(ParticleTypes.END_ROD,rival.getX(),rival.getEyeY(),rival.getZ(),3,.18,.15,.18,.01);
                if(age>=nextShot) {
                    bolt=rival.position().add(0,1.9,0);
                    velocity=aim.subtract(bolt).normalize().scale(1.35);
                    aim=null;
                    nextShot=age+35+level.random.nextInt(12);
                    level.playSound(null,rival.blockPosition(),SoundEvents.ARROW_SHOOT,SoundSource.NEUTRAL,1,.85f);
                }
            }
            previous=p.position();
            if(bolt!=null&&advanceBolt(p))return;
            if(age%4==0)hint(p,"骑射    你 "+hits+"  ·  射手 "+enemy+"    "+((READY+LIMIT-age+19)/20)+" 秒"+(aim!=null?"    §c快变向！":""));
        }

        // Blend tangential strafing with range control. Dodge when the rider releases a shot.
        void steer(ServerPlayer p){
            if(age>=reverseAt){direction=-direction;reverseAt=age+24+level.random.nextInt(35);}
            Vec3 toward=p.position().subtract(rival.position()).multiply(1,0,1);
            double range=toward.length();
            Vec3 forward=range<.01?new Vec3(0,0,1):toward.normalize();
            Vec3 lateral=new Vec3(-forward.z,0,forward.x);
            Vec3 d=rival.position().subtract(court.center());
            Vec3 desired=lateral.scale(direction).add(forward.scale(Math.max(-1,Math.min(1,(range-13)*.24))))
                    .add(-edge(d.x,court.width()),0,-edge(d.z,15));
            double speed=age<dodgeUntil?.47:aim!=null?.19:.325;
            for(Vec3 option:List.of(desired,d.scale(-1),lateral.scale(-direction),forward)){
                Vec3 step=option.normalize().scale(speed);
                Vec3 next=rival.position().add(step);
                if(court.contains(next)&&(next.distanceToSqr(horse.position())>3||next.distanceToSqr(horse.position())>rival.distanceToSqr(horse))
                        &&level.noCollision(rival,rival.getBoundingBox().move(step))
                        &&level.getBlockState(BlockPos.containing(next).below()).isSolid()){
                    rival.move(MoverType.SELF,step);break;
                }
            }
            float yaw=(float)Math.toDegrees(Math.atan2(-toward.x,toward.z));
            rival.setYRot(yaw);rival.setYHeadRot(yaw);rival.setYBodyRot(yaw);
        }
        double edge(double d,int bound) {return Math.copySign(Math.max(0,Math.abs(d)-bound+3)*.85,d);}

        // A visible, swept projectile without a vanilla damage source, arrow item or friendly fire.
        boolean advanceBolt(ServerPlayer p){
            Vec3 end=bolt.add(velocity);
            var block=level.clip(new ClipContext(bolt,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,rival));
            Vec3 stop=block.getLocation();
            level.sendParticles(ParticleTypes.CRIT,stop.x,stop.y,stop.z,4,.08,.08,.08,.015);
            var box=p.getBoundingBox().inflate(.22);
            if(box.contains(bolt)||box.clip(bolt,stop).isPresent()){
                bolt=null;
                level.playSound(null,p.blockPosition(),SoundEvents.ARROW_HIT_PLAYER,SoundSource.PLAYERS,.7f,.65f);
                enemy++;
                return decide(p);
            }
            bolt=block.getType()==HitResult.Type.MISS&&court.contains(end)?end:null;
            return false;
        }
        void impact(ServerPlayer p,HitResult hit) {
            if(canFire(p)&&hit instanceof EntityHitResult e&&e.getEntity()==rival){
                hits++;
                level.playSound(null,p.blockPosition(),SoundEvents.ARROW_HIT_PLAYER,SoundSource.PLAYERS,.7f,1.25f);
                decide(p);
            }
        }
        boolean decide(ServerPlayer p) {
            int outcome=result(hits,enemy,p.getVehicle()==horse,inside(p),age);
            if(outcome==0)return false;
            finish(p,(outcome>0?"骑射胜出！":"射手胜出。")+"  "+hits+" 比 "+enemy,outcome>0?Title.RIDER:null);
            return true;
        }
    }

    @SubscribeEvent public static void release(ArrowLooseEvent e) {
        if(e.getEntity() instanceof ServerPlayer p){
            Match m=ACTIVE.get(p);
            if(m!=null&&(!m.canFire(p)||m.arrow!=null)){
                e.setCanceled(true);
                hint(p,"等待开赛或上一箭结算。");
            }
        }
    }
    @SubscribeEvent public static void spawn(EntityJoinLevelEvent event) {
        if(event.getLevel().isClientSide())return;
        if(event.getEntity() instanceof Horse horse&&horse.getPersistentData().getBoolean(LOAN)
                &&event.loadedFromDisk()){event.setCanceled(true);return;}
        if(!(event.getEntity() instanceof AbstractArrow a)||!(a.getOwner() instanceof ServerPlayer p)
                ||a.shotFromCrossbow()||a.getType()==EntityType.TRIDENT||!(p.getMainHandItem().getItem() instanceof BowItem))return;
        Match m=ACTIVE.get(p);
        if(m==null)return;
        if(m.level!=event.getLevel()||!m.canFire(p)||m.arrow!=null){
            event.setCanceled(true);hint(p,"请在场内等待上一箭结算。");return;
        }
        a.getPersistentData().putBoolean(SHOT,true);
        a.pickup=AbstractArrow.Pickup.DISALLOWED;
        m.arrow=a;
        if(m instanceof Targets game)game.fired=game.age;
        if(m instanceof Duel game){
            game.direction=-game.direction;game.dodgeUntil=game.age+7;
            game.reverseAt=game.age+20+game.level.random.nextInt(18);
        }
    }
    @SubscribeEvent public static void hit(ProjectileImpactEvent e) {
        if(!(e.getProjectile() instanceof AbstractArrow a)||!a.getPersistentData().getBoolean(SHOT))return;
        e.setCanceled(true);
        Entity owner=a.getOwner();
        a.discard();
        if(!(owner instanceof ServerPlayer p))return;
        Match m=ACTIVE.get(p);
        if(m==null||m.arrow!=a)return;
        m.arrow=null;
        if(m.canFire(p))m.impact(p,e.getRayTraceResult());
    }
    @SubscribeEvent public static void update(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        Match m=ACTIVE.get(p);
        if(m==null)return;
        if(!p.isAlive()||p.isSpectator()||p.serverLevel()!=m.level){quit(p);return;}
        m.age=(int)(m.level.getGameTime()-m.start);
        if(m instanceof Duel&&m.arrow!=null&&(m.arrow.isRemoved()||m.arrow.tickCount>24)){
            m.arrow.discard();m.arrow=null;
        }
        m.tick(p);
    }
    @SubscribeEvent public static void inventory(PlayerContainerEvent.Open e){
        if(e.getEntity() instanceof ServerPlayer p &&e.getContainer() instanceof HorseInventoryMenu
                &&p.getVehicle() instanceof Horse h&&h.getPersistentData().getBoolean(LOAN))p.closeContainer();
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p)quit(p);}
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p)quit(p);}
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST) public static void death(net.minecraftforge.event.entity.living.LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer p)quit(p);
    }
}
