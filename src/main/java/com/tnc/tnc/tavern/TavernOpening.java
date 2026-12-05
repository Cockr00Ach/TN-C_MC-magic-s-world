package com.tnc.tnc.tavern;

import com.tnc.tnc.dialogue.*;
import com.tnc.tnc.dialogue.compat.WhisperingQuestBridge;
import com.tnc.tnc.journey.JourneyData;
import com.tnc.tnc.npc.SelfNpcEntity;
import com.tnc.tnc.skyacademy.*;
import com.tnc.tnc.world.SkyIslandWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** An interrupted opening is resumed on login; only the completed scene advances the story. */
@Mod.EventBusSubscriber(modid="tnc")
public final class TavernOpening {
    public static final BlockPos SEAT=new BlockPos(461,90,292);
    private static final ResourceLocation SCRIPT=ResourceLocation.parse("tnc:self");
    private static final String PENDING="TavernOpeningPending", DONE="TavernOpeningDone";
    private static final Map<UUID,Scene> SCENES=new HashMap<>();
    private enum Ending { WATCHED, SKIPPED, INTERRUPTED }
    private static final class Scene {
        final ServerPlayer player; final ArmorStand seat; final SelfNpcEntity self;
        final long token;
        final BlockPos exit;
        final DialogueScript script; final List<Integer> times; int age,line=-1;
        Scene(ServerPlayer player, ArmorStand seat, SelfNpcEntity self, BlockPos exit,
              DialogueScript script, List<Integer> times, long token) {
            this.player=player;this.seat=seat;this.self=self;this.exit=exit;
            this.script=script;this.times=times;this.token=token;
        }
    }
    public static boolean active(ServerPlayer p){var scene=SCENES.get(p.getUUID());return scene!=null&&scene.player==p;}
    public static void queue(ServerPlayer p){
        var data=JourneyData.get(p.server);
        var record=data.player(p.getUUID());
        if(record.getBoolean(DONE)||record.getBoolean(PENDING))return;
        record.putBoolean(PENDING,true);data.setDirty();
    }
    public static int duration(String text){return Math.max(48,Math.min(120,26+text.codePointCount(0,text.length())*2));}
    private static boolean start(ServerPlayer p){
        var l=p.serverLevel();var origin=SkyAcademyWorld.origin(p.server);
        if(origin==null||!TavernUpgrade.complete(p.server))return false;
        var at=origin.offset(SEAT);
        var npcs=l.getEntitiesOfClass(SelfNpcEntity.class,new AABB(origin.offset(TavernUpgrade.SELF)).inflate(8),SelfNpcEntity::isAlive);
        if(npcs.isEmpty())return false;
        var script=DialogueLoader.get(p.server.getResourceManager(),SCRIPT).orElse(null);
        return script!=null&&stage(p,at,npcs.get(0),script,p.getRandom().nextLong());
    }

    static boolean stage(ServerPlayer p, BlockPos at, SelfNpcEntity self, DialogueScript script, long token) {
        var l=p.serverLevel();
        if(!p.isAlive()||p.isSpectator()||self.level()!=l||script.lines().isEmpty()||SCENES.containsKey(p.getUUID())
                ||SCENES.values().stream().anyMatch(s->s.seat.level()==l))return false;
        for(var guest:l.getEntitiesOfClass(TavernGuestEntity.class,new AABB(at).inflate(2),e->e.seatId().equals("guest_23")))guest.discard();
        // Remove only our abandoned temporary seats after a server restart.
        p.stopRiding();
        for(var old:l.getEntitiesOfClass(ArmorStand.class,new AABB(at).inflate(3),e->e.getTags().contains("tnc_opening_seat")&&e.getPassengers().isEmpty()))old.discard();
        var seat=new ArmorStand(l,at.getX()+.5,at.getY()+.10625,at.getZ()+.5);
        var seatData=new CompoundTag();seatData.putBoolean("Marker",true);seat.readAdditionalSaveData(seatData);
        seat.setInvisible(true);seat.setNoGravity(true);seat.setInvulnerable(true);seat.addTag("tnc_opening_seat");
        if(!l.addFreshEntity(seat))return false;
        p.teleportTo(l,at.getX()+.5,at.getY(),at.getZ()+.5,-90,0);
        if(!p.startRiding(seat,true)){seat.discard();return false;}
        self.getNavigation().stop();self.setYRot(90);self.setYHeadRot(90);self.setYBodyRot(90);
        String name=AcademyLessons.playerName(p);var times=new ArrayList<Integer>();var list=new ListTag();
        for(var original:script.lines()){
            String speaker=original.speaker().equals("归")?name:original.speaker();
            String text=original.text().replace("，归。","，"+name+"。").replace("酒馆里只有你们两个人。","远处的杯盏声渐渐低下去。");
            int ticks=duration(text);times.add(ticks);
            var t=new CompoundTag();t.putString("Speaker",speaker);t.putString("Text",text);t.putInt("Ticks",ticks);
            t.putBoolean("Host",original.speaker().equals("Self"));list.add(t);
        }
        SCENES.put(p.getUUID(),new Scene(p,seat,self,at.west(),script,List.copyOf(times),token));
        var packet=new CompoundTag();packet.putString("Type","tavern_opening");packet.putInt("Self",self.getId());
        packet.putLong("Token",token);packet.put("Lines",list);
        var eye=self.getEyePosition();packet.putDouble("HostX",eye.x);packet.putDouble("HostY",eye.y);packet.putDouble("HostZ",eye.z);
        AcademyNetwork.send(p,packet);
        return true;
    }

