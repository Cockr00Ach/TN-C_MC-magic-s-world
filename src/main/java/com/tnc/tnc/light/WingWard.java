package com.tnc.tnc.light;

import com.tnc.tnc.magic.TNEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid="tnc")
public final class WingWard {
    private static final WeakHashMap<ServerPlayer,WingWard> ACTIVE=new WeakHashMap<>();
    private long descent,mercy,immuneUntil,nextHeal;

    void refresh(long now,int tier,int seconds){
        long end=now+20L*seconds;
        if(tier==5)mercy=Math.max(mercy,end);
        else if(tier==4)descent=Math.max(descent,end);
        else return;
        immuneUntil=Math.max(immuneUntil,now+(tier==5?100:60));
        if(nextHeal<=0)nextHeal=now+20;
    }
    int tier(long now){return now<mercy?5:now<descent?4:0;}
    boolean immune(long now){return now<immuneUntil && tier(now)>0;}
    float factor(long now){return tier(now)==5?.15f:tier(now)==4?.20f:1f;}
    int heal(long now){
        if(now<nextHeal || tier(now)==0)return 0;
        nextHeal=now+20;
        return tier(now)==5?4:2;
    }

    static void grant(ServerPlayer p,int tier,int seconds){
        if(!p.isAlive() || p.isSpectator())return;
        ACTIVE.computeIfAbsent(p,k->new WingWard()).refresh(p.level().getGameTime(),tier,seconds);
        p.displayClientMessage(net.minecraft.network.chat.Component.literal(tier==5?
            "§e天使的悲悯 · 免伤 5 秒 · 每秒恢复 4 点 · 全抗 85%":
            "§e天使降临 · 免伤 3 秒 · 每秒恢复 2 点 · 全抗 80%"),true);
    }
    static void clear(ServerPlayer p){ACTIVE.remove(p);}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p)clear(p);
    }
    private static WingWard active(ServerPlayer p){
        WingWard w=ACTIVE.get(p);
        if(w==null)return null;
        if(!p.isAlive() || p.isSpectator() || !p.hasEffect(TNEffects.LIGHT_WINGS.get())){
            clear(p);
            return null;
        }
        if(!p.hasEffect(TNEffects.LIGHT_DESCENT.get()))w.descent=0;
        if(!p.hasEffect(TNEffects.LIGHT_MERCY.get()))w.mercy=0;
        if(w.tier(p.level().getGameTime())>0)return w;
        clear(p);
        return null;
    }
    private static boolean bypass(DamageSource src){
        return src.is(DamageTypes.FELL_OUT_OF_WORLD)||src.is(DamageTypes.GENERIC_KILL);
    }
    public static float damageFactor(ServerPlayer p,DamageSource src){
        WingWard w=active(p);
        return w==null || bypass(src)?1f:w.factor(p.level().getGameTime());
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void protect(LivingAttackEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||bypass(e.getSource()))return;
        WingWard w=active(p);
        if(w!=null && w.immune(p.level().getGameTime()))e.setCanceled(true);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p))return;
        WingWard w=active(p);
        if(w==null)return;
        int amount=w.heal(p.level().getGameTime());
        if(amount>0 && p.getHealth()<p.getMaxHealth())p.heal(amount);
    }
}
