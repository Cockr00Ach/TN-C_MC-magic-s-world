package com.tnc.tnc.tribe;

import com.tnc.tnc.titles.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.BossEvent;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.inventory.HorseInventoryMenu;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.*;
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

    private record Offer(int id,UUID marshal,long expires) {}
    private static final Map<ServerPlayer,Offer> OFFERS=new WeakHashMap<>();
    static void choose(ServerPlayer p,int id,boolean hard){
        Offer offer=OFFERS.remove(p);
        ServerLevel l=p.serverLevel();
        if(offer==null||id!=offer.id||l.getGameTime()>offer.expires||!p.isAlive()||p.isSpectator()
                ||!(l.getEntity(offer.marshal) instanceof Resident npc)||npc.role!=Role.MARSHAL
                ||!npc.isAlive()||npc.distanceToSqr(p)>36||!p.hasLineOfSight(npc)
                ||TribeQuests.busy(p)||active(p)){
            tell(p,"本次选择已失效，请重新与裁判交谈。");return;
        }
        enter(p,npc,hard?Difficulty.HARD:Difficulty.EASY);
    }
    static void enter(ServerPlayer p,Resident n){enter(p,n,null);}
    private static void enter(ServerPlayer p, Resident n,Difficulty mode) {
        boolean ride=n.role==Role.MARSHAL;
        if(ride&&!Titles.earned(p,Title.FEATHER)){n.say(p,"先找巡哨或箭架赢下五靶赛。");return;}
        if(!(p.getMainHandItem().getItem() instanceof BowItem)||p.isPassenger()||p.isSleeping()
                ||!p.isCreative()&&p.getProjectile(p.getMainHandItem()).isEmpty()){
            n.say(p,"请先下马，主手持弓并备好箭再来。");return;
        }
        if(ACTIVE.values().stream().anyMatch(m->m.level==p.level()&&m.home.equals(n.home()))){
            n.say(p,"场内正在比试，请稍候。");return;
        }
        if(ride&&mode==null){
            int id=p.getRandom().nextInt(Integer.MAX_VALUE-1)+1;
            OFFERS.put(p,new Offer(id,n.getUUID(),p.level().getGameTime()+1200));
            TribePanel.show(p,id);
            return;
        }
        if(!ride){
            String problem=Targets.checkRange(p.serverLevel(),n.home());
            if(problem!=null){n.say(p,problem);tell(p,problem);return;}
        }
        Match game=ride?new Duel(p,n.home(),mode):new Targets(p,n.home());
        if(game.start(p)) ACTIVE.put(p,game);
        else {game.clear();n.say(p,ride?"营地外暂时没有可用的骑射场。请确认附近有一块已加载、空旷平缓的 53 × 53 格场地。":"射击线被占用或尚未加载，请清空通道后再试。");}
    }

    private static void announce(ServerPlayer p,String headline,String detail,int hold) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(2,hold,5));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(detail)));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(headline)));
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
            if(this instanceof Duel duel&&p.isAlive()&&p.level()==level&&p.position().distanceToSqr(duel.court.center())<45*45){
                Vec3 exit=Vec3.atBottomCenterOf(home.offset(-1,1,-6));
                if(level.hasChunkAt(BlockPos.containing(exit))&&level.noCollision(p,p.getBoundingBox().move(exit.subtract(p.position())))
                        &&level.getBlockState(BlockPos.containing(exit).below()).isSolid())movePlayer(p,exit,180);
            }
            if(won==Title.RIDER&&this instanceof Duel duel&&duel.mode==Difficulty.HARD){
                if(TribeGifts.hardWin(p))message+=" 去找赤旌大汗领取人马的崇敬。";
            }
            if(won!=null) Titles.tribal(p,won,won==Title.RIDER?GOAL:1);
            announce(p,won==null?"§c本局落败":"§6胜出！",message,36);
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
        Vec3 line,post;
        private final ServerBossEvent board=new ServerBossEvent(Component.literal("白羽五靶赛"),
                BossEvent.BossBarColor.YELLOW,BossEvent.BossBarOverlay.NOTCHED_10);
        private Resident archer;
        private Vec3 mark;
        private int fired, playerRings, otherRings, phaseTick;
        private ArcheryRules.Turn turn=ArcheryRules.Turn.PLAYER;
        Targets(ServerPlayer p,BlockPos home){super(p,home);}
        static Block block(Part part){
            return switch(part){
                case HEART -> Blocks.TARGET;
                case WHITE -> Blocks.WHITE_WOOL;
                case RED -> Blocks.RED_WOOL;
                case GOLD -> Blocks.YELLOW_TERRACOTTA;
                case POST -> Blocks.SPRUCE_LOG;
                case HAY -> Blocks.HAY_BLOCK;
            };
        }
        static String checkRange(ServerLevel l,BlockPos home){
            if(!l.hasChunksAt(home.offset(0,0,-14),home.offset(20,7,14)))return "五靶场还未加载完整，请稍后再试。";
            int damaged=0;
            String first=null;
            for(int i=0;i<SHOTS;i++){
                boolean bad=false;
                for(int y=2;y>=-3;y--)for(int z=-2;z<=2;z++){
                    Part part=part(z,y);
                    if(part==null)continue;
                    BlockPos pos=home.offset(20,4+y,targetZ(i)+z);
                    Block expected=block(part);
                    if(!l.getBlockState(pos).is(expected)){
                        if(first==null)first="第 "+(i+1)+" 靶的 "+TribeWorld.xyz(pos)+" 需要"+part.label+"。";
                        bad=true;
                    }
                }
                if(bad)damaged++;
            }
            return damaged==0?null:"有 "+damaged+" 个靶子损坏，不能比赛。"+first+"修好后重试，或去其他人马部落。";
        }
        private boolean stations(int i){
            line=Vec3.atBottomCenterOf(home.offset(20-ArcheryRules.distance(i),1,targetZ(i)));
            post=line.add(0,0,-2);
            for(Vec3 at:List.of(line,post)){
                BlockPos ground=BlockPos.containing(at).below();
                if(!level.getBlockState(ground).isFaceSturdy(level,ground,net.minecraft.core.Direction.UP))return false;
            }
            return level.noCollision(new AABB(line.x-.35,line.y,line.z-.35,line.x+.35,line.y+2,line.z+.35))
                    &&level.noCollision(Role.OUTRIDER.type.getAABB(post.x,post.y,post.z));
        }
        boolean start(ServerPlayer p) {
            for(int i=SHOTS-1;i>=0;i--)if(!stations(i))return false;
            archer=Resident.rival(level,home,post);
            if(archer==null)return false;
            archer.setCustomName(Component.literal("白羽巡哨"));
            board.addPlayer(p);
            tell(p,"五靶轮射。你先射一箭，再看巡哨回射同一靶。每靶满分 10 环，五轮总分高者胜。每轮自动换位，请留在脚下的射击点。");
            ready(p);
            return true;
        }
        private void ready(ServerPlayer p){
            if(round.shots>0){
                var problem=checkRange(level,home);
                if(problem!=null||!stations(round.shots)){finish(p,problem!=null?problem:"下一射位被挡住了。",null);return;}
            }
            archer.holdShootingLine(post);
            movePlayer(p,line,-90);
            turn=ArcheryRules.Turn.PLAYER;
            phaseTick=0;
            archer.setGlowingTag(false);
            announce(p,"§6轮到你了","第 "+(round.shots+1)+" 靶  ·  "+ArcheryRules.distance(round.shots)+" 格  ·  瞄准金色标记",14);
            p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP,SoundSource.PLAYERS,.8f,1.25f);
        }
        @Override void clear(){
            super.clear();board.removeAllPlayers();
            if(archer!=null)archer.discard();
        }
        boolean atLine(ServerPlayer p){return p.position().distanceToSqr(line)<=1&&!p.isPassenger();}
        boolean canFire(ServerPlayer p){return turn==ArcheryRules.Turn.PLAYER&&atLine(p);}
        void tick(ServerPlayer p){
            if(!atLine(p)||age>=LIMIT||!archer.isAlive()){finish(p,"离开射击线或超时，本局结束。",null);return;}
            if(age%4==0){
                boolean mine=turn==ArcheryRules.Turn.PLAYER;
                board.setColor(mine?BossEvent.BossBarColor.YELLOW:BossEvent.BossBarColor.BLUE);
                board.setProgress(Math.max(0,1-age/(float)LIMIT));
                int mineNow=round.points+(mine?0:playerRings);
                int rivalNow=round.rival+(turn==ArcheryRules.Turn.SCORE?otherRings:0);
                board.setName(Component.literal("§6你 "+mineNow+"  §f·  第 "+(round.shots+1)+" / 5 靶  ·  §b巡哨 "+rivalNow+
                        "    §f"+((LIMIT-age+19)/20)+" 秒"));
                hint(p,mine?(arrow==null?"§e你的回合  ·  请射一箭":"§e你的箭已离弦"):"§b巡哨的回合  ·  请观察蓝色箭迹");
                if(mine)level.sendParticles(p,ParticleTypes.END_ROD,true,home.getX()+19.87,home.getY()+4.5,
                        home.getZ()+.5+targetZ(round.shots),4,.02,.14,.14,0);
            }
            if(turn==ArcheryRules.Turn.PLAYER){
                if(arrow!=null&&(arrow.isRemoved()||age-fired>=40)){
                    arrow.discard();arrow=null;impact(p,null);
                }
                return;
            }
            phaseTick++;
            if(turn==ArcheryRules.Turn.AIM&&phaseTick==6)archer.triggerAnim("body","signal");
            if(turn==ArcheryRules.Turn.AIM && phaseTick>=22){
                turn=ArcheryRules.Turn.FLIGHT;phaseTick=0;
                p.playNotifySound(SoundEvents.ARROW_SHOOT,SoundSource.PLAYERS,1,.8f);
            }
            if(turn==ArcheryRules.Turn.FLIGHT){
                Vec3 origin=post.add(0,1.96,0);
                for(int i=0;i<4;i++){
                    Vec3 point=origin.lerp(mark,(phaseTick+i*.25)/16.0);
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,point.x,point.y,point.z,1,0,0,0,0);
                }
                if(phaseTick>=15){
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,mark.x,mark.y,mark.z,16,.18,.18,.18,.025);
                    p.playNotifySound(SoundEvents.ARROW_HIT_PLAYER,SoundSource.PLAYERS,.85f,.7f);
                    announce(p,"§b巡哨  "+otherRings+" 环","§6你 "+(round.points+playerRings)+"    §f总环数    §b巡哨 "+(round.rival+otherRings),19);
                    turn=ArcheryRules.Turn.SCORE;phaseTick=0;
                }
            }else if(turn==ArcheryRules.Turn.SCORE&&phaseTick>=26){
                int result=round.record(playerRings,otherRings);
                if(result==0)ready(p);
                else finish(p,round.points+" 比 "+round.rival+(result>0?"，去射击线西北找裁判领马。":"，平分或落后，由巡哨守擂。"),result>0?Title.FEATHER:null);
            }
        }
        void impact(ServerPlayer p,HitResult hit) {
            if(turn!=ArcheryRules.Turn.PLAYER)return;
            var problem=checkRange(level,home);
            if(problem!=null){finish(p,problem,null);return;}
            playerRings=0;
            if(hit instanceof BlockHitResult b && b.getBlockPos().getX()==home.getX()+20
                    && b.getDirection()==net.minecraft.core.Direction.WEST) {
                Vec3 at=b.getLocation();
                playerRings=rings(round.shots,at.y-home.getY(),at.z-home.getZ());
            }
            double angle=level.random.nextDouble()*Math.PI*2;
            double radius=.10+level.random.nextDouble()*1.15;
            mark=Vec3.atLowerCornerOf(home).add(19.9,4.5+Math.cos(angle)*radius,
                    targetZ(round.shots)+.5+Math.sin(angle)*radius);
            otherRings=rings(round.shots,mark.y-home.getY(),mark.z-home.getZ());
            archer.face(mark.subtract(post));
            archer.setGlowingTag(true);
            turn=ArcheryRules.Turn.AIM;phaseTick=0;
            announce(p,playerRings==0?"§c脱靶":"§6你  "+playerRings+" 环","§b巡哨正在瞄准同一靶",16);
            p.playNotifySound(SoundEvents.CROSSBOW_LOADING_END,SoundSource.PLAYERS,1,.75f);
        }
    }

    private static final class Duel extends Match {
        final RidingCourt court;
        final Difficulty mode;
        Horse horse;
        Resident rival;
        Vec3 aim, bolt, velocity, previous;
        int hits, enemy, nextShot=READY+32, reverseAt, direction=1, dodgeAt, dodgeUntil, evadeReady;
        double preferredRange=13;
        TribalMotion.Step dodge;
        Duel(ServerPlayer p,BlockPos home,Difficulty mode){super(p,home);this.mode=mode;court=RidingCourt.prepare(level,home,level.isEmptyBlock(home.below()));}
        boolean start(ServerPlayer p) {
            if(court==null)return false;
            Vec3 center=court.center();
            BlockPos mid=BlockPos.containing(center);
            if(!level.hasChunksAt(mid.offset(-25,0,-25),mid.offset(25,4,25)))return false;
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
            tell(p,"骑射对决 · "+mode.label+"  §e先中五箭获胜§f，限时 90 秒。§c越过红线、下马或换马立即判负。§f留意射手的金光，及时变向。比赛只计分。");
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
            if(age==nextShot-mode.warning) {
                rival.setGlowingTag(true);
                Vec3 lead=p.position().subtract(previous);
                double time=mode.warning+rival.distanceTo(p)/mode.bolt;
                aim=p.position().add(0,.94,0).add(lead.x*time*mode.lead,0,lead.z*time*mode.lead);
                level.playSound(null,rival.blockPosition(),SoundEvents.CROSSBOW_LOADING_END,SoundSource.NEUTRAL,1,1);
            }
            if(aim!=null){
                level.sendParticles(ParticleTypes.END_ROD,rival.getX(),rival.getEyeY(),rival.getZ(),3,.18,.15,.18,.01);
                if(age>=nextShot) {
                    bolt=rival.position().add(0,1.9,0);
                    velocity=aim.subtract(bolt).normalize().scale(mode.bolt);
                    rival.setGlowingTag(false);
                    aim=null;
                    nextShot=age+mode.reload+level.random.nextInt(12);
                    level.playSound(null,rival.blockPosition(),SoundEvents.ARROW_SHOOT,SoundSource.NEUTRAL,1,.85f);
                }
            }
            previous=p.position();
            if(bolt!=null&&advanceBolt(p))return;
            if(age%4==0)hint(p,mode.label+"骑射    你 "+hits+"  ·  射手 "+enemy+"    "+((READY+LIMIT-age+19)/20)+" 秒"+(aim!=null?"    §c快变向！":""));
        }

        void incoming(AbstractArrow shot){
            if(!mode.dodges||age<evadeReady)return;
            Vec3 to=rival.position().subtract(shot.position());
            Vec3 v=shot.getDeltaMovement();
            var side=TribalMotion.evade(to.x,to.z,v.x,v.z,direction);
            if(side==null)return;
            dodge=side;
            dodgeAt=age+2+level.random.nextInt(3);
            dodgeUntil=dodgeAt+6;
            evadeReady=dodgeUntil+12;
            reverseAt=dodgeUntil+5;
        }

        void steer(ServerPlayer p){
            if(age>=reverseAt){
                direction=-direction;
                reverseAt=age+(mode==Difficulty.EASY?40:14)+level.random.nextInt(22);
                preferredRange=9+level.random.nextInt(9);
            }
            Vec3 from=rival.position();
            Vec3 d=from.subtract(court.center());
            Vec3 toward=p.position().subtract(from);
            Vec3 lead=p.position().subtract(previous);
            var step=TribalMotion.choose(d.x,d.z,toward.x,toward.z,lead.x,lead.z,
                    court.width(),direction,preferredRange,aim!=null,age>=dodgeAt&&age<dodgeUntil?dodge:null);
            Vec3 drift=new Vec3(step.x(),0,step.z()).scale(mode.speed);
            // Tangent escapes around posts, walls or the horse, without leaving the court.
            for(Vec3 move:List.of(drift,new Vec3(-drift.z,0,drift.x),new Vec3(drift.z,0,-drift.x),drift.scale(-1))){
                Vec3 next=from.add(move);
                if(!court.contains(next)||next.distanceToSqr(horse.position())<=Math.min(4,from.distanceToSqr(horse.position()))
                        ||!level.noCollision(rival,rival.getBoundingBox().move(move))
                        ||!level.getBlockState(BlockPos.containing(next).below()).isSolid())continue;
                rival.move(MoverType.SELF,move);
                rival.face(rival.position().subtract(from));
                return;
            }
            rival.face(toward);
        }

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
        if(m instanceof Duel game)game.incoming(a);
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
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p){OFFERS.remove(p);quit(p);}}
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p){OFFERS.remove(p);quit(p);}}
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST) public static void death(net.minecraftforge.event.entity.living.LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer p){OFFERS.remove(p);quit(p);}
    }
}