    static boolean skip(ServerPlayer player, long token) {
        var scene=SCENES.get(player.getUUID());
        if(scene==null||scene.player!=player||scene.token!=token||!valid(scene))return false;
        end(scene,Ending.SKIPPED);
        return true;
    }

    private static boolean valid(Scene scene) {
        var p=scene.player;
        return !p.hasDisconnected()&&p.isAlive()&&!p.isSpectator()&&p.serverLevel()==scene.seat.level()
                &&scene.seat.isAlive()&&p.distanceToSqr(scene.seat)<16;
    }

    private static void end(Scene scene, Ending ending) {
        var p=scene.player;
        if(!SCENES.remove(p.getUUID(),scene))return;
        if(p.getVehicle()==scene.seat)p.stopRiding();
        scene.seat.discard();
        if(!p.hasDisconnected()) {
            var at=scene.exit;
            if(ending!=Ending.INTERRUPTED)p.teleportTo(p.serverLevel(),at.getX()+.5,at.getY(),at.getZ()+.5,-90,0);
            var packet=new CompoundTag();packet.putString("Type","tavern_end");AcademyNetwork.send(p,packet);
        }
        if(ending==Ending.INTERRUPTED)return;
        if(ending==Ending.SKIPPED)p.sendSystemMessage(Component.literal("Self 把那杯酒留在桌上。他说，那人天亮前去了协会，走前翻过典籍馆最里面那一格。去找管书的人问问。"));

        var data=JourneyData.get(p.server);var record=data.player(p.getUUID());
        record.remove(PENDING);data.setDirty();
        if(record.getBoolean(DONE))return;
        record.putBoolean(DONE,true);
        DialogueProgress.markSeen(p,SCRIPT);
        WhisperingQuestBridge.tryStartQuest(p,scene.script.activate());
        for(var quest:scene.script.quests())WhisperingQuestBridge.onDialogueFinished(p,quest);
        AcademyLessons.finish(p,AcademyRules.ARRIVAL,"arrival");
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        var server=event.getServer();
        for(var s:List.copyOf(SCENES.values())){
            if(s.player.server!=server)continue;
            if(!valid(s)||s.player.getVehicle()!=s.seat&&(s.player.isPassenger()||!s.player.startRiding(s.seat,true))) {
                end(s,Ending.INTERRUPTED);continue;
            }
            s.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);s.player.fallDistance=0;
            int index=0,time=s.age++;while(index<s.times.size()&&time>=s.times.get(index))time-=s.times.get(index++);
            if(index>=s.times.size()){end(s,Ending.WATCHED);continue;}
            if(index!=s.line){
                s.line=index;
                var action=s.script.lines().get(index).action();
                if(action!=null&&!action.isBlank()&&s.self.isAlive())com.tnc.tnc.npc.compat.NpcAnimationTrigger.trigger(s.player,s.self,action);
            }
        }
        if(server.getTickCount()%20==0)for(var p:server.getPlayerList().getPlayers()){
            var data=JourneyData.get(server);var record=data.player(p.getUUID());
            if(!record.getBoolean(PENDING))continue;
            if(record.getBoolean(DONE)){record.remove(PENDING);data.setDirty();continue;}
            if(record.getBoolean("Named")&&!active(p)&&p.isAlive()&&p.serverLevel()==SkyIslandWorlds.island(server))start(p);
        }
    }
    @SubscribeEvent public static void protect(net.minecraftforge.event.entity.living.LivingAttackEvent event){if(event.getEntity() instanceof ServerPlayer p&&active(p))event.setCanceled(true);}
    @SubscribeEvent public static void commands(net.minecraftforge.event.RegisterCommandsEvent event){
        event.getDispatcher().register(net.minecraft.commands.Commands.literal("tncopening").requires(s->s.hasPermission(2))
            .then(net.minecraft.commands.Commands.literal("tavern").executes(c->{var p=c.getSource().getPlayerOrException();if(active(p))return 0;var origin=SkyAcademyWorld.origin(p.server);if(origin==null||!TavernUpgrade.complete(p.server))return 0;var at=origin.offset(SEAT).west();p.teleportTo(SkyIslandWorlds.island(p.server),at.getX()+.5,at.getY(),at.getZ()+.5,-90,0);if(start(p))return 1;queue(p);return 1;}))
            .then(net.minecraft.commands.Commands.literal("sight").executes(c->{var p=c.getSource().getPlayerOrException();if(!FirstSightPeak.ready(p.server))return 0;var at=SkyAcademyWorld.at(p.server,"stargaze");var data=AcademyLessons.data(p);data.putInt("Completed",data.getInt("Completed")|AcademyRules.ARRIVAL);JourneyData.get(p.server).setDirty();p.teleportTo(SkyIslandWorlds.island(p.server),at.getX()+.5,at.getY(),at.getZ()+4.5,0,-8);AcademyLessons.replayFirstSight(p);return 1;})));
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        var scene=SCENES.get(event.getEntity().getUUID());
        if(scene!=null&&scene.player==event.getEntity())end(scene,Ending.INTERRUPTED);
    }
    @SubscribeEvent public static void stop(net.minecraftforge.event.server.ServerStoppingEvent event) {
        for(var scene:List.copyOf(SCENES.values()))if(scene.player.server==event.getServer())end(scene,Ending.INTERRUPTED);
    }
    private TavernOpening(){}
}
