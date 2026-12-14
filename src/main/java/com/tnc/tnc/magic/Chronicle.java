package com.tnc.tnc.magic;

import com.tnc.tnc.network.MagicStoneNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import static net.minecraft.commands.Commands.*;
import net.minecraft.commands.arguments.EntityArgument;
import java.util.*;

@Mod.EventBusSubscriber(modid="tnc")
public final class Chronicle {
    static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("tnc","chronicle");
    private static final Map<UUID,Clock> clocks=new HashMap<>();
    private interface Clock {
        void shift(ServerPlayer player);
        boolean tick(ServerPlayer player);
        void close();
    }
    public static boolean grant(ServerPlayer player){
        var data=MagicStone.get(player).resolve().orElse(null);
        if(data==null||!data.learn(ID))return false;
        MagicStoneNetwork.syncTo(player);
        say(player,"习得禁术 · 时序回廊");
        return true;
    }
    @SubscribeEvent public static void register(RegisterCommandsEvent e){
        e.getDispatcher().register(literal("tnc_chronicle").requires(s->s.hasPermission(2))
            .then(argument("player",EntityArgument.player()).executes(c->grant(EntityArgument.getPlayer(c,"player"))?1:0)));
    }
    static void say(ServerPlayer p,String text){p.displayClientMessage(Component.literal("§b⌛ "+text),true);}
    static void cast(ServerPlayer p,MagicStoneData data){
        if(!data.hasLearned(ID))return;
        if(!ModList.get().isLoaded("aevum")){say(p,"需要 Aevum 0.14.0");return;}
        try {
            var old=clocks.get(p.getUUID());
            if(old!=null){old.shift(p);return;}
            var clock=Local.open(p);
            if(clock!=null)clocks.put(p.getUUID(),clock);
        }catch(LinkageError|IllegalStateException ex){say(p,"时域不可用，请核对 Aevum 版本");}
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        clocks.entrySet().removeIf(entry->{
            Clock clock=entry.getValue();
            if(clock.tick(e.getServer().getPlayerList().getPlayer(entry.getKey())))return false;
            clock.close();return true;
        });
    }
    @SubscribeEvent public static void stopping(ServerStoppingEvent e){clocks.values().forEach(Clock::close);clocks.clear();}
    // Only load the optional API after ModList confirms availability.
    private static final class Local implements Clock {
        final dev.aevum.api.AevumApi.Session field;
        final net.minecraft.server.level.ServerLevel world;
        int ttl=600,stage;
        boolean reversing;
        Local(ServerPlayer p,dev.aevum.api.AevumApi.Session f){world=p.serverLevel();field=f;}
        static Clock open(ServerPlayer p){
            var center=net.minecraft.core.BlockPos.containing(p.pick(12,1,false).getLocation());
            var r=dev.aevum.api.AevumApi.record(p.serverLevel(),center,10,dev.aevum.api.Visuals.SHELL,
                p.getUUID(),dev.aevum.api.AevumApi.Conflict.KEEP);
            if(r.isEmpty()){say(p,"本维度已有时域");return null;}
            var f=r.get();f.observer(p.getUUID());say(p,"记录中 · 再施加速 · 潜行施法回溯");
            return new Local(p,f);
        }
        public void shift(ServerPlayer p){
            if(!field.active()||p.serverLevel()!=world||reversing)return;
            if(p.isShiftKeyDown()){
                int ticks=field.rewind(100,2);
                reversing=ticks>0;say(p,reversing?"回溯 "+ticks/20.0+" 秒":"暂无记录");return;
            }
            switch(++stage){
                case 1 -> {field.rate(2);say(p,"加速 ×2");}
                case 2 -> {field.rate(.25f);say(p,"缓时 ×¼");}
                case 3 -> {field.pause();say(p,"静止 · 再施解除");}
                default -> {close();say(p,"时域解除");}
            }
        }
        public boolean tick(ServerPlayer p){
            if(p==null||!p.isAlive()||world!=p.serverLevel()||!field.active()||--ttl<=0)return false;
            if(reversing&&field.state().remaining()==0){field.resume();reversing=false;stage=0;say(p,"时间恢复");}
            return true;
        }
        public void close(){if(field.active())field.close();}
    }
}
