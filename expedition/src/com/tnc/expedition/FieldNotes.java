package com.tnc.expedition;

import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid="tnc_expedition")
public final class FieldNotes {
    private static final String FOG="mokels_bossfight_saphyra:";
    private static final String SUN="the_awakening_of_the_elder_souls:";
    private static final String GARDEN="mokels_boss_mantyd:";
    private static final Map<String,String> KEYS=Map.of(
        "steps","key_1","knife","key_2","lovers","key_3","hatered","key_4",
        "worship","hallowed_key_1","chain","hallowed_key_2");
    private record Check(ServerLevel world, BlockPos pos, String before, String after, String task, int due) {}
    private static final Map<UUID,Check> blocks=new HashMap<>();
    private record Call(ServerLevel world, BlockPos pos, String target, String task, int from, int until, Set<UUID> existing) {}
    private static final Map<UUID,Call> calls=new HashMap<>();

    public static void award(ServerPlayer p,String task){
        var a=p.server.getAdvancements().getAdvancement(new ResourceLocation("tnc","expedition/"+task));
        if(a!=null) p.getAdvancements().award(a,"witness");
    }
    private static String block(ServerLevel world,BlockPos pos){
        return String.valueOf(ForgeRegistries.BLOCKS.getKey(world.getBlockState(pos).getBlock()));
    }
    private static String item(PlayerInteractEvent e){
        return String.valueOf(ForgeRegistries.ITEMS.getKey(e.getItemStack().getItem()));
    }
    private static String type(Entity e){return String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(e.getType()));}

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void inspect(PlayerInteractEvent.RightClickBlock e){
        if(!(e.getEntity() instanceof ServerPlayer p)||p.isSpectator())return;
        var w=p.serverLevel();var pos=e.getPos().immutable();
        var id=item(e);
        if(!id.startsWith(FOG)&&!id.startsWith(SUN))return;
        var before=block(w,pos);
        if(before.startsWith(FOG+"locked_fog_")){
            var key=KEYS.get(before.substring((FOG+"locked_fog_").length()));
            if(key!=null&&id.equals(FOG+key))
                blocks.put(p.getUUID(),new Check(w,pos,before,"","fog_"+key,p.tickCount+1));
        } else if(before.equals(SUN+"eclipse_altar")){
            for(String s:List.of("sun","moon","earth"))if(id.equals(SUN+s+"_simulation"))
                blocks.put(p.getUUID(),new Check(w,pos,before,before+"_"+s,"eclipse_"+s,p.tickCount+1));
        }
    }
    private static Set<UUID> nearby(ServerLevel w,BlockPos pos,String target){
        Set<UUID> found=new HashSet<>();
        for(var e:w.getEntities((Entity)null,new AABB(pos).inflate(10),e->type(e).equals(target)&&e.isAlive()))found.add(e.getUUID());
        return found;
    }
    private static void watch(ServerPlayer p,BlockPos pos,String target,String task,int delay){
        var w=p.serverLevel();
        calls.put(p.getUUID(),new Call(w,pos,target,task,p.tickCount+delay-3,p.tickCount+delay+12,nearby(w,pos,target)));
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void heal(PlayerInteractEvent.EntityInteract e){
        if(e.getEntity() instanceof ServerPlayer p&&!p.isSpectator()&&item(e).equals(GARDEN+"mantyd_medicine")&&type(e.getTarget()).equals(GARDEN+"mantydbossdead"))
            watch(p,e.getTarget().blockPosition(),GARDEN+"mantydbosssiting","kinora_heal",130);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void play(PlayerInteractEvent.RightClickItem e){
        if(e.getEntity() instanceof ServerPlayer p&&!p.isSpectator()&&item(e).equals(GARDEN+"mantyd_flute")&&!p.getCooldowns().isOnCooldown(e.getItemStack().getItem()))
            watch(p,p.blockPosition(),GARDEN+"mantydboss_echo","kinora_echo",80);
    }
    @SubscribeEvent
    public static void verify(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        UUID id=p.getUUID();var w=p.serverLevel();
        var c=blocks.get(id);
        if(c!=null&&p.tickCount>=c.due){
            blocks.remove(id);
            if(c.world==w&&w.hasChunkAt(c.pos)&&!p.isSpectator()){
                String now=block(w,c.pos);
                if(c.after.isEmpty()?w.isEmptyBlock(c.pos):now.equals(c.after))award(p,c.task);
            }
        }
        var a=calls.get(id);
        if(a==null)return;
        if(w!=a.world||p.tickCount>a.until||p.isSpectator()){calls.remove(id);return;}
        if(p.tickCount<a.from)return;
        var seen=nearby(w,a.pos,a.target);
        if(a.task.equals("kinora_echo"))seen.addAll(nearby(w,p.blockPosition(),a.target));
        seen.removeAll(a.existing);
        if(!seen.isEmpty()){calls.remove(id);award(p,a.task);}
    }
    @SubscribeEvent
    public static void logout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){blocks.remove(p.getUUID());calls.remove(p.getUUID());}
    }
    @SubscribeEvent
    public static void stop(net.minecraftforge.event.server.ServerStoppedEvent e){blocks.clear();calls.clear();}
}
