package com.tnc.tnc.story;

import com.tnc.tnc.dialogue.compat.WhisperingQuestBridge;
import com.tnc.tnc.npc.TNNpcs;
import com.tnc.tnc.world.ink.*;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/** The window is a personal checkpoint. The dimension's existing three-form encounter remains exclusive. */
@Mod.EventBusSubscriber(modid="tnc")
public final class InkFinale {
    private InkFinale() {}
    public static final int INTRO=480;
    private static final String WINDOW="TncS2Window", OWNER="TncWindowOwner", RUN="TncS2InkRun",
            WON="TncS2InkVictory", RETURN="TncS2InkRetry";
    private static final ResourceLocation QUEST=ResourceLocation.parse("tnc:main/s2_17");
    private static final Map<UUID,Scene> scenes=new HashMap<>();
    private static final Map<UUID,Offer> offers=new HashMap<>();
    private record Offer(UUID gate,long token,long expiry) {}
    private record Scene(ServerLevel level,Vec3 at,BlockPos window,float yaw,long start,List<Entity> cast) {
        void close(){for(var actor:cast)actor.discard();}
    }

    private static void line(ServerPlayer p,String speaker,String text,int duration){
        var packet=new CompoundTag();
        packet.putString("Speaker",speaker);packet.putString("Line",text);packet.putInt("Ticks",duration);
        StoryNetwork.send(p,packet);
    }
    private static boolean seated(ServerLevel level, LivingEntity guest, List<Entity> cast) {
        var seat=new ArmorStand(level,guest.getX(),guest.getY()+.10625,guest.getZ());
        var tag=new CompoundTag();tag.putBoolean("Marker",true);seat.readAdditionalSaveData(tag);
        seat.setInvisible(true);seat.setInvulnerable(true);seat.setNoGravity(true);
        seat.addTag("tnc_stillness");
        if(!level.addFreshEntity(seat))return false;
        cast.add(seat);
        return guest.startRiding(seat,true);
    }
    // Do not leave temporary actors or seats in the world after a hard restart.
    @SubscribeEvent public static void loading(net.minecraftforge.event.entity.EntityJoinLevelEvent e){
        if(e.loadedFromDisk() && e.getEntity().getTags().contains("tnc_stillness"))e.setCanceled(true);
    }
    private static boolean clear(ServerLevel l,BlockPos pos){
        Vec3 base=Vec3.atBottomCenterOf(pos);
        return l.getWorldBorder().isWithinBounds(pos) && l.hasChunkAt(pos)
                && l.noCollision(new AABB(base,base.add(0,5.2,0)).inflate(2.4,0,2.4));
    }
    public static void prepare(ServerPlayer p){
        var d=p.getPersistentData();
        if(d.contains(WINDOW)||scenes.containsKey(p.getUUID())||p.isPassenger()||p.isSpectator())return;
        var l=p.serverLevel();
        if(l.dimension().equals(InkRealmTravel.INK_REALM))return;
        // The post-Yan scene now stays at the sanctuary altar. The old route
        // required a trip back to the tavern and made the finale feel detached.
        if(!l.dimension().equals(com.tnc.tnc.world.yan.YanSanctuary.KEY)
                && l.getEntitiesOfClass(com.tnc.tnc.npc.SelfNpcEntity.class,p.getBoundingBox().inflate(16)).isEmpty()){
            p.displayClientMessage(Component.literal("回到酒馆，在 Self 附近听第五声钟。"),true);return;
        }
        Vec3 at=p.position();
        var yan=TNNpcs.YAN_DARK.get().create(l);
        var zhou=TNNpcs.ZUOWANG.get().create(l);
        if(yan==null||zhou==null)return;
        // Prefer open ground in view. Never carve a hole in the tavern or overwrite a build.
        for(int r=6;r<=22;r+=2)for(int turn=0;turn<16;turn++){
            float yaw=p.getYRot()+((turn+1)/2)*(turn%2==0?22.5f:-22.5f);
            var forward=Vec3.directionFromRotation(0,yaw);
            var side=forward.cross(new Vec3(0,1,0)).scale(1.65);
            var left=at.add(forward.scale(1.5)).add(side);
            var right=at.add(forward.scale(1.5)).subtract(side);
            if(!l.noCollision(new AABB(left,left.add(0,2,0)).inflate(.35,0,.35))
                    ||!l.noCollision(new AABB(right,right.add(0,2,0)).inflate(.35,0,.35)))continue;
            var window=BlockPos.containing(at.add(forward.scale(r)));
            if(!clear(l,window)||l.getBlockState(window.below()).getCollisionShape(l,window.below()).isEmpty())continue;
            List<Entity> cast=new ArrayList<>();
            var scene=new Scene(l,at,window,yaw,l.getGameTime(),cast);
            yan.setStoryForm(true,false);
            for(Mob actor:new Mob[]{yan,zhou}){
                var pos=actor==yan?left:right;
                float look=yaw+(actor==yan?104:-104);
                actor.moveTo(pos.x,pos.y,pos.z,look,10);
                actor.setYBodyRot(look);actor.setYHeadRot(look);
                actor.setNoAi(true);actor.setInvulnerable(true);actor.addTag("tnc_stillness");
                if(!l.addFreshEntity(actor)){scene.close();return;}
                cast.add(actor);
                if(!seated(l,actor,cast)){scene.close();return;}
            }
            if(!seated(l,p,cast)){scene.close();return;}
            p.lookAt(Anchor.EYES,at.add(forward.scale(3)).add(0,.95,0));
            scenes.put(p.getUUID(),scene);
            return;
        }
        p.displayClientMessage(Component.literal("到酒馆门外找一处开阔地，让画窗展开。"),true);
    }
    private static boolean place(ServerPlayer p,BlockPos at,float yaw){
        var l=p.serverLevel();
        var gate=InkBossRegistration.INK_PORTAL.create(l);
        if(gate==null||!clear(l,at))return false;
        gate.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,yaw,0);
        gate.getPersistentData().putUUID(OWNER,p.getUUID());
        if(!l.addFreshEntity(gate))return false;
        var n=new CompoundTag();n.putLong("At",at.asLong());n.putFloat("Yaw",yaw);
        n.putString("World",l.dimension().location().toString());n.putUUID("Id",gate.getUUID());
        p.getPersistentData().put(WINDOW,n);
        l.playSound(null,at,SoundEvents.END_PORTAL_SPAWN,SoundSource.PLAYERS,.35f,1.45f);
        l.sendParticles(ParticleTypes.REVERSE_PORTAL,at.getX()+.5,at.getY()+2,at.getZ()+.5,55,1,1,.4,.04);
        return true;
    }
    static void scene(ServerPlayer p, long t){
        var s=scenes.get(p.getUUID());
        if(s==null)return;
        if(p.serverLevel()!=s.level||!p.isAlive()||!p.isPassenger()||!s.cast.contains(p.getVehicle())||t>255){
            close(p);return;
        }
        if(t==1)line(p,"周坐望","闭上眼。听两声钟之间，有人喘了一口气。",62);
        if(t==64)line(p,"衍","我也听到了。那声音……在天的外面。",60);
        if(t==126)line(p,"吴归衡","它在叫我。把魔法石放在我们中间。",60);
        if(t==188)line(p,"界外之声","吴归衡。你把哪一个明天带回来了？",60);
        Vec3 center=s.at.add(Vec3.directionFromRotation(0,s.yaw).scale(1.1)).add(0,.95,0);
        if(t==126){
            // A display is purely visual. It never drops or consumes the player's actual magic stone.
            var stone=EntityType.ITEM_DISPLAY.create(s.level);
            if(stone!=null){
                var tag=stone.saveWithoutId(new CompoundTag());
                tag.put("item",net.minecraft.world.item.Items.AMETHYST_SHARD.getDefaultInstance().save(new CompoundTag()));
                tag.putString("billboard","center");
                tag.putString("item_display","ground");
                var light=new CompoundTag();light.putInt("block",15);light.putInt("sky",15);
                tag.put("brightness",light);
                stone.load(tag);
                stone.setPos(center);stone.addTag("tnc_stillness");
                if(s.level.addFreshEntity(stone))s.cast.add(stone);
            }
        }
        if(t>=126 && s.cast.get(s.cast.size()-1) instanceof Display.ItemDisplay stone){
            stone.setPos(center.add(0,.08*Math.sin(t*.12),0));
        }
        if(t%3==0){
            double radius=Math.max(.08,1.45-t/150.);
            for(int i=0;i<3;i++){
                double a=t*.10+i*2*Math.PI/3;
                var v=center.add(Math.sin(a)*radius,.16*Math.sin(a*2),Math.cos(a)*radius);
                if(t>180)v=v.lerp(Vec3.atCenterOf(s.window).add(0,1.8,0),(t-180)/68.);
                s.level.sendParticles(ParticleTypes.END_ROD,v.x,v.y,v.z,1,0,0,0,0);
            }
        }
        if(t%62==1)s.level.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.9f,(float)(.65+t/310.));
        if(t>=248){
            close(p);
            if(place(p,s.window,s.yaw)){
                p.lookAt(Anchor.EYES,Vec3.atCenterOf(s.window).add(0,1,0));
                p.sendSystemMessage(Component.literal("§6画窗已开。右键画窗，可选择入画或回去准备。"));
            }
        }
    }

    private static void close(ServerPlayer p){
        var scene=scenes.remove(p.getUUID());
        if(scene!=null)scene.close();
    }
    public static void waypoints(ServerPlayer p,CompoundTag points){
        SecondCycleEncounter.waypoints(p,points);
        var n=p.getPersistentData().getCompound(WINDOW);
        if(!p.getPersistentData().getBoolean(WON)&&n.getString("World").equals(p.level().dimension().location().toString()))
            points.putLong("inkWindow",n.getLong("At"));
    }
    public static void maintain(ServerPlayer p){
        var d=p.getPersistentData();
        if(d.getBoolean(RUN))return;
        var n=d.getCompound(WINDOW);
        if(!n.getString("World").equals(p.level().dimension().location().toString()))return;
        var at=BlockPos.of(n.getLong("At"));
        if(!at.closerToCenterThan(p.position(),32)||!p.serverLevel().isPositionEntityTicking(at))return;
        if(n.hasUUID("Id")&&p.serverLevel().getEntity(n.getUUID("Id"))!=null)return;
        place(p,at,n.getFloat("Yaw"));
    }
    private static boolean owned(ServerPlayer p,Entity gate){
        var n=p.getPersistentData().getCompound(WINDOW);
        return n.hasUUID("Id")&&n.getUUID("Id").equals(gate.getUUID())
                &&gate.getPersistentData().hasUUID(OWNER)&&p.getUUID().equals(gate.getPersistentData().getUUID(OWNER));
    }
    public static boolean ask(ServerPlayer p,InkPortalEntity gate){
        if(!gate.getPersistentData().hasUUID(OWNER))return false;
        if(!owned(p,gate)){p.displayClientMessage(Component.literal("画窗正在等候自己的归人。"),true);return true;}
        if(p.getPersistentData().getBoolean(WON))return false;
        if(!WhisperingQuestBridge.isQuestActive(p,QUEST)){p.displayClientMessage(Component.literal("画卷正在展开，稍后再试。"),true);return true;}
        long token=p.getRandom().nextLong();
        offers.put(p.getUUID(),new Offer(gate.getUUID(),token,p.serverLevel().getGameTime()+600));
        var packet=new CompoundTag();packet.putLong("Token",token);StoryNetwork.send(p,packet);
        return true;
    }
    static long pendingToken(ServerPlayer p){return offers.get(p.getUUID()).token;}
    public static void choose(ServerPlayer p,long token,boolean ready){
        var offer=offers.get(p.getUUID());
        if(offer==null||offer.token!=token)return;
        offers.remove(p.getUUID());
        var l=p.serverLevel();
        if(l.getGameTime()>offer.expiry||!(l.getEntity(offer.gate) instanceof InkPortalEntity gate)
                ||!owned(p,gate)||p.distanceToSqr(gate)>64||!p.isAlive()||p.isPassenger()||p.isSpectator()
                ||!WhisperingQuestBridge.isQuestActive(p,QUEST))return;
        if(!ready){p.sendSystemMessage(Component.literal("画窗会留在这里。备好药剂和法杖，再回来找它。"));return;}
        var realm=p.server.getLevel(InkRealmTravel.INK_REALM);
        if(realm==null||InkEncounter.get(realm).phase()!=0){
            p.sendSystemMessage(Component.literal("画中已有战斗，请等这场试炼结束。"));return;
        }
        if(!InkRealmTravel.enter(p)){p.sendSystemMessage(Component.literal("未能找到安全落点。"));return;}
        // The exit window is normally placed four blocks in front of the arrival.
        // Face away from it before opening the scroll so it cannot hide the crane.
        var exit=realm.getEntitiesOfClass(InkPortalEntity.class,p.getBoundingBox().inflate(16)).stream()
                .min(Comparator.comparingDouble(g->g.distanceToSqr(p)));
        exit.ifPresent(g->p.lookAt(Anchor.EYES,p.getEyePosition().add(p.position().subtract(g.position()).multiply(1,0,1))));
        if(!InkEncounter.startStory(p)){InkRealmTravel.leave(p);return;}
        p.getPersistentData().putBoolean(RUN,true);
    }

    public static void parley(ServerPlayer p, InkCraneBossEntity crane,int left){
        int t=INTRO-left;
        if(t==5 || t==85 || t==409)p.lookAt(Anchor.EYES,crane.position().add(0,13.5,0));
        if(t==5)line(p,"玄翎墨鹤","停下。你走过的那一刻，早已碎了。",75);
        if(t==82)line(p,"守时之鹤","我守着世间的时序。每断一寸，便由我将它接回。",79);
        if(t==163)line(p,"守时之鹤","吴归衡，你竟能在破碎的时间里，逆转那条时间线？",79);
        if(t==244)line(p,"吴归衡","让衍一次次杀我，让槐和让去死。这就是你守护世界的办法？",84);
        if(t==330)line(p,"守时之鹤","我若不拨回那一刻，城中万家灯火，明日一盏也不剩。",78);
        if(t==410)line(p,"吴归衡","那我就替他们走到明天。让开！",65);
        if(t==82 || t==330)crane.triggerAnim("action","ink_flap");
        if(t==435)crane.triggerAnim("action","ink_roar");
        if(t%6==0){
            double angle=t*.036, radius=2.6+Math.sin(t*.045)*.65;
            for(int i=0;i<2;i++){
                double a=angle+i*Math.PI;
                p.serverLevel().sendParticles(i==0?ParticleTypes.SQUID_INK:ParticleTypes.END_ROD,
                        crane.getX()+radius*Math.cos(a),crane.getY()+.5,crane.getZ()+radius*Math.sin(a),3,.12,.15,.12,.01);
            }
        }
    }
    public static void victory(ServerPlayer p){
        var d=p.getPersistentData();
        if(!d.getBoolean(RUN))return;
        d.remove(RUN);d.remove(RETURN);d.putBoolean(WON,true);
        line(p,"守时之鹤","这一页，我不再替你翻回去了。",90);
        p.sendSystemMessage(Component.literal("§7三相归墨。右键来时的画窗，返回原来的世界。"));
    }
    private static void retreat(ServerPlayer p,boolean transport){
        var d=p.getPersistentData();
        if(!d.getBoolean(RUN))return;
        var realm=p.server.getLevel(InkRealmTravel.INK_REALM);
        if(realm!=null && InkEncounter.get(realm).belongsTo(p))InkEncounter.get(realm).reset(realm);
        d.remove(RUN);
        if(transport)d.putBoolean(RETURN,true);
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void defeat(LivingDeathEvent event){
        if(!(event.getEntity() instanceof ServerPlayer p)||!p.getPersistentData().getBoolean(RUN)
                ||!p.level().dimension().equals(InkRealmTravel.INK_REALM)
                ||event.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL))return;
        event.setCanceled(true);
        p.setHealth(Math.max(1,p.getMaxHealth()*.5f));p.clearFire();p.fallDistance=0;
        p.invulnerableTime=60;
        retreat(p,true);
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){close(p);offers.remove(p.getUUID());retreat(p,true);}
    }
    @SubscribeEvent public static void change(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p){close(p);offers.remove(p.getUUID());
            if(e.getFrom().equals(InkRealmTravel.INK_REALM))retreat(p,false);
        }
    }
    @SubscribeEvent public static void stop(net.minecraftforge.event.server.ServerStoppingEvent e){
        for(var s:scenes.values())s.close();
        scenes.clear();offers.clear();
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer p))return;
        var scene=scenes.get(p.getUUID());
        if(scene!=null)scene(p,scene.level.getGameTime()-scene.start);
        var d=p.getPersistentData();
        if(d.getBoolean(RUN) && p.tickCount%20==0 && (!p.level().dimension().equals(InkRealmTravel.INK_REALM)
                ||!InkEncounter.get(p.serverLevel()).belongsTo(p)))retreat(p,true);
        if(d.getBoolean(RETURN)&&p.isAlive()&&p.tickCount%5==0){
            if(!p.level().dimension().equals(InkRealmTravel.INK_REALM)||InkRealmTravel.leave(p)){
                d.remove(RETURN);p.setDeltaMovement(Vec3.ZERO);
                line(p,"墨迹回卷","你仍站在画窗前。这一次，要再试吗？",65);
            }
        }
    }
}
